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
        <div class="membership-head-copy">
          <p class="membership-eyebrow">
            MaxLabel 软件套餐
          </p>
          <h1>选择适合您的标签工作方式</h1>
          <p class="membership-lead">
            从日常标签编辑，到批量数据打印，再到企业协作。先对比功能，再选择适合自己的套餐。
          </p>
        </div>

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
            <div class="membership-status-main">
              <span class="membership-status-label">当前订阅</span>
              <strong class="membership-status-edition">未登录</strong>
            </div>
            <div class="membership-status-meta">
              <span>登录后查看当前订阅状态与到期时间</span>
              <button type="button" data-testid="membership-login" class="membership-link-button" @click="openLogin">
                登录查看
              </button>
            </div>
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
            <span class="membership-badge">登录即享</span>
            <h2>标准版</h2>
            <p class="membership-price">
              <strong>{{ userStore.isLogin ? '免费' : '登录后查看价格' }}</strong>
            </p>
            <p class="membership-desc">
              满足日常标签编辑与打印。
            </p>
          </div>
          <ul class="membership-features">
            <li v-for="row in COMPARISON" :key="row.label" :class="{ 'is-muted': !row.standard }">
              <span v-if="row.standard" class="membership-yes" aria-hidden="true">✓</span>
              <span v-else class="membership-no" aria-hidden="true">—</span>
              {{ row.label }}
            </li>
          </ul>
          <p v-if="!userStore.isLogin" class="membership-card-note">
            登录后自动获得标准版。
          </p>
          <p v-else-if="currentEdition === 'standard' && !hasExpiredSubscription" class="membership-card-note">
            当前账号正在使用标准版。
          </p>
        </article>

        <article class="membership-card membership-card--pro">
          <div class="membership-card-head">
            <span class="membership-badge membership-badge--pro">推荐</span>
            <h2>专业版</h2>
            <p class="membership-price">
              <strong>{{ userStore.isLogin ? proPriceLabel : '登录后查看价格' }}</strong><span v-if="userStore.isLogin" class="membership-price-unit">{{ proPriceUnit }}</span>
            </p>
            <p class="membership-desc">
              在标准版基础上，解锁数据库、批量数据与打印记录。
            </p>
          </div>
          <ul class="membership-features">
            <li v-for="row in COMPARISON" :key="row.label">
              <span class="membership-yes" aria-hidden="true">✓</span>
              {{ row.label }}
            </li>
          </ul>
          <p class="membership-card-note">专业版各周期享同一套权益，仅订阅时长不同。</p>
          <button v-if="!userStore.isLogin" type="button" class="membership-enterprise-button" data-testid="membership-price-login" @click="openLogin">注册 / 登录后查看价格</button>
          <div v-else class="membership-periods">
            <p class="membership-card-note">以下周期均享同一套专业版权益，仅订阅时长不同。</p>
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
            <span class="membership-badge">团队协作</span>
            <h2>企业版</h2>
            <p class="membership-desc">
              在专业版基础上，面向多人协作与企业标签应用。
            </p>
          </div>
          <ul class="membership-features">
            <li><span class="membership-yes" aria-hidden="true">✓</span>包含专业版全部功能</li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>云端与共享模板</li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>脚本、电子秤与 RFID</li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>全部条码类型与席位管理</li>
          </ul>
          <div v-if="canBuyEnterprise" class="membership-periods">
            <p class="membership-card-note">
              点击套餐进入企业授权页；其他席位数可在授权页调整。
            </p>
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-5"
              @click="openEnterprisePlan(5)"
            >
              <span class="membership-period-label">5 席套餐</span>
              <strong class="membership-period-price">¥680</strong>
              <span class="membership-period-action">/ 年 · 选择 5 席</span>
            </button>
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-10"
              @click="openEnterprisePlan(10)"
            >
              <span class="membership-period-label">10 席套餐</span>
              <strong class="membership-period-price">¥1280</strong>
              <span class="membership-period-action">/ 年 · 选择 10 席</span>
            </button>
            <button
              type="button"
              class="membership-period-button"
              data-testid="enterprise-plan-custom"
              @click="openEnterprisePlan()"
            >
              <span class="membership-period-label">其他席位数</span>
              <strong class="membership-period-price">¥160</strong>
              <span class="membership-period-action">/ 席 / 年 · 自定义席位数</span>
            </button>
          </div>
          <ul v-else class="membership-periods membership-enterprise-packages">
            <li><span>5 席套餐</span><strong>¥680</strong><span>/ 年</span></li>
            <li><span>10 席套餐</span><strong>¥1280</strong><span>/ 年</span></li>
            <li><span>其他席位数</span><strong>¥160</strong><span>/ 席 / 年</span></li>
          </ul>
          <RouterLink
            v-if="!isEnterpriseMember"
            class="membership-enterprise-button"
            to="/account/enterprise-cert"
          >
            认证为企业用户，享受企业版优惠 →
          </RouterLink>
          <p class="membership-card-note">
            由企业管理员统一购买、分配与续费。
          </p>
        </article>
        <article class="membership-card membership-card--offline">
          <div class="membership-card-head">
            <span class="membership-badge">离线使用</span>
            <h2>离线VIP版</h2>
            <p class="membership-price">
              <strong>¥1280</strong><span class="membership-price-unit"> / 设备 / 年</span>
            </p>
            <p class="membership-desc">
              离线使用，按设备按年授权，适合无网络或独立设备场景。
            </p>
          </div>
          <ul class="membership-features">
            <li><span class="membership-yes" aria-hidden="true">✓</span>离线场景使用</li>
            <li v-for="row in COMPARISON" :key="row.label">
              <span class="membership-yes" aria-hidden="true">✓</span>
              {{ row.label }}
            </li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>脚本与电子秤</li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>RFID 与全部条码类型</li>
            <li><span class="membership-yes" aria-hidden="true">✓</span>定制加密狗</li>
          </ul>
          <p class="membership-card-note">
            离线场景使用；不含云端与共享模板、企业席位与成员管理。
          </p>
          <RouterLink class="membership-enterprise-button" to="/support/contact">
            联系咨询 →
          </RouterLink>
        </article>
      </div>

      <section v-if="!loading && !error" class="membership-matrix" aria-labelledby="membership-matrix-title">
        <div class="membership-matrix-heading"><span>清楚了解每一项权益</span><h2 id="membership-matrix-title">套餐功能对比</h2><p>标准版适合基础编辑与打印；专业版增加数据与记录能力；企业版进一步提供协作与扩展功能；离线VIP版支持离线场景使用，除云端与共享模板、企业席位与成员管理外均包含。</p></div>
        <div class="membership-table-scroll" tabindex="0" role="region" aria-label="各版本套餐功能对比，可横向滚动">
          <table><caption class="membership-sr-only">MaxLabel 标准版、专业版、企业版和离线VIP版功能对比</caption><thead><tr><th scope="col">功能 / 权益</th><th scope="col">标准版</th><th scope="col">专业版</th><th scope="col">企业版</th><th scope="col">离线VIP版</th></tr></thead><tbody>
            <tr v-for="row in comparisonRows" :key="row.label"><th scope="row">{{ row.label }}</th><td v-for="edition in (['standard', 'professional', 'enterprise', 'offline'] as const)" :key="edition"><span :class="row[edition] ? 'membership-yes' : 'membership-no'">{{ row[edition] ? '✓ 支持' : '— 不含' }}</span></td></tr>
            <tr><th scope="row">购买与授权方式</th><td>注册 / 登录即享</td><td>按周期订阅</td><td>按席位分配</td><td>按设备按年授权</td></tr>
          </tbody></table>
        </div>
        <div class="membership-purchase-notes"><p><b>怎么选？</b> 只编辑和打印标签，选择标准版；需要数据库、批量数据或打印记录，选择专业版；有团队协作及更多扩展功能需求，查看企业版；无网络或独立设备场景，选择离线VIP版。</p><p><b>订阅周期</b> 专业版不同周期的功能权益相同，价格以当前可售套餐为准，结算前可再次确认金额。企业版按席位购买，5 席 ¥680/年、10 席 ¥1280/年，其他席位数按 ¥160/席/年。离线VIP版按设备按年授权，含定制加密狗，请联系咨询。</p></div>
      </section>
      <p class="membership-enterprise-note">
        云端与共享模板、脚本、电子秤、RFID 与全部条码类型属于企业版；
        <RouterLink to="/support/contact">
          了解企业版
        </RouterLink>
      </p>
    </section>
  </section>
</template>

<style scoped>
.membership-page {
  color: #16233f;
  background: #f5f8ff;
  min-height: 60vh;
}
.membership-container {
  width: min(1100px, calc(100% - 48px));
  margin: 0 auto;
}
.membership-hero {
  padding: 28px 0 22px;
  background: linear-gradient(135deg, #eaf1ff 0%, #f5f8ff 60%, #ffffff 100%);
}
.membership-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
}
.membership-head-copy {
  flex: 1;
  min-width: 0;
}
.membership-eyebrow {
  margin: 0;
  color: #2e7cd6;
  font-size: 13px;
  letter-spacing: 0.08em;
}
.membership-hero h1 {
  margin: 6px 0 8px;
  font-size: 34px;
  line-height: 1.2;
}
.membership-lead {
  max-width: 620px;
  margin: 0;
  color: #5b6c8f;
  font-size: 14px;
  line-height: 1.65;
}

.membership-status {
  flex: 0 0 auto;
  width: min(480px, 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 6px 16px;
  padding: 14px 18px;
  background: #ffffff;
  border: 1px solid #e3e9f4;
  border-radius: 12px;
  box-shadow: 0 6px 20px rgba(46, 124, 214, 0.06);
}
.membership-status-main {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.membership-status-label {
  color: #8a97b5;
  font-size: 13px;
}
.membership-status-edition {
  color: #0c2148;
  font-size: 20px;
  font-weight: 700;
}
.membership-status-org {
  color: #2e7cd6;
  font-size: 13px;
}
.membership-status-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #5b6c8f;
  font-size: 13px;
  flex-wrap: wrap;
}
.membership-link-button {
  padding: 0;
  border: 0;
  background: none;
  color: #2e7cd6;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.membership-error {
  margin-top: 12px;
  color: #ff5c22;
}

.membership-compare {
  padding: 16px 0 64px;
}
.membership-state {
  padding: 32px;
  text-align: center;
  color: #5b6c8f;
  background: #ffffff;
  border: 1px solid #e3e9f4;
  border-radius: 12px;
}

.membership-cards {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  align-items: stretch;
}
.membership-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e3e9f4;
  border-radius: 16px;
}
.membership-card--standard {
  background: #f4f7fd;
}
.membership-card--pro {
  border-color: #2e7cd6;
  box-shadow: 0 16px 40px rgba(46, 124, 214, 0.14);
}
.membership-card-head h2 {
  margin: 6px 0 0;
  font-size: 22px;
}
.membership-badge {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 999px;
  background: #eef2fa;
  color: #5b6c8f;
  font-size: 12px;
}
.membership-badge--pro {
  background: #2e7cd6;
  color: #ffffff;
}
.membership-price {
  margin: 8px 0 0;
  color: #0c2148;
  font-size: 30px;
  font-weight: 700;
}
.membership-price-unit {
  color: #8a97b5;
  font-size: 14px;
  font-weight: 400;
}
.membership-desc {
  margin: 6px 0 0;
  color: #5b6c8f;
  font-size: 13.5px;
  line-height: 1.55;
}
.membership-features {
  display: grid;
  gap: 6px;
  margin: 0;
  padding: 12px 0 0;
  border-top: 1px solid #eef2fa;
  list-style: none;
  color: #16233f;
  font-size: 13.5px;
  line-height: 1.5;
}
.membership-features li {
  display: flex;
  gap: 8px;
}
.membership-features li.is-muted {
  color: #8a97b5;
}
.membership-enterprise-packages {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 12px 0 0;
  border-top: 1px solid #eef2fa;
  list-style: none;
  font-size: 13px;
}
.membership-enterprise-packages li {
  display: flex;
  align-items: baseline;
  gap: 6px;
  padding: 8px 12px;
  background: #f5f8ff;
  border-radius: 8px;
  color: #5b6c8f;
}
.membership-enterprise-packages strong {
  color: #0c2148;
  font-size: 16px;
}
.membership-yes {
  color: #2e7cd6;
  font-weight: 700;
}
.membership-no {
  color: #b4c0d8;
}
.membership-periods {
  display: grid;
  gap: 8px;
  margin-top: auto;
}
.membership-period-button {
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: center;
  gap: 2px 12px;
  padding: 10px 14px;
  border: 1px solid #b4c0d8;
  border-radius: 10px;
  background: #f5f8ff;
  color: #16233f;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.membership-period-button:hover:not(:disabled) {
  border-color: #2e7cd6;
  background: #eef2fa;
}
.membership-period-button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.membership-period-label {
  font-size: 15px;
  font-weight: 600;
}
.membership-period-price {
  font-size: 18px;
}
.membership-period-action {
  grid-column: 1 / -1;
  color: #2e7cd6;
  font-size: 13px;
  font-weight: 600;
}
.membership-card-note {
  margin: 0;
  color: #8a97b5;
  font-size: 13px;
}
.membership-card-note--warn {
  color: #ff5c22;
}
.membership-enterprise-note {
  margin: 20px 0 0;
  color: #8a97b5;
  font-size: 13px;
}
.membership-enterprise-note a {
  color: #2e7cd6;
}

@media (max-width: 768px) {
  .membership-cards {
    grid-template-columns: 1fr;
  }
  .membership-head {
    flex-direction: column;
    align-items: stretch;
    gap: 14px;
  }
  .membership-status {
    width: 100%;
  }
  .membership-hero {
    padding: 22px 0 18px;
  }
  .membership-hero h1 {
    font-size: 30px;
  }
}
@media (max-width: 480px) {
  .membership-container {
    width: calc(100% - 32px);
  }
  .membership-hero {
    padding: 20px 0 16px;
  }
  .membership-card {
    padding: 18px;
  }
}
</style>

<style scoped>
.membership-hero { padding: 48px 0; }.membership-head { gap: 36px; }.membership-head-copy h1 { font-size: 36px; line-height: 1.4; letter-spacing: -1px; }.membership-eyebrow { letter-spacing: 1px; }.membership-lead { max-width: 600px; line-height: 1.9; }
.membership-cards { grid-template-columns: repeat(4, minmax(0, 1fr)); align-items: stretch; gap: 16px; }.membership-card { padding: 28px 24px; border-radius: 14px; }.membership-card--pro { position: relative; border: 2px solid #2e7cd6; box-shadow: 0 12px 36px rgb(46 124 214 / 10%); }.membership-card--enterprise { background: #ffffff; }.membership-card-head { min-height: 190px; }.membership-price strong { font-size: 28px; }.membership-features { min-height: 190px; }.membership-enterprise-button { display: block; text-align: center; padding: 13px 16px; border: 1px solid #2e7cd6; color: #2e7cd6; border-radius: 8px; text-decoration: none; font-size: 14px; margin-top: 20px; }.membership-period-button:disabled { opacity: .5; cursor: not-allowed; }
.membership-matrix { margin-top: 56px; }.membership-matrix-heading { text-align: center; margin-bottom: 28px; }.membership-matrix-heading > span { font-size: 12px; color: #2e7cd6; }.membership-matrix-heading h2 { font-size: 28px; margin: 10px 0; }.membership-matrix-heading p { font-size: 13px; color: #5b6c8f; line-height: 1.9; }
.membership-table-scroll { overflow-x: auto; border: 1px solid #e3e9f4; border-radius: 12px; background: #ffffff; }.membership-matrix table { width: 100%; min-width: 680px; border-collapse: collapse; font-size: 13px; }.membership-matrix th, .membership-matrix td { padding: 20px; border-bottom: 1px solid #e3e9f4; text-align: center; }.membership-matrix th:first-child { text-align: left; width: 40%; }.membership-matrix thead { background: #eaf1ff; }.membership-matrix tbody th { font-weight: 400; }.membership-matrix tr:last-child > * { border-bottom: 0; }.membership-matrix td:nth-child(3) { background: #f5f8ff; }.membership-purchase-notes { padding: 22px 24px; color: #5b6c8f; font-size: 12px; line-height: 1.9; }.membership-purchase-notes a { color: #2e7cd6; }.membership-sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); }
@media (max-width: 1100px) { .membership-cards { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }.membership-card { padding: 24px 18px; } }
@media (max-width: 768px) { .membership-cards { grid-template-columns: 1fr; }.membership-head-copy h1 { font-size: 28px; }.membership-card-head, .membership-features { min-height: 0; }.membership-matrix { margin-top: 36px; }.membership-matrix-heading h2 { font-size: 24px; }.membership-purchase-notes { padding-inline: 0; } }
</style>

<style scoped>
.membership-embedded { background: transparent; min-height: 0; }.membership-embedded .membership-container { width: 100%; }.membership-embedded .membership-hero { background: transparent; padding: 0 0 28px; }.membership-embedded .membership-compare { padding-bottom: 0; }.membership-embedded .membership-matrix { margin-top: 44px; }
</style>
