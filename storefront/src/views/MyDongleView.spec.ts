import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/api/dongle', () => ({
  listMyDongles: vi.fn(),
  getMyDongleDetail: vi.fn(),
  listDonglePlans: vi.fn()
}))
vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))
const pushMock = vi.fn()

import { getMyDongleDetail, listDonglePlans, listMyDongles } from '@/api/dongle'
import MyDongleView from './MyDongleView.vue'

const listMock = vi.mocked(listMyDongles)
const detailMock = vi.mocked(getMyDongleDetail)
const plansMock = vi.mocked(listDonglePlans)

const dongle = {
  id: 7,
  lockNo: 'A7F900000001',
  status: 0,
  statusName: '正常',
  expireDate: '2027-12-17',
  remainingDays: 365,
  expiringSoon: false,
  expired: false,
  authorized: true,
  refreshPending: true,
  renewable: true,
  notice: '授权已变更，请按指引联网刷新加密狗'
}

beforeEach(() => {
  listMock.mockReset()
  detailMock.mockReset()
  plansMock.mockReset()
  pushMock.mockReset()
  listMock.mockResolvedValue([dongle])
  detailMock.mockResolvedValue({
    ...dongle,
    refreshGuidance: '请将加密狗插入联网电脑并用 Virbox 用户工具刷新',
    recentLicenses: [
      { action: 2, actionName: '订单续费', startTime: 1797492988000, endTime: 1829028988000, createTime: 1797492988000 }
    ]
  })
  plansMock.mockResolvedValue([
    { planId: 1, spuId: 931, skuId: 518, name: '加密狗授权 12 个月', periodMonths: 12, price: 128000 }
  ])
})

function mountView() {
  return mount(MyDongleView, {
    global: { stubs: { AccountSidebar: true, RouterLink: true } }
  })
}

describe('我的加密狗页', () => {
  it('没有锁时展示空状态，不提供自助绑定入口', async () => {
    listMock.mockResolvedValue([])
    const view = mountView()
    await flushPromises()
    expect(view.find('#dongleEmpty').exists()).toBe(true)
    expect(view.text()).toContain('联系客服')
  })

  it('展示锁状态、到期日、服务端指引与周期价格，并隐藏退款/解绑入口', async () => {
    const view = mountView()
    await flushPromises()
    expect(view.text()).toContain('A7F900000001')
    expect(view.text()).toContain('2027-12-17')
    expect(view.text()).toContain('请将加密狗插入联网电脑并用 Virbox 用户工具刷新')
    expect(view.find('#dongleGuidance').text()).toContain('lm.virbox.com/tools.html')
    expect(view.text()).toContain('¥1280.00')
    expect(view.text()).not.toContain('申请退款')
    expect(view.text()).not.toContain('解绑')
  })

  it('续费时带加密狗编号进入结算页', async () => {
    const view = mountView()
    await flushPromises()
    await view.find('.dongle-plan').trigger('click')
    expect(pushMock).toHaveBeenCalledWith({
      path: '/checkout',
      query: { source: 'product', skuId: '518', count: '1', maxlabelDongleId: '7' }
    })
  })
})
