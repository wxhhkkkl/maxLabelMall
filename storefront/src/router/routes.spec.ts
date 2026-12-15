import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'

import App from '@/App.vue'
import DefaultLayout from '@/layouts/DefaultLayout.vue'

/**
 * 路由表验证 —— 真实挂载并逐条导航，确认 23 条路由都能打开且渲染出内容。
 *
 * 这是 Checkpoint「23 条路由都能打开」的可执行版本：`curl` 对 SPA 无效
 * （所有路径都返回同一份 index.html，渲染发生在客户端）。
 *
 * 路由表用真实定义，只把 history 换成 memory 以便在 jsdom 里导航。
 */

// 与 src/router/index.ts 保持同构：这里直接复用其 routes 定义
import realRouter, { authGuard } from './index'

// 顶栏（SiteHeader）用了 Pinia store（登录态），挂载 App 时必须装上
beforeEach(() => {
  setActivePinia(createPinia())
  window.localStorage.clear()
})

function makeRouter() {
  const r = createRouter({
    history: createMemoryHistory(),
    routes: (realRouter as unknown as { options: { routes: never[] } }).options.routes,
  })
  // 复用真实守卫，而不是在测试里重写一份 —— 否则测的就不是生产逻辑了
  r.beforeEach(authGuard)
  return r
}

/** 设计稿 6 条 + 功能页 14 条 + 信息页 6 条 = 26（另加行业详情 1 条 = 27） */
const ALL_PATHS = [
  '/',
  '/mall',
  '/product/1',
  '/product/1/comments',
  '/software',
  '/print-management',
  '/solutions',
  '/solutions/warehouse',
  '/support',
  '/support/load-labels',
  '/support/contact',
  '/support/driver-install',
  '/cart',
  '/checkout',
  '/order',
  '/order/1',
  '/agent-pay',
  '/account',
  '/account/address',
  '/account/after-sale',
  '/account/points',
  '/coupon',
  '/coupon/mine',
  '/agreement/user',
  '/agreement/privacy',
  '/enterprise',
  '/enterprise/center',
  '/enterprise/plan/601',
  '/templates',
  '/changelog',
  '/about',
  '/after-sales-policy',
  '/news',
  '/contact',
  '/jobs',
  '/wechat/callback',
  '/account/invoice',
  '/account/enterprise-cert',
]

describe('路由表', () => {
  it('声明了 41 条路径（含打印管理系统介绍页、会员授权页、售后政策页、个人中心新增页、支持详情页、行业详情、商品评价页与微信回跳页）', () => {
    const paths: string[] = []
    const walk = (routes: Array<{ path: string; children?: unknown[] }>, prefix = '') => {
      for (const r of routes) {
        const p = r.path.startsWith('/') ? r.path : `${prefix}/${r.path}`.replace(/\/+/g, '/')
        if (r.children) walk(r.children as Array<{ path: string; children?: unknown[] }>, p)
        else paths.push(p)
      }
    }
    walk((realRouter as unknown as { options: { routes: never[] } }).options.routes)
    // 叶子路由。注意首页那条 path 为 ''，解析后就是 '/'，不要额外过滤掉它。
    // 2026-10-09：个人中心整理新增 /account/after-sale 与 /account/points（23 → 26）。
    // 2026-10-10：支持文章 / 联系支持页 +2（26 → 28）。
    // 2026-10-10：商品详情改版追加 /product/:id/comments（28 → 29）—— 与上一个 +2 是
    //             两条并行的线，合并时一起算，别把任一边的计数覆盖掉。
    // 2026-10-14：微信扫码登录追加 /wechat/callback（29 → 30）—— 那是**微信授权的回跳页**，
    //             跑在手机上、由微信把浏览器跳过去，不标 requiresAuth（那时还没有登录态）。
    // 2026-10-15：**两条并行的线，合并时一起算**（别把任一边的计数覆盖掉）：
    //             · 售后政策页 /after-sales-policy（30 → 31）
    //             · 订单开票的 /account/invoice（个人中心 · 发票抬头）（31 → 32）
    // 2026-10-16：main 上并行的打印管理系统介绍页 /print-management（32 → 33）
    // 2026-10-20：MaxLabel 会员体系新增 /membership（33 → 34）
    // 2026-10-26：企业客户与席位授权新增 /enterprise/center、/enterprise/plan/:skuId（34 → 36）
    // 2026-10-27：013 软件与驱动新增 /support/software 与 /support/software/:id（36 → 38）
    // 2026-11-01：014 印刷定制新增 /customization（39）
    // 2026-12-03：051 代客订单微信支付链接新增 /agent-pay（40）
    // 2026-12-14：024 个人用户企业认证新增 /account/enterprise-cert（41）
    expect(paths).toHaveLength(41)
    expect(paths).toContain('/')
  })

  it.each(ALL_PATHS)('%s 能打开并渲染出内容', async (path) => {
    const r = makeRouter()
    await r.push(path)
    await r.isReady()

    const w = mount(App, { global: { plugins: [r, createPinia()] } })
    await r.isReady()

    // 外壳必须存在（FR-042 的结构保证：所有页面经 DefaultLayout 挂载）
    expect(w.findComponent(DefaultLayout).exists()).toBe(true)
    // 顶栏与页脚只在 DefaultLayout 里渲染一次，页面自己不得再渲染
    expect(w.findAll('.header')).toHaveLength(1)
    expect(w.findAll('.footer')).toHaveLength(1)
    // 页面主体渲染出了东西：要么有文本，要么是加载骨架。
    // （详情页等数据页挂载时会先进入加载态，骨架屏本身没有文字，
    //   所以不能简单断言「有文本」。）
    const main = w.find('main')
    expect(main.exists()).toBe(true)
    const hasText = main.text().length > 0
    const hasPlaceholder = main.find('.ml-skeleton, .ph, .empty-state').exists()
    expect(hasText || hasPlaceholder).toBe(true)
  })

  it('未匹配的路径不会渲染外壳内的页面内容（留待 404 处理）', async () => {
    const r = makeRouter()
    // 不存在的路径：vue-router 会警告但不抛错
    await r.push('/definitely-not-a-page')
    expect(r.currentRoute.value.matched).toHaveLength(0)
  })
})

describe('静态链接守卫 —— 站内链接不得指向不存在的路由（FR-043）', () => {
  it('所有视图/组件里的 to="/..." 都指向已声明的路由', async () => {
    const { readFileSync, readdirSync, statSync } = await import('node:fs')
    const { join } = await import('node:path')

    // vitest 的 cwd 即工程根；jsdom 下 import.meta.url 不是 file:// 协议，不能用它取路径
    const root = join(process.cwd(), 'src')
    const files: string[] = []
    const walk = (dir: string) => {
      for (const name of readdirSync(dir)) {
        const full = join(dir, name)
        if (statSync(full).isDirectory()) walk(full)
        else if (full.endsWith('.vue')) files.push(full)
      }
    }
    walk(join(root, 'views'))
    walk(join(root, 'components'))

    // 已声明的路由路径集合（把 :id 这类参数段替换成通配）
    const declared = new Set<string>()
    const c2 = (realRouter as unknown as { options: { routes: Array<{ path: string; children?: unknown[] }> } }).options.routes
    const collect = (routes: typeof c2, prefix = '') => {
      for (const r of routes) {
        const p = r.path.startsWith('/') ? r.path : `${prefix}/${r.path}`.replace(/\/+/g, '/')
        if (r.children) collect(r.children as typeof c2, p)
        else declared.add(p.replace(/:[^/]+/g, '[^/]+'))
      }
    }
    collect(c2)

    /** 归一化：去掉尾部斜杠，但根路径保持 '/' */
    const norm = (p: string) => {
      const t = p.replace(/\/+$/, '')
      return t === '' ? '/' : t
    }

    const bad: string[] = []
    for (const f of files) {
      const src = readFileSync(f, 'utf8')
      for (const m of src.matchAll(/to="(\/[^"?#]*)(?:[?#][^"]*)?"/g)) {
        const target = norm(m[1] ?? '')
        const ok = [...declared].some((d) => new RegExp('^' + norm(d) + '$').test(target))
        if (!ok) bad.push(`${f.split('/').slice(-2).join('/')} → ${target}`)
      }
    }
    expect(bad).toEqual([])
  })
})

describe('需登录守卫（T074 / FR-015）', () => {
  const PROTECTED = [
    '/cart',
    '/checkout',
    '/order',
    '/order/1',
    '/account',
    '/account/address',
    '/account/enterprise-cert',
    '/coupon/mine',
    // 012：企业中心与企业商品页都要登录（企业身份从登录态判断）
    '/enterprise/center',
    '/enterprise/plan/601'
  ]

  it.each(PROTECTED)('%s 未登录时挂上 ?login=1 并记住 redirect', async (path) => {
    window.localStorage.clear()
    const r = makeRouter()
    await r.push(path)
    await r.isReady()
    expect(r.currentRoute.value.query.login).toBe('1')
    expect(r.currentRoute.value.query.redirect).toBe(path)
    // 仍是原路径（没有跳到某个 /login）
    expect(r.currentRoute.value.path).toBe(path)
  })

  it('**已带 ?login=1 的受保护页面不再重定向** —— 否则会无限循环（应用挂死）', async () => {
    window.localStorage.clear()
    const r = makeRouter()
    await r.push('/cart?login=1&redirect=/cart')
    await r.isReady()
    // 导航成功且停在原地，没有再次被重定向
    expect(r.currentRoute.value.path).toBe('/cart')
    expect(r.currentRoute.value.query.login).toBe('1')
  })

  it('已登录时直接放行', async () => {
    const { setTokens } = await import('@/utils/auth')
    setTokens('at-1', 'rt-1')
    const r = makeRouter()
    await r.push('/cart')
    await r.isReady()
    expect(r.currentRoute.value.query.login).toBeUndefined()
    window.localStorage.clear()
  })

  it('公开页面不需要登录', async () => {
    window.localStorage.clear()
    for (const path of ['/', '/mall', '/software', '/templates', '/agreement/user']) {
      const r = makeRouter()
      await r.push(path)
      await r.isReady()
      expect(r.currentRoute.value.query.login).toBeUndefined()
    }
  })

  it('**不存在 /login 路由** —— 登录只由弹层承载', () => {
    const paths: string[] = []
    const walk = (routes: Array<{ path: string; children?: unknown[] }>, prefix = '') => {
      for (const rt of routes) {
        const p = rt.path.startsWith('/') ? rt.path : `${prefix}/${rt.path}`.replace(/\/+/g, '/')
        if (rt.children) walk(rt.children as Array<{ path: string; children?: unknown[] }>, p)
        else paths.push(p)
      }
    }
    walk((realRouter as unknown as { options: { routes: never[] } }).options.routes)
    expect(paths).not.toContain('/login')
  })
})

/**
 * 结算页的 query → props（商品直购 / 购物车 / 再次购买）。
 *
 * ⚠️ 这段映射漏了或写错，页面本身照样打得开 —— 只是会拿 `skuId=0` 或空条目去结算，
 * 所以单独钉一下「再次购买」新增的那条分支。
 */
describe('结算页 query → props', () => {
  type PropsFn = (route: { query: Record<string, unknown> }) => Record<string, unknown>
  const checkout = (
    (realRouter as unknown as { options: { routes: Array<{ children?: Array<Record<string, unknown>> }> } })
      .options.routes.flatMap((r) => r.children ?? [])
  ).find((r) => r.name === 'checkout')

  it('再次购买：source=reorder，且 skuIds/counts 解析成 reorderItems', () => {
    // `options.routes` 里 `props` 还是原始的函数（不是归一化后的 `{ default }`）
    const props = (checkout?.props as PropsFn)({
      query: { source: 'reorder', skuIds: '100,200', counts: '2,3' },
    })
    expect(props.source).toBe('reorder')
    expect(props.reorderItems).toEqual([
      { skuId: 100, count: 2 },
      { skuId: 200, count: 3 },
    ])
  })

  it('没有 source 时仍是商品直购，不会误判成再次购买', () => {
    const props = (checkout?.props as PropsFn)({
      query: { skuId: '100', count: '2' },
    })
    expect(props.source).toBe('product')
    expect(props.reorderItems).toEqual([])
  })
})
