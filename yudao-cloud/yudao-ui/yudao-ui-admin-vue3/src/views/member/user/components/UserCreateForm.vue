<template>
  <Dialog v-model="dialogVisible" title="添加会员">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="90px"
      v-loading="formLoading"
    >
      <el-form-item label="用户名" prop="nickname">
        <el-input v-model="formData.nickname" maxlength="30" placeholder="请输入用户名" />
      </el-form-item>
      <el-form-item label="手机号" prop="mobile">
        <el-input v-model="formData.mobile" maxlength="11" placeholder="请输入手机号" />
      </el-form-item>
      <el-form-item label="公司名称" prop="company">
        <el-input v-model="formData.company" maxlength="64" placeholder="请输入公司名称（选填）" />
      </el-form-item>
      <el-form-item label="初始密码" prop="password">
        <el-input
          v-model="formData.password"
          type="password"
          show-password
          maxlength="16"
          placeholder="请输入初始密码（4-16 位）"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="submitForm" type="primary" :disabled="formLoading">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import * as UserApi from '@/api/member/user'

const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const formLoading = ref(false) // 表单的加载中
const formRef = ref() // 表单 Ref
const formData = ref<UserApi.UserCreateReqVO>({
  nickname: '',
  mobile: '',
  company: '',
  password: ''
})
const formRules = reactive({
  nickname: [{ required: true, message: '用户名不能为空', trigger: 'blur' }],
  mobile: [
    { required: true, message: '手机号不能为空', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '初始密码不能为空', trigger: 'blur' },
    { min: 4, max: 16, message: '密码长度为 4-16 位', trigger: 'blur' }
  ]
})

const emit = defineEmits(['success'])

/** 打开弹窗 */
const open = () => {
  dialogVisible.value = true
  formData.value = { nickname: '', mobile: '', company: '', password: '' }
  nextTick(() => formRef.value?.clearValidate())
}
defineExpose({ open })

/** 提交表单 */
const submitForm = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  formLoading.value = true
  try {
    await UserApi.createUser(formData.value)
    message.success('添加成功')
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}
</script>
