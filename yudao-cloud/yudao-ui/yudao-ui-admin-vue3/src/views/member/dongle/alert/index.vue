<template>
  <ContentWrap>
    <el-form ref="queryFormRef" :inline="true" :model="queryParams" class="-mb-15px">
      <el-form-item label="锁号" prop="lockNo">
        <el-input v-model="queryParams.lockNo" class="!w-180px" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="绑定手机" prop="ownerMemberMobile">
        <el-input v-model="queryParams.ownerMemberMobile" class="!w-160px" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="类型" prop="alertType">
        <el-select v-model="queryParams.alertType" class="!w-200px" clearable placeholder="全部">
          <el-option v-for="(label, key) in DONGLE_ALERT_TYPE_LABEL" :key="key" :label="label" :value="key" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" class="!w-120px" clearable placeholder="全部">
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
          <el-option label="已忽略" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery"><Icon class="mr-5px" icon="ep:search" />搜索</el-button>
        <el-button @click="resetQuery"><Icon class="mr-5px" icon="ep:refresh" />重置</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true">
      <el-table-column label="锁号" prop="lockNo" width="150" />
      <el-table-column label="会员" min-width="140">
        <template #default="{ row }">
          {{ row.ownerMemberId ? `${row.ownerMemberMobile || ''} (#${row.ownerMemberId})` : '—' }}
        </template>
      </el-table-column>
      <el-table-column label="类型" prop="alertTypeName" width="170" />
      <el-table-column label="级别" width="70">
        <template #default="{ row }">
          <el-tag :type="row.severity >= 3 ? 'danger' : row.severity === 2 ? 'warning' : 'info'">
            {{ row.severity >= 3 ? '严重' : row.severity === 2 ? '警告' : '提示' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="详情" prop="detail" min-width="260" show-overflow-tooltip />
      <el-table-column label="次数" prop="occurCount" width="70" />
      <el-table-column label="最近时间" prop="lastTime" width="170" :formatter="dateFormatter" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'info'">
            {{ row.statusName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <template v-if="row.status === 0">
            <el-button v-hasPermi="['member:dongle:alert:handle']" link type="primary" @click="openHandle(row, 'HANDLE')">处理</el-button>
            <el-button v-hasPermi="['member:dongle:alert:handle']" link type="info" @click="openHandle(row, 'IGNORE')">忽略</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:limit="queryParams.pageSize" v-model:page="queryParams.pageNo" :total="total" @pagination="getList" />
  </ContentWrap>

  <Dialog v-model="detailVisible" title="告警详情" width="640px">
    <el-descriptions v-if="current" :column="2" border>
      <el-descriptions-item label="锁号">{{ current.lockNo }}</el-descriptions-item>
      <el-descriptions-item label="类型">{{ current.alertTypeName }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ current.statusName }}</el-descriptions-item>
      <el-descriptions-item label="次数">{{ current.occurCount }}</el-descriptions-item>
      <el-descriptions-item label="首次时间">{{ current.firstTime }}</el-descriptions-item>
      <el-descriptions-item label="最近时间">{{ current.lastTime }}</el-descriptions-item>
      <el-descriptions-item label="详情" :span="2">{{ current.detail }}</el-descriptions-item>
      <el-descriptions-item v-if="current.resolvedTime" label="处理时间">{{ current.resolvedTime }}</el-descriptions-item>
      <el-descriptions-item v-if="current.resolvedTime" label="处理备注">{{ current.resolveRemark || '—' }}</el-descriptions-item>
    </el-descriptions>
    <template #footer><el-button @click="detailVisible = false">关闭</el-button></template>
  </Dialog>

  <Dialog v-model="handleVisible" :title="handleAction === 'HANDLE' ? '处理告警' : '忽略告警'" width="480px">
    <el-form label-width="80px">
      <el-form-item label="备注">
        <el-input v-model="handleRemark" type="textarea" :rows="3" maxlength="255" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitHandle">确定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import {
  DONGLE_ALERT_TYPE_LABEL,
  getDongleAlertPage,
  handleDongleAlert,
  type DongleAlertVO
} from '@/api/member/dongle'
import { dateFormatter } from '@/utils/formatTime'

defineOptions({ name: 'MemberDongleAlert' })
const message = useMessage()
const loading = ref(false)
const list = ref<DongleAlertVO[]>([])
const total = ref(0)
const queryFormRef = ref()
const queryParams = reactive<any>({
  pageNo: 1, pageSize: 10, lockNo: '', ownerMemberMobile: '', alertType: undefined, status: undefined
})
const getList = async () => {
  loading.value = true
  try {
    const data = await getDongleAlertPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}
const handleQuery = () => { queryParams.pageNo = 1; getList() }
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  Object.assign(queryParams, { pageNo: 1, lockNo: '', ownerMemberMobile: '', alertType: undefined, status: undefined })
  getList()
}

const detailVisible = ref(false)
const current = ref<DongleAlertVO>()
const openDetail = (row: DongleAlertVO) => { current.value = row; detailVisible.value = true }

const handleVisible = ref(false)
const handleAction = ref<'HANDLE' | 'IGNORE'>('HANDLE')
const handleTarget = ref<DongleAlertVO>()
const handleRemark = ref('')
const submitting = ref(false)
const openHandle = (row: DongleAlertVO, action: 'HANDLE' | 'IGNORE') => {
  handleTarget.value = row
  handleAction.value = action
  handleRemark.value = ''
  handleVisible.value = true
}
const submitHandle = async () => {
  if (!handleTarget.value) return
  submitting.value = true
  try {
    await handleDongleAlert({ id: handleTarget.value.id, action: handleAction.value, remark: handleRemark.value })
    message.success('操作成功')
    handleVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

getList()
</script>
