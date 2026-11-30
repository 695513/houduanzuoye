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
        <el-table-column label="应归还" width="170">
          <template #default="{ row }">
            <span :class="{ 'due-overdue': isOverdue(row) }">{{ row.dueAt || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canCancel(row)" link type="danger" @click="handleCancel(row)">撤销</el-button>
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
  RETURNED: '已归还', CANCELLED: '已撤销', OVERDUE: '已逾期'
}[s] || s)

const statusType = s => ({
  PENDING: 'warning', APPROVED: 'primary', REJECTED: 'danger', BORROWED: 'warning',
  RETURNED: 'success', CANCELLED: 'info', OVERDUE: 'danger'
}[s] || 'info')

const canCancel = row => ['PENDING', 'APPROVED'].includes(row.status)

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

:deep(.overdue-row) {
  background-color: #fef0f0;
}
</style>
