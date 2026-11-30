<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <div class="brand-title">实验室设备管理</div>
        <div class="brand-sub">借用 · 维修 · 权限</div>
      </div>
      <el-menu :default-active="$route.path" router class="menu" background-color="#1f3a5f" text-color="#cfd8e3"
        active-text-color="#ffffff">
        <el-menu-item v-for="item in visibleMenus" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="page-title">{{ $route.meta.title || '' }}</div>
        <div class="user-box">
          <span class="user-name">{{ userStore.user?.realName || userStore.user?.username }}</span>
          <el-tag size="small" type="info">{{ (userStore.roles || []).join(' / ') }}</el-tag>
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
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userStore } from '../store/user'

const router = useRouter()

const menus = [
  { path: '/devices', title: '设备台账', perm: 'device:list' },
  { path: '/my-borrows', title: '我的借用', perm: 'borrow:mine' },
  { path: '/approvals', title: '借用审批', perm: 'borrow:list' },
  { path: '/repairs', title: '维修工单', perm: 'repair:list' },
  { path: '/my-repairs', title: '我的报修', perm: 'repair:mine' },
  { path: '/users', title: '用户管理', perm: 'user:list' },
  { path: '/roles', title: '角色权限', perm: 'role:list' }
]

const visibleMenus = computed(() => menus.filter(m => userStore.has(m.perm)))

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
  background: #1f3a5f;
}

.brand {
  padding: 20px 16px 12px;
  color: #fff;
}

.brand-title {
  font-size: 17px;
  font-weight: 600;
}

.brand-sub {
  font-size: 12px;
  color: #9fb3c8;
  margin-top: 4px;
}

.menu {
  border-right: none;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e6e9ef;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f3a5f;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-name {
  font-size: 14px;
  color: #333;
}

.main {
  padding: 16px;
}
</style>
