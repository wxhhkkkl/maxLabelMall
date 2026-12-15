import { beforeEach, describe, expect, it, vi } from 'vitest'

const get = vi.hoisted(() => vi.fn())
const post = vi.hoisted(() => vi.fn())

vi.mock('@/config/http', () => ({ get, post }))

import { CERT_STATUS, getMyEnterpriseCert, submitEnterpriseCert } from './orgCert'

beforeEach(() => {
  get.mockReset()
  post.mockReset()
})

describe('企业认证 API', () => {
  it('状态常量与后端一致', () => {
    expect(CERT_STATUS).toEqual({ PENDING: 0, APPROVED: 1, REJECTED: 2 })
  })

  it('拉取我的最近一次申请走 GET /member/org/certification/get', async () => {
    get.mockResolvedValue(null)
    await getMyEnterpriseCert()
    expect(get).toHaveBeenCalledWith('/member/org/certification/get')
  })

  it('提交认证走 POST /member/org/certification/submit，字段原样透传', async () => {
    post.mockResolvedValue(22)
    const body = {
      enterpriseName: '南京路桥机械有限公司',
      creditCode: '91320104660690975e',
      contactName: '张三',
    }
    await expect(submitEnterpriseCert(body)).resolves.toBe(22)
    expect(post).toHaveBeenCalledWith('/member/org/certification/submit', body)
  })
})
