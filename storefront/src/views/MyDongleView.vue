<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import AccountSidebar from '@/components/AccountSidebar.vue'
import { getMyDongleDetail, listDonglePlans, listMyDongles, type DonglePlan, type MyDongle, type MyDongleDetail } from '@/api/dongle'
import { formatDateTime } from '@/utils/time'

/**
 * 个人中心 · 我的加密狗（026）
 *
 * 只展示当前登录会员绑定的锁；不提供自助绑定/解绑/修改有效期/退款入口。
 * 续费周期与价格完全由服务端下发，前端不自行计算。
 */
const router = useRouter()
const loading = ref(true)
const error = ref('')
const dongles = ref<MyDongle[]>([])
const plans = ref<DonglePlan[]>([])
const activeId = ref<number | null>(null)
const detail = ref<MyDongleDetail | null>(null)
const detailLoading = ref(false)

const active = computed(() => dongles.value.find((d) => d.id === activeId.value) ?? null)

function yuan(fen: number): string {
  return `¥${(fen / 100).toFixed(2)}`
}

function periodLabel(months: number): string {
  if (months % 12 === 0) return `${months / 12} 年`
  return `${months} 个月`
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [list, planList] = await Promise.all([listMyDongles(), listDonglePlans()])
    dongles.value = list ?? []
    plans.value = planList ?? []
    if (!activeId.value && dongles.value.length) {
      activeId.value = dongles.value[0].id
    }
    if (activeId.value) {
      await loadDetail(activeId.value)
    }
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '加密狗信息加载失败'
  } finally {
    loading.value = false
  }
}

async function loadDetail(id: number) {
  detailLoading.value = true
  try {
    detail.value = await getMyDongleDetail(id)
  } catch {
    detail.value = null
  } finally {
    detailLoading.value = false
  }
}

async function selectDongle(id: number) {
  activeId.value = id
  await loadDetail(id)
}

function renew(plan: DonglePlan) {
  if (!active.value || !active.value.renewable) return
  void router.push({
    path: '/checkout',
    query: {
      source: 'product',
      skuId: String(plan.skuId),
      count: '1',
      maxlabelDongleId: String(active.value.id),
    },
  })
}

onMounted(load)
</script>

<template>
  <div class="account-section-page">
    <div class="crumbs">
      <RouterLink to="/">首页</RouterLink> /
      <RouterLink to="/account">个人中心</RouterLink> / <span>我的加密狗</span>
    </div>

    <div class="account-wrap">
      <AccountSidebar />
      <div class="account-main account-section-main">
        <div class="account-page-heading">
          <div>
            <h1>我的加密狗</h1>
            <p>查看绑定在您账号下的加密狗授权状态与到期时间，续费后按页面指引联网刷新。</p>
          </div>
        </div>

        <div class="account-content-card">
          <p v-if="loading" class="dongle-muted">正在加载加密狗信息…</p>
          <div v-else-if="error" class="dongle-state">
            <p class="dongle-error">{{ error }}</p>
            <button class="btn-cart" type="button" @click="load">重新加载</button>
          </div>
          <div v-else-if="!dongles.length" class="dongle-state" id="dongleEmpty">
            <h2>暂无绑定的加密狗</h2>
            <p class="dongle-muted">如需将加密狗绑定到当前账号，请联系客服或运营登记绑定。</p>
          </div>
          <div v-else class="dongle-layout">
            <div class="dongle-list">
              <button
                v-for="d in dongles"
                :key="d.id"
                class="dongle-item"
                :class="{ active: d.id === activeId }"
                type="button"
                @click="selectDongle(d.id)"
              >
                <div class="dongle-item-top">
                  <b>{{ d.lockNo }}</b>
                  <span class="dongle-tag" :class="{ danger: d.status !== 0, warn: d.expiringSoon }">
                    {{ d.statusName }}
                  </span>
                </div>
                <div class="dongle-item-meta">
                  <span v-if="d.expireDate">到期日：{{ d.expireDate }}</span>
                  <span v-else>未授权</span>
                  <span v-if="d.remainingDays !== null && d.remainingDays !== undefined">
                    剩余 {{ d.remainingDays }} 天
                  </span>
                </div>
              </button>
            </div>

            <div v-if="active" class="dongle-detail" id="dongleDetail">
              <h2>{{ active.lockNo }}</h2>
              <dl class="dongle-summary">
                <div><dt>状态</dt><dd>{{ active.statusName }}</dd></div>
                <div><dt>到期日</dt><dd>{{ active.expireDate || '未授权' }}</dd></div>
                <div>
                  <dt>剩余天数</dt>
                  <dd>{{ active.remainingDays !== null && active.remainingDays !== undefined ? active.remainingDays : '—' }}</dd>
                </div>
                <div><dt>最近刷新</dt><dd>{{ active.lastRefreshTime ? formatDateTime(active.lastRefreshTime) : '—' }}</dd></div>
              </dl>
              <p v-if="active.notice" class="dongle-notice">{{ active.notice }}</p>

              <div v-if="plans.length" class="dongle-renew">
                <h3>续费授权时长</h3>
                <div class="dongle-plan-list">
                  <button
                    v-for="plan in plans"
                    :key="plan.skuId"
                    class="dongle-plan"
                    type="button"
                    :disabled="!active.renewable"
                    @click="renew(plan)"
                  >
                    <b>{{ periodLabel(plan.periodMonths) }}</b>
                    <span>{{ yuan(plan.price) }}</span>
                  </button>
                </div>
                <p v-if="!active.renewable" class="dongle-muted">当前状态不可续费，请联系客服。</p>
              </div>
              <p v-else class="dongle-muted">暂无可购买的续费周期，请联系客服。</p>

              <div v-if="detail?.refreshGuidance" class="dongle-guide" id="dongleGuidance">
                <h3>联网刷新指引</h3>
                <p>{{ detail.refreshGuidance }}</p>
                <p>
                  Virbox 用户工具下载：
                  <a href="https://lm.virbox.com/tools.html" target="_blank" rel="noopener noreferrer">
                    https://lm.virbox.com/tools.html
                  </a>
                </p>
              </div>

              <div v-if="detail?.recentLicenses?.length" class="dongle-history">
                <h3>授权记录</h3>
                <ul>
                  <li v-for="(l, idx) in detail.recentLicenses" :key="idx">
                    <span>{{ l.actionName }} · 至 {{ formatDateTime(l.endTime).slice(0, 10) }}</span>
                    <span class="dongle-muted">{{ l.createTime ? formatDateTime(l.createTime) : '' }}</span>
                  </li>
                </ul>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dongle-muted {
  color: #5b6c8f;
  font-size: 14px;
}

.dongle-error {
  color: #ff5c22;
  font-size: 14px;
}

.dongle-state {
  padding: 12px 0;
}

.dongle-state h2 {
  margin: 0 0 8px;
  font-size: 18px;
  color: #16233f;
}

.dongle-layout {
  display: grid;
  grid-template-columns: minmax(220px, 280px) 1fr;
  gap: 24px;
}

.dongle-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dongle-item {
  text-align: left;
  border: 1px solid var(--ml-border, #e3e9f4);
  border-radius: 8px;
  padding: 10px 12px;
  background: #fff;
  cursor: pointer;
}

.dongle-item.active {
  border-color: #2e7cd6;
  box-shadow: 0 0 0 1px #2e7cd6 inset;
}

.dongle-item-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  color: #16233f;
}

.dongle-item-meta {
  display: flex;
  gap: 12px;
  margin-top: 6px;
  font-size: 13px;
  color: #5b6c8f;
}

.dongle-tag {
  font-size: 12px;
  padding: 1px 8px;
  border-radius: 10px;
  background: #eaf1ff;
  color: #2e7cd6;
}

.dongle-tag.warn {
  background: #f0f4fb;
  color: #ff5c22;
}

.dongle-tag.danger {
  background: #eaf1ff;
  color: #ff5c22;
}

.dongle-detail h2 {
  margin: 0 0 12px;
  font-size: 18px;
  color: #16233f;
}

.dongle-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 8px 20px;
  margin: 0 0 12px;
  font-size: 14px;
}

.dongle-summary dt {
  color: #5b6c8f;
}

.dongle-summary dd {
  margin: 2px 0 0;
  color: #16233f;
}

.dongle-notice {
  padding: 8px 12px;
  border-radius: 6px;
  background: #f0f4fb;
  color: #ff5c22;
  font-size: 14px;
}

.dongle-renew h3,
.dongle-guide h3,
.dongle-history h3 {
  margin: 16px 0 8px;
  font-size: 15px;
  color: #16233f;
}

.dongle-plan-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.dongle-plan {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 120px;
  padding: 10px 14px;
  border: 1px solid var(--ml-border, #e3e9f4);
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  color: #16233f;
}

.dongle-plan:hover {
  border-color: #2e7cd6;
}

.dongle-plan span {
  color: #ff5c22;
  font-weight: 600;
}

.dongle-guide {
  margin-top: 12px;
  padding: 12px;
  border-radius: 8px;
  background: #f5f8ff;
  font-size: 14px;
  color: #5b6c8f;
}

.dongle-guide p {
  margin: 4px 0;
}

.dongle-history ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.dongle-history li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px solid var(--ml-border, #e3e9f4);
  font-size: 14px;
}

@media (max-width: 768px) {
  .dongle-layout {
    grid-template-columns: 1fr;
  }
}
</style>
