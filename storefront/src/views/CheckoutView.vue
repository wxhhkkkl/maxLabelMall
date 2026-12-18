<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { listAddress } from '@/api/address'
import { listCart } from '@/api/cart'
import {
  DELIVERY_TYPE_VIRTUAL,
  PAY_CHANNEL_OFFLINE,
  createOrder,
  settlement,
  type TradeOrderInput,
} from '@/api/order'
import CheckoutInvoiceCard from '@/components/CheckoutInvoiceCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingState from '@/components/LoadingState.vue'
import MlAmountRow from '@/components/base/MlAmountRow.vue'
import MlField from '@/components/base/MlField.vue'
import MlModal from '@/components/base/MlModal.vue'
import MlSteps from '@/components/base/MlSteps.vue'
import AddressFormDialog from '@/components/AddressFormDialog.vue'
import { useToasts } from '@/components/base/useToasts'
import { useCartStore } from '@/store/cart'
import { useUserStore } from '@/store/user'
import type { Address, CartItem, InvoiceApplyForm, SettlementCoupon, SettlementResp } from '@/types'
import { InvoiceTitleKind, InvoiceType } from '@/types'
import { invoiceFieldError } from '@/utils/invoice'
import { getLastInvoiceChoice, saveLastInvoiceChoice } from '@/utils/last-invoice'
import { reconcile } from '@/utils/money'

/**
 * 结算页 —— 版式见 design-new-pages.md §3.2（无设计稿）。
 *
 * 四条关键约束：
 *
 * 1. **券的可用性只由结算响应决定**（FR-026b）：后端在 `coupons[]` 里给出
 *    `match` 与 `mismatchReason`。前端 MUST NOT 自己按门槛/有效期算一遍 ——
 *    那会出现"前端说能用、提交时被拒"。
 *
 * 2. **促销优惠与优惠券抵扣是两行**（FR-026g），不合并成一行"优惠"；明细中
 *    **没有积分行**（本期固定不使用积分）。
 *
 * 3. **应付总额必须等于各明细之和**（SC-007）。这里用 `reconcile()` 核对，
 *    不成立时**显式告警**而不是照抄一个错的总数。
 *
 * 4. **防重复提交**（FR-032）：提交中禁用按钮 + 幂等保护，连点只产生一笔订单。
 */
const props = withDefaults(
  defineProps<{
    source?: 'product' | 'cart' | 'reorder'
    skuId?: number
    count?: number
    cartIds?: number[]
    /** 「再次购买」的条目（`source=reorder` 时使用），见 utils/reorder.ts */
    reorderItems?: Array<{ skuId: number; count: number }>
    /** 026：加密狗授权订单关联的锁编号 */
    maxlabelDongleId?: number
  }>(),
  { source: 'product', count: 1, reorderItems: () => [] },
)

const route = useRoute()
const router = useRouter()
// 企业授权订单只展示企业抬头（Q73）。权威来源是结算接口返回的 `enterprise`
// （按订单项是否命中企业计划算出来的）；URL 上的 `enterprise=1` 只作为企业中心入口的兜底 ——
// 从购物车或直接打开结算页时 URL 上没有这个参数，不能只靠它判断。
const enterpriseOrder = computed(() => data.value?.enterprise === true || route.query.enterprise === '1')
const cartStore = useCartStore()
const userStore = useUserStore()
const toast = useToasts()

const loading = ref(true)
const error = ref(false)
const data = ref<SettlementResp | null>(null)

/**
 * 选了「对公转账」吗（008 / FR-199）。默认**在线支付** —— 与改动前的行为一致（FR-211）。
 *
 * ⚠️ 这是个**下单那一刻的决定**，不是"支付时再挑渠道"：选了它，订单会进「待收款」
 * 且**不生成在线支付单**（Q41）。下单后想改只能取消重下（FR-202）。
 */
const offlinePayChosen = ref(false)

/**
 * 要不要让客户看到「对公转账」这个选项。
 *
 * ⚠️ **只看结算响应里那一个布尔**（`trade_config.offline_pay_enabled`，FR-210 的可配开关）——
 * 前端不自己判断，更不去猜收款账户（明细在订单详情里给，契约 §2）。
 */
const offlinePayAvailable = computed(() => data.value?.offlinePayEnabled === true)

const addresses = ref<Address[]>([])
const addressId = ref<number | null>(null)
const couponId = ref<number | undefined>(undefined)
/** 购物车来源下、被勾选的那几条（提供 skuId 与数量给结算请求） */
const cartRows = ref<CartItem[]>([])

/**
 * 结算页上调整过的数量：按 skuId 覆盖来源数量。
 *
 * 购物车来源**不写回购物车** —— 下单后整条购物车项会被后端删除；
 * 这里只影响本次结算/下单的数量。
 */
const editableCounts = ref<Record<number, number>>({})

const couponPickerOpen = ref(false)
const addressPickerOpen = ref(false)
/** 「新增收货地址」弹层 —— **不跳转**，就地新增。跳走会让本页填的东西全丢 */
const addressFormOpen = ref(false)

const submitting = ref(false)
const submitError = ref('')
/** 价格变动待确认：置为 true 后按钮变为「确认并提交」 */
const priceChangePending = ref(false)

/**
 * 买家留言（选填）。上限与 `trade_order.user_remark` 的列宽一致（varchar(200)），
 * 后端 `AppTradeOrderCreateReqVO` 上也有同值的 `@Size` —— 前端这层只是不让客户白填一遍。
 */
const REMARK_MAX = 200
const remark = ref('')

/**
 * 发票（006 / US19）。默认**不开票** —— 不勾选时下单请求里没有 `invoice` 字段。
 *
 * ⚠️ 抬头是**下单那一刻的快照**（FR-158），所以提交后改抬头簿不会影响这笔订单；
 * 客户要复用，得在自己的抬头簿里存一条（US23）。
 */
const invoiceEnabled = ref(false)
const lastInvoiceChoice = getLastInvoiceChoice()
const invoiceForm = ref<InvoiceApplyForm>({
  type: lastInvoiceChoice?.type ?? InvoiceType.NORMAL,
  // 默认「企业」—— 与后端枚举的默认档一致；客户是个人就在卡片上改成「个人」（Q38）
  titleKind: lastInvoiceChoice?.titleKind ?? InvoiceTitleKind.COMPANY,
  titleName: '',
  taxNo: '',
  titleAddress: '',
  titlePhone: '',
  bankName: '',
  bankAccount: '',
  bankCode: '',
  email: '',
})

const price = computed(() => data.value?.price ?? null)
const amountConsistent = computed(() => (price.value ? reconcile(price.value) : true))

const availableCoupons = computed<SettlementCoupon[]>(() =>
  (data.value?.coupons ?? []).filter((c) => c.match),
)
const unavailableCoupons = computed<SettlementCoupon[]>(() =>
  (data.value?.coupons ?? []).filter((c) => !c.match),
)

const currentAddress = computed(() => addresses.value.find((a) => a.id === addressId.value) ?? null)

/**
 * 本单是不是**整单虚拟商品**（软件等，007）。
 *
 * ⚠️ 判定**来自服务端的结算响应**（`deliveryType`），前端不自己猜 —— 购物车接口
 * 根本不返回商品的配送方式，前端也无从猜起。
 *
 * 虚拟单不涉及物流：不渲染收货地址卡片、提交时不要求选地址、也不去挑默认地址算运费。
 * （含实物的混买单会被服务端判成快递，所以照旧要地址。）
 */
const isVirtual = computed(() => data.value?.deliveryType === DELIVERY_TYPE_VIRTUAL)
const currentCoupon = computed(
  () => (data.value?.coupons ?? []).find((c) => c.id === couponId.value) ?? null,
)
const itemCount = computed(() =>
  (data.value?.items ?? []).reduce((n, i) => n + i.count, 0),
)

/**
 * 组装给结算/下单接口的入参。`pointStatus` 与 `deliveryType` 由 API 层兜住。
 *
 * 购物车来源的条目**必须同时带 `skuId` 与 `cartId`**：后端 `Item.skuId` 标了
 * `@NotNull`，只给 `cartId` 会被参数校验拦掉。而 URL 上只有 cartId，所以
 * skuId/count 来自**先从后端拉一次购物车**（见 bootstrap）——不能从结算响应里
 * 反查，因为**第一次请求时响应还不存在**，那样只会发出 `skuId=0`。
 */
const countOf = (skuId: number, fallback: number) => editableCounts.value[skuId] ?? fallback

function buildInput(): TradeOrderInput {
  const items =
    props.source === 'cart'
      ? cartRows.value.map((i) => ({ cartId: i.id, skuId: i.sku.id, count: countOf(i.sku.id, i.count) }))
      : props.source === 'reorder'
        // 再次购买：订单列表把历史订单项的 skuId + count 带过来，不经购物车
        ? (props.reorderItems ?? []).map((i) => ({ skuId: i.skuId, count: countOf(i.skuId, i.count) }))
        : [{ skuId: props.skuId ?? 0, count: countOf(props.skuId ?? 0, props.count) }]

  return {
    items,
    addressId: addressId.value ?? undefined,
    couponId: couponId.value,
    maxlabelDongleId: props.maxlabelDongleId,
  }
}

/** 先把「来源」的数量记下来（购物车 / 再次购买 / 立即购买），再交给 +/- 覆盖 */
function seedCountsFromSource() {
  const next = { ...editableCounts.value }
  if (props.source === 'cart') {
    for (const row of cartRows.value) {
      next[row.sku.id] = next[row.sku.id] ?? row.count
    }
  } else if (props.source === 'reorder') {
    for (const item of props.reorderItems ?? []) {
      next[item.skuId] = next[item.skuId] ?? item.count
    }
  } else if (props.skuId) {
    next[props.skuId] = next[props.skuId] ?? props.count
  }
  editableCounts.value = next
}

/** 首次结算响应回来后，把每个 skuId 的初始数量记下来，供 +/- 使用 */
function ensureCounts() {
  const next = { ...editableCounts.value }
  let changed = false
  for (const item of data.value?.items ?? []) {
    if (next[item.skuId] === undefined) {
      next[item.skuId] = item.count
      changed = true
    }
  }
  if (changed) editableCounts.value = next
}

const currentCount = (item: { skuId: number; count: number }) =>
  countOf(item.skuId, item.count)

/** 改数量并重新结算；失败时回滚，页面保持可编辑，不切到整页错误态 */
async function changeCount(item: { skuId: number; count: number }, delta: number): Promise<boolean> {
  const previous = { ...editableCounts.value }
  const current = currentCount(item)
  const next = Math.max(1, current + delta)
  if (next === current) return true
  editableCounts.value = { ...previous, [item.skuId]: next }
  priceChangePending.value = false
  try {
    data.value = await settlement(buildInput())
    ensureCounts()
    return true
  } catch (e) {
    editableCounts.value = previous
    toast.error((e as { message?: string })?.message || '该数量暂不可用，请调整')
    return false
  }
}

function onCountInput(item: { skuId: number; count: number }, event: Event) {
  const input = event.target as HTMLInputElement
  const parsed = Number(input.value)
  const next = Math.max(1, Number.isFinite(parsed) ? Math.trunc(parsed) : 1)
  input.value = String(next)
  const diff = next - currentCount(item)
  if (diff === 0) return
  void changeCount(item, diff).then((ok) => {
    if (!ok) input.value = String(currentCount(item))
  })
}

/**
 * 下单时带的支付渠道。**没选对公转账就是 `undefined`** —— 后端把"没传"当在线支付，
 * 于是老路径一个字节都没变（FR-211）。
 */
const submitPayChannelCode = computed(() =>
  offlinePayChosen.value ? PAY_CHANNEL_OFFLINE : undefined,
)

async function load() {
  loading.value = true
  error.value = false
  try {
    data.value = await settlement(buildInput())
    // 首次进入时用默认地址重算一次运费（FR-028）
    // ⚠️ 虚拟单**没有运费、也没有地址可选**（007），不要为了算运费去挑一个默认地址 ——
    //    那会让"本不该出现地址"的单子上凭空多出一个已选地址。
    if (addressId.value === null && !isVirtual.value) {
      const def = addresses.value.find((a) => a.defaultStatus) ?? addresses.value[0]
      if (def) {
        addressId.value = def.id
        data.value = await settlement(buildInput())
      }
    }
  } catch {
    error.value = true
  } finally {
    ensureCounts()
    loading.value = false
  }
}

function pickCoupon(id?: number) {
  couponId.value = id
  couponPickerOpen.value = false
  priceChangePending.value = false
  void load()
}

function pickAddress(id: number) {
  addressId.value = id
  addressPickerOpen.value = false
  // 换地址要**重新结算**，否则运费还是按旧地址算的（FR-028）
  void load()
}

/** 新增地址保存成功：重拉列表、把新地址选上，并重新结算（FR-028） */
async function onAddressSaved(id: number) {
  addressFormOpen.value = false
  try {
    addresses.value = await listAddress()
  } catch {
    // 拉不到就保持原列表 —— 别把用户已有选择清掉
  }
  addressId.value = id
  await load()
}

async function onSubmit() {
  if (submitting.value) return

  // 虚拟商品（软件等）**不需要收货地址**（007）—— 判定来自服务端的结算响应，前端不自己猜。
  // 混买单（软件 + 实物）会被服务端判成快递，所以这里照旧要地址。
  if (!isVirtual.value && !addressId.value) {
    submitError.value = '请先选择收货地址'
    return
  }

  // 开票必填项：与卡片上的实时提示**同一个纯函数**（utils/invoice.ts），两处不会各说各话（FR-156）
  if (invoiceEnabled.value) {
    const invoiceError = invoiceFieldError(invoiceForm.value)
    if (invoiceError) {
      submitError.value = invoiceError
      return
    }
  }

  submitting.value = true
  submitError.value = ''
  try {
    // 开票信息只在**下单**时带上（结算不需要它）。不勾选时是 `undefined` ——
    // **不是 `null` / 空对象**：后端把"有对象"当成"要开票"（FR-159 / contracts §3.1）
    const res = await createOrder({
      ...buildInput(),
      // 配送方式**回传结算判定的那个**（007）：下单接口要求它非空，虚拟单也靠它免掉地址。
      // 结算时不传它（交服务端判定），所以这里必须带上响应里的值。
      deliveryType: data.value?.deliveryType,
      // 支付方式（008）：只有选了「对公转账」才带 `offline`，否则是 undefined
      // —— 那表示"在线支付"，后端一个字都不用变（FR-211）。
      payChannelCode: submitPayChannelCode.value,
      invoice: invoiceEnabled.value ? { ...invoiceForm.value } : undefined,
      // 买家留言：**`buildInput()` 是结算也用的**，所以只在这里带（结算不需要它）。
      // 空 / 纯空格一律发 undefined —— 别让库里出现一堆 `''` 与 `'   '`，
      // 那会让"没留言"在数据里有好几种表示。
      remark: remark.value.trim() || undefined,
    })

    // 下单成功后同步角标（FR-031 / FR-019）。已结算条目的**删除由后端完成**，
    // 前端不再删一次 —— 见 store/cart.ts 的 onOrderPlaced。
    await cartStore.onOrderPlaced()

    priceChangePending.value = false
    if (invoiceEnabled.value) {
      saveLastInvoiceChoice({
        type: invoiceForm.value.type,
        titleKind: invoiceForm.value.titleKind,
      })
    }
    router.push(`/order/${res.id}`)
  } catch (e) {
    const msg = (e as { message?: string })?.message ?? ''
    submitError.value = msg || '提交订单失败，请稍后重试'
    // 价格变动：要求用户确认后再提交，**不静默按旧价或新价成交**（FR-030）
    if (/价格|变动/.test(msg)) priceChangePending.value = true
    await load() // 重新拉一次最新金额，供用户确认
  } finally {
    submitting.value = false
  }
}

async function onConfirmPriceChange() {
  priceChangePending.value = false
  await load()
  toast.warn('已按最新价格重新计算，请核对后再次提交')
}

/**
 * 首次进入 / 登录后重新进入时的加载。
 *
 * 登录前地址取不到（401），此时把地址当作空列表，由 `load()` 的失败态兜底；
 * 登录成功后 `isLogin` 变真，下面这个 watcher 会再跑一次 —— 这就是 FR-015
 * 的「登录成功后自动继续原操作」：用户点了「立即购买」被守卫挂上 `?login=1`，
 * 登录完不该停在一个 401 的失败页上，要求他再点一次。
 */
async function bootstrap() {
  // 购物车来源：URL 上只有 cartId，先拉一次购物车才拿得到每个条目的 skuId 与数量
  if (props.source === 'cart') {
    try {
      const cart = await listCart()
      const wanted = props.cartIds ?? []
      cartRows.value = [...cart.validList, ...cart.invalidList].filter((i) =>
        wanted.includes(i.id),
      )
    } catch {
      cartRows.value = []
    }
  }

  try {
    addresses.value = await listAddress()
  } catch {
    addresses.value = []
  }
  seedCountsFromSource()
  await load()
}

onMounted(bootstrap)

watch(
  () => userStore.isLogin,
  (loggedIn) => {
    if (loggedIn) void bootstrap()
  },
)
</script>

<template>
  <div class="crumbs">
    <RouterLink to="/">首页</RouterLink><span>/ 结算</span>
  </div>

  <div class="ml-wrap">
    <MlSteps :steps="['购物车', '填写信息', '支付']" :current="1" />

    <LoadingState v-if="loading" :count="2" />

    <EmptyState
      v-else-if="error"
      mode="error"
      title="结算信息加载失败"
      desc="网络或服务暂时不可用"
      action-text="重新加载"
      @action="load"
    />

    <div v-else-if="data" class="ml-2col">
      <div>
        <!--
          收货地址 —— **整单虚拟商品时不渲染**（007）：软件不需要寄，地址卡片只会挡路。
          判定来自服务端的 `deliveryType`（混买单是快递，所以照旧渲染）。
        -->
        <div v-if="!isVirtual" class="ml-card">
          <div class="ml-card-title">收货地址</div>
          <div v-if="currentAddress" class="addr-current">
            <div class="addr-line">
              <b>{{ currentAddress.name }}</b>
              <span>{{ currentAddress.mobile }}</span>
            </div>
            <p class="addr-text">{{ currentAddress.areaName }} {{ currentAddress.detailAddress }}</p>
            <button id="addressPicker" class="btn-cart" type="button" @click="addressPickerOpen = true">
              更换地址
            </button>
          </div>
          <div v-else>
            <p class="ml-hint">还没有收货地址，先添加一个</p>
            <!-- 就地弹层新增，**不跳转** —— 跳走会丢掉本页已选的券/地址/备注 -->
            <button id="coAddAddress" class="btn-cyan" type="button" @click="addressFormOpen = true">
              新增收货地址
            </button>
          </div>
        </div>

        <!-- 商品清单（可调整数量；数量变化会重新结算） -->
        <div class="ml-card">
          <div class="ml-card-title">商品清单（{{ itemCount }} 件）</div>
          <div v-for="item in data.items" :key="item.skuId" class="co-item">
            <div class="co-thumb">
              <img v-if="item.picUrl" :src="item.picUrl" :alt="item.spuName" />
              <span v-else class="ph">图</span>
            </div>
            <div class="co-info">
              <div class="co-name">{{ item.spuName }}</div>
              <div class="co-spec">
                <template v-for="p in item.properties" :key="p.valueId">
                  {{ p.propertyName }}：{{ p.valueName }}
                </template>
              </div>
            </div>
            <div class="co-price">¥{{ (item.price / 100).toFixed(2) }}</div>
            <div class="co-count">
              <template v-if="!submitting">
                <button
                  class="co-qty-btn"
                  type="button"
                  aria-label="减少购买数量"
                  :disabled="currentCount(item) <= 1 || loading"
                  @click.prevent="changeCount(item, -1)"
                >
                  −
                </button>
                <input
                  class="co-qty-input"
                  type="number"
                  min="1"
                  :value="currentCount(item)"
                  :disabled="loading"
                  :aria-label="`${item.spuName}购买数量`"
                  @change="onCountInput(item, $event)"
                >
                <button
                  class="co-qty-btn"
                  type="button"
                  aria-label="增加购买数量"
                  :disabled="loading"
                  @click.prevent="changeCount(item, 1)"
                >
                  ＋
                </button>
              </template>
              <template v-else>×{{ item.count }}</template>
            </div>
          </div>
        </div>

        <!--
          支付方式（008 / FR-199）。**后台没开对公转账时整块不渲染** —— 只有在线支付一种
          时不该多出一个"选择"（那会把改动前的行为也变掉，FR-211）。
          ⚠️ 这里**不给收款账户明细**（契约 §2）：客户还没下单，不需要看到完整账号，
          而且那是要逐个订单对照的信息 —— 它在订单详情里给。
        -->
        <div v-if="offlinePayAvailable" class="ml-card">
          <div class="ml-card-title">支付方式</div>
          <div
            id="payMethodOnline"
            class="pm-option"
            :class="{ 'is-active': !offlinePayChosen }"
            @click="offlinePayChosen = false"
          >
            <b>在线支付</b>
            <span>提交后选择微信支付或支付宝完成付款</span>
          </div>
          <div
            id="payMethodOffline"
            class="pm-option"
            :class="{ 'is-active': offlinePayChosen }"
            @click="offlinePayChosen = true"
          >
            <b>对公转账</b>
            <span>提交后按订单页上的收款账户线下打款，我们确认到账后发货</span>
          </div>
          <p v-if="data.offlinePayTip" class="ml-hint">{{ data.offlinePayTip }}</p>
        </div>

        <!--
          发票（006 / FR-153）。**实付 0 元时整块不渲染** —— 全额券抵扣的订单没有可开票金额
          （spec 的 Edge Case）。金额判断放在这里而不是卡片里：卡片不该自己去算钱。
        -->
        <CheckoutInvoiceCard
          v-if="(price?.payPrice ?? 0) > 0"
          v-model:enabled="invoiceEnabled"
          v-model:form="invoiceForm"
          :enterprise-only="enterpriseOrder"
        />

        <!-- 券选择入口 -->
        <div class="ml-card">
          <div class="ml-card-title">优惠券</div>
          <button id="openCouponPicker" class="coupon-trigger" type="button" @click="couponPickerOpen = true">
            <span v-if="currentCoupon">{{ currentCoupon.name }}（-¥{{ ((currentCoupon.discountPrice ?? 0) / 100).toFixed(2) }}）</span>
            <span v-else-if="availableCoupons.length">有 {{ availableCoupons.length }} 张可用</span>
            <span v-else>暂无可用优惠券</span>
            <span class="arrow">›</span>
          </button>
        </div>

        <!--
          买家留言（选填）。与后台的「商家备注」是两个字段 —— 这一栏是**客户写给商家**的，
          落 `trade_order.user_remark`（varchar(200)），下单后客户在订单详情能看回来。
        -->
        <div class="ml-card">
          <div class="ml-card-title">买家留言</div>
          <MlField :hint="`选填，最多 ${REMARK_MAX} 个字。下单后不可修改。`">
            <textarea
              id="orderRemark"
              v-model="remark"
              class="ml-textarea"
              rows="2"
              :maxlength="REMARK_MAX"
              placeholder="给商家的话（选填），例如配送时间要求"
            />
          </MlField>
        </div>

      </div>

      <!--
        金额明细 + 提交按钮：**跟着滚动**（`co-aside` 是 sticky，见样式里的说明）。
        清单长的时候不用来回滚到底才能提交。
      -->
      <div class="co-aside">
        <div class="ml-amount-card">
          <MlAmountRow label="商品小计" :fen="data.price.totalPrice" />
          <MlAmountRow label="促销优惠" :fen="-data.price.discountPrice" cut />
          <MlAmountRow label="运费" :fen="data.price.deliveryPrice" />
          <MlAmountRow label="优惠券抵扣" :fen="-data.price.couponPrice" cut />
          <MlAmountRow label="应付总额" :fen="data.price.payPrice" total />
        </div>

        <!-- 明细之和与后端总额不一致时显式告警，而不是照抄一个错的总数 -->
        <p v-if="!amountConsistent" class="amount-warning">
          金额明细与应付总额不一致，请勿提交并联系客服核对
        </p>

        <p v-if="submitError" class="submit-error">{{ submitError }}</p>

        <button
          v-if="priceChangePending"
          id="confirmPriceChange"
          class="btn-cart confirm-price"
          type="button"
          @click="onConfirmPriceChange"
        >
          价格已变动，点此按最新价格重算
        </button>

        <button
          id="submitOrder"
          class="btn-buy submit-order"
          type="button"
          :disabled="submitting || !amountConsistent"
          @click="onSubmit"
        >
          {{ submitting ? '提交中…' : '提交订单' }}
        </button>
      </div>
    </div>

    <!-- 券选择弹层：可用与不可用分开，不可用带原因（FR-026b） -->
    <MlModal :open="couponPickerOpen" title="选择优惠券" @close="couponPickerOpen = false">
      <div v-if="availableCoupons.length">
        <p class="ml-hint">可用</p>
        <div
          v-for="c in availableCoupons"
          :key="c.id"
          class="coupon-item"
          :class="{ 'is-active': c.id === couponId }"
          @click="pickCoupon(c.id)"
        >
          <span class="coupon-name">{{ c.name }}</span>
          <span class="coupon-value">-¥{{ (c.discountPrice / 100).toFixed(2) }}</span>
        </div>
      </div>

      <div v-if="unavailableCoupons.length" class="coupon-unavailable">
        <p class="ml-hint">不可用</p>
        <div
          v-for="c in unavailableCoupons"
          :key="c.id"
          class="coupon-item is-disabled"
        >
          <span class="coupon-name">{{ c.name }}</span>
          <span class="coupon-reason">{{ c.mismatchReason || '不满足使用条件' }}</span>
        </div>
      </div>

      <button id="couponNone" class="coupon-none" type="button" @click="pickCoupon(undefined)">
        不使用优惠券
      </button>
    </MlModal>

    <!-- 地址选择弹层 -->
    <MlModal :open="addressPickerOpen" title="选择收货地址" @close="addressPickerOpen = false">
      <div
        v-for="a in addresses"
        :key="a.id"
        class="addr-option"
        :class="{ 'is-active': a.id === addressId }"
        @click="pickAddress(a.id)"
      >
        <div class="addr-line"><b>{{ a.name }}</b><span>{{ a.mobile }}</span></div>
        <p class="addr-text">{{ a.areaName }} {{ a.detailAddress }}</p>
      </div>
      <button class="btn-cyan" type="button" @click="addressFormOpen = true">
        新增收货地址
      </button>
    </MlModal>

    <!-- 新增地址弹层（与地址管理页共用同一个组件） -->
    <AddressFormDialog
      :open="addressFormOpen"
      @close="addressFormOpen = false"
      @saved="onAddressSaved"
    />
  </div>
</template>

<style scoped>
.co-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--ml-border);
}
.co-item:last-child {
  border-bottom: 0;
}
.co-thumb {
  width: 56px;
  height: 56px;
  border-radius: var(--ml-radius-field);
  overflow: hidden;
  background: var(--ml-bg-card);
  flex: 0 0 56px;
}
.co-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.co-info {
  flex: 1;
}
.co-name {
  font-size: 14px;
  color: var(--ml-text);
}
.co-spec {
  font-size: 12px;
  color: var(--ml-text-ph);
  margin-top: 4px;
}
.co-price,
.co-count {
  font-size: 14px;
  color: var(--ml-text-sub);
  font-variant-numeric: tabular-nums;
}
.co-count {
  display: flex;
  align-items: center;
  gap: 4px;
}
.co-qty-btn {
  width: 24px;
  height: 24px;
  padding: 0;
  border: 1px solid var(--ml-border);
  border-radius: 4px;
  background: #fff;
  color: var(--ml-text-sub);
  cursor: pointer;
}
.co-qty-btn:disabled {
  color: var(--ml-text-ph);
  cursor: default;
}
.co-qty-input {
  width: 44px;
  height: 24px;
  padding: 0;
  text-align: center;
  border: 1px solid var(--ml-border);
  border-radius: 4px;
  font-size: 13px;
  color: var(--ml-text);
  font-variant-numeric: tabular-nums;
}
.addr-current .addr-line,
.addr-option .addr-line {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 4px;
}
.addr-text {
  font-size: 14px;
  color: var(--ml-text-sub);
  margin-bottom: 10px;
}
/* 右侧那一列（金额明细 + 提交按钮）跟着滚轮走 ——
   ⚠️ 三个前提缺一不可：
   ① `.ml-2col` 是 `align-items: start`（栅格项没被拉伸），sticky 才有可移动的空间；
   ② `top: 100px` = 站内惯例（顶栏 `.header` 高 76px + 24px 间隙，见 `.account-sidebar`）；
   ③ **窄屏必须关掉** —— 1100px 以下栅格塌成单列，右列跑到清单下面，
      这时再粘住会盖在内容上。 */
.co-aside {
  position: sticky;
  top: 100px;
}
@media (max-width: 1100px) {
  .co-aside {
    position: static;
  }
}
.coupon-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  background: var(--ml-bg-card-3);
  border: 1px solid var(--ml-border);
  border-radius: var(--ml-radius-field);
  padding: 12px 14px;
  font-size: 14px;
  color: var(--ml-text);
  cursor: pointer;
}
.coupon-trigger .arrow {
  color: var(--ml-text-ph);
}
.coupon-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border: 1px solid var(--ml-border);
  border-radius: var(--ml-radius-field);
  margin-bottom: 8px;
  cursor: pointer;
}
.coupon-item.is-active {
  border-color: var(--ml-primary);
  background: var(--ml-bg-soft);
}
.coupon-item.is-disabled {
  opacity: 0.55;
  cursor: not-allowed;
  background: var(--ml-bg-card);
}
.coupon-reason {
  font-size: 12px;
  color: var(--ml-text-ph);
}
.coupon-none {
  width: 100%;
  border: 0;
  background: none;
  color: var(--ml-primary);
  font-size: 14px;
  padding: 10px 0;
  cursor: pointer;
}
.addr-option {
  padding: 12px 14px;
  border: 1px solid var(--ml-border);
  border-radius: var(--ml-radius-field);
  margin-bottom: 8px;
  cursor: pointer;
}
/* 支付方式选项（008）：与地址选项同一套形态，选中态也一致 */
.pm-option {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid var(--ml-border);
  border-radius: var(--ml-radius-field);
  margin-bottom: 8px;
  cursor: pointer;
}
.pm-option b {
  font-size: 14px;
  font-weight: 600;
  color: var(--ml-text);
}
.pm-option span {
  font-size: 12px;
  color: var(--ml-text-sub);
}
.pm-option.is-active {
  border-color: var(--ml-primary);
  background: var(--ml-bg-soft);
}
.addr-option.is-active {
  border-color: var(--ml-primary);
  background: var(--ml-bg-soft);
}
.amount-warning {
  margin-top: 12px;
  font-size: 13px;
  color: var(--ml-orange);
}
.submit-error {
  margin-top: 12px;
  font-size: 13px;
  color: var(--ml-orange);
}
.confirm-price {
  width: 100%;
  margin-top: 12px;
}
.submit-order {
  width: 100%;
  margin-top: 12px;
}
.submit-order:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
