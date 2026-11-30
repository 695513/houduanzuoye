<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="success" @click="openCreate">提交报修</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="ticketNo" label="工单号" width="180" />
        <el-table-column prop="deviceName" label="设备" min-width="140" />
        <el-table-column prop="faultDesc" label="故障描述" min-width="180" />
        <el-table-column prop="assigneeName" label="维修员" width="100" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="repairResult" label="维修结果" min-width="160" />
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="size"
        :current-page="page" @current-change="load" />
    </el-card>

    <el-dialog v-model="dialog" title="提交报修" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="设备">
          <el-select v-model="form.deviceId" placeholder="请选择设备" filterable style="width: 100%">
            <el-option v-for="d in devices" :key="d.id" :label="`${d.assetNo} ${d.name}`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input v-model="form.faultDesc" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { deviceApi, repairApi } from '../api'

const rows = ref([])
const devices = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const dialog = ref(false)
const form = reactive({ deviceId: null, faultDesc: '' })

const statusText = s => ({ REPORTED: '待派单', ASSIGNED: '维修中', FIXED: '待验收', CLOSED: '已关闭', CANCELLED: '已取消' }[s] || s)
const statusType = s => ({ REPORTED: 'warning', ASSIGNED: 'primary', FIXED: 'success', CLOSED: 'info', CANCELLED: 'info' }[s] || 'info')

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await repairApi.mine({ page: page.value, size })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  form.deviceId = null
  form.faultDesc = ''
  const data = await deviceApi.page({ page: 1, size: 100 })
  devices.value = data.records
  dialog.value = true
}

async function submit() {
  if (!form.deviceId || !form.faultDesc) {
    ElMessage.warning('请选择设备并填写故障描述')
    return
  }
  await repairApi.create(form)
  ElMessage.success('报修已提交')
  dialog.value = false
  load(1)
}

onMounted(() => load(1))
</script>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
