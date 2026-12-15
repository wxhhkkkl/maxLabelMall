<template>
  <ContentWrap>
    <el-form ref="queryFormRef" :inline="true" :model="queryParams" class="-mb-15px">
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" class="!w-160px" clearable placeholder="全部">
          <el-option label="待审核" :value="ORG_CERT_STATUS.PENDING" />
          <el-option label="已通过" :value="ORG_CERT_STATUS.APPROVED" />
          <el-option label="已驳回" :value="ORG_CERT_STATUS.REJECTED" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          class="!w-280px"
          clearable
          placeholder="企业名称 / 信用代码 / 申请人"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery">
          <Icon class="mr-5px" icon="ep:search" />
          搜索
        </el-button>
        <el-button @click="resetQuery">
          <Icon class="mr-5px" icon="ep:refresh" />
          重置
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true">
      <el-table-column label="企业名称" prop="enterpriseName" min-width="180" show-overflow-tooltip />
      <el-table-column label="统一社会信用代码" prop="creditCode" min-width="180" />
      <el-table-column label="联系人" min-width="140">
        <template #default="{ row }">
          <div>{{ row.contactName || '—' }}</div>
          <div v-if="row.contactMobile" class="text-gray-400">{{ row.contactMobile }}</div>
        </template>
      </el-table-column>
      <el-table-column label="申请人" min-width="150">
        <template #default="{ row }">
          <div>{{ row.memberNickname || '—' }}</div>
          <div class="text-gray-400">{{ row.memberMobile || '' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" prop="createTime" width="170" :formatter="dateFormatter" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审核人 / 时间" min-width="160">
        <template #default="{ row }">
          <template v-if="row.reviewTime">
            <div>{{ row.reviewerNickname || `后台用户#${row.reviewerId}` }}</div>
            <div class="text-gray-400">{{ formatDate(row.reviewTime) }}</div>
          </template>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column
        label="驳回原因"
        prop="rejectReason"
        min-width="160"
        show-overflow-tooltip
      />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button
            v-if="row.status === ORG_CERT_STATUS.PENDING"
            v-hasPermi="['member:org-cert:review']"
            link
            type="primary"
            @click="handleApprove(row)"
          >
            通过
          </el-button>
          <el-button
            v-if="row.status === ORG_CERT_STATUS.PENDING"
            v-hasPermi="['member:org-cert:review']"
            link
            type="danger"
            @click="openReject(row)"
          >
            驳回
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:limit="queryParams.pageSize"
      v-model:page="queryParams.pageNo"
      :total="total"
      @pagination="getList"
    />
  </ContentWrap>

  <Dialog v-model="detailVisible" title="认证申请详情" width="720px">
    <el-descriptions v-if="current" :column="2" border>
      <el-descriptions-item label="企业名称">{{ current.enterpriseName }}</el-descriptions-item>
      <el-descriptions-item label="统一社会信用代码">{{ current.creditCode }}</el-descriptions-item>
      <el-descriptions-item label="联系人">{{ current.contactName || '—' }}</el-descriptions-item>
      <el-descriptions-item v-if="current.contactMobile" label="联系电话">
        {{ current.contactMobile }}
      </el-descriptions-item>
      <el-descriptions-item label="申请人">
        {{ current.memberNickname || '—' }}（{{ current.memberId }}）
      </el-descriptions-item>
      <el-descriptions-item label="会员手机号">{{ current.memberMobile || '—' }}</el-descriptions-item>
      <el-descriptions-item label="提交时间">
        {{ formatDate(current.createTime) }}
      </el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="statusType(current.status)">{{ statusLabel(current.status) }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item v-if="current.reviewTime" label="审核人 / 时间">
        {{ current.reviewerNickname || `后台用户#${current.reviewerId}` }} /
        {{ formatDate(current.reviewTime) }}
      </el-descriptions-item>
      <el-descriptions-item v-if="current.orgId" label="企业编号">
        {{ current.orgId }}
      </el-descriptions-item>
      <el-descriptions-item v-if="current.rejectReason" label="驳回原因" :span="2">
        {{ current.rejectReason }}
      </el-descriptions-item>
    </el-descriptions>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
    </template>
  </Dialog>

  <Dialog v-model="rejectVisible" title="驳回认证申请" width="480px">
    <el-form label-width="80px">
      <el-form-item label="驳回原因" required>
        <el-input
          id="rejectReason"
          v-model="rejectReason"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="请填写驳回原因，申请人可据此修改资料后重新提交"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="rejectVisible = false">取消</el-button>
      <el-button type="danger" :loading="rejectLoading" @click="submitReject">确定驳回</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import {
  ORG_CERT_STATUS,
  approveOrgCert,
  getOrgCertPage,
  rejectOrgCert,
  type OrgCertVO,
} from '@/api/member/orgCert'
import { dateFormatter, formatDate } from '@/utils/formatTime'

defineOptions({ name: 'MemberEnterpriseCert' })

const message = useMessage()
const loading = ref(false)
const list = ref<OrgCertVO[]>([])
const total = ref(0)
const queryFormRef = ref()
const queryParams = reactive<{
  pageNo: number
  pageSize: number
  status?: number
  keyword?: string
}>({ pageNo: 1, pageSize: 10, status: undefined, keyword: '' })

const detailVisible = ref(false)
const current = ref<OrgCertVO>()

const rejectVisible = ref(false)
const rejectLoading = ref(false)
const rejectReason = ref('')
const rejectTarget = ref<OrgCertVO>()

const statusLabel = (status: number) =>
  status === ORG_CERT_STATUS.PENDING
    ? '待审核'
    : status === ORG_CERT_STATUS.APPROVED
      ? '已通过'
      : '已驳回'

const statusType = (status: number) =>
  status === ORG_CERT_STATUS.PENDING
    ? 'warning'
    : status === ORG_CERT_STATUS.APPROVED
      ? 'success'
      : 'danger'

const getList = async () => {
  loading.value = true
  try {
    const data = await getOrgCertPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  queryParams.keyword = ''
  queryParams.status = undefined
  handleQuery()
}

const openDetail = (row: OrgCertVO) => {
  current.value = row
  detailVisible.value = true
}

const handleApprove = async (row: OrgCertVO) => {
  await message.confirm(
    `确定通过「${row.enterpriseName}」的企业认证吗？通过后将立即创建企业，并把申请人设为 OWNER。`
  )
  const orgId = await approveOrgCert(row.id)
  message.success(orgId ? `已创建企业（编号 ${orgId}）` : '审核通过')
  await getList()
}

const openReject = (row: OrgCertVO) => {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

const submitReject = async () => {
  if (!rejectReason.value.trim()) {
    message.error('请填写驳回原因')
    return
  }
  if (!rejectTarget.value) return
  rejectLoading.value = true
  try {
    await rejectOrgCert(rejectTarget.value.id, rejectReason.value.trim())
    message.success('已驳回')
    rejectVisible.value = false
    await getList()
  } finally {
    rejectLoading.value = false
  }
}

onMounted(getList)
</script>
