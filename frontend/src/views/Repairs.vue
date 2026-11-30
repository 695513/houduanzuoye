<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="状态筛选" clearable style="width: 150px" @change="load(1)">
          <el-option label="待派单" value="REPORTED" />
          <el-option label="维修中" value="ASSIGNED" />
          <el-option label="待验收" value="FIXED" />
          <el-option label="已关闭" value="CLOSED" />
        </el-select>
        <el-checkbox v-model="onlyMine" @change="load(1)">只看派给我的</el-checkbox>
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="ticketNo" label="工单号" width="180" />
        <el-table-column prop="deviceName" label="设备" min-width="130" />
        <el-table-column prop="reporterName" label="报修人" width="90" />
        <el-table-column prop="faultDesc" label="故障描述" min-width="160" />
        <el-table-column prop="assigneeName" label="维修员" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'REPORTED' && userStore.has('repair:assign')" link type="primary"
              @click="openAssign(row)">派单</el-button>
            <el-button v-if="row.status === 'ASSIGNED' && userStore.has('repair:complete')" link type="success"
              @click="openComplete(row)">完成维修</el-button>
            <el-button v-if="row.status === 'FIXED' && userStore.has('repair:close')" link type="warning"
              @click="handleClose(row)">验收关闭</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="size"
        :current-page="page" @current-change="load" />
    </el-card>

    <el-dialog v-model="assignDialog" title="派单给维修员" width="420px">
      <el-select v-model="assigneeId" placeholder="选择维修员" style="width: 100%">
        <el-option v-for="u in repairers" :key="u.id" :label="u.realName || u.username" :value="u.id" />
      </el-select>
      <template #footer>
        <el-button @click="assignDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAssign">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="completeDialog" title="填写维修结果" width="440px">
      <el-input v-model="repairResult" type="textarea" :rows="3" placeholder="例如：更换电源保险丝，已恢复正常" />
      <template #footer>
        <el-button @click="completeDialog = false">取消</el-button>
        <el-button type="primary" @click="submitComplete">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { repairApi, systemApi } from '../api'
import { confirmAction } from '../utils/confirm'
import { userStore } from '../store/user'

const rows = ref([])
const repairers = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const status = ref('')
const onlyMine = ref(false)
const assignDialog = ref(false)
const completeDialog = ref(false)
const assigneeId = ref(null)
const repairResult = ref('')
const currentRow = ref(null)

const statusText = s => ({ REPORTED: '待派单', ASSIGNED: '维修中', FIXED: '待验收', CLOSED: '已关闭', CANCELLED: '已取消' }[s] || s)
const statusType = s => ({ REPORTED: 'warning', ASSIGNED: 'primary', FIXED: 'success', CLOSED: 'info', CANCELLED: 'info' }[s] || 'info')

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await repairApi.pageAll({
      page: page.value, size,
      status: status.value || undefined,
      onlyMine: onlyMine.value
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function openAssign(row) {
  currentRow.value = row
  assigneeId.value = null
  repairers.value = await systemApi.repairers()
  assignDialog.value = true
}

async function submitAssign() {
  if (!assigneeId.value) {
    ElMessage.warning('请选择维修员')
    return
  }
  await repairApi.assign(currentRow.value.id, assigneeId.value)
  ElMessage.success('已派单')
  assignDialog.value = false
  load()
}

function openComplete(row) {
  currentRow.value = row
  repairResult.value = ''
  completeDialog.value = true
}

async function submitComplete() {
  if (!repairResult.value) {
    ElMessage.warning('请填写维修结果')
    return
  }
  await repairApi.complete(currentRow.value.id, repairResult.value)
  ElMessage.success('已提交，等待验收')
  completeDialog.value = false
  load()
}

async function handleClose(row) {
  if (!(await confirmAction('确认维修结果并关闭工单？设备将恢复为可借', '验收'))) return
  await repairApi.close(row.id)
  ElMessage.success('已验收关闭')
  load()
}

onMounted(() => load(1))
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
