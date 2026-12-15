import request from '@/config/axios'

/** 企业认证申请状态：0 待审核 1 已通过 2 已驳回 */
export const ORG_CERT_STATUS = {
  PENDING: 0,
  APPROVED: 1,
  REJECTED: 2,
} as const

export interface OrgCertVO {
  id: number
  memberId: number
  memberNickname?: string
  memberMobile?: string
  enterpriseName: string
  creditCode: string
  contactName?: string
  contactMobile?: string | null
  status: number
  orgId?: number | null
  reviewerId?: number | null
  reviewerNickname?: string | null
  reviewTime?: number | null
  rejectReason?: string | null
  createTime?: number
}

export const getOrgCertPage = (params: {
  pageNo: number
  pageSize: number
  status?: number
  keyword?: string
}) => request.get<{ list: OrgCertVO[]; total: number }>({ url: '/member/org/certification/page', params })

export const getOrgCert = (id: number) =>
  request.get<OrgCertVO>({ url: '/member/org/certification/get', params: { id } })

export const approveOrgCert = (id: number) =>
  request.post<number>({ url: '/member/org/certification/approve', data: { id } })

export const rejectOrgCert = (id: number, reason: string) =>
  request.post<boolean>({ url: '/member/org/certification/reject', data: { id, reason } })
