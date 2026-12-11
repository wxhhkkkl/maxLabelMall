vi.mock('@/store/user', () => ({ useUserStore: () => ({ isLogin: true }) }))
vi.mock('vue-router', () => ({ useRoute: () => ({ path: '/software', fullPath: '/software', query: {}, hash: '' }), useRouter: () => ({ push: vi.fn() }) }))
import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
vi.mock('@/components/software/MembershipPlans.vue', () => ({ default: { template: '<div>套餐功能对比</div>' } }))
vi.mock('@/api/software', () => ({ listAllSoftware: vi.fn() }))
import { listAllSoftware } from '@/api/software'
import SoftwareView from './SoftwareView.vue'
const listAll = vi.mocked(listAllSoftware)
const published = { id: 1, categoryId: 1, title: 'MaxLabel', type: 1, versions: [{ version: '1.2.3', platform: 'windows', arch: 'x64', fileName: 'MaxLabel.exe', fileSize: 1048576, releaseTime: 1796952397000, downloadUrl: 'https://example.com/MaxLabel.exe' }] }
beforeEach(() => {
  vi.spyOn(navigator, 'userAgent', 'get').mockReturnValue('Mozilla/5.0 (Windows NT 10.0; Win64; x64)')
  listAll.mockReset().mockResolvedValue([published])
})

describe('正式上线的软件介绍页', () => {
  it('展示上线状态，只从 MaxLabel 已发布版本生成下载链接', async () => {
    listAll.mockResolvedValue([{ ...published, id: 2, type: 2, title: 'printer driver' }, published])
    const view = mount(SoftwareView)
    await flushPromises()
    expect(view.text()).toContain('MaxLabel 现已上线')
    expect(view.get('.launch-plan-link').attributes('href')).toBe('#software-plans')
    expect(view.get('#software-plans').text()).toContain('套餐功能对比')
    expect(view.text()).not.toMatch(/开发中|敬请期待|正在打磨|全平台|立即免费试用/)
    expect(view.get('.launch-primary-download').attributes('href')).toBe(published.versions[0]!.downloadUrl)
    expect(view.get('.launch-primary-download').text()).toContain('Windows x64')
    const links = view.findAll('.launch-download-package a')
    expect(links).toHaveLength(1)
    expect(links[0]!.attributes('href')).toBe(published.versions[0]!.downloadUrl)
    expect(view.get('.launch-download-package').text()).toContain('1.2.3')
    expect(view.get('.launch-download-package').text()).toContain('x64')
    view.unmount()
  })
  it('保留三份产品数据与标签对应的展示', async () => {
    const view = mount(SoftwareView)
    await flushPromises()
    const labels = view.findAll('.data-labels .coating-label')
    const rows = view.findAll('tbody tr')
    expect(rows).toHaveLength(3)
    expect(labels).toHaveLength(3)
    rows.forEach((row, index) => row.findAll('td').forEach(cell => expect(labels[index]!.text()).toContain(cell.text())))
    expect(view.findAll('.application-example img')).toHaveLength(3)
    view.unmount()
  })
  it('没有安装包时不生成下载地址', async () => {
    listAll.mockResolvedValue([])
    const view = mount(SoftwareView)
    await flushPromises()
    expect(view.find('.launch-download-package').exists()).toBe(false)
    expect(view.text()).toContain('暂未获取到 MaxLabel 安装包')
    view.unmount()
  })
  it('加载失败可以重试恢复真实下载信息', async () => {
    listAll.mockRejectedValueOnce(new Error('network')).mockResolvedValueOnce([published])
    const view = mount(SoftwareView)
    await flushPromises()
    expect(view.get('[role="alert"]').text()).toContain('加载失败')
    await view.get('.launch-retry').trigger('click')
    await flushPromises()
    expect(view.find('[role="alert"]').exists()).toBe(false)
    expect(view.findAll('.launch-download-package')).toHaveLength(1)
    view.unmount()
  })
})


it('首屏自动选当前系统，用户也可改选其他安装包', async () => {
  listAll.mockResolvedValue([{ ...published, versions: [...published.versions, { ...published.versions[0]!, platform: 'macos', arch: 'arm64', fileName: 'MaxLabel.dmg', downloadUrl: 'https://example.com/MaxLabel.dmg' }] }])
  const w = mount(SoftwareView)
  await flushPromises()
  expect(w.get('.launch-primary-download').attributes('href')).toBe('https://example.com/MaxLabel.exe')
  await w.get('.launch-package-toggle').trigger('click')
  await w.findAll('.launch-package-options button')[1]!.trigger('click')
  expect(w.get('.launch-primary-download').attributes('href')).toBe('https://example.com/MaxLabel.dmg')
  expect(w.text()).toContain('已选择：macOS arm64')
  w.unmount()
})
