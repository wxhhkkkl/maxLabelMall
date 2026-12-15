import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/hooks/web/useMessage', () => ({
  useMessage: () => ({
    success: vi.fn(),
    error: vi.fn(),
    confirm: vi.fn(async () => true),
    delConfirm: vi.fn(async () => true),
  }),
}))
vi.mock('@/api/member/orgCert', () => ({
  ORG_CERT_STATUS: { PENDING: 0, APPROVED: 1, REJECTED: 2 },
  getOrgCertPage: vi.fn(),
  getOrgCert: vi.fn(),
  approveOrgCert: vi.fn(),
  rejectOrgCert: vi.fn(),
}))

import { approveOrgCert, getOrgCertPage, rejectOrgCert } from '@/api/member/orgCert'
import EnterpriseCertIndex from './index.vue'

const getPage = vi.mocked(getOrgCertPage)
const approve = vi.mocked(approveOrgCert)
const reject = vi.mocked(rejectOrgCert)
const directive = { mounted: () => {} }

const pendingRow = {
  id: 21,
  memberId: 1001,
  memberNickname: '张三',
  memberMobile: '138****8000',
  enterpriseName: '南京路桥机械有限公司',
  creditCode: '91320104660690975E',
  contactName: '张三',
  contactMobile: '13800138000',
  status: 0,
  createTime: 1765000000000,
}

const approvedRow = {
  ...pendingRow,
  id: 22,
  enterpriseName: '已通过企业',
  status: 1,
  orgId: 88,
  reviewerId: 7,
  reviewerNickname: '运营小王',
  reviewTime: 1765003600000,
}

const mountIndex = () =>
  mount(EnterpriseCertIndex, {
    global: { plugins: [createPinia()], directives: { hasPermi: directive } },
  })

const buttonByText = (wrapper: ReturnType<typeof mountIndex>, text: string) =>
  wrapper.findAll('button').find((b) => b.text().includes(text))

beforeEach(() => {
  getPage.mockReset()
  approve.mockReset()
  reject.mockReset()
})

describe('企业认证审核页', () => {
  it('展示申请与状态，只在待审核行提供通过 / 驳回', async () => {
    getPage.mockResolvedValue({ total: 2, list: [pendingRow, approvedRow] })
    const wrapper = mountIndex()
    await flushPromises()

    expect(wrapper.text()).toContain('南京路桥机械有限公司')
    expect(wrapper.text()).toContain('91320104660690975E')
    expect(wrapper.text()).toContain('待审核')
    expect(wrapper.text()).toContain('已通过')
    expect(wrapper.text()).toContain('运营小王')

    // 两行里只有待审核那行有「通过」「驳回」
    expect(wrapper.findAll('button').filter((b) => b.text() === '通过')).toHaveLength(1)
    expect(wrapper.findAll('button').filter((b) => b.text() === '驳回')).toHaveLength(1)
  })

  it('通过时二次确认后调用接口并刷新', async () => {
    getPage.mockResolvedValue({ total: 1, list: [pendingRow] })
    approve.mockResolvedValue(88)
    const wrapper = mountIndex()
    await flushPromises()
    getPage.mockClear()

    await buttonByText(wrapper, '通过')!.trigger('click')
    await flushPromises()

    expect(approve).toHaveBeenCalledWith(21)
    expect(getPage).toHaveBeenCalled()
  })

  it('驳回原因必填，空原因不请求接口', async () => {
    getPage.mockResolvedValue({ total: 1, list: [pendingRow] })
    const wrapper = mountIndex()
    await flushPromises()

    await buttonByText(wrapper, '驳回')!.trigger('click')
    await flushPromises()

    await buttonByText(wrapper, '确定驳回')!.trigger('click')
    await flushPromises()
    expect(reject).not.toHaveBeenCalled()
  })

  it('填写原因后驳回并刷新', async () => {
    getPage.mockResolvedValue({ total: 1, list: [pendingRow] })
    reject.mockResolvedValue(true)
    const wrapper = mountIndex()
    await flushPromises()
    getPage.mockClear()

    await buttonByText(wrapper, '驳回')!.trigger('click')
    await flushPromises()
    await wrapper.find('#rejectReason').setValue('信用代码与营业执照不一致')
    await buttonByText(wrapper, '确定驳回')!.trigger('click')
    await flushPromises()

    expect(reject).toHaveBeenCalledWith(21, '信用代码与营业执照不一致')
    expect(getPage).toHaveBeenCalled()
  })

  it('按状态与关键字查询时回到第一页', async () => {
    getPage.mockResolvedValue({ total: 0, list: [] })
    const wrapper = mountIndex()
    await flushPromises()
    getPage.mockClear()

    await wrapper.find('input[placeholder="企业名称 / 信用代码 / 申请人"]').setValue('南京')
    await buttonByText(wrapper, '搜索')!.trigger('click')
    await flushPromises()

    expect(getPage).toHaveBeenCalledWith(
      expect.objectContaining({ pageNo: 1, keyword: '南京' })
    )
  })
})
