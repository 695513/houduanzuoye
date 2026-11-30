<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="用户名 / 姓名 / 邮箱" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="状态" clearable style="width: 130px">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="角色" min-width="150">
          <template #default="{ row }">
            <el-tag v-for="r in row.roles" :key="r" size="small" style="margin-right: 4px">{{ r }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" :disabled="!userStore.has('user:status')"
              @change="v => toggleStatus(row, v)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button v-if="userStore.has('user:assign-role')" link type="primary" @click="openRoles(row)">
              分配角色
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="size"
        :current-page="page" @current-change="load" />
    </el-card>

    <el-dialog v-model="dialog" title="分配角色" width="420px">
      <el-checkbox-group v-model="selectedRoleIds">
        <el-checkbox v-for="r in roles" :key="r.id" :label="r.id" :value="r.id">
          {{ r.roleName }}（{{ r.roleCode }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="saveRoles">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { systemApi } from '../api'
import { confirmAction } from '../utils/confirm'
import { userStore } from '../store/user'

const rows = ref([])
const roles = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const keyword = ref('')
const status = ref('')
const dialog = ref(false)
const selectedRoleIds = ref([])
const currentUser = ref(null)

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const data = await systemApi.users({
      page: page.value, size,
      keyword: keyword.value || undefined,
      status: status.value === '' ? undefined : status.value
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row, enabled) {
  const action = enabled ? '启用' : '禁用'
  if (!(await confirmAction(`确定${action}用户「${row.username}」吗？`))) return
  await systemApi.updateStatus(row.id, enabled ? 1 : 0)
  ElMessage.success(`已${action}`)
  load()
}

async function openRoles(row) {
  currentUser.value = row
  roles.value = await systemApi.roles()
  selectedRoleIds.value = roles.value.filter(r => (row.roles || []).includes(r.roleCode)).map(r => r.id)
  dialog.value = true
}

async function saveRoles() {
  if (!selectedRoleIds.value.length) {
    ElMessage.warning('至少要选择一个角色')
    return
  }
  await systemApi.assignRoles(currentUser.value.id, selectedRoleIds.value)
  ElMessage.success('已保存，该用户需要重新登录')
  dialog.value = false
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
