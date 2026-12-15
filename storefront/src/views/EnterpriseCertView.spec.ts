import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/api/org', () => ({ getMyOrg: vi.fn() }))
vi.mock('@/api/orgCert', () => ({
  CERT_STATUS: { PENDING: 0, APPROVED: 1, REJECTED: 2 },
  getMyEnterpriseCert: vi.fn(),
  submitEnterpriseCert: vi.fn(),
}))

import { getMyOrg } from '@/api/org'
import { getMyEnterpriseCert, submitEnterpriseCert } from '@/api/orgCert'
import EnterpriseCertView from './EnterpriseCertView.vue'

const getOrg = vi.mocked(getMyOrg)
const getCert = vi.mocked(getMyEnterpriseCert)
const submitCert = vi.mocked(submitEnterpriseCert)

beforeEach(() => {
  getOrg.mockReset()
  getCert.mockReset()
  submitCert.mockReset()
  getOrg.mockResolvedValue({ orgId: null })
  getCert.mockResolvedValue(null)
})

function mountView() {
  return mount(EnterpriseCertView, {
    global: { stubs: { AccountSidebar: true, RouterLink: true } },
  })
}

const certBody = {
  id: 21,
  enterpriseName: '南京路桥机械有限公司',
  creditCode: '91320104660690975E',
  contactName: '张三',
  status: 0,
}

describe('企业认证页', () => {
  it('无记录时展示表单，且不展示联系人手机号', async () => {
    const view = mountView()
    await flushPromises()
    expect(view.find('#enterpriseName').exists()).toBe(true)
    expect(view.find('#creditCode').exists()).toBe(true)
    expect(view.find('#contactName').exists()).toBe(true)
    expect(view.find('#contactMobile').exists()).toBe(false)
    expect(view.text()).not.toContain('联系人手机号')
    expect(view.text()).toContain('提交认证')
  })

  it('待审核时展示摘要且不展示表单', async () => {
    getCert.mockResolvedValue({ ...certBody, createTime: 1765000000000 })
    const view = mountView()
    await flushPromises()
    expect(view.text()).toContain('认证申请待审核')
    expect(view.text()).toContain('南京路桥机械有限公司')
    expect(view.find('#enterpriseName').exists()).toBe(false)
    expect(view.find('#submitCert').exists()).toBe(false)
  })

  it('已属于企业时展示企业用户提示且不展示表单', async () => {
    getOrg.mockResolvedValue({ orgId: 88, orgName: '测试企业', role: 1 })
    const view = mountView()
    await flushPromises()
    expect(view.text()).toContain('你已是企业用户')
    expect(view.text()).toContain('测试企业')
    expect(view.find('#enterpriseName').exists()).toBe(false)
  })

  it('已驳回时展示原因并预填上次资料', async () => {
    getCert.mockResolvedValue({ ...certBody, status: 2, rejectReason: '资料不全' })
    const view = mountView()
    await flushPromises()
    expect(view.text()).toContain('认证已驳回')
    expect(view.text()).toContain('资料不全')
    expect((view.find('#enterpriseName').element as HTMLInputElement).value).toBe(
      '南京路桥机械有限公司',
    )
  })

  it('原企业已解散时提示可重新认证并展示表单', async () => {
    getCert.mockResolvedValue({ ...certBody, status: 1, orgId: 88 })
    const view = mountView()
    await flushPromises()
    expect(view.text()).toContain('原企业已解散')
    expect(view.find('#enterpriseName').exists()).toBe(true)
  })

  it('提交前做基础校验，缺字段不请求接口', async () => {
    const view = mountView()
    await flushPromises()
    await view.find('form').trigger('submit')
    expect(view.text()).toContain('请填写企业名称')
    expect(submitCert).not.toHaveBeenCalled()
  })

  it('合法资料提交时去掉首尾空格，不传联系人手机号', async () => {
    submitCert.mockResolvedValue(22)
    const view = mountView()
    await flushPromises()
    await view.find('#enterpriseName').setValue('  南京路桥机械有限公司  ')
    await view.find('#creditCode').setValue('91320104660690975e')
    await view.find('#contactName').setValue(' 张三 ')
    await view.find('form').trigger('submit')
    await flushPromises()

    expect(submitCert).toHaveBeenCalledWith({
      enterpriseName: '南京路桥机械有限公司',
      creditCode: '91320104660690975e',
      contactName: '张三',
    })
  })

  it('联系人姓名选填：留空也能提交', async () => {
    submitCert.mockResolvedValue(22)
    const view = mountView()
    await flushPromises()
    await view.find('#enterpriseName').setValue('南京路桥机械有限公司')
    await view.find('#creditCode').setValue('91320104660690975E')
    await view.find('form').trigger('submit')
    await flushPromises()

    expect(submitCert).toHaveBeenCalledWith({
      enterpriseName: '南京路桥机械有限公司',
      creditCode: '91320104660690975E',
      contactName: '',
    })
  })
})
