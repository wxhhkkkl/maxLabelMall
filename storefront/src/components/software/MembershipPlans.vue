<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import {
  getMySubscription,
  listSubscriptionPlans,
  type MySubscription,
  type SubscriptionPlan,
} from '@/api/subscription'
import { getMyOrg, type MemberOrg } from '@/api/org'
import { useUserStore } from '@/store/user'

/**
 * 个人续费页 —— 标准版 / 专业版对比 + 当前订阅状态 + 周期直购。
 *
 * 三条约束：
 *
 * 1. **当前状态只认 `/member/subscription/get`**。桌面端「已登录即标准版」的
 *    判定在这里同样适用：登录但无有效订阅时展示标准版，不臆造到期时间。
 * 2. **周期按钮直接进结算页**（`/checkout?source=product&skuId=…`），不再经过
 *    商品详情页；会员授权商品本身也不在公开商城列表展示。
 * 3. 企业版由管理员续费，个人页不提供企业版周期按钮。
 */
withDefaults(defineProps<{ embedded?: boolean }>(), { embedded: false })
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const plans = ref<SubscriptionPlan[]>([])
const subscription = ref<MySubscription | null>(null)
const memberOrg = ref<MemberOrg | null>(null)
const loading = ref(true)
const error = ref('')
const subscriptionLoading = ref(false)
const subscriptionError = ref('')

/** 是否属于某个企业（用于企业版卡片：个人显示认证引导，企业管理员显示购买/续费） */
const isEnterpriseMember = computed(() => !!memberOrg.value?.orgId)
const canBuyEnterprise = computed(() => {
  const role = memberOrg.value?.role
  return isEnterpriseMember.value && (role === 1 || role === 2)
})

const EDITION_LABELS: Record<string, string> = {
  standard: '标准版',
  professional: '专业版',
  enterprise: '企业版',
}

/** 标准版 / 专业版的差异（与桌面端功能矩阵一致，见 012 Q74）。 */
const COMPARISON = [
  { label: '标签编辑与打印', standard: true },
  { label: '数据库数据源（SQL Server / MySQL / SQLite）', standard: false },
  { label: '批量数据源（序列号 / 日期 / 键盘输入）', standard: false },
  { label: '打印记录与历史', standard: false },
]

/** 个人可购买的周期：只取专业版；旧数据没有 edition 时回退为全部周期。 */
const paidPlans = computed(() => {
  const professional = plans.value.filter((plan) => plan.edition === 'professional')
  return professional.length ? professional : plans.value.filter(plan => !plan.edition)
})

const comparisonRows = [
  ...COMPARISON.map(row => ({ label: row.label, standard: row.standard, professional: true, enterprise: true, offline: true })),
  { label: '云端与共享模板', standard: false, professional: false, enterprise: true, offline: false },
  { label: '脚本与电子秤', standard: false, professional: false, enterprise: true, offline: true },
  { label: 'RFID 与全部条码类型', standard: false, professional: false, enterprise: true, offline: true },
  { label: '企业席位与成员管理', standard: false, professional: false, enterprise: true, offline: false },
  { label: '离线场景使用', standard: false, professional: false, enterprise: false, offline: true },
  { label: '定制加密狗', standard: false, professional: false, enterprise: false, offline: true },
]
const differencesOnly = ref(false)
const visibleRows = computed(() => differencesOnly.value
  ? comparisonRows.filter(row => !row.standard || !row.professional || !row.enterprise || !row.offline)
  : comparisonRows)

const currentEdition = computed(() => {
  if (!userStore.isLogin) return null
  return subscription.value?.edition ?? 'standard'
})
const currentEditionLabel = computed(() => {
  const edition = currentEdition.value
  if (!edition) return ''
  return EDITION_LABELS[edition] ?? edition
})
const isEnterprise = computed(() => currentEdition.value === 'enterprise')
const isProfessional = computed(() => currentEdition.value === 'professional')
const endDateLabel = computed(() => formatDate(subscription.value?.endDate ?? subscription.value?.endTime))
const hasExpiredSubscription = computed(
  () => userStore.isLogin && subscription.value?.active !== true && Boolean(endDateLabel.value),
)
const statusText = computed(() => {
  if (!userStore.isLogin) return ''
  if (isEnterprise.value) return '企业授权由管理员统一续费'
  if (subscription.value?.active === true) return '专业版已生效'
  if (hasExpiredSubscription.value) return `专业版已过期 · 到期日 ${endDateLabel.value}`
  return '当前为标准版，尚未开通专业版'
})
const renewableLabel = computed(() =>
  isProfessional.value || hasExpiredSubscription.value ? '立即续费' : '升级到专业版',
)

const cheapestPlan = computed(() => [...paidPlans.value].sort((a, b) => a.price - b.price)[0])
const proPriceLabel = computed(() => (cheapestPlan.value ? priceLabel(cheapestPlan.value.price) : '暂无可售周期'))
const proPriceUnit = computed(() =>
  cheapestPlan.value ? ` / ${periodLabel(cheapestPlan.value.periodMonths)} 起` : '',
)

function formatDate(value?: string): string {
  if (!value) return ''
  return value.slice(0, 10)
}

function periodLabel(months: number): string {
  if (months % 12 === 0) return `${months / 12} 年`
  return `${months} 个月`
}

function priceLabel(price: number): string {
  return `¥${(price / 100).toFixed(2)}`
}

let planRequest = 0
async function loadPlans(): Promise<void> {
  const request = ++planRequest
  error.value = ''
  plans.value = []
  if (!userStore.isLogin) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    const result = await listSubscriptionPlans()
    if (request === planRequest && userStore.isLogin) plans.value = result ?? []
  } catch (reason) {
    if (request === planRequest) error.value = reason instanceof Error ? reason.message : '会员授权加载失败，请稍后重试'
  } finally {
    if (request === planRequest) loading.value = false
  }
}

async function loadSubscription(): Promise<void> {
  subscriptionError.value = ''
  if (!userStore.isLogin) {
    subscription.value = null
    subscriptionLoading.value = false
    return
  }
  subscriptionLoading.value = true
  try {
    subscription.value = await getMySubscription()
  } catch (reason) {
    subscription.value = null
    subscriptionError.value = reason instanceof Error ? reason.message : '订阅状态加载失败'
  } finally {
    subscriptionLoading.value = false
  }
}

async function loadOrg(): Promise<void> {
  if (!userStore.isLogin) {
    memberOrg.value = null
    return
  }
  try {
    memberOrg.value = await getMyOrg()
  } catch {
    memberOrg.value = null
  }
}

function openLogin(): void {
  void router.push({
    path: route.path,
    query: { ...route.query, login: '1', redirect: route.fullPath },
  })
}

/** 企业套餐：点击直接进入企业授权页，带上所选席位数 */
function openEnterprisePlan(seats?: number): void {
  if (!userStore.isLogin || !canBuyEnterprise.value) return
  if (seats) {
    void router.push({ path: '/enterprise/plan/517', query: { count: String(seats) } })
  } else {
    void router.push('/enterprise/plan/517')
  }
}

function renew(plan: SubscriptionPlan): void {
  if (!userStore.isLogin) return
  if (plan.stock === 0 || subscriptionLoading.value || subscriptionError.value) return
  if (isEnterprise.value) return
  void router.push({
    path: '/checkout',
    query: { source: 'product', skuId: String(plan.skuId), count: '1' },
  })
}

onMounted(() => {
  void loadPlans()
  void loadSubscription()
  void loadOrg()
})

watch(
  () => userStore.isLogin,
  () => {
    void loadPlans()
    void loadSubscription()
    void loadOrg()
  },
)
</script>

<template>
  <section class="membership-page" :class="{ 'membership-embedded': embedded }">
    <section class="membership-hero">
      <div class="membership-container membership-head">
        <h2>MaxLabel 软件套餐</h2>
        <div class="membership-status" data-testid="membership-status">
          <template v-if="userStore.isLogin">
            <div class="membership-status-main">
              <span class="membership-status-label">当前订阅</span>
              <strong class="membership-status-edition">{{ subscriptionLoading ? '读取中…' : currentEditionLabel }}</strong>
              <span v-if="isEnterprise && subscription?.orgName" class="membership-status-org">
                企业授权 · {{ subscription.orgName }}
              </span>
            </div>
            <div class="membership-status-meta">
              <span v-if="subscriptionLoading">正在读取订阅状态…</span>
              <template v-else-if="subscription?.active === true && endDateLabel">
                <span>有效期至 {{ endDateLabel }}</span>
                <span v-if="typeof subscription.remainingDays === 'number'">剩余 {{ subscription.remainingDays }} 天</span>
              </template>
              <span v-else>{{ statusText }}</span>
            </div>
          </template>
          <template v-else>
            <span>登录后查看当前订阅及套餐价格</span>
            <button type="button" data-testid="membership-login" class="membership-link-button" @click="openLogin">
              注册 / 登录
            </button>
          </template>
        </div>
      </div>
    </section>

    <p v-if="subscriptionError" class="membership-container membership-error" role="alert">
      {{ subscriptionError }}
    </p>

    <section class="membership-container membership-compare" aria-live="polite">
      <p v-if="loading" class="membership-state">
        正在加载会员授权…
      </p>
      <p v-else-if="error" class="membership-state membership-error">
        {{ error }}
      </p>
      <div v-else class="membership-cards">
        <article class="membership-card membership-card--standard">
          <div class="membership-card-head">
            <h3>标准版</h3>
            <p class="membership-desc">日常编辑与打印</p>
            <div class="membership-price">
              <button v-if="!userStore.isLogin" type="button" @click="openLogin">登录后查看价格</button>
              <template v-else><strong>免费</strong></template>
            </div>
          </div>
          <ul class="membership-features">
            <li>标签排版与编辑</li>
            <li>标签预览与打印</li>
          </ul>
          <p v-if="currentEdition === 'standard' && !hasExpiredSubscription" class="membership-card-note">
            当前账号正在使用标准版。
          </p>
        </article>

        <article class="membership-card membership-card--pro">
          <div class="membership-card-head">
            <h3>专业版</h3>
            <p class="membership-desc">批量打印与数据管理</p>
            <div class="membership-price">
              <button v-if="!userStore.isLogin" data-testid="membership-price-login" type="button" @click="openLogin">登录后查看价格</button>
              <template v-else><strong>{{ proPriceLabel }}</strong>{{ proPriceUnit }}</template>
            </div>
          </div>
          <ul class="membership-features">
            <li>包含标准版全部功能</li>
            <li>连接数据库</li>
            <li>序列号、日期与键盘输入</li>
            <li>打印记录与历史</li>
          </ul>
          <div v-if="userStore.isLogin" class="membership-periods">
            <p v-if="paidPlans.length === 0" class="membership-card-note">
              暂无可购买的周期，请联系客服。
            </p>
            <button
              v-for="plan in paidPlans"
              :key="plan.skuId"
              type="button"
              class="membership-period-button"
              :data-testid="`membership-renew-${plan.skuId}`"
              :disabled="isEnterprise || plan.stock === 0 || subscriptionLoading || !!subscriptionError"
              @click="renew(plan)"
            >
              <span class="membership-period-label">{{ periodLabel(plan.periodMonths) }}</span>
              <strong class="membership-period-price">{{ priceLabel(plan.price) }}</strong>
              <span class="membership-period-action">{{ plan.stock === 0 ? '暂不可售' : renewableLabel }}</span>
            </button>
            <p v-if="isEnterprise" class="membership-card-note membership-card-note--warn">
              请联系企业管理员续费企业版。
            </p>
          </div>
        </article>
        <article class="membership-card membership-card--enterprise">
          <div class="membership-card-head">
            <h3>企业版 <span class="membership-badge">推荐</span></h3>
            <p class="membership-desc">团队协作与集中管理</p>
            <div class="membership-price">
              <button v-if="!userStore.isLogin" type="button" @click="openLogin">登录后查看价格</button>
              <template v-else><strong>按席位授权</strong></template>
            </div>
          </div>
          <ul class="membership-features">
            <li>包含专业版全部功能</li>
            <li>云端与共享模板</li>
            <li>脚本、电子秤与 RFID</li>
            <li>全部条码类型与席位管理</li>
          </ul>
          <div v-if="userStore.isLogin && canBuyEnterprise" class="membership-periods">
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-5"
              @click="openEnterprisePlan(5)"
            >
              <span class="membership-period-label">5 席套餐</span>
              <strong class="membership-period-price">¥680</strong>
              <span class="membership-period-action">/ 年 →</span>
            </button>
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-10"
              @click="openEnterprisePlan(10)"
            >
              <span class="membership-period-label">10 席套餐</span>
              <strong class="membership-period-price">¥1280</strong>
              <span class="membership-period-action">/ 年 →</span>
            </button>
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-custom"
              @click="openEnterprisePlan()"
            >
              <span class="membership-period-label">其他席位数</span>
              <strong class="membership-period-price">¥160</strong>
              <span class="membership-period-action">/ 席 / 年 →</span>
            </button>
          </div>
          <ul v-else-if="userStore.isLogin" class="membership-periods membership-enterprise-packages">
            <li><span>5 席套餐</span><strong>¥680</strong><span>/ 年</span></li>
            <li><span>10 席套餐</span><strong>¥1280</strong><span>/ 年</span></li>
            <li><span>其他席位数</span><strong>¥160</strong><span>/ 席 / 年</span></li>
          </ul>
          <RouterLink
            v-if="userStore.isLogin && !isEnterpriseMember"
            class="membership-enterprise-button"
            to="/account/enterprise-cert"
          >
            认证为企业用户，享受企业版优惠 →
          </RouterLink>
          <p v-if="userStore.isLogin && isEnterpriseMember" class="membership-card-note">
            由企业管理员统一购买、分配与续费。
          </p>
        </article>
        <article class="membership-card membership-card--offline">
          <div class="membership-card-head">
            <h3>离线VIP版</h3>
            <p class="membership-desc">无网络环境与独立设备</p>
            <div class="membership-price">
              <button v-if="!userStore.isLogin" type="button" @click="openLogin">登录后查看价格</button>
              <template v-else><strong>¥1280</strong> / 设备 / 年</template>
            </div>
          </div>
          <ul class="membership-features">
            <li>包含专业版全部功能</li>
            <li>离线使用与定制加密狗</li>
            <li>脚本、电子秤与 RFID</li>
            <li>全部条码类型</li>
          </ul>
          <RouterLink v-if="userStore.isLogin" class="membership-enterprise-button" to="/support/contact">
            联系销售人员
          </RouterLink>
        </article>
      </div>

      <section v-if="!loading && !error" class="membership-matrix" aria-labelledby="membership-matrix-title">
        <div class="membership-matrix-heading">
          <h2 id="membership-matrix-title">套餐功能对比</h2>
          <label><input v-model="differencesOnly" type="checkbox">只看差异</label>
        </div>
        <p class="matrix-scroll-hint">左右滑动查看全部版本 →</p>
        <div class="membership-table-scroll" tabindex="0" role="region" aria-label="各版本套餐功能对比，可横向滚动">
          <table><caption class="membership-sr-only">MaxLabel 标准版、专业版、企业版和离线VIP版功能对比</caption><thead><tr><th scope="col">功能 / 权益</th><th scope="col">标准版</th><th scope="col">专业版</th><th scope="col">企业版</th><th scope="col">离线VIP版</th></tr></thead><tbody>
            <tr v-for="row in visibleRows" :key="row.label">
              <th scope="row">{{ row.label }}</th>
              <td v-for="edition in (['standard', 'professional', 'enterprise', 'offline'] as const)" :key="edition">
                <span :class="row[edition] ? 'membership-yes' : 'membership-no'">
                  {{ row[edition] ? '✓' : '—' }} <span class="membership-sr-only">{{ row[edition] ? '支持' : '不含' }}</span>
                </span>
              </td>
            </tr>
            <tr><th scope="row">购买与授权方式</th><td>登录即享</td><td>按周期订阅</td><td>按席位分配</td><td>按设备按年授权</td></tr>
          </tbody></table>
        </div>
        <p class="membership-card-note">专业版各周期功能相同，仅订阅时长不同。</p>
      </section>
    </section>
  </section>
</template>

<style scoped>
.membership-page { color: #16233f; font-size: 14px; line-height: 1.6; }
.membership-container { width: min(1360px, 92%); margin: auto; }
.membership-embedded .membership-container { width: 100%; }
.membership-page :is(h2,h3,p,ul) { margin: 0; }
.membership-head, .membership-matrix-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}
.membership-page h2 { font-size: clamp(24px, 2.2vw, 34px); letter-spacing: -.03em; }
.membership-status, .membership-status-main, .membership-status-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 12px;
  color: #526682;
}
.membership-status-edition { color: #1769dc; }
.membership-status-org { overflow-wrap: anywhere; }
.membership-page button { cursor: pointer; font: inherit; border: none; background: none; color: #1462c7; padding: 0; }
.membership-page .membership-link-button { background: #1769dc; color: white; padding: 9px 18px; border-radius: 8px; }
.membership-error { color: #ad3229; }
.membership-cards { display: grid; grid-template-columns: repeat(4,minmax(0,1fr)); gap: 16px; }
.membership-card {
  padding: clamp(18px,1.7vw,26px);
  border: 1px solid #dce5f1;
  border-radius: 16px;
  background: linear-gradient(#f7faff,white 150px);
}
.membership-card--enterprise {
  border-color: #3982ea;
  background: linear-gradient(#e8f2ff,white 175px);
  box-shadow: 0 6px 22px #1769dc12;
}
.membership-card h3 { font-size: 24px; display: flex; align-items: center; gap: 12px; }
.membership-badge { background: #1769dc; color: white; font-size: 12px; border-radius: 6px; padding: 2px 9px; }
.membership-card .membership-desc { margin-top: 4px; color: #526682; }
.membership-price { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; min-height: 42px; margin: 13px 0; color: #526682; }
.membership-price strong { font-size: 22px; color: #143763; }
.membership-price button:hover { text-decoration: underline; }
.membership-features, .membership-enterprise-packages { padding: 0; list-style: none; }
.membership-features { border-top: 1px solid #e1e9f4; padding-top: 16px; min-height: 144px; }
.membership-features li { display: flex; gap: 10px; margin-bottom: 9px; }
.membership-features li::before { content: '✓'; color: #1769dc; font-weight: 700; }
.membership-page .membership-card-note { color: #526682; font-size: 13px; margin-top: 14px; }
.membership-periods { display: grid; gap: 8px; }
.membership-page .membership-period-button, .membership-enterprise-packages li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 5px;
  flex-wrap: wrap;
  padding: 10px 8px;
  font-size: 13px;
  color: #243b5c;
  border-radius: 8px;
  background: #f5f8ff;
}
.membership-period-action, .membership-period-price { color: #145fbe; }
.membership-enterprise-button {
  display: block;
  text-align: center;
  text-decoration: none;
  color: #145fbe;
  padding: 10px 6px;
  border-radius: 8px;
  border: 1px solid #aacaf6;
  margin-top: 12px;
  font-size: 13px;
}
.membership-page .membership-period-button:enabled:hover, .membership-enterprise-button:hover { background: #e5f0ff; }
.membership-page button:disabled { opacity: .55; cursor: default; }
.membership-matrix { margin-top: 52px; }
.membership-matrix-heading label { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; white-space: nowrap; }
.membership-matrix-heading input { width: 17px; height: 17px; accent-color: #1769dc; }
.matrix-scroll-hint { display: none; }
@media (max-width: 830px) {
  .membership-page .matrix-scroll-hint { display: block; color: #526682; margin-bottom: 10px; font-size: 13px; }
}
.membership-table-scroll { overflow-x: auto; border: 1px solid #dce5f1; border-radius: 14px; }
.membership-matrix table { width: 100%; min-width: 740px; table-layout: fixed; border-spacing: 0; border-collapse: separate; }
.membership-matrix :is(th,td) { padding: 13px 8px; text-align: center; }
.membership-matrix th:first-child { position: sticky; left: 0; width: 34%; padding-left: 22px; text-align: left; background: white; }
.membership-matrix thead th, .membership-matrix thead th:first-child { background: #edf3fc; font-size: 16px; padding-block: 17px; }
.membership-matrix tbody th { font-weight: 500; }
.membership-matrix tbody :is(th,td) { border-top: 1px solid #e7edf6; }
.membership-matrix tr > :nth-child(4) { color: #125bc0; background: #f4f9ff; }
.membership-matrix thead tr > :nth-child(4) { background: #deecff; }
.membership-matrix tbody tr:hover > * { background: #edf5ff; }
.membership-yes, .membership-no { display: inline-block; font-size: 17px; line-height: 22px; color: #9cabbe; }
.membership-yes { color: #1564cc; font-weight: bold; }
.membership-sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); }
@media (max-width: 1120px) {
  .membership-cards { grid-template-columns: repeat(2,minmax(0,1fr)); }
  .membership-head { flex-wrap: wrap; }
}
@media (max-width: 680px) {
  .membership-head { gap: 10px; margin-bottom: 16px; }
  .membership-status { font-size: 13px; }
  .membership-page .membership-link-button { padding: 7px 12px; }
  .membership-cards { grid-template-columns: 1fr; gap: 12px; }
  .membership-card h3 { font-size: 21px; }
  .membership-price { min-height: 0; margin: 8px 0 12px; }
  .membership-features { min-height: 0; padding-top: 12px; }
  .membership-features li:last-child { margin-bottom: 0; }
  .membership-card .membership-periods { margin-top: 16px; }
  .membership-matrix { margin-top: 36px; }
  .membership-matrix-heading { margin-bottom: 16px; }
  .membership-matrix table { min-width: 550px; font-size: 13px; }
  .membership-matrix th:first-child { width: 27%; padding-left: 12px; box-shadow: 1px 0 #dce5f1; }
  .membership-matrix thead th, .membership-matrix thead th:first-child { font-size: 14px; }
}
</style>
