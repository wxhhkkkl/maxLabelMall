<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import AccountSidebar from '@/components/AccountSidebar.vue'
import { getMyOrg, type MemberOrg } from '@/api/org'
import {
  CERT_STATUS,
  getMyEnterpriseCert,
  submitEnterpriseCert,
  type EnterpriseCert,
} from '@/api/orgCert'
import { formatDateTime } from '@/utils/time'

/**
 * 个人中心 · 企业认证（024 / US76~US78）。
 *
 * 状态优先级：**当前企业归属 > 最近一次申请**（research R5）。
 * 企业解散（Q83）后会员不再属于任何企业，页面必须回到「可重新提交」，
 * 不能因为历史申请已通过而把人锁死在「已认证」。
 */
const org = ref<MemberOrg>({ orgId: null })
const cert = ref<EnterpriseCert | null>(null)
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const submitError = ref('')
const ok = ref('')

const form = reactive({
  enterpriseName: '',
  creditCode: '',
  contactName: '',
})

const inOrg = computed(() => !!org.value.orgId)
const pending = computed(() => !inOrg.value && cert.value?.status === CERT_STATUS.PENDING)
const rejected = computed(() => !inOrg.value && cert.value?.status === CERT_STATUS.REJECTED)
const approvedButDissolved = computed(
  () => !inOrg.value && cert.value?.status === CERT_STATUS.APPROVED,
)
/** 待审核期间不展示表单；其余未加入企业的情形都可以提交 / 重新提交 */
const showForm = computed(() => !inOrg.value && !pending.value)

function roleLabel(role?: number): string {
  if (role === 1) return '所有者'
  if (role === 2) return '管理员'
  return '成员'
}

function fillForm(source: EnterpriseCert) {
  form.enterpriseName = source.enterpriseName
  form.creditCode = source.creditCode
  form.contactName = source.contactName ?? ''
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const [myOrg, myCert] = await Promise.all([getMyOrg(), getMyEnterpriseCert()])
    org.value = myOrg ?? { orgId: null }
    cert.value = myCert
    if (myCert && !myOrg?.orgId) {
      fillForm(myCert)
    }
  } catch (reason) {
    loadError.value = reason instanceof Error ? reason.message : '认证信息加载失败'
  } finally {
    loading.value = false
  }
}

function validate(): string {
  const name = form.enterpriseName.trim()
  if (!name) return '请填写企业名称'
  if (name.length > 128) return '企业名称不能超过 128 个字符'
  if (!/^[0-9A-Za-z]{18}$/.test(form.creditCode.trim())) {
    return '统一社会信用代码应为 18 位数字或字母'
  }
  if (form.contactName.trim().length > 64) return '联系人姓名不能超过 64 个字符'
  return ''
}

async function onSubmit() {
  submitError.value = ''
  ok.value = ''
  const message = validate()
  if (message) {
    submitError.value = message
    return
  }
  submitting.value = true
  try {
    await submitEnterpriseCert({
      enterpriseName: form.enterpriseName.trim(),
      creditCode: form.creditCode.trim(),
      contactName: form.contactName.trim(),
    })
    ok.value = '已提交，等待管理员审核'
    await load()
  } catch (reason) {
    submitError.value = reason instanceof Error ? reason.message : '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="account-section-page">
    <div class="crumbs">
      <RouterLink to="/">首页</RouterLink> /
      <RouterLink to="/account">个人中心</RouterLink> / <span>企业认证</span>
    </div>

    <div class="account-wrap">
      <AccountSidebar />
      <div class="account-main account-section-main">
        <div class="account-page-heading">
          <div>
            <h1>企业认证</h1>
            <p>提交企业资料，审核通过后你将成为该企业的所有者。</p>
          </div>
        </div>

        <div class="account-content-card">
          <p v-if="loading" class="cert-state-text">
            正在加载认证信息…
          </p>
          <div v-else-if="loadError" class="cert-state-text">
            <p class="cert-error">{{ loadError }}</p>
            <button class="btn-cart" type="button" @click="load">重新加载</button>
          </div>

          <template v-else>
            <!-- 1. 已属于企业：当前归属优先 -->
            <div v-if="inOrg" class="cert-state" id="certInOrg">
              <h2>你已是企业用户</h2>
              <p>{{ org.orgName }} · {{ roleLabel(org.role) }}</p>
              <p class="cert-hint">企业授权与席位由企业管理员在企业中心管理。</p>
              <RouterLink class="account-primary-button" to="/enterprise/center">
                进入企业中心
              </RouterLink>
            </div>

            <!-- 2. 待审核：只展示摘要，不展示表单 -->
            <div v-else-if="pending" class="cert-state" id="certPending">
              <h2>认证申请待审核</h2>
              <dl class="cert-summary">
                <div><dt>企业名称</dt><dd>{{ cert?.enterpriseName }}</dd></div>
                <div><dt>统一社会信用代码</dt><dd>{{ cert?.creditCode }}</dd></div>
                <div v-if="cert?.contactName"><dt>联系人</dt><dd>{{ cert?.contactName }}</dd></div>
                <div><dt>提交时间</dt><dd>{{ formatDateTime(cert?.createTime) }}</dd></div>
              </dl>
              <p class="cert-hint">管理员审核通过后，你会自动成为该企业的所有者。</p>
            </div>

            <!-- 3. 驳回 / 已通过但企业已解散 / 首次提交：展示表单 -->
            <template v-else>
              <div v-if="rejected" class="cert-note is-error" id="certRejected">
                <b>认证已驳回</b>
                <p>{{ cert?.rejectReason }}</p>
                <p class="cert-hint">修改资料后可以重新提交。</p>
              </div>
              <div v-else-if="approvedButDissolved" class="cert-note" id="certDissolved">
                <b>原企业已解散</b>
                <p>你可以重新提交企业认证。</p>
              </div>

              <form v-if="showForm" class="cert-form" @submit.prevent="onSubmit">
                <label class="cert-field">
                  <span>企业名称 <i>*</i></span>
                  <input
                    id="enterpriseName"
                    v-model="form.enterpriseName"
                    class="ml-input"
                    type="text"
                    maxlength="128"
                    placeholder="营业执照上的企业名称"
                  />
                </label>
                <label class="cert-field">
                  <span>统一社会信用代码 <i>*</i></span>
                  <input
                    id="creditCode"
                    v-model="form.creditCode"
                    class="ml-input"
                    type="text"
                    maxlength="18"
                    placeholder="18 位数字或字母"
                  />
                </label>
                <label class="cert-field">
                  <span>联系人姓名（选填）</span>
                  <input
                    id="contactName"
                    v-model="form.contactName"
                    class="ml-input"
                    type="text"
                    maxlength="64"
                    placeholder="便于运营核对资料"
                  />
                </label>

                <p v-if="submitError" class="cert-error">{{ submitError }}</p>
                <p v-if="ok" class="cert-ok">{{ ok }}</p>
                <button
                  id="submitCert"
                  class="account-primary-button"
                  type="submit"
                  :disabled="submitting"
                >
                  {{ submitting ? '提交中…' : '提交认证' }}
                </button>
                <p class="cert-hint">
                  本期不需要上传营业执照；认证只创建企业主体，不赠送授权或席位。
                </p>
              </form>
            </template>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.cert-state-text {
  color: #5b6c8f;
  font-size: 14px;
}

.cert-state h2 {
  margin: 0 0 8px;
  font-size: 18px;
  color: #16233f;
}

.cert-state p {
  margin: 4px 0;
  color: #5b6c8f;
}

.cert-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 10px 24px;
  margin: 14px 0;
}

.cert-summary div {
  display: flex;
  gap: 8px;
  font-size: 14px;
}

.cert-summary dt {
  flex: none;
  color: #5b6c8f;
}

.cert-summary dd {
  margin: 0;
  color: #16233f;
  overflow-wrap: anywhere;
}

.cert-note {
  margin-bottom: 16px;
  padding: 12px 16px;
  border-radius: 8px;
  background: #f4f7fd;
  border: 1px solid #e3e9f4;
  font-size: 14px;
  color: #5b6c8f;
}

.cert-note.is-error {
  background: #f4f7fd;
  border-color: #e3e9f4;
}

.cert-note b {
  color: #16233f;
}

.cert-note p {
  margin: 6px 0 0;
}

.cert-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-width: 480px;
}

.cert-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: #5b6c8f;
}

.cert-field i {
  color: #ff5c22;
  font-style: normal;
}

.cert-hint {
  margin: 4px 0 0;
  font-size: 12px;
  color: #8a97b5;
}

.cert-error {
  margin: 0;
  font-size: 13px;
  color: #ff5c22;
}

.cert-ok {
  margin: 0;
  font-size: 13px;
  color: #2e7cd6;
}
</style>
