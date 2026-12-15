import { get } from '@/config/http'

/** 企业授权商品（仅企业 OWNER/ADMIN 可读，需登录）。 */
export interface EnterprisePlan {
  spuId: number
  skuId: number
  name: string
  periodMonths: number
  price: number
  picUrl?: string
  stock?: number
  sort?: number
  description?: string
}

export function listEnterprisePlans(): Promise<EnterprisePlan[]> {
  return get<EnterprisePlan[]>('/product/subscription-plan/enterprise/list')
}

export function getEnterprisePlan(skuId: number): Promise<EnterprisePlan> {
  return get<EnterprisePlan>('/product/subscription-plan/enterprise/get', { skuId })
}

/** 企业版席位价格预览（服务端算价，前端不自行计算阶梯优惠） */
export interface EnterpriseSeatPrice {
  skuId: number
  seats: number
  unitPrice: number
  originalPrice: number
  discountPrice: number
  payPrice: number
  ruleTip: string
}

export function getEnterpriseSeatPrice(
  skuId: number,
  seats: number,
): Promise<EnterpriseSeatPrice> {
  return get<EnterpriseSeatPrice>('/trade/order/enterprise-seat-price', { skuId, seats })
}
