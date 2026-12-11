import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
const auth = vi.hoisted(() => ({ isLogin: false }))
const push = vi.hoisted(() => vi.fn())
vi.mock('@/store/user', () => ({ useUserStore: () => auth }))
vi.mock('vue-router', () => ({ useRoute: () => ({ path: '/software', fullPath: '/software#software-downloads', hash: '#software-downloads', query: {} }), useRouter: () => ({ push }) }))
import SoftwareDownload from './SoftwareDownload.vue'
beforeEach(() => { auth.isLogin = false; push.mockReset() })
describe('软件注册下载入口', () => {
  it('游客不渲染安装包直链，点击后登录并保留下载位置', async () => {
    const w = mount(SoftwareDownload, { props: { href: 'https://example.com/app.exe' } })
    expect(w.find('a').exists()).toBe(false)
    await w.get('button').trigger('click')
    expect(push).toHaveBeenCalledWith({ path: '/software', hash: '#software-downloads', query: { login: '1', redirect: '/software#software-downloads' } })
  })
  it('已注册登录的账号可以下载', () => {
    auth.isLogin = true
    const w = mount(SoftwareDownload, { props: { href: 'https://example.com/app.exe' } })
    expect(w.get('a').attributes('href')).toBe('https://example.com/app.exe')
  })
  it('设备驱动保持公开下载', () => {
    const w = mount(SoftwareDownload, { props: { href: 'https://example.com/driver.zip', requireLogin: false } })
    expect(w.get('a').attributes('href')).toBe('https://example.com/driver.zip')
  })
})
