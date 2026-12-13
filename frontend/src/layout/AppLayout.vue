<template>
  <el-container class="layout">
    <el-aside width="228px" class="aside">
      <div class="brand">
        <div class="logo">LAB</div>
        <div>
          <div class="brand-title">实验室设备管理</div>
          <div class="brand-sub">借用 · 维修 · 权限</div>
        </div>
      </div>
      <el-menu :default-active="$route.path" router class="menu" background-color="transparent" text-color="#c6d3e2"
        active-text-color="#ffffff">
        <el-menu-item v-for="item in visibleMenus" :key="item.path" :index="item.path">
          <span class="dot" />
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <div class="footer-line">Spring Boot 3 · Vue 3</div>
        <div class="footer-line">RBAC 权限演示系统</div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <span class="page-title">{{ $route.meta.title || '' }}</span>
          <span class="page-desc">{{ pageDesc }}</span>
        </div>
        <div class="user-box">
          <el-avatar :size="30" class="avatar">{{ (userStore.user?.realName || userStore.user?.username || '?').slice(0, 1) }}</el-avatar>
          <span class="user-name">{{ userStore.user?.realName || userStore.user?.username }}</span>
          <el-tag size="small" effect="plain">{{ (userStore.roles || []).join(' / ') }}</el-tag>
          <el-button link type="primary" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userStore } from '../store/user'

const router = useRouter()
const route = useRoute()

const menus = [
  { path: '/devices', title: '设备台账', perm: 'device:list', desc: '分类管理、可借状态、借用申请' },
  { path: '/my-borrows', title: '我的借用', perm: 'borrow:mine', desc: '我的申请进度与撤销' },
  { path: '/approvals', title: '借用审批', perm: 'borrow:list', desc: '审批、领用与归还登记' },
  { path: '/repairs', title: '维修工单', perm: 'repair:list', desc: '派单、维修与验收' },
  { path: '/my-repairs', title: '我的报修', perm: 'repair:mine', desc: '上报故障与处理进度' },
  { path: '/users', title: '用户管理', perm: 'user:list', desc: '账号状态与角色分配' },
  { path: '/roles', title: '角色权限', perm: 'role:list', desc: '角色 × 权限矩阵配置' },
  { path: '/logs', title: '操作日志', perm: 'log:list', desc: '谁在什么时候做了什么' }
]

const visibleMenus = computed(() => menus.filter(m => userStore.has(m.perm)))

const pageDesc = computed(() => {
  const hit = menus.find(m => m.path === route.path)
  return hit ? hit.desc : ''
})

async function handleLogout() {
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: linear-gradient(180deg, #1f3a5f 0%, #17293f 100%);
  display: flex;
  flex-direction: column;
  padding: 0 10px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 6px 16px;
  color: #fff;
}

.logo {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.brand-title {
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-sub {
  font-size: 11px;
  color: #9db2c9;
  margin-top: 2px;
}

.menu {
  border-right: none;
  flex: 1;
}

.menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  border-radius: 8px;
  margin: 2px 4px;
  font-size: 13.5px;
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.menu :deep(.el-menu-item.is-active) {
  background: rgba(255, 255, 255, 0.16);
  font-weight: 600;
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
  opacity: 0.55;
  margin-right: 10px;
}

.aside-footer {
  padding: 14px 8px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.footer-line {
  font-size: 11px;
  color: #7f96ae;
  line-height: 18px;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e9eef5;
  box-shadow: 0 1px 2px rgba(31, 58, 95, 0.04);
  height: 60px;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f3a5f;
}

.page-desc {
  font-size: 12px;
  color: #8b99ab;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  background: #1f3a5f;
  color: #fff;
  font-size: 13px;
}

.user-name {
  font-size: 13.5px;
  color: #2c3543;
  font-weight: 500;
}

.main {
  padding: 18px;
  overflow-y: auto;
}
</style>
