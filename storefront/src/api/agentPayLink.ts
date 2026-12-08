import { get, post } from '@/config/http'

/**
 * 代客订单「微信支付链接」（051）。
 *
 * 公开接口：链接页不要求登录，令牌决定能看/能付哪一笔订单。
 * 后端只接受 `wx_pub`（微信内 JSAPI），支付人经公众号网页授权换 openid。
 */

export interface AgentPayLinkOrderItem {
  spuName: string
  propertiesText?: string | null
  count: number
  payPrice: number
}

export interface AgentPayLinkOrder {
  orderNo: string
  payPrice: number
  orderStatus: number
  payStatus: boolean
  /** 支付截止时间（后端按订单创建时间 + 支付超时配置计算） */
  expireTime?: string | null
  items: AgentPayLinkOrderItem[]
}

export interface AgentPayLinkSubmitReq {
  token: string
  code: string
  state: string
}

export interface AgentPayLinkSubmitResp {
  status: number
  displayMode: string
  displayContent: string
}

/** 查询支付页详情；`sync=true` 会主动同步支付结果 */
export function getAgentPayLinkOrder(token: string, sync = false): Promise<AgentPayLinkOrder> {
  const params: Record<string, unknown> = { token }
  if (sync) {
    params.sync = true
  }
  return get<AgentPayLinkOrder>('/trade/order/agent-pay-link/get', params)
}

/** 提交微信 JSAPI 支付（用公众号授权 code/state 换 openid） */
export function submitAgentPayLink(data: AgentPayLinkSubmitReq): Promise<AgentPayLinkSubmitResp> {
  return post<AgentPayLinkSubmitResp>('/trade/order/agent-pay-link/submit', data)
}
