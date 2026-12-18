import request from '@/config/axios'

export interface DongleVO {
  id: number
  lockNo: string
  ownerMemberId?: number | null
  ownerMemberMobile?: string | null
  ownerMemberNickname?: string | null
  status: number
  statusName?: string
  startTime?: string | null
  expireTime?: string | null
  expireDate?: string | null
  remainingDays?: number | null
  expiringSoon?: boolean
  expired?: boolean
  syncStatus: number
  syncTime?: string | null
  syncError?: string | null
  lastReportTime?: string | null
  lastReportValid?: boolean | null
  lastReportExpireTime?: string | null
  lastRefreshTime?: string | null
  pendingAlertCount?: number
  remark?: string
  virboxLicenseId?: string | null
  lastReportAppVersion?: string | null
}

export interface DongleDetailVO extends DongleVO {
  virboxTemplateId?: string | null
  lastReportMemberId?: number | null
  licenses?: DongleLicenseVO[]
  bindLogs?: DongleBindLogVO[]
  alerts?: DongleAlertVO[]
}

export interface DongleLicenseVO {
  id: number
  dongleId: number
  lockNo: string
  ownerMemberId?: number | null
  action: number
  actionName?: string
  periodMonths?: number | null
  startTime: string
  endTime: string
  prevStartTime?: string | null
  prevEndTime?: string | null
  edition?: string
  sourceOrderId?: number | null
  sourceOrderNo?: string | null
  refunded?: boolean
  syncStatus: number
  syncTime?: string | null
  syncError?: string | null
  operatorId?: number | null
  remark?: string
  createTime?: string
}

export interface DongleBindLogVO {
  id: number
  dongleId: number
  lockNo: string
  action: number
  actionName?: string
  fromMemberId?: number | null
  toMemberId?: number | null
  operatorId?: number
  reason?: string
  createTime?: string
}

export interface DongleAlertVO {
  id: number
  dongleId?: number | null
  lockNo: string
  ownerMemberId?: number | null
  ownerMemberMobile?: string | null
  alertType: string
  alertTypeName?: string
  severity: number
  detail?: string
  occurCount: number
  firstTime?: string
  lastTime?: string
  status: number
  statusName?: string
  resolvedBy?: number | null
  resolvedTime?: string | null
  resolveRemark?: string
  autoResolved?: boolean
}

export interface DongleSummaryVO {
  total: number
  normal: number
  disabled: number
  lost: number
  unbound: number
  unauthorized: number
  expiringSoon: number
  expired: number
  syncFailed: number
  pendingAlerts: number
}

export interface DongleOperationVO {
  id: number
  expireTime?: string | null
  syncStatus: number
  syncError?: string | null
  syncTime?: string | null
}

export const DONGLE_STATUS = {
  NORMAL: 0,
  DISABLED: 1,
  LOST: 2
} as const

export const DONGLE_STATUS_LABEL: Record<number, string> = {
  0: '正常',
  1: '停用',
  2: '挂失'
}

export const DONGLE_ALERT_TYPE_LABEL: Record<string, string> = {
  UNKNOWN_DONGLE: '未登记锁',
  DISABLED_DONGLE_USED: '停用/挂失锁使用',
  LICENSE_MISMATCH: '锁内授权与商城不一致',
  MULTI_ACCOUNT: '多账号/非绑定会员使用',
  REBIND_FREQUENT: '频繁换绑',
  EXPIRING_SOON: '即将到期',
  REFRESH_OVERDUE: '续费后超期未刷新',
  SYNC_FAILED: 'Virbox 同步失败'
}

export const getDonglePage = (params: Record<string, any>) =>
  request.get<{ list: DongleVO[]; total: number }>({ url: '/member/dongle/page', params })

export const getDongleSummary = () => request.get<DongleSummaryVO>({ url: '/member/dongle/summary' })

export const getDongle = (id: number) =>
  request.get<DongleDetailVO>({ url: '/member/dongle/get', params: { id } })

export const createDongle = (data: Record<string, any>) =>
  request.post<DongleOperationVO>({ url: '/member/dongle/create', data })

export const updateDongle = (data: { id: number; remark?: string }) =>
  request.put<boolean>({ url: '/member/dongle/update', data })

export const bindDongle = (data: { id: number; memberId?: number | null; reason?: string }) =>
  request.post<boolean>({ url: '/member/dongle/bind', data })

export const unbindDongle = (data: { id: number; reason?: string }) =>
  request.post<boolean>({ url: '/member/dongle/unbind', data })

export const updateDongleStatus = (data: { id: number; status: number; reason: string }) =>
  request.post<boolean>({ url: '/member/dongle/update-status', data })

export const grantDongle = (data: Record<string, any>) =>
  request.post<DongleOperationVO>({ url: '/member/dongle/grant', data })

export const syncDongle = (id: number) =>
  request.post<DongleOperationVO>({ url: '/member/dongle/sync', data: { id } })

export const getDongleLicensePage = (params: { dongleId: number; pageNo: number; pageSize: number }) =>
  request.get<{ list: DongleLicenseVO[]; total: number }>({
    url: '/member/dongle/license/page',
    params
  })

export const getDongleSimpleList = (ownerMemberId: number) =>
  request.get<DongleVO[]>({ url: '/member/dongle/simple-list', params: { ownerMemberId } })

export const getMemberSimpleList = (keyword?: string) =>
  request.get<Array<{ id: number; mobile?: string; nickname?: string }>>({
    url: '/member/dongle/member-simple-list',
    params: { keyword }
  })

export const getDongleAlertPage = (params: Record<string, any>) =>
  request.get<{ list: DongleAlertVO[]; total: number }>({
    url: '/member/dongle/alert/page',
    params
  })

export const getDongleAlert = (id: number) =>
  request.get<DongleAlertVO>({ url: '/member/dongle/alert/get', params: { id } })

export const handleDongleAlert = (data: { id: number; action: 'HANDLE' | 'IGNORE'; remark?: string }) =>
  request.post<boolean>({ url: '/member/dongle/alert/handle', data })
