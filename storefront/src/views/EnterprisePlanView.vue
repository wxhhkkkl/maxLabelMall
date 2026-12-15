<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  getEnterprisePlan,
  getEnterpriseSeatPrice,
  type EnterprisePlan,
  type EnterpriseSeatPrice,
} from '@/api/enterprisePlan'
import { getMyOrg } from '@/api/org'
import { hasVisibleContent, sanitizeRichText } from '@/utils/sanitize'

const props = defineProps<{ skuId: string }>()
const route = useRoute()
const router = useRouter()
const plan = ref<EnterprisePlan | null>(null)
const count = ref(1)
const currentSeats = ref(0)
const loading = ref(true)
const error = ref('')
const orgName = ref('')
const custom = ref(false)
const seatInput = ref<HTMLInputElement | null>(null)

function editSeats() {
  custom.value = true
  seatInput.value?.focus()
  seatInput.value?.select()
}

let loadSeq = 0
const pricePreview = ref<EnterpriseSeatPrice | null>(null)
const priceLoading = ref(false)
const priceError = ref('')
let priceSeq = 0

const skuId = computed(() => Number(props.skuId))
const maxCount = computed(() => (plan.value?.stock ?? 9999))
const minCount = computed(() => Math.max(1, currentSeats.value))
const isRenew = computed(() => route.query.renew === '1')
const safeDescription = computed(() => {
  const raw = plan.value?.description ?? ''
  if (!raw.trim()) return ''
  const clean = sanitizeRichText(raw)
  return hasVisibleContent(clean) ? clean : ''
})

function periodLabel(months: number): string {
  if (months % 12 === 0) return `${months / 12} 年`
  return `${months} 个月`
}

function priceLabel(price: number): string {
  return `¥${(price / 100).toFixed(2)}`
}

const countError = computed(() => {
  if (maxCount.value < minCount.value) return '当前可售席位不足，请联系销售人员。'
  if (!Number.isInteger(count.value)) return '请输入整数席位数'
  if (count.value < minCount.value) {
    return currentSeats.value ? `购买席位数不能少于当前 ${minCount.value} 个` : '请至少选择 1 个席位'
  }
  if (count.value > maxCount.value) return `最多可购买 ${maxCount.value} 个席位`
  return ''
})

async function load(): Promise<void> {
  const seq = ++loadSeq
  loading.value = true
  error.value = ''
  plan.value = null
  try {
    const [product, org] = await Promise.all([getEnterprisePlan(skuId.value), getMyOrg()])
    if (seq !== loadSeq) return
    currentSeats.value = org.seatTotal ?? 0
    orgName.value = org.orgName ?? ''
    const selected = Number(route.query.count)
    count.value = Number.isSafeInteger(selected) ? Math.max(selected, minCount.value) : minCount.value
    custom.value = ![5, 10].includes(count.value)
    plan.value = product
  } catch (reason) {
    if (seq === loadSeq) error.value = reason instanceof Error ? reason.message : '企业授权加载失败'
  } finally {
    if (seq === loadSeq) loading.value = false
  }
}

async function loadPrice(): Promise<void> {
  const seq = ++priceSeq
  pricePreview.value = null
  priceError.value = ''
  priceLoading.value = false
  if (!plan.value || countError.value) return
  priceLoading.value = true
  try {
    const quote = await getEnterpriseSeatPrice(plan.value.skuId, count.value)
    if (seq === priceSeq) pricePreview.value = quote
  } catch (reason) {
    if (seq === priceSeq) priceError.value = reason instanceof Error ? reason.message : '价格计算失败'
  } finally {
    if (seq === priceSeq) priceLoading.value = false
  }
}

const canBuy = computed(() => !!plan.value && !countError.value && !priceLoading.value
  && pricePreview.value?.skuId === plan.value.skuId && pricePreview.value.seats === count.value)

function buy(): void {
  if (!plan.value || !canBuy.value) return
  void router.push({
    path: '/checkout',
    query: {
      source: 'product',
      skuId: String(plan.value.skuId),
      count: String(count.value),
      enterprise: '1',
    },
  })
}

watch([skuId, () => route.query.count], load, { immediate: true })
watch([plan, count], loadPrice)
</script>

<template>
  <main class="ent-plan">
    <div class="wrap">
      <a class="back" href="/software#software-plans">← 软件套餐与功能对比</a>
      <h1>MaxLabel 企业版{{ isRenew ? '续费' : '购买' }}</h1>
      <p v-if="loading" role="status">正在加载企业授权…</p>
      <div v-else-if="error" class="panel" role="alert">
        {{ error }}
        <button class="retry" type="button" @click="load">重新加载</button>
      </div>
      <div v-else-if="plan" class="layout">
        <div class="configuration">
          <section class="panel">
            <div class="product">
              <img v-if="plan.picUrl" :src="plan.picUrl" alt="">
              <div>
                <h2>{{ plan.name }}</h2>
                <p>云端共享模板 · 企业成员管理 · 席位统一分配</p>
              </div>
              <strong>{{ periodLabel(plan.periodMonths) }}授权</strong>
            </div>
            <div class="selection">
              <div class="heading">
                <h2>选择席位数量</h2>
                <span v-if="currentSeats">当前 {{ currentSeats }} 个席位</span>
              </div>
              <div class="options">
                <button v-for="n in [5, 10]" :key="n" type="button"
                  :disabled="n < minCount || n > maxCount"
                  :aria-pressed="!custom && count === n" @click="custom = false; count = n">
                  {{ n }} 席
                </button>
                <button type="button" :aria-pressed="custom" @click="editSeats">自定义</button>
              </div>
              <div class="quantity">
                <label for="seat-count">购买席位数</label>
                <div class="stepper">
                  <button type="button" aria-label="减少席位" :disabled="count <= minCount"
                    @click="custom = true; count = Math.ceil(count) - 1">−</button>
                  <input ref="seatInput" id="seat-count" v-model.number="count" type="number" inputmode="numeric"
                    :min="minCount" :max="maxCount" :aria-invalid="!!countError" @input="custom = true">
                  <button type="button" aria-label="增加席位" :disabled="count >= maxCount"
                    @click="custom = true; count = Math.max(minCount, Math.floor(count) + 1)">+</button>
                </div>
              </div>
              <p v-if="countError" class="error" role="alert">{{ countError }}</p>
              <p v-else-if="pricePreview?.ruleTip" class="rule">{{ pricePreview.ruleTip }}</p>
            </div>
          </section>
          <section class="panel notes">
            <h2>授权与开票说明</h2>
            <p><b>授权分配</b>付款后系统自动生成企业授权，管理员可在企业中心分配席位，无需激活码。</p>
            <p v-if="currentSeats"><b>席位调整</b>至少购买 {{ currentSeats }} 席。增加席位后，剩余授权时间将按新的席位数折算。</p>
            <p><b>发票</b>企业授权订单若开票，请选择企业抬头并填写税号。也可选择不开票。</p>
            <div v-if="safeDescription" class="description" v-html="safeDescription" />
          </section>
        </div>

        <aside class="panel summary">
          <h2>订单明细</h2>
          <dl>
            <div v-if="orgName"><dt>授权企业</dt><dd>{{ orgName }}</dd></div>
            <div><dt>授权周期</dt><dd>{{ periodLabel(plan.periodMonths) }}</dd></div>
            <div><dt>席位数量</dt><dd>{{ countError ? '—' : count + ' 席' }}</dd></div>
            <div><dt>标准单价</dt><dd>{{ priceLabel(plan.price) }} / 席</dd></div>
          </dl>
          <div aria-live="polite">
            <dl v-if="pricePreview">
              <div><dt>原价</dt><dd>{{ priceLabel(pricePreview.originalPrice) }}</dd></div>
              <div v-if="pricePreview.discountPrice" class="discount">
                <dt>已优惠</dt><dd>−{{ priceLabel(pricePreview.discountPrice) }}</dd>
              </div>
            </dl>
            <p v-if="priceError" role="alert" class="error">
              {{ priceError }} <button type="button" class="retry" @click="loadPrice">重新报价</button>
            </p>
            <div class="total">
              <b>应付总额</b>
              <strong v-if="canBuy && pricePreview">{{ priceLabel(pricePreview.payPrice) }}</strong>
              <span v-else>{{ priceLoading ? '计算中…' : '—' }}</span>
            </div>
          </div>
          <button type="button" class="ent-plan-buy" :disabled="!canBuy" @click="buy">
            {{ isRenew ? '续费' : '立即购买' }}
          </button>
          <a href="/support/contact">联系销售人员 ↗</a>
        </aside>
      </div>
    </div>
  </main>
</template>
<style scoped>
.ent-plan {
  color: #16233f;
  font-size: 14px;
  line-height: 1.65;
  background: linear-gradient(#eaf1ff, #f5f8ff 320px);
  min-height: 70vh;
  padding: 38px 0 76px;
}
.wrap { width: min(1160px, 92%); margin: auto; }
.ent-plan :is(h2,p,dl,dd) { margin: 0; }
.ent-plan h1 { color: #0c2148; font-size: 34px; margin: 10px 0 26px; }
.ent-plan h2 { font-size: 20px; line-height: 1.45; }
.ent-plan a, .retry { color: #2e7cd6; text-decoration: none; }
.ent-plan a:hover, .retry:hover { text-decoration: underline; }
.ent-plan button { border: 0; font: inherit; cursor: pointer; background: transparent; }
.ent-plan button:disabled { opacity: .45; cursor: not-allowed; }
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 34%; align-items: start; gap: 24px; }
.configuration { display: grid; gap: 20px; min-width: 0; }
.panel { min-width: 0; padding: 30px; background: white; border: 1px solid #e3e9f4; border-radius: 16px; }
.configuration > .panel:first-child { padding: 0; overflow: hidden; }
.product {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 28px 30px;
  color: white;
  background: radial-gradient(ellipse at top right, #2e7cd6, transparent 75%), #0c2148;
}
.product img { width: 64px; height: 64px; border-radius: 12px; object-fit: contain; background: white; }
.product p { margin-top: 6px; color: #eaf1ff; font-size: 13px; }
.product strong { margin-left: auto; white-space: nowrap; font-size: 16px; }
.selection { padding: 30px; }
.heading, .quantity, .total, .summary dl div { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.heading span, .notes p, .description, dt, .back { color: #5b6c8f; }
.options { display: grid; grid-template-columns: repeat(3,1fr); gap: 14px; margin: 20px 0 24px; }
.options button {
  border: 1px solid #e3e9f4;
  border-radius: 10px;
  color: #16233f;
  min-height: 72px;
  font-size: 18px;
  font-weight: 600;
}
.options button:enabled:hover, .options [aria-pressed=true] {
  border-color: #2e7cd6;
  color: #2e7cd6;
  background: #f5f8ff;
}
.options [aria-pressed=true] { box-shadow: inset 0 0 0 1px #2e7cd6; }
.options [aria-pressed=true]::after { content: ' ✓'; }
.stepper { display: flex; border: 1px solid #e3e9f4; border-radius: 8px; overflow: hidden; }
.stepper button { width: 44px; height: 42px; background: #f5f8ff; color: #16233f; font-size: 21px; }
.stepper input { width: 84px; text-align: center; border: none; font-size: 17px; appearance: textfield; }
.stepper input::-webkit-inner-spin-button { appearance: none; }
.stepper :focus-visible { outline-offset: -3px; }
.selection .rule { margin-top: 22px; padding: 12px 16px; background: #f5f8ff; color: #0c2148; border-radius: 8px; }
.panel .error { margin-top: 14px; color: #ff5c22; }
.notes p { margin-top: 14px; display: grid; grid-template-columns: 68px 1fr; gap: 10px; }
.notes b { color: #16233f; }
.description { border-top: 1px solid #e3e9f4; padding-top: 16px; margin-top: 20px; overflow: auto; overflow-wrap: anywhere; }
.description :deep(img) { max-width: 100%; height: auto; }
.summary { position: sticky; top: 96px; box-shadow: 0 12px 36px rgb(12 33 72 / 7%); font-variant-numeric: tabular-nums; }
.summary dl, .total { border-top: 1px solid #e3e9f4; margin-top: 20px; padding-top: 20px; }
.summary dl { display: grid; gap: 14px; }
.summary dt { flex-shrink: 0; }
.summary dd { text-align: right; overflow-wrap: anywhere; font-weight: 600; }
.discount, .discount dt { color: #ff5c22; }
.total { font-size: 16px; flex-wrap: wrap; }
.total strong { font-size: 32px; color: #2e7cd6; line-height: 1.35; overflow-wrap: anywhere; }
.summary .ent-plan-buy { width: 100%; margin: 22px 0 14px; padding: 14px; color: white; background: #2e7cd6; border-radius: 9px; font-size: 17px; font-weight: 600; }
.ent-plan-buy:enabled:hover { filter: brightness(.92); }
.summary a { display: block; text-align: center; }
@media (max-width: 1100px) {
  .layout { grid-template-columns: minmax(0,1fr) 320px; gap: 16px; }
  .panel, .product, .selection { padding: 22px; }
  .product { flex-wrap: wrap; }
}
@media (max-width: 768px) {
  .ent-plan { padding: 24px 0 38px; }
  .ent-plan h1 { font-size: 26px; margin-bottom: 16px; }
  .layout { grid-template-columns: 1fr; }
  .configuration { display: contents; }
  .summary { position: static; }
  .notes { order: 1; }
  .options { gap: 8px; margin: 16px 0; }
  .options button { min-height: 56px; font-size: 16px; }
}
@media (max-width: 480px) {
  .panel, .product, .selection { padding: 18px; }
  .product { gap: 8px; }
  .product img { width: 44px; height: 44px; }
  .product strong { display: none; }
  .product div { flex: 1; }
  .ent-plan h2 { font-size: 18px; }
  .stepper input { width: 60px; }
  .summary dl { gap: 8px; }
  .summary dl, .total { margin-top: 14px; padding-top: 14px; }
}
</style>
