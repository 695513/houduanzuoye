<template>
  <div>
    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="roleCode" label="角色编码" width="160" />
        <el-table-column prop="roleName" label="角色名称" width="140" />
        <el-table-column prop="description" label="说明" min-width="220" />
        <el-table-column prop="userCount" label="用户数" width="90" />
        <el-table-column label="权限数" width="90">
          <template #default="{ row }">{{ row.permissionIds.length }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button v-if="userStore.has('role:assign-perm')" link type="primary" @click="openPerms(row)">
              分配权限
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" :title="`分配权限 - ${currentRole?.roleName || ''}`" width="620px">
      <el-checkbox-group v-model="selected">
        <div v-for="group in grouped" :key="group.name" class="group">
          <div class="group-title">{{ group.name }}</div>
          <el-checkbox v-for="p in group.items" :key="p.id" :label="p.id" :value="p.id" class="perm-item">
            {{ p.permName }}（{{ p.permCode }}）
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存（立即生效）</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { systemApi } from '../api'
import { userStore } from '../store/user'

const rows = ref([])
const permissions = ref([])
const loading = ref(false)
const dialog = ref(false)
const selected = ref([])
const currentRole = ref(null)

const grouped = computed(() => {
  const map = {}
  permissions.value.forEach(p => {
    const name = p.permCode.split(':')[0]
    if (!map[name]) map[name] = { name, items: [] }
    map[name].items.push(p)
  })
  return Object.values(map)
})

async function load() {
  loading.value = true
  try {
    rows.value = await systemApi.roles()
    permissions.value = await systemApi.permissions()
  } finally {
    loading.value = false
  }
}

function openPerms(row) {
  currentRole.value = row
  selected.value = [...row.permissionIds]
  dialog.value = true
}

async function save() {
  await systemApi.assignPermissions(currentRole.value.id, selected.value)
  ElMessage.success('权限已更新，下一次请求立即生效')
  dialog.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.group {
  margin-bottom: 12px;
}

.group-title {
  font-size: 13px;
  font-weight: 600;
  color: #1f3a5f;
  margin-bottom: 6px;
}

.perm-item {
  width: 270px;
}
</style>
