import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'

/**
 * 代客订单微信支付链接页（051）
 *
 * 钉四件事：
 * · 无令牌 / 已关闭 / 已支付都给出明确状态，不出现支付按钮
 * · 非微信浏览器不发起授权
 * · 微信里点支付 → 跳公众号授权，回跳地址带 token
 * · 授权回跳后提交 code/state，唤起收银台并以后端状态为准
 */
const getOrder = vi.fn()
const submit = vi.fn()
vi.mock('@/api/agentPayLink', () => ({
  getAgentPayLinkOrder: (...a: unknown[]) => getOrder(...a),
  submitAgentPayLink: (...a: unknown[]) => submit(...a),
}))

const getAuthUrl = vi.fn()
vi.mock('@/api/social', () => ({
  getSocialAuthRedirectUrl: (...a: unknown[]) => getAuthUrl(...a),
}))

const isWechatBrowser = vi.fn()
const invokeWxPay = vi.fn()
const redirectTo = vi.fn()
vi.mock('@/utils/weixin', () => ({
  isWechatBrowser: (...a: unknown[]) => isWechatBrowser(...a),
  invokeWxPay: (...a: unknown[]) => invokeWxPay(...a),
  parseWxJsapiParams: (s: string) => JSON.parse(s),
  redirectTo: (...a: unknown[]) => redirectTo(...a),
}))

const AgentPayView = (await import('./AgentPayView.vue')).default

const UNPAID = {
  orderNo: 'O1',
  payPrice: 2600,
  orderStatus: 0,
  payStatus: false,
  expireTime: '2099-01-01 00:00:00',
  items: [{ spuName: '标签纸', propertiesText: '颜色：红色', count: 2, payPrice: 2600 }],
}

const PAID = { ...UNPAID, payStatus: true, orderStatus: 10 }

async function mountAt(path: string) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/agent-pay', name: 'agent-pay', component: AgentPayView }],
  })
  await router.push(path)
  await router.isReady()
  const w = mount(AgentPayView, { global: { plugins: [router] } })
  await flushPromises()
  return w
}

beforeEach(() => {
  getOrder.mockReset()
  getOrder.mockResolvedValue(UNPAID)
  submit.mockReset()
  getAuthUrl.mockReset()
  isWechatBrowser.mockReset()
  isWechatBrowser.mockReturnValue(true)
  invokeWxPay.mockReset()
  invokeWxPay.mockResolvedValue('ok')
  redirectTo.mockReset()
})

describe('代客订单微信支付链接页', () => {
  it('没有 token → 显示链接失效，不请求后端', async () => {
    const w = await mountAt('/agent-pay')

    expect(w.text()).toContain('支付链接无效或已失效')
    expect(getOrder).not.toHaveBeenCalled()
  })

  it('已支付 → 显示支付成功，不出现支付按钮', async () => {
    getOrder.mockResolvedValue(PAID)
    const w = await mountAt('/agent-pay?token=t')

    expect(w.text()).toContain('支付成功')
    expect(w.find('.agent-pay-button').exists()).toBe(false)
  })

  it('非微信浏览器 → 不发起公众号授权', async () => {
    isWechatBrowser.mockReturnValue(false)
    const w = await mountAt('/agent-pay?token=t')

    expect(w.text()).toContain('请复制本链接到微信中打开')
    await w.get('.agent-pay-button').trigger('click')
    await flushPromises()

    expect(getAuthUrl).not.toHaveBeenCalled()
    expect(redirectTo).not.toHaveBeenCalled()
  })

  it('微信内点支付 → 跳公众号授权，回跳地址带 token', async () => {
    getAuthUrl.mockResolvedValue('https://open.weixin.qq.com/authorize')
    const w = await mountAt('/agent-pay?token=t')

    await w.get('.agent-pay-button').trigger('click')
    await flushPromises()

    expect(getAuthUrl).toHaveBeenCalledWith(expect.stringContaining('/agent-pay?token=t'))
    expect(redirectTo).toHaveBeenCalledWith('https://open.weixin.qq.com/authorize')
  })

  it('授权回跳 → 提交 code/state、唤起收银台，并以同步后的后端状态为准', async () => {
    getOrder.mockResolvedValueOnce(UNPAID).mockResolvedValueOnce(PAID)
    submit.mockResolvedValue({
      status: 10,
      displayMode: 'app',
      displayContent: '{"appId":"wx","timeStamp":"1","nonceStr":"n","packageValue":"p","signType":"RSA","paySign":"s"}',
    })
    const w = await mountAt('/agent-pay?token=t&code=c&state=s')

    expect(submit).toHaveBeenCalledWith({ token: 't', code: 'c', state: 's' })
    expect(invokeWxPay).toHaveBeenCalled()
    expect(getOrder).toHaveBeenLastCalledWith('t', true)
    expect(w.text()).toContain('支付成功')
  })
})
