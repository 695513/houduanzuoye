<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="资产编号 / 名称" clearable style="width: 200px" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px">
          <el-option label="可借" value="AVAILABLE" />
          <el-option label="已借出" value="BORROWED" />
          <el-option label="维修中" value="REPAIRING" />
          <el-option label="已报废" value="SCRAPPED" />
        </el-select>
        <el-select v-model="query.categoryId" placeholder="分类" clearable style="width: 160px">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button type="primary" @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="spacer" />
        <el-button v-if="userStore.has('device:create')" type="success" @click="openCreate">新增设备</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="assetNo" label="资产编号" width="120" />
        <el-table-column prop="name" label="设备名称" min-width="140" />
        <el-table-column prop="model" label="型号" min-width="150" />
        <el-table-column prop="categoryName" label="分类" width="110" />
        <el-table-column prop="location" label="位置" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="userStore.has('borrow:create') && row.status === 'AVAILABLE'" link type="primary"
              @click="openBorrow(row)">借用</el-button>
            <el-button v-if="userStore.has('device:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="userStore.has('device:delete')" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="query.size"
        :current-page="query.page" @current-change="load" />
    </el-card>

    <el-dialog v-model="deviceDialog" :title="form.id ? '编辑设备' : '新增设备'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="资产编号"><el-input v-model="form.assetNo" /></el-form-item>
        <el-form-item label="设备名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="型号"><el-input v-model="form.model" /></el-form-item>
        <el-form-item label="存放位置"><el-input v-model="form.location" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId" placeholder="请选择">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deviceDialog = false">取消</el-button>
        <el-button type="primary" @click="saveDevice">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="borrowDialog" title="申请借用" width="440px">
      <el-form :model="borrowForm" label-width="90px">
        <el-form-item label="设备">
          <el-input :model-value="currentDevice?.name" disabled />
        </el-form-item>
        <el-form-item label="借用用途"><el-input v-model="borrowForm.purpose" type="textarea" /></el-form-item>
        <el-form-item label="借用天数"><el-input-number v-model="borrowForm.borrowDays" :min="1" :max="90" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowDialog = false">取消</el-button>
        <el-button type="primary" @click="submitBorrow">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { borrowApi, deviceApi } from '../api'
import { confirmAction } from '../utils/confirm'
import { userStore } from '../store/user'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const categories = ref([])
const deviceDialog = ref(false)
const borrowDialog = ref(false)
const currentDevice = ref(null)

const query = reactive({ page: 1, size: 10, keyword: '', status: '', categoryId: null })
const form = reactive({ id: null, assetNo: '', name: '', model: '', location: '', categoryId: null, remark: '' })
const borrowForm = reactive({ purpose: '', borrowDays: 7 })
const borrowIdempotencyKey = ref('')

const statusText = s => ({ AVAILABLE: '可借', BORROWED: '已借出', REPAIRING: '维修中', SCRAPPED: '已报废' }[s] || s)
const statusType = s => ({ AVAILABLE: 'success', BORROWED: 'warning', REPAIRING: 'danger', SCRAPPED: 'info' }[s] || 'info')

async function load(page = query.page) {
  query.page = page
  loading.value = true
  try {
    const data = await deviceApi.page({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status || undefined,
      categoryId: query.categoryId || undefined
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function reset() {
  query.keyword = ''
  query.status = ''
  query.categoryId = null
  load(1)
}

function openCreate() {
  Object.assign(form, { id: null, assetNo: '', name: '', model: '', location: '', categoryId: null, remark: '' })
  deviceDialog.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  deviceDialog.value = true
}

async function saveDevice() {
  if (!form.assetNo || !form.name || !form.categoryId) {
    ElMessage.warning('资产编号、名称、分类必填')
    return
  }
  if (form.id) {
    await deviceApi.update(form.id, form)
  } else {
    await deviceApi.create(form)
  }
  ElMessage.success('保存成功')
  deviceDialog.value = false
  load()
}

async function handleDelete(row) {
  if (!(await confirmAction(`确定删除设备「${row.name}」吗？`))) return
  await deviceApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

function openBorrow(row) {
  currentDevice.value = row
  borrowForm.purpose = ''
  borrowForm.borrowDays = 7
  borrowIdempotencyKey.value = (crypto.randomUUID && crypto.randomUUID()) || `${Date.now()}-${Math.random().toString(16).slice(2)}`
  borrowDialog.value = true
}

async function submitBorrow() {
  if (!borrowForm.purpose) {
    ElMessage.warning('请填写借用用途')
    return
  }
  await borrowApi.create({ deviceId: currentDevice.value.id, ...borrowForm }, borrowIdempotencyKey.value)
  ElMessage.success('已提交借用申请，等待审批')
  borrowDialog.value = false
  load()
}

onMounted(async () => {
  categories.value = await deviceApi.categories()
  load(1)
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.spacer {
  flex: 1;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
