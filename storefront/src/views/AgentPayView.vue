<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import {
  getAgentPayLinkOrder,
  submitAgentPayLink,
  type AgentPayLinkOrder,
} from '@/api/agentPayLink'
import { getSocialAuthRedirectUrl } from '@/api/social'
import LoadingState from '@/components/LoadingState.vue'
import { useToasts } from '@/components/base/useToasts'
import { OrderStatus } from '@/types'
import { formatYuan } from '@/utils/money'
import { toMillis } from '@/utils/time'
import {
  invokeWxPay,
  isWechatBrowser,
  parseWxJsapiParams,
  redirectTo,
} from '@/utils/weixin'

/**
 * 代客订单「微信支付链接」页（051）。
 *
 * 公开页面，**不要求登录**：拿到链接的任何人可支付（所有者 2026-12-03 拍板）。
 *
 * 链路：
 *   1. 打开 `/agent-pay?token=xxx`
 *   2. 点「微信支付」→ 整页跳公众号网页授权（`wx_pub` 需要 openid）
 *   3. 微信回跳带 `code/state` → 后端换 openid 并提交 JSAPI 下单
 *   4. 用 `WeixinJSBridge` 唤起收银台 → 轮询后端直到订单已支付
 *
 * 约束：
 * · 只能在微信里支付（`wx_pub` 是公众号 JSAPI）；其他浏览器只提示。
 * · 状态一律来自后端 —— 收银台返回 ok 也不自行标已支付。
 * · 已消费的 `code/state` 立刻从地址栏清掉，避免刷新时重放。
 */
const route = useRoute()
const router = useRouter()
const toast = useToasts()

const token = String(route.query.token ?? '')
const order = ref<AgentPayLinkOrder>()
const loading = ref(true)
const errorText = ref('')
const paying = ref(false)
const inWechat = isWechatBrowser()

let pollTimer: ReturnType<typeof setInterval> | undefined

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = undefined
  }
}

const expired = computed(() => {
  const expireTime = order.value?.expireTime
  if (!expireTime) return false
  const expireMillis = toMillis(expireTime)
  return expireMillis !== undefined && expireMillis < Date.now()
})

const closed = computed(
  () => !!order.value && order.value.orderStatus !== OrderStatus.UNPAID && !order.value.payStatus,
)

const payable = computed(
  () =>
    !!order.value &&
    !order.value.payStatus &&
    order.value.orderStatus === OrderStatus.UNPAID &&
    !expired.value,
)

async function load(sync = false) {
  if (!token) {
    loading.value = false
    errorText.value = '支付链接无效或已失效'
    return
  }
  try {
    order.value = await getAgentPayLinkOrder(token, sync)
    errorText.value = ''
  } catch (e) {
    errorText.value = e instanceof Error ? e.message : '支付链接无效或已失效'
  } finally {
    loading.value = false
  }
}

function startPolling() {
  stopPolling()
  pollTimer = setInterval(async () => {
    try {
      await load(true)
      if (order.value?.payStatus) {
        stopPolling()
        toast.success('支付成功')
        return
      }
      if (closed.value) {
        stopPolling()
      }
    } catch {
      // 轮询失败不打断页面，下一轮继续
    }
  }, 2000)
}

/** 拿授权回跳的 code/state 提交支付 */
async function payWithCode(code: string, state: string) {
  if (paying.value) return
  paying.value = true
  try {
    const resp = await submitAgentPayLink({ token, code, state })
    const outcome = await invokeWxPay(parseWxJsapiParams(resp.displayContent))
    if (outcome === 'cancel') {
      toast.warn('支付已取消')
      return
    }
    if (outcome === 'fail') {
      toast.error('支付失败，请重试')
      return
    }
    // 收银台 ok ≠ 已付款：以后端回调为准，先同步一次再轮询
    await load(true)
    if (order.value?.payStatus) {
      toast.success('支付成功')
      return
    }
    startPolling()
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '支付失败，请稍后重试')
  } finally {
    paying.value = false
  }
}

/** 点「微信支付」：不在微信里只提示；在微信里走公众号授权拿 openid */
async function handlePay() {
  if (!inWechat) {
    toast.error('请在微信中打开本链接后再支付')
    return
  }
  if (!payable.value || paying.value) return
  paying.value = true
  try {
    const redirectUri = `${window.location.origin}${route.path}?token=${encodeURIComponent(token)}`
    redirectTo(await getSocialAuthRedirectUrl(redirectUri))
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '微信授权失败，请重试')
    paying.value = false
  }
}

onMounted(async () => {
  const code = typeof route.query.code === 'string' ? route.query.code : ''
  const state = typeof route.query.state === 'string' ? route.query.state : ''
  if (code && state) {
    // 清掉已消费的授权参数；token 保留，刷新时重新走授权
    await router.replace({ path: route.path, query: { token } })
    await load()
    if (payable.value) {
      await payWithCode(code, state)
    }
    return
  }
  await load()
})

onBeforeUnmount(stopPolling)
</script>

<template>
  <div class="agent-pay">
    <div class="agent-pay-card">
      <h1 class="agent-pay-title">
        订单支付
      </h1>
      <LoadingState v-if="loading" />

      <template v-else-if="order">
        <p class="agent-pay-no">
          订单号：{{ order.orderNo }}
        </p>

        <ul class="agent-pay-items">
          <li
            v-for="(item, index) in order.items"
            :key="index"
            class="agent-pay-item"
          >
            <div class="agent-pay-item-main">
              <span>{{ item.spuName }}</span>
              <span class="agent-pay-count">×{{ item.count }}</span>
            </div>
            <p
              v-if="item.propertiesText"
              class="agent-pay-props"
            >
              {{ item.propertiesText }}
            </p>
          </li>
        </ul>

        <div class="agent-pay-total">
          <span>应付金额</span>
          <strong>{{ formatYuan(order.payPrice) }}</strong>
        </div>

        <div
          v-if="order.payStatus"
          class="agent-pay-status is-success"
        >
          支付成功，订单已进入待发货
        </div>
        <div
          v-else-if="order.orderStatus !== OrderStatus.UNPAID"
          class="agent-pay-status is-closed"
        >
          订单已关闭，本链接已失效
        </div>
        <div
          v-else-if="expired"
          class="agent-pay-status is-closed"
        >
          支付已超时，本链接已失效
        </div>
        <template v-else>
          <p
            v-if="!inWechat"
            class="agent-pay-hint"
          >
            请复制本链接到微信中打开，并在微信内完成支付。
          </p>
          <button
            type="button"
            class="agent-pay-button"
            :disabled="paying"
            @click="handlePay"
          >
            {{ paying ? '正在发起支付…' : `微信支付 ${formatYuan(order.payPrice)}` }}
          </button>
        </template>
      </template>

      <div
        v-else
        class="agent-pay-status is-closed"
      >
        <p>{{ errorText || '支付链接无效或已失效' }}</p>
        <p class="agent-pay-contact">
          如无法支付，请联系客服。
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.agent-pay {
  min-height: 60vh;
  padding: 48px 16px;
  background: var(--ml-bg-sub, #f5f8ff);
}

.agent-pay-card {
  max-width: 560px;
  margin: 0 auto;
  padding: 32px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
}

.agent-pay-title {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 600;
  color: var(--ml-text);
}

.agent-pay-no {
  margin: 0 0 20px;
  font-size: 13px;
  color: var(--ml-text-sub);
}

.agent-pay-items {
  margin: 0;
  padding: 0;
  list-style: none;
  border-top: 1px solid var(--ml-border, #e3e9f4);
}

.agent-pay-item {
  padding: 12px 0;
  border-bottom: 1px solid var(--ml-border, #e3e9f4);
}

.agent-pay-item-main {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--ml-text);
}

.agent-pay-count {
  color: var(--ml-text-sub);
}

.agent-pay-props {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--ml-text-sub);
}

.agent-pay-total {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin: 20px 0;
  font-size: 15px;
  color: var(--ml-text);
}

.agent-pay-total strong {
  font-size: 26px;
  color: #ff5c22;
}

.agent-pay-status {
  margin-top: 12px;
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 14px;
}

.agent-pay-status.is-success {
  color: #2e7cd6;
  background: #eaf1ff;
}

.agent-pay-status.is-closed {
  color: #5b6c8f;
  background: #f0f4fb;
}

.agent-pay-hint {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--ml-text-sub);
}

.agent-pay-button {
  width: 100%;
  padding: 14px;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #ffffff;
  background: #2e7cd6;
  cursor: pointer;
}

.agent-pay-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.agent-pay-contact {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--ml-text-sub);
}
</style>
