import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'

/**
 * 添加会员弹窗（后台代客户注册）
 *
 * 钉三件事：
 * · 四个字段都随提交带上：用户名（nickname）/ 手机号 / 公司名称 / 初始密码
 * · 手机号为空不许提交
 * · 提交成功通知父组件刷新
 */
const createUser = vi.fn()
vi.mock('@/api/member/user', () => ({
  createUser: (...a: unknown[]) => createUser(...a)
}))

const UserCreateForm = (await import('./UserCreateForm.vue')).default

beforeEach(() => {
  createUser.mockReset()
  createUser.mockResolvedValue(100)
})

async function mountForm() {
  const w = mount(UserCreateForm)
  ;(w.vm as unknown as { open: () => void }).open()
  await flushPromises()
  return w
}

describe('添加会员弹窗', () => {
  it('提交用户名 / 手机号 / 公司名称 / 初始密码', async () => {
    const w = await mountForm()

    const inputs = w.findAll('.el-input__inner')
    expect(inputs).toHaveLength(4)
    await inputs[0].setValue('张三')
    await inputs[1].setValue('13800000001')
    await inputs[2].setValue('赋签')
    await inputs[3].setValue('abc123')

    await w.get('.el-dialog__footer .el-button--primary').trigger('click')
    await flushPromises()

    expect(createUser).toHaveBeenCalledWith({
      nickname: '张三',
      mobile: '13800000001',
      company: '赋签',
      password: 'abc123'
    })
    expect(w.emitted('success')).toHaveLength(1)
  })

  it('手机号为空 → 不提交', async () => {
    const w = await mountForm()

    await w.get('.el-input__inner').setValue('张三')
    await w.get('.el-dialog__footer .el-button--primary').trigger('click')
    await flushPromises()

    expect(createUser).not.toHaveBeenCalled()
  })
})
