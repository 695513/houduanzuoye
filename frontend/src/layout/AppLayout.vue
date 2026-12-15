<template>
  <div class="shell">
    <!-- ambient background -->
    <div class="bg-orbs" aria-hidden="true">
      <i class="orb orb-1" />
      <i class="orb orb-2" />
      <i class="orb orb-3" />
      <i class="grid" />
    </div>

    <!-- sidebar -->
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-logo">L<span>.</span></div>
        <div class="brand-text">
          <strong>实验室设备管理</strong>
          <small>借用 · 维修 · 权限</small>
        </div>
      </div>

      <nav class="nav">
        <router-link
          v-for="m in visibleMenus"
          :key="m.path"
          :to="m.path"
          class="nav-item"
          :class="{ active: $route.path === m.path }"
        >
          <span class="nav-icon">
            <el-icon :size="17"><component :is="m.icon" /></el-icon>
          </span>
          <span class="nav-text">{{ m.title }}</span>
          <el-icon class="nav-arrow" :size="13"><ArrowRight /></el-icon>
        </router-link>
      </nav>

      <div class="side-foot">
        <div class="status"><span class="pulse" />系统运行中</div>
        <div class="stack">Spring Boot 3 · Vue 3<br />RBAC 权限演示系统</div>
      </div>
    </aside>

    <!-- body -->
    <div class="body">
      <header class="topbar">
        <div class="page-head">
          <div class="crumb">WORKSPACE <span>/</span> {{ currentTitle }}</div>
          <h1>{{ currentTitle }}</h1>
          <p>{{ currentDesc }}</p>
        </div>

        <div class="top-right">
          <div class="clock" aria-hidden="true">
            <span class="clock-day">{{ clockDate }}</span>
            <span class="clock-time">{{ clockTime }}</span>
          </div>
          <div class="user-chip">
            <span class="avatar">{{ avatarChar }}</span>
            <div class="user-meta">
              <span class="user-name">{{ displayName }}</span>
              <span class="role-pill">{{ roleText }}</span>
            </div>
            <button class="logout-btn" title="退出登录" @click="handleLogout">
              <el-icon :size="15"><SwitchButton /></el-icon>
            </button>
          </div>
        </div>
      </header>

      <main class="main" @mousemove="onMove">
        <div class="spotlight" aria-hidden="true" />
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" :key="$route.path" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Checked,
  Document,
  Lock,
  Monitor,
  SwitchButton,
  Tickets,
  Tools,
  User,
  Warning
} from '@element-plus/icons-vue'
import { userStore } from '../store/user'

const route = useRoute()
const router = useRouter()

const menus = [
  { path: '/devices', title: '设备台账', perm: 'device:list', icon: Monitor, desc: '分类管理、可借状态、借用申请' },
  { path: '/my-borrows', title: '我的借用', perm: 'borrow:mine', icon: Tickets, desc: '我的申请进度与撤销' },
  { path: '/approvals', title: '借用审批', perm: 'borrow:list', icon: Checked, desc: '审批、领用与归还登记' },
  { path: '/repairs', title: '维修工单', perm: 'repair:list', icon: Tools, desc: '派单、维修与验收' },
  { path: '/my-repairs', title: '我的报修', perm: 'repair:mine', icon: Warning, desc: '上报故障与处理进度' },
  { path: '/users', title: '用户管理', perm: 'user:list', icon: User, desc: '账号状态与角色分配' },
  { path: '/roles', title: '角色权限', perm: 'role:list', icon: Lock, desc: '角色 × 权限矩阵配置' },
  { path: '/logs', title: '操作日志', perm: 'log:list', icon: Document, desc: '谁在什么时候做了什么' }
]

const visibleMenus = computed(() => menus.filter(m => userStore.has(m.perm)))

const currentMenu = computed(() => menus.find(m => m.path === route.path))
const currentTitle = computed(() => route.meta.title || currentMenu.value?.title || '')
const currentDesc = computed(() => currentMenu.value?.desc || '')

const displayName = computed(() => userStore.user?.realName || userStore.user?.username || '未登录')
const avatarChar = computed(() => (userStore.user?.realName || userStore.user?.username || '?').slice(0, 1))
const roleText = computed(() => (userStore.roles || []).join(' / ') || '—')

// live clock
const now = ref(new Date())
let clockTimer = null
const clockDate = computed(() =>
  now.value.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })
)
const clockTime = computed(() =>
  now.value.toLocaleTimeString('zh-CN', { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' })
)

onMounted(() => {
  clockTimer = setInterval(() => {
    now.value = new Date()
  }, 1000)
})
onBeforeUnmount(() => {
  if (clockTimer) clearInterval(clockTimer)
})

// cursor spotlight
let rafId = 0
function onMove(e) {
  if (rafId) return
  rafId = requestAnimationFrame(() => {
    rafId = 0
    const el = e.currentTarget
    const r = el.getBoundingClientRect()
    el.style.setProperty('--mx', `${e.clientX - r.left}px`)
    el.style.setProperty('--my', `${e.clientY - r.top}px`)
  })
}

async function handleLogout() {
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.shell {
  position: relative;
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* ---------- ambient orbs ---------- */
.bg-orbs {
  position: fixed;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
}
.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.5;
}
.orb-1 {
  width: 520px;
  height: 520px;
  left: -140px;
  top: -160px;
  background: radial-gradient(circle, #4f46e5, transparent 65%);
  animation: drift1 18s ease-in-out infinite alternate;
}
.orb-2 {
  width: 460px;
  height: 460px;
  right: -120px;
  top: 6%;
  background: radial-gradient(circle, #06b6d4, transparent 65%);
  opacity: 0.32;
  animation: drift2 22s ease-in-out infinite alternate;
}
.orb-3 {
  width: 420px;
  height: 420px;
  left: 34%;
  bottom: -200px;
  background: radial-gradient(circle, #a855f7, transparent 65%);
  opacity: 0.28;
  animation: drift3 26s ease-in-out infinite alternate;
}
.grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(15, 23, 42, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 23, 42, 0.045) 1px, transparent 1px);
  background-size: 44px 44px;
  -webkit-mask-image: radial-gradient(ellipse 85% 62% at 50% 0%, #000 30%, transparent 78%);
  mask-image: radial-gradient(ellipse 85% 62% at 50% 0%, #000 30%, transparent 78%);
}

/* ---------- sidebar ---------- */
.sidebar {
  position: relative;
  z-index: 2;
  flex: 0 0 232px;
  width: 232px;
  display: flex;
  flex-direction: column;
  margin: 14px 0 14px 14px;
  padding: 22px 12px 16px;
  border-radius: 26px;
  background: linear-gradient(170deg, rgba(15, 23, 42, 0.95), rgba(17, 24, 39, 0.97) 45%, rgba(30, 27, 75, 0.95));
  border: 1px solid rgba(255, 255, 255, 0.08);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08), 0 30px 60px -30px rgba(15, 23, 42, 0.65);
  overflow: hidden;
}
.sidebar::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(420px 200px at 0% 0%, rgba(99, 102, 241, 0.35), transparent 70%),
    radial-gradient(300px 260px at 100% 100%, rgba(6, 182, 212, 0.18), transparent 70%);
}

.brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 10px 20px;
}
.brand-logo {
  flex: 0 0 40px;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 19px;
  color: #fff;
  background: var(--grad);
  box-shadow: 0 10px 22px -6px rgba(79, 70, 229, 0.75);
}
.brand-logo span {
  color: #a5f3fc;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  min-width: 0;
}
.brand-text strong {
  color: #fff;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 0.01em;
  white-space: nowrap;
}
.brand-text small {
  color: #8b96ad;
  font-size: 11px;
  letter-spacing: 0.08em;
}

.nav {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 2px;
  overflow-y: auto;
  padding-right: 2px;
}
.nav::-webkit-scrollbar {
  width: 0;
}
.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 10px;
  border-radius: 12px;
  color: #a8b3c7;
  font-size: 14px;
  text-decoration: none;
  transition: color 0.22s ease, background 0.22s ease, transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
}
.nav-item:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
  transform: translateX(2px);
}
.nav-item.active {
  color: #fff;
  background: linear-gradient(120deg, rgba(79, 70, 229, 0.95), rgba(124, 58, 237, 0.86) 60%, rgba(6, 182, 212, 0.78));
  box-shadow: 0 10px 22px -10px rgba(79, 70, 229, 0.85), inset 0 1px 0 rgba(255, 255, 255, 0.22);
}
.nav-item.active::before {
  content: '';
  position: absolute;
  left: -14px;
  top: 50%;
  width: 3px;
  height: 18px;
  transform: translateY(-50%);
  border-radius: 3px;
  background: linear-gradient(180deg, #818cf8, #22d3ee);
  box-shadow: 0 0 12px rgba(129, 140, 248, 0.9);
}
.nav-icon {
  flex: 0 0 30px;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.06);
  transition: background 0.22s ease;
}
.nav-item:hover .nav-icon {
  background: rgba(255, 255, 255, 0.12);
}
.nav-item.active .nav-icon {
  background: rgba(255, 255, 255, 0.2);
}
.nav-text {
  white-space: nowrap;
}
.nav-arrow {
  margin-left: auto;
  opacity: 0;
  transform: translateX(-3px);
  transition: opacity 0.22s ease, transform 0.22s ease;
}
.nav-item:hover .nav-arrow,
.nav-item.active .nav-arrow {
  opacity: 0.7;
  transform: translateX(0);
}

.side-foot {
  position: relative;
  margin-top: auto;
  padding: 14px 10px 2px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}
.status {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #c7d2fe;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 8px;
}
.pulse {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34d399;
  animation: pulseDot 2.2s ease-out infinite;
}
.stack {
  color: #7d88a0;
  font-size: 11px;
  line-height: 1.65;
  letter-spacing: 0.02em;
}

/* ---------- body ---------- */
.body {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 22px 12px;
  background: linear-gradient(to bottom, rgba(242, 244, 251, 0.9), rgba(242, 244, 251, 0));
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  animation: fadeUp 0.45s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.page-head {
  min-width: 0;
}
.crumb {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: #8a93a6;
}
.crumb span {
  color: #c3c9d6;
  margin: 0 4px;
}
.page-head h1 {
  margin: 4px 0 2px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: #0f172a;
}
.page-head p {
  margin: 0;
  font-size: 13px;
  color: #7b8497;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 0 0 auto;
}
.clock {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  line-height: 1.25;
}
.clock-day {
  font-size: 11px;
  color: #8a93a6;
}
.clock-time {
  font-size: 15px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.04em;
  color: #0f172a;
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px 6px 6px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 10px 26px -16px rgba(15, 23, 42, 0.4);
  -webkit-backdrop-filter: blur(12px);
  backdrop-filter: blur(12px);
}
.avatar {
  flex: 0 0 34px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-weight: 700;
  font-size: 14px;
  background: var(--grad);
  box-shadow: 0 6px 14px -6px rgba(79, 70, 229, 0.65);
}
.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 0;
}
.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
  white-space: nowrap;
}
.role-pill {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #6366f1;
  white-space: nowrap;
}
.logout-btn {
  flex: 0 0 30px;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: none;
  background: rgba(15, 23, 42, 0.05);
  color: #64748b;
  cursor: pointer;
  display: grid;
  place-items: center;
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
}
.logout-btn:hover {
  background: #fee2e2;
  color: #dc2626;
  transform: translateX(2px);
}

/* ---------- main content ---------- */
.main {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 20px 32px;
  --mx: 50%;
  --my: 20%;
}
.spotlight {
  position: fixed;
  z-index: 0;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(420px circle at var(--mx) var(--my), rgba(99, 102, 241, 0.1), transparent 65%);
  transition: opacity 0.3s ease;
}
.main > :not(.spotlight) {
  position: relative;
  z-index: 1;
}

/* page transition */
.page-enter-active {
  transition: opacity 0.35s cubic-bezier(0.22, 1, 0.36, 1), transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}
.page-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}
.page-enter-from {
  opacity: 0;
  transform: translateY(14px) scale(0.995);
}
.page-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

/* ---------- responsive ---------- */
@media (max-width: 1080px) {
  .clock {
    display: none;
  }
}

@media (max-width: 900px) {
  .sidebar {
    flex: 0 0 82px;
    width: 82px;
    margin: 12px 0 12px 12px;
    padding: 16px 10px 12px;
    border-radius: 22px;
  }
  .brand {
    justify-content: center;
    padding: 2px 0 16px;
  }
  .brand-text,
  .nav-text,
  .nav-arrow,
  .side-foot .stack,
  .side-foot .status {
    display: none;
  }
  .nav-item {
    justify-content: center;
    padding: 9px 0;
  }
  .nav-item.active::before {
    left: -10px;
  }
  .topbar {
    padding: 14px 16px 10px;
  }
  .page-head p {
    display: none;
  }
  .main {
    padding: 2px 16px 24px;
  }
}

@media (max-width: 640px) {
  .user-meta {
    display: none;
  }
  .user-chip {
    padding: 4px;
  }
  .page-head h1 {
    font-size: 18px;
  }
}
</style>
