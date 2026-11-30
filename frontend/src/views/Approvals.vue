<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="状态筛选" clearable style="width: 150px" @change="load(1)">
          <el-option label="待审批" value="PENDING" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已借出" value="BORROWED" />
          <el-option label="已归还" value="RETURNED" />
          <el-option label="已驳回" value="REJECTED" />
          <el-option label="已撤销" value="CANCELLED" />
        </el-select>
        <el-input v-model="keyword" placeholder="单号 / 用途" clearable style="width: 200px" />
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="orderNo" label="单号" width="180" />
        <el-table-column prop="deviceName" label="设备" min-width="130" />
        <el-table-column prop="userName" label="申请人" width="100" />
        <el-table-column prop="purpose" label="用途" min-width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING' && userStore.has('borrow:approve')" link type="success"
              @click="handleApprove(row)">通过</el-button>
            <el-button v-if="row.status === 'PENDING' && userStore.has('borrow:reject')" link type="danger"
              @click="handleReject(row)">驳回</el-button>
            <el-button v-if="row.status === 'APPROVED' && userStore.has('borrow:approve')" link type="primary"
              @click="handlePickup(row)">确认领用</el-button>
            <el-button v-if="row.status === 'BORROWED' && userStore.has('borrow:return')" link type="warning"
              @click="handleReturn(row)">确认归还</el-button>
          </template>
        </el-table-column>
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
import { confirmAction, promptAction } from '../utils/confirm'
import { userStore } from '../store/user'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const status = ref('')
const keyword = ref('')

const statusText = s => ({
  PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回', BORROWED: '已借出',
  RETURNED: '已归还', CANCELLED: '已撤销', OVERDUE: '已逾期'
}[s] || s)

const statusType = s => ({
  PENDING: 'warning', APPROVED: 'primary', REJECTED: 'danger', BORROWED: 'warning',
  RETURNED: 'success', CANCELLED: 'info', OVERDUE: 'danger'
}[s] || 'info')

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await borrowApi.pageAll({
      page: page.value, size,
      status: status.value || undefined,
      keyword: keyword.value || undefined
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function handleApprove(row) {
  await borrowApi.approve(row.id)
  ElMessage.success('已通过')
  load()
}

async function handleReject(row) {
  const reason = await promptAction('请输入驳回原因', '驳回申请', {
    inputValidator: v => (v ? true : '原因不能为空')
  })
  if (reason === null) return
  await borrowApi.reject(row.id, reason)
  ElMessage.success('已驳回')
  load()
}

async function handlePickup(row) {
  await borrowApi.pickup(row.id)
  ElMessage.success('已确认领用')
  load()
}

async function handleReturn(row) {
  if (!(await confirmAction('确认设备已归还？'))) return
  await borrowApi.giveBack(row.id)
  ElMessage.success('已归还')
  load()
}

onMounted(() => load(1))
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
