<template>
  <ContentWrap>
    <el-row :gutter="12" class="mb-12px">
      <el-col :span="4"><el-statistic title="总数" :value="summary.total" /></el-col>
      <el-col :span="4"><el-statistic title="正常" :value="summary.normal" /></el-col>
      <el-col :span="4"><el-statistic title="即将到期" :value="summary.expiringSoon" /></el-col>
      <el-col :span="4"><el-statistic title="已过期" :value="summary.expired" /></el-col>
      <el-col :span="4"><el-statistic title="同步失败" :value="summary.syncFailed" /></el-col>
      <el-col :span="4"><el-statistic title="待处理告警" :value="summary.pendingAlerts" /></el-col>
    </el-row>
    <el-form ref="queryFormRef" :inline="true" :model="queryParams" class="-mb-15px">
      <el-form-item label="锁号" prop="lockNo">
        <el-input v-model="queryParams.lockNo" class="!w-180px" clearable placeholder="外壳号" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="绑定手机" prop="ownerMemberMobile">
        <el-input v-model="queryParams.ownerMemberMobile" class="!w-160px" clearable placeholder="会员手机号" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" class="!w-120px" clearable placeholder="全部">
          <el-option label="正常" :value="0" />
          <el-option label="停用" :value="1" />
          <el-option label="挂失" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="绑定" prop="bound">
        <el-select v-model="queryParams.bound" class="!w-120px" clearable placeholder="全部">
          <el-option label="已绑定" :value="true" />
          <el-option label="未绑定" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item label="同步" prop="syncStatus">
        <el-select v-model="queryParams.syncStatus" class="!w-120px" clearable placeholder="全部">
          <el-option label="待同步" :value="0" />
          <el-option label="已同步" :value="1" />
          <el-option label="失败" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-checkbox v-model="queryParams.expiringSoon">仅看即将到期</el-checkbox>
        <el-checkbox v-model="queryParams.expired" class="ml-8px">仅看已过期</el-checkbox>
        <el-checkbox v-model="queryParams.hasAlert" class="ml-8px">仅看异常</el-checkbox>
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery"><Icon class="mr-5px" icon="ep:search" />搜索</el-button>
        <el-button @click="resetQuery"><Icon class="mr-5px" icon="ep:refresh" />重置</el-button>
        <el-button v-hasPermi="['member:dongle:create']" type="primary" @click="openCreate">
          <Icon class="mr-5px" icon="ep:plus" />登记加密狗
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true">
      <el-table-column label="锁号" prop="lockNo" min-width="150" />
      <el-table-column label="绑定会员" min-width="160">
        <template #default="{ row }">
          <template v-if="row.ownerMemberId">
            <div>{{ row.ownerMemberNickname || `会员#${row.ownerMemberId}` }}</div>
            <div class="text-gray-400">{{ row.ownerMemberMobile || '' }}</div>
          </template>
          <span v-else>未绑定</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : row.status === 1 ? 'info' : 'danger'">
            {{ row.statusName || DONGLE_STATUS_LABEL[row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="到期日" prop="expireDate" width="120">
        <template #default="{ row }">
          <span v-if="row.expireDate">{{ row.expireDate }}</span>
          <span v-else class="text-gray-400">未授权</span>
        </template>
      </el-table-column>
      <el-table-column label="剩余天数" width="100">
        <template #default="{ row }">
          <span v-if="row.remainingDays !== null && row.remainingDays !== undefined"
            :class="row.expired ? 'text-red-500' : row.expiringSoon ? 'text-orange-500' : ''">
            {{ row.remainingDays }}
          </span>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="同步" width="120">
        <template #default="{ row }">
          <el-tag :type="row.syncStatus === 1 ? 'success' : row.syncStatus === 2 ? 'danger' : 'info'">
            {{ row.syncStatus === 1 ? '已同步' : row.syncStatus === 2 ? '失败' : '待同步' }}
          </el-tag>
          <div v-if="row.syncError" class="text-xs text-red-500">{{ row.syncError }}</div>
        </template>
      </el-table-column>
      <el-table-column label="最近上报" prop="lastReportTime" width="170" :formatter="dateFormatter" />
      <el-table-column label="告警" width="80">
        <template #default="{ row }">
          <el-badge v-if="row.pendingAlertCount" :value="row.pendingAlertCount" type="danger" />
          <span v-else>0</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
          <el-button link type="primary" @click="openBind(row)">绑定</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:limit="queryParams.pageSize" v-model:page="queryParams.pageNo" :total="total" @pagination="getList" />
  </ContentWrap>

  <!-- 登记 -->
  <Dialog v-model="createVisible" title="登记加密狗" width="560px">
    <el-form :model="createForm" label-width="110px">
      <el-form-item label="锁号" required>
        <el-input v-model="createForm.lockNo" placeholder="Virbox 外壳号（如 A7F900000001）" />
      </el-form-item>
      <el-form-item label="绑定会员">
        <el-select v-model="createForm.ownerMemberId" class="!w-100%" clearable filterable remote
          :remote-method="searchMembers" :loading="memberLoading" placeholder="可留空，后续再绑定">
          <el-option v-for="m in memberOptions" :key="m.id"
            :label="`${m.mobile || ''} ${m.nickname || ''} (#${m.id})`" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="首期授权">
        <el-select v-model="createForm.grantMode" class="!w-200px">
          <el-option label="暂不授权" value="NONE" />
          <el-option label="按周期" value="PERIOD" />
          <el-option label="指定起止" value="SET_TIME" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="createForm.grantMode === 'PERIOD'" label="周期（月）" required>
        <el-input-number v-model="createForm.periodMonths" :min="1" :max="120" />
      </el-form-item>
      <template v-if="createForm.grantMode === 'SET_TIME'">
        <el-form-item label="开始时间" required>
          <el-date-picker v-model="createForm.startTime" type="datetime" value-format="x" class="!w-100%" />
        </el-form-item>
        <el-form-item label="结束时间" required>
          <el-date-picker v-model="createForm.expireTime" type="datetime" value-format="x" class="!w-100%" />
        </el-form-item>
      </template>
      <el-form-item label="备注"><el-input v-model="createForm.remark" /></el-form-item>
      <el-form-item label="授权原因"><el-input v-model="createForm.reason" placeholder="首期授权原因" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="createVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitCreate">确定</el-button>
    </template>
  </Dialog>

  <!-- 详情 -->
  <Dialog v-model="detailVisible" title="加密狗详情" width="900px">
    <template v-if="detail">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="锁号">{{ detail.lockNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ detail.statusName }}</el-descriptions-item>
        <el-descriptions-item label="绑定会员">
          {{ detail.ownerMemberId ? `${detail.ownerMemberNickname || ''} ${detail.ownerMemberMobile || ''}` : '未绑定' }}
        </el-descriptions-item>
        <el-descriptions-item label="授权起点">{{ formatDate(detail.startTime) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="到期日">{{ detail.expireDate || '未授权' }}</el-descriptions-item>
        <el-descriptions-item label="剩余天数">{{ detail.remainingDays ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="同步状态">{{ detail.syncStatus === 1 ? '已同步' : detail.syncStatus === 2 ? '失败' : '待同步' }}</el-descriptions-item>
        <el-descriptions-item label="同步时间">{{ formatDate(detail.syncTime) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="同步错误">{{ detail.syncError || '—' }}</el-descriptions-item>
        <el-descriptions-item label="最近上报">{{ formatDate(detail.lastReportTime) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="锁内上报到期">{{ formatDate(detail.lastReportExpireTime) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="最近刷新">{{ formatDate(detail.lastRefreshTime) || '—' }}</el-descriptions-item>
      </el-descriptions>
      <div class="mt-12px flex flex-wrap gap-8px">
        <el-button v-hasPermi="['member:dongle:update']" size="small" @click="openBind(detail)">绑定/换绑</el-button>
        <el-button v-if="detail.ownerMemberId" v-hasPermi="['member:dongle:update']" size="small" @click="doUnbind">解绑</el-button>
        <el-button v-hasPermi="['member:dongle:grant']" size="small" type="primary" @click="openGrant">续费/设置有效期</el-button>
        <el-button v-if="detail.status === 0" v-hasPermi="['member:dongle:update']" size="small" @click="changeStatus(1)">停用</el-button>
        <el-button v-if="detail.status === 0" v-hasPermi="['member:dongle:update']" size="small" type="danger" @click="changeStatus(2)">挂失</el-button>
        <el-button v-if="detail.status !== 0" v-hasPermi="['member:dongle:update']" size="small" type="success" @click="changeStatus(0)">恢复</el-button>
        <el-button v-hasPermi="['member:dongle:update']" size="small" @click="doSync">重试同步</el-button>
      </div>
      <el-tabs class="mt-12px">
        <el-tab-pane label="授权流水">
          <el-table :data="detail.licenses || []" size="small">
            <el-table-column label="动作" prop="actionName" width="120" />
            <el-table-column label="周期" prop="periodMonths" width="70" />
            <el-table-column label="开始" prop="startTime" min-width="150" :formatter="dateFormatter" />
            <el-table-column label="结束" prop="endTime" min-width="150" :formatter="dateFormatter" />
            <el-table-column label="订单号" prop="sourceOrderNo" min-width="140" />
            <el-table-column label="同步" width="90">
              <template #default="{ row }">{{ row.syncStatus === 1 ? '已同步' : row.syncStatus === 2 ? '失败' : '待同步' }}</template>
            </el-table-column>
            <el-table-column label="退款" width="70">
              <template #default="{ row }">{{ row.refunded ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="备注" prop="remark" min-width="120" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="绑定日志">
          <el-table :data="detail.bindLogs || []" size="small">
            <el-table-column label="动作" prop="actionName" width="80" />
            <el-table-column label="原会员" prop="fromMemberId" width="100" />
            <el-table-column label="新会员" prop="toMemberId" width="100" />
            <el-table-column label="原因" prop="reason" min-width="140" />
            <el-table-column label="时间" prop="createTime" width="170" :formatter="dateFormatter" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="告警">
          <el-table :data="detail.alerts || []" size="small">
            <el-table-column label="类型" prop="alertTypeName" width="160" />
            <el-table-column label="详情" prop="detail" min-width="220" show-overflow-tooltip />
            <el-table-column label="次数" prop="occurCount" width="70" />
            <el-table-column label="最近时间" prop="lastTime" width="170" :formatter="dateFormatter" />
            <el-table-column label="状态" prop="statusName" width="80" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </template>
    <template #footer><el-button @click="detailVisible = false">关闭</el-button></template>
  </Dialog>

  <!-- 绑定 -->
  <Dialog v-model="bindVisible" title="绑定 / 换绑会员" width="480px">
    <el-form label-width="90px">
      <el-form-item label="锁号">{{ bindForm.lockNo }}</el-form-item>
      <el-form-item label="目标会员">
        <el-select v-model="bindForm.memberId" class="!w-100%" filterable remote
          :remote-method="searchMembers" :loading="memberLoading" placeholder="选择会员">
          <el-option v-for="m in memberOptions" :key="m.id"
            :label="`${m.mobile || ''} ${m.nickname || ''} (#${m.id})`" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="原因"><el-input v-model="bindForm.reason" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="bindVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitBind">确定</el-button>
    </template>
  </Dialog>

  <!-- 续费/设置有效期 -->
  <Dialog v-model="grantVisible" title="续费 / 设置有效期" width="520px">
    <el-form label-width="100px">
      <el-form-item label="方式">
        <el-select v-model="grantForm.grantMode" class="!w-200px">
          <el-option label="按周期续费" value="PERIOD" />
          <el-option label="设置起止时间" value="SET_TIME" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="grantForm.grantMode === 'PERIOD'" label="周期（月）" required>
        <el-input-number v-model="grantForm.periodMonths" :min="1" :max="120" />
      </el-form-item>
      <template v-else>
        <el-form-item label="开始时间" required>
          <el-date-picker v-model="grantForm.startTime" type="datetime" value-format="x" class="!w-100%" />
        </el-form-item>
        <el-form-item label="结束时间" required>
          <el-date-picker v-model="grantForm.expireTime" type="datetime" value-format="x" class="!w-100%" />
        </el-form-item>
      </template>
      <el-form-item label="原因" required><el-input v-model="grantForm.reason" placeholder="必填" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="grantVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitGrant">确定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import {
  DONGLE_STATUS_LABEL,
  bindDongle,
  createDongle,
  getDongle,
  getDonglePage,
  getDongleSummary,
  getMemberSimpleList,
  grantDongle,
  syncDongle,
  unbindDongle,
  updateDongleStatus,
  type DongleDetailVO,
  type DongleSummaryVO,
  type DongleVO
} from '@/api/member/dongle'
import { dateFormatter, formatDate } from '@/utils/formatTime'

defineOptions({ name: 'MemberDongle' })
const message = useMessage()

const loading = ref(false)
const list = ref<DongleVO[]>([])
const total = ref(0)
const queryFormRef = ref()
const summary = ref<DongleSummaryVO>({
  total: 0, normal: 0, disabled: 0, lost: 0, unbound: 0, unauthorized: 0,
  expiringSoon: 0, expired: 0, syncFailed: 0, pendingAlerts: 0
})
const queryParams = reactive<any>({
  pageNo: 1, pageSize: 10, lockNo: '', ownerMemberMobile: '', status: undefined,
  bound: undefined, syncStatus: undefined, expiringSoon: false, expired: false, hasAlert: false
})

const getList = async () => {
  loading.value = true
  try {
    const params = { ...queryParams }
    if (!params.expiringSoon) delete params.expiringSoon
    if (!params.expired) delete params.expired
    if (!params.hasAlert) delete params.hasAlert
    const data = await getDonglePage(params)
    list.value = data.list
    total.value = data.total
    summary.value = await getDongleSummary()
  } finally {
    loading.value = false
  }
}
const handleQuery = () => { queryParams.pageNo = 1; getList() }
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  Object.assign(queryParams, {
    pageNo: 1, lockNo: '', ownerMemberMobile: '', status: undefined, bound: undefined,
    syncStatus: undefined, expiringSoon: false, expired: false, hasAlert: false
  })
  getList()
}

// 会员选择器
const memberOptions = ref<Array<{ id: number; mobile?: string; nickname?: string }>>([])
const memberLoading = ref(false)
const searchMembers = async (keyword?: string) => {
  memberLoading.value = true
  try {
    memberOptions.value = await getMemberSimpleList(keyword)
  } finally {
    memberLoading.value = false
  }
}

// 登记
const createVisible = ref(false)
const submitting = ref(false)
const createForm = reactive<any>({
  lockNo: '', ownerMemberId: undefined, grantMode: 'NONE', periodMonths: 12,
  startTime: '', expireTime: '', remark: '', reason: ''
})
const openCreate = () => {
  Object.assign(createForm, {
    lockNo: '', ownerMemberId: undefined, grantMode: 'NONE', periodMonths: 12,
    startTime: '', expireTime: '', remark: '', reason: ''
  })
  createVisible.value = true
  searchMembers('')
}
const submitCreate = async () => {
  if (!createForm.lockNo.trim()) return message.warning('请输入锁号')
  submitting.value = true
  try {
    await createDongle({
      lockNo: createForm.lockNo,
      ownerMemberId: createForm.ownerMemberId,
      grantMode: createForm.grantMode,
      periodMonths: createForm.grantMode === 'PERIOD' ? createForm.periodMonths : undefined,
      startTime: createForm.grantMode === 'SET_TIME' && createForm.startTime ? Number(createForm.startTime) : undefined,
      expireTime: createForm.grantMode === 'SET_TIME' && createForm.expireTime ? Number(createForm.expireTime) : undefined,
      remark: createForm.remark,
      reason: createForm.reason
    })
    message.success('登记成功')
    createVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

// 详情
const detailVisible = ref(false)
const detail = ref<DongleDetailVO>()
const openDetail = async (id: number) => {
  detail.value = await getDongle(id)
  detailVisible.value = true
}
const refreshDetail = async () => {
  if (!detail.value) return
  detail.value = await getDongle(detail.value.id)
  getList()
}

// 绑定
const bindVisible = ref(false)
const bindForm = reactive<any>({ id: 0, lockNo: '', memberId: undefined, reason: '' })
const openBind = (row: DongleVO) => {
  bindForm.id = row.id
  bindForm.lockNo = row.lockNo
  bindForm.memberId = row.ownerMemberId ?? undefined
  bindForm.reason = ''
  bindVisible.value = true
  searchMembers('')
}
const submitBind = async () => {
  if (!bindForm.memberId) return message.warning('请选择会员')
  submitting.value = true
  try {
    await bindDongle({ id: bindForm.id, memberId: bindForm.memberId, reason: bindForm.reason })
    message.success('绑定成功')
    bindVisible.value = false
    await refreshDetail()
  } finally {
    submitting.value = false
  }
}
const doUnbind = async () => {
  if (!detail.value) return
  const { value } = await ElMessageBox.prompt('请输入解绑原因', '解绑会员', { inputPlaceholder: '原因' })
  await unbindDongle({ id: detail.value.id, reason: value })
  message.success('已解绑')
  await refreshDetail()
}

// 续费/设置
const grantVisible = ref(false)
const grantForm = reactive<any>({ id: 0, grantMode: 'PERIOD', periodMonths: 12, startTime: '', expireTime: '', reason: '' })
const openGrant = () => {
  if (!detail.value) return
  Object.assign(grantForm, { id: detail.value.id, grantMode: 'PERIOD', periodMonths: 12, startTime: '', expireTime: '', reason: '' })
  grantVisible.value = true
}
const submitGrant = async () => {
  if (!grantForm.reason.trim()) return message.warning('请填写原因')
  submitting.value = true
  try {
    await grantDongle({
      id: grantForm.id,
      grantMode: grantForm.grantMode,
      periodMonths: grantForm.grantMode === 'PERIOD' ? grantForm.periodMonths : undefined,
      startTime: grantForm.grantMode === 'SET_TIME' && grantForm.startTime ? Number(grantForm.startTime) : undefined,
      expireTime: grantForm.grantMode === 'SET_TIME' && grantForm.expireTime ? Number(grantForm.expireTime) : undefined,
      reason: grantForm.reason
    })
    message.success('操作成功')
    grantVisible.value = false
    await refreshDetail()
  } finally {
    submitting.value = false
  }
}

// 状态/同步
const changeStatus = async (status: number) => {
  if (!detail.value) return
  const label = status === 0 ? '恢复' : status === 1 ? '停用' : '挂失'
  const { value } = await ElMessageBox.prompt(`请输入${label}原因`, `${label}加密狗`, { inputPlaceholder: '必填' })
  await updateDongleStatus({ id: detail.value.id, status, reason: value })
  message.success('操作成功')
  await refreshDetail()
}
const doSync = async () => {
  if (!detail.value) return
  const res = await syncDongle(detail.value.id)
  if (res.syncStatus === 1) message.success('同步成功')
  else message.error(res.syncError || '同步失败')
  await refreshDetail()
}

getList()
</script>
