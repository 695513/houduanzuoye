<template>
  <div class="login-page">
    <el-card class="login-card">
      <div class="title">实验室设备借用与维修</div>
      <div class="subtitle">后端期末项目 · RBAC 权限演示</div>

      <el-form :model="form" label-position="top" @submit.prevent="handleLogin">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" clearable />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password
            @keyup.enter="handleLogin" />
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>

      <div class="hint">
        <div class="hint-title">演示账号</div>
        <div v-for="acc in accounts" :key="acc.username" class="hint-row" @click="fill(acc)">
          <span class="role">{{ acc.role }}</span>
          <span class="cred">{{ acc.username }} / {{ acc.password }}</span>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userStore } from '../store/user'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const accounts = [
  { role: '超级管理员', username: 'admin', password: 'Admin@123' },
  { role: '实验室管理员', username: 'labadmin', password: 'Lab@123' },
  { role: '维修员', username: 'repairer', password: 'Rep@123' },
  { role: '学生 A', username: 'student', password: 'Stu@123' },
  { role: '学生 B', username: 'student2', password: 'Stu@123' }
]

function fill(acc) {
  form.username = acc.username
  form.password = acc.password
}

async function handleLogin() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await userStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/devices')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f3a5f 0%, #2f5d8a 100%);
}

.login-card {
  width: 380px;
  padding: 8px 12px 16px;
}

.title {
  font-size: 20px;
  font-weight: 600;
  color: #1f3a5f;
  text-align: center;
}

.subtitle {
  font-size: 12px;
  color: #8896a6;
  text-align: center;
  margin: 6px 0 20px;
}

.submit {
  width: 100%;
}

.hint {
  margin-top: 20px;
  border-top: 1px dashed #e0e5ec;
  padding-top: 12px;
}

.hint-title {
  font-size: 12px;
  color: #8896a6;
  margin-bottom: 6px;
}

.hint-row {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #556;
  padding: 3px 4px;
  border-radius: 4px;
  cursor: pointer;
}

.hint-row:hover {
  background: #f2f6fb;
}

.role {
  color: #1f3a5f;
}
</style>
