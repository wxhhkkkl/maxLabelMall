import { get, post } from '@/config/http'

/** 企业认证申请状态（与后端 MaxLabelOrgCertStatusEnum 一致） */
export const CERT_STATUS = {
  PENDING: 0,
  APPROVED: 1,
  REJECTED: 2,
} as const

export interface EnterpriseCert {
  id: number
  enterpriseName: string
  creditCode: string
  contactName?: string
  /** 历史数据字段；新申请不再收集联系人手机号 */
  contactMobile?: string | null
  status: number
  orgId?: number | null
  /** epoch 毫秒（yudao 全局把 LocalDateTime 序列化成毫秒数） */
  reviewTime?: number | null
  rejectReason?: string | null
  /** epoch 毫秒 */
  createTime?: number
}

export interface EnterpriseCertSubmit {
  enterpriseName: string
  creditCode: string
  contactName?: string
}

/** 我的最近一次认证申请（`GET /app-api/member/org/certification/get`），无记录返回 null */
export function getMyEnterpriseCert(): Promise<EnterpriseCert | null> {
  return get<EnterpriseCert | null>('/member/org/certification/get')
}

/** 提交 / 重新提交认证（`POST /app-api/member/org/certification/submit`） */
export function submitEnterpriseCert(data: EnterpriseCertSubmit): Promise<number> {
  return post<number>('/member/org/certification/submit', data)
}
