<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-input v-model="query.action" placeholder="动作码，如 BORROW_APPROVE" clearable style="width: 220px"
          @keyup.enter="search(1)" />
        <el-input v-model="query.username" placeholder="操作人用户名" clearable style="width: 170px"
          @keyup.enter="search(1)" />
        <el-date-picker v-model="range" type="datetimerange" start-placeholder="开始时间" end-placeholder="结束时间"
          format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" style="width: 380px" />
        <el-button type="primary" @click="search(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ row.createdAt }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="110" />
        <el-table-column label="动作" width="180">
          <template #default="{ row }">
            <el-tag :type="tagType(row.action)" size="small">{{ actionText(row.action) }}</el-tag>
            <div class="code">{{ row.action }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="targetType" label="对象" width="130" />
        <el-table-column label="对象 ID" width="90">
          <template #default="{ row }">{{ row.targetId ?? '-' }}</template>
        </el-table-column>
        <el-table-column prop="detail" label="说明" min-width="180" />
        <el-table-column prop="ip" label="IP" width="120" />
        <template #empty>暂无操作日志</template>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="size"
        :current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { systemApi } from '../api'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const range = ref(null)
const query = reactive({ action: '', username: '' })

const actionMap = {
  BORROW_CREATE: '提交借用', BORROW_APPROVE: '审批通过', BORROW_REJECT: '驳回借用',
  BORROW_PICKUP: '确认领用', BORROW_RETURN: '确认归还', BORROW_RENEW: '借用续借',
  BORROW_CANCEL: '撤销借用',
  REPAIR_CREATE: '提交报修', REPAIR_ASSIGN: '维修派单', REPAIR_COMPLETE: '完成维修',
  REPAIR_CLOSE: '验收关闭',
  DEVICE_CREATE: '新增设备', DEVICE_UPDATE: '修改设备', DEVICE_DELETE: '删除设备',
  CATEGORY_CREATE: '新增分类', CATEGORY_UPDATE: '修改分类', CATEGORY_DELETE: '删除分类',
  USER_CREATE: '新增用户', USER_UPDATE: '修改用户', USER_DELETE: '删除用户',
  USER_STATUS: '禁用/启用', USER_ASSIGN_ROLE: '调整角色',
  ROLE_CREATE: '新增角色', ROLE_UPDATE: '修改角色', ROLE_DELETE: '删除角色',
  ROLE_ASSIGN_PERM: '调整权限'
}

const actionText = code => actionMap[code] || code

const tagType = code => {
  if (!code) return 'info'
  if (code.startsWith('BORROW')) return 'primary'
  if (code.startsWith('REPAIR')) return 'warning'
  if (code.startsWith('DEVICE') || code.startsWith('CATEGORY')) return 'success'
  if (code.startsWith('USER') || code.startsWith('ROLE')) return 'danger'
  return 'info'
}

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await systemApi.logs({
      page: page.value,
      size,
      action: query.action || undefined,
      username: query.username || undefined,
      start: range.value?.[0],
      end: range.value?.[1]
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search(p) {
  load(p)
}

function reset() {
  query.action = ''
  query.username = ''
  range.value = null
  load(1)
}

onMounted(() => load(1))
</script>

<style scoped>
.filters {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.code {
  font-size: 11px;
  color: #9aa7b8;
  margin-top: 2px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
