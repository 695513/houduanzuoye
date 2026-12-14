<template>
  <div>
    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" border stripe :row-class-name="rowClass">
        <el-table-column prop="orderNo" label="单号" width="180" />
        <el-table-column prop="deviceName" label="设备" min-width="140" />
        <el-table-column prop="assetNo" label="资产编号" width="110" />
        <el-table-column prop="purpose" label="用途" min-width="150" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="应归还" width="190">
          <template #default="{ row }">
            <span :class="{ 'due-overdue': isOverdue(row) }">{{ row.dueAt || '-' }}</span>
            <el-tag v-if="row.renewCount > 0" size="small" type="info" class="renew-tag">
              已续借 {{ row.renewCount }} 次
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canRenew(row)" link type="primary" @click="handleRenew(row)">续借</el-button>
            <el-button v-if="canApplyReturn(row)" link type="warning" @click="handleApplyReturn(row)">申请归还</el-button>
            <el-button v-if="canCancel(row)" link type="danger" @click="handleCancel(row)">撤销</el-button>
            <span v-if="row.status === 'RETURNING'" class="returning-hint">待管理员验收</span>
            <span v-else-if="isOverdue(row)" class="overdue-hint">已逾期，请尽快归还</span>
          </template>
        </el-table-column>
        <template #empty>暂无借用记录，去「设备借用」挑一台吧</template>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="size"
        :current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { borrowApi } from '../api'
import { confirmAction } from '../utils/confirm'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

const statusText = s => ({
  PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回', BORROWED: '已借出',
  RETURNING: '待验收', RETURNED: '已归还', CANCELLED: '已撤销', OVERDUE: '已逾期'
}[s] || s)

const statusType = s => ({
  PENDING: 'warning', APPROVED: 'primary', REJECTED: 'danger', BORROWED: 'warning',
  RETURNING: 'primary', RETURNED: 'success', CANCELLED: 'info', OVERDUE: 'danger'
}[s] || 'info')

const canCancel = row => ['PENDING', 'APPROVED'].includes(row.status)

// 借出中与逾期都能由学生自己发起归还，提交后进入"待验收"
const canApplyReturn = row => ['BORROWED', 'OVERDUE'].includes(row.status)

// 已借出、未逾期、且没有用满续借次数时才能续借
const MAX_RENEW = 2
const canRenew = row => row.status === 'BORROWED' && (row.renewCount || 0) < MAX_RENEW && !isOverdue(row)

// 后端统一输出 yyyy-MM-dd HH:mm:ss；把 '-' 换成 '/' 是为了 Safari 等浏览器能解析
const parseTime = value => {
  if (!value) return null
  const parsed = new Date(String(value).trim().replace('T', ' ').replace(/-/g, '/'))
  return Number.isNaN(parsed.getTime()) ? null : parsed
}

// 已逾期（后端已标记）或者虽然还没被定时任务标记、但应归还时间已经过了
const ACTIVE_STATUSES = ['PENDING', 'APPROVED', 'BORROWED', 'OVERDUE']
const isOverdue = row => {
  if (row.status === 'OVERDUE') return true
  if (!ACTIVE_STATUSES.includes(row.status)) return false
  const due = parseTime(row.dueAt)
  return due !== null && due < new Date()
}

const rowClass = ({ row }) => (isOverdue(row) ? 'overdue-row' : '')

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await borrowApi.mine({ page: page.value, size })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function handleCancel(row) {
  if (!(await confirmAction(`确定撤销单号 ${row.orderNo} 吗？`))) return
  await borrowApi.cancel(row.id)
  ElMessage.success('已撤销')
  load()
}

async function handleRenew(row) {
  const left = MAX_RENEW - (row.renewCount || 0)
  if (!(await confirmAction(`确定续借单号 ${row.orderNo} 吗？续借后应归还时间顺延 7 天，本单还可续借 ${left} 次。`))) return
  const updated = await borrowApi.renew(row.id)
  ElMessage.success(`续借成功，新的应归还时间：${updated.dueAt}`)
  load()
}

// 学生主动发起归还：提交后设备使用权结束，但要等管理员验收才算真正归还
async function handleApplyReturn(row) {
  const ok = await confirmAction(
    `确认归还「${row.deviceName}」吗？提交后由管理员验收，验收通过设备才会回到可借。`
  )
  if (!ok) return
  await borrowApi.applyReturn(row.id)
  ElMessage.success('已提交归还申请，等待管理员验收')
  load()
}

onMounted(() => load(1))
</script>

<style scoped>
.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.due-overdue {
  color: #f56c6c;
  font-weight: 600;
}

.overdue-hint {
  color: #f56c6c;
  font-size: 12px;
}

.returning-hint {
  color: #409eff;
  font-size: 12px;
}

.renew-tag {
  margin-left: 8px;
}

:deep(.overdue-row) {
  background-color: #fef0f0;
}
</style>
