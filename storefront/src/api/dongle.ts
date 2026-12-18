import { get } from '@/config/http'

export interface MyDongle {
  id: number
  lockNo: string
  status: number
  statusName: string
  startTime?: number | string | null
  expireTime?: number | string | null
  expireDate?: string | null
  remainingDays?: number | null
  expiringSoon?: boolean
  expired?: boolean
  authorized?: boolean
  refreshPending?: boolean
  lastRefreshTime?: number | string | null
  syncStatus?: number
  renewable?: boolean
  notice?: string
}

export interface MyDongleDetail extends MyDongle {
  refreshGuidance?: string
  recentLicenses?: Array<{
    action: number
    actionName: string
    startTime: number | string
    endTime: number | string
    createTime?: number | string
    remark?: string
  }>
}

export interface DonglePlan {
  planId?: number
  spuId: number
  skuId: number
  name: string
  periodMonths: number
  price: number
  picUrl?: string
  sort?: number
  description?: string
}

export function listMyDongles(): Promise<MyDongle[]> {
  return get<MyDongle[]>('/member/dongle/list')
}

export function getMyDongleDetail(id: number): Promise<MyDongleDetail> {
  return get<MyDongleDetail>('/member/dongle/get', { id })
}

export function listDonglePlans(): Promise<DonglePlan[]> {
  return get<DonglePlan[]>('/product/subscription-plan/dongle/list')
}
