<template>
  <div class="login-page">
    <div class="panel">
      <div class="panel-badge">后端期末项目</div>
      <h1 class="panel-title">实验室设备<br />借用与维修管理系统</h1>
      <p class="panel-sub">借用申请 · 审批流转 · 维修派单 · RBAC 权限</p>

      <ul class="features">
        <li><span class="idx">01</span>JWT 鉴权，退出后旧 Token 立即失效</li>
        <li><span class="idx">02</span>接口级权限校验，无权限统一 403</li>
        <li><span class="idx">03</span>两套状态机，非法跳转由后端拒绝</li>
        <li><span class="idx">04</span>服务端分页与组合筛选</li>
      </ul>

      <div class="panel-foot">Spring Boot 3.5 · Spring Security · MyBatis-Plus · MySQL 8 · Vue 3</div>
    </div>

    <div class="form-side">
      <el-card class="login-card" shadow="never">
        <div class="title">登录</div>
        <div class="subtitle">请使用下方演示账号登录</div>

        <el-form :model="form" label-position="top" @submit.prevent="handleLogin">
          <el-form-item label="用户名">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" clearable />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password
              @keyup.enter="handleLogin" />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="handleLogin">
            登录系统
          </el-button>
        </el-form>

        <div class="accounts">
          <div class="accounts-title">演示账号（点击自动填充）</div>
          <div v-for="acc in accounts" :key="acc.username" class="account-row" @click="fill(acc)">
            <span class="role">{{ acc.role }}</span>
            <span class="cred">{{ acc.username }} / {{ acc.password }}</span>
          </div>
        </div>
      </el-card>
    </div>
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
  min-height: 100vh;
  display: flex;
  background: #f4f6fa;
}

/* 左侧品牌区 */
.panel {
  flex: 0 0 46%;
  padding: 64px 56px;
  background: linear-gradient(150deg, #1f3a5f 0%, #24486f 55%, #16304d 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.panel::after {
  content: "";
  position: absolute;
  right: -120px;
  bottom: -140px;
  width: 360px;
  height: 360px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.05);
}

.panel::before {
  content: "";
  position: absolute;
  left: -80px;
  top: -90px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.04);
}

.panel-badge {
  display: inline-block;
  align-self: flex-start;
  padding: 4px 10px;
  font-size: 12px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.16);
  letter-spacing: 0.5px;
}

.panel-title {
  margin: 26px 0 12px;
  font-size: 30px;
  line-height: 1.4;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.panel-sub {
  margin: 0;
  font-size: 13px;
  color: #b9cbe0;
  letter-spacing: 1px;
}

.features {
  list-style: none;
  padding: 0;
  margin: 38px 0 0;
  display: grid;
  gap: 14px;
}

.features li {
  font-size: 13.5px;
  color: #dce7f3;
  display: flex;
  align-items: center;
}

.idx {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  margin-right: 12px;
  border-radius: 6px;
  font-size: 11px;
  color: #9fb6cf;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.panel-foot {
  margin-top: auto;
  font-size: 11.5px;
  color: #7f9ab5;
  letter-spacing: 0.4px;
}

/* 右侧表单区 */
.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.login-card {
  width: 360px;
  padding: 6px 10px 12px;
  border-radius: 14px;
}

.title {
  font-size: 21px;
  font-weight: 700;
  color: #1f3a5f;
}

.subtitle {
  font-size: 12.5px;
  color: #8b99ab;
  margin: 6px 0 18px;
}

.submit {
  width: 100%;
  margin-top: 4px;
  height: 42px;
  font-size: 14.5px;
  letter-spacing: 2px;
}

.accounts {
  margin-top: 20px;
  border-top: 1px dashed #e4eaf2;
  padding-top: 12px;
}

.accounts-title {
  font-size: 11.5px;
  color: #9aa7b8;
  margin-bottom: 6px;
}

.account-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #556;
  padding: 5px 6px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s ease;
}

.account-row:hover {
  background: #f2f6fb;
}

.role {
  color: #1f3a5f;
  font-weight: 500;
}

.cred {
  color: #7b8798;
  font-family: Consolas, monospace;
  font-size: 11.5px;
}

@media (max-width: 900px) {
  .panel {
    display: none;
  }
}
</style>
