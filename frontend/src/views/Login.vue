<template>
  <div class="login-page" @mousemove="onPageMove">
    <!-- ambient -->
    <div class="aurora" aria-hidden="true">
      <ParticleField variant="dark" class="particle-field" />
      <i class="blob b1" />
      <i class="blob b2" />
      <i class="blob b3" />
      <i class="band band-a" />
      <i class="band band-b" />
      <i class="grid" />
      <i class="vignette" />
    </div>
    <div class="cursor-glow" aria-hidden="true" />

    <!-- left: brand hero -->
    <section class="hero">
      <div class="hero-top">
        <div class="hero-brand">
          <span class="mark">L<span>.</span></span>
          <span class="wordmark">LAB EQUIPMENT</span>
        </div>
        <span class="badge"><i class="badge-dot" />后端期末项目 · 2026</span>
      </div>

      <div class="hero-copy">
        <h1>
          <span class="line l1">实验室设备</span>
          <br />
          <span class="line l2 grad">借用与维修</span>
          <br />
          <span class="line l3">管理系统</span>
        </h1>
        <p class="sub">从借用申请、审批流转到维修派单与 RBAC 权限控制，一个界面看清整套流程。</p>

        <ul class="features">
          <li>
            <span class="idx">01</span>
            <div>
              <strong>JWT 鉴权</strong>
              <small>退出后旧 Token 立即失效</small>
            </div>
          </li>
          <li>
            <span class="idx">02</span>
            <div>
              <strong>接口级权限校验</strong>
              <small>无权限统一 403，前端隐藏只是体验</small>
            </div>
          </li>
          <li>
            <span class="idx">03</span>
            <div>
              <strong>两套状态机</strong>
              <small>非法状态跳转由后端拒绝</small>
            </div>
          </li>
          <li>
            <span class="idx">04</span>
            <div>
              <strong>服务端分页筛选</strong>
              <small>借用、维修、日志全链路可追溯</small>
            </div>
          </li>
        </ul>
      </div>

      <!-- decorative live panel -->
      <div class="visual" aria-hidden="true">
        <div class="glass-card v-main">
          <div class="v-head">
            <span class="v-title">设备在线率</span>
            <span class="live"><i />LIVE</span>
          </div>
          <div class="v-ring">
            <svg viewBox="0 0 120 120">
              <defs>
                <linearGradient id="ringGrad" x1="0" y1="0" x2="1" y2="1">
                  <stop offset="0%" stop-color="#818cf8" />
                  <stop offset="55%" stop-color="#a78bfa" />
                  <stop offset="100%" stop-color="#22d3ee" />
                </linearGradient>
              </defs>
              <circle cx="60" cy="60" r="48" class="ring-bg" />
              <circle cx="60" cy="60" r="48" class="ring-fg" :style="{ strokeDashoffset: ringOffset }" />
            </svg>
            <div class="v-value">
              <strong>{{ pct }}</strong><small>%</small>
            </div>
          </div>
          <div class="v-bars">
            <i v-for="(h, i) in barHeights" :key="i" :style="{ height: h + '%', animationDelay: i * 0.18 + 's' }" />
          </div>
        </div>
        <div class="glass-card v-chip c1">
          <span class="c-ico ok">✓</span>
          <div>
            <b>审批通过</b>
            <small>BorrowService</small>
          </div>
        </div>
        <div class="glass-card v-chip c2">
          <span class="c-ico gear">⚙</span>
          <div>
            <b>维修派单</b>
            <small>RepairService</small>
          </div>
        </div>
      </div>

      <footer class="hero-foot">
        <span>Spring Boot 3.5</span>
        <span>Spring Security</span>
        <span>MyBatis-Plus</span>
        <span>MySQL 8</span>
        <span>Vue 3</span>
      </footer>
    </section>

    <!-- right: login card -->
    <section class="form-side">
      <nav class="demo-switch" aria-label="演示切换">
        <span class="ds-title">演示切换</span>
        <a href="/backend-console.html">后端接口台</a>
        <a href="/demo-console.html">演示台（详细版）</a>
        <a href="http://localhost:8080/swagger-ui/index.html" target="_blank" rel="noopener">原生 Swagger</a>
        <a href="/coverage.png" target="_blank" rel="noopener">覆盖率</a>
      </nav>
      <div class="login-card" @mousemove="onCardMove" @mouseleave="onCardLeave">
        <div class="card-head">
          <span class="eyebrow">WELCOME BACK</span>
          <h2>登录</h2>
          <p>请使用下方演示账号登录</p>
        </div>

        <el-form :model="form" label-position="top" @submit.prevent="handleLogin">
          <el-form-item label="用户名">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" autocomplete="username">
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              size="large"
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleLogin">
            <span>{{ loading ? '正在登录…' : '登录系统' }}</span>
            <el-icon v-if="!loading" class="btn-arrow"><ArrowRight /></el-icon>
          </el-button>
        </el-form>

        <div class="accounts">
          <div class="accounts-title">
            <span>演示账号</span>
            <small>点击自动填充</small>
          </div>
          <div class="account-grid">
            <button
              v-for="acc in accounts"
              :key="acc.username"
              type="button"
              class="account"
              :class="{ active: form.username === acc.username }"
              @click="fill(acc)"
            >
              <span class="a-avatar" :style="{ background: acc.color }">{{ acc.realName.slice(0, 1) }}</span>
              <span class="a-meta">
                <b>{{ acc.realName }}</b>
                <code>{{ acc.username }} / {{ acc.password }}</code>
              </span>
            </button>
          </div>
        </div>

        <p class="card-foot">遇到问题请查看项目 docs 目录下的演示教程</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, Lock, User } from '@element-plus/icons-vue'
import { userStore } from '../store/user'
import ParticleField from '../components/ParticleField.vue'

const route = useRoute()
const router = useRouter()

const form = reactive({ username: '', password: '' })
const loading = ref(false)

const accounts = [
  { username: 'admin', password: 'Admin@123', realName: '超级管理员', color: 'linear-gradient(135deg,#4f46e5,#7c3aed)' },
  { username: 'labadmin', password: 'Lab@123', realName: '实验室管理员', color: 'linear-gradient(135deg,#0ea5e9,#6366f1)' },
  { username: 'repairer', password: 'Rep@123', realName: '维修员', color: 'linear-gradient(135deg,#f59e0b,#ef4444)' },
  { username: 'student', password: 'Stu@123', realName: '学生 A', color: 'linear-gradient(135deg,#10b981,#0ea5e9)' },
  { username: 'student2', password: 'Stu@123', realName: '学生 B', color: 'linear-gradient(135deg,#8b5cf6,#ec4899)' }
]

const barHeights = [34, 52, 40, 68, 58, 88, 72]

// animated ring value 0 -> 92
const pct = ref(0)
const ringOffset = computed(() => (301.6 * (1 - pct.value / 100)).toFixed(1))
let pctRaf = 0

onMounted(() => {
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduce) {
    pct.value = 92
    return
  }
  const start = performance.now()
  const dur = 1600
  const tick = (now) => {
    const p = Math.min(1, (now - start) / dur)
    const eased = 1 - Math.pow(1 - p, 3)
    pct.value = Math.round(eased * 92)
    if (p < 1) pctRaf = requestAnimationFrame(tick)
  }
  pctRaf = requestAnimationFrame(tick)
})

onBeforeUnmount(() => cancelAnimationFrame(pctRaf))

// page cursor glow
let moveRaf = 0
function onPageMove(e) {
  if (moveRaf) return
  const el = e.currentTarget
  const x = e.clientX
  const y = e.clientY
  moveRaf = requestAnimationFrame(() => {
    moveRaf = 0
    if (!el) return
    el.style.setProperty('--mx', `${x}px`)
    el.style.setProperty('--my', `${y}px`)
  })
}

// 3D card tilt + glare
function onCardMove(e) {
  const el = e.currentTarget
  const r = el.getBoundingClientRect()
  const px = (e.clientX - r.left) / r.width
  const py = (e.clientY - r.top) / r.height
  el.style.setProperty('--ry', `${((px - 0.5) * 9).toFixed(2)}deg`)
  el.style.setProperty('--rx', `${((0.5 - py) * 9).toFixed(2)}deg`)
  el.style.setProperty('--gx', `${(px * 100).toFixed(1)}%`)
  el.style.setProperty('--gy', `${(py * 100).toFixed(1)}%`)
}
function onCardLeave(e) {
  const el = e.currentTarget
  el.style.setProperty('--rx', '0deg')
  el.style.setProperty('--ry', '0deg')
  el.style.setProperty('--gx', '50%')
  el.style.setProperty('--gy', '25%')
}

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
  } catch {
    // error message is already shown by the http interceptor
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  overflow: hidden;
  background: #060a18;
  color: #fff;
  --mx: 60%;
  --my: 30%;
}

/* ambient background */
.aurora {
  position: fixed;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
}
.particle-field {
  position: absolute;
  inset: 0;
  opacity: 0.85;
}
.cursor-glow {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: radial-gradient(560px circle at var(--mx) var(--my), rgba(99, 102, 241, 0.22), transparent 65%),
    radial-gradient(260px circle at var(--mx) var(--my), rgba(34, 211, 238, 0.14), transparent 60%);
}
.band {
  position: absolute;
  width: 960px;
  height: 300px;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.32;
  mix-blend-mode: screen;
}
.band-a {
  top: 6%;
  left: -22%;
  background: linear-gradient(90deg, rgba(99, 102, 241, 0), rgba(99, 102, 241, 0.85), rgba(34, 211, 238, 0.65), rgba(168, 85, 247, 0));
  animation: bandA 15s ease-in-out infinite alternate;
}
.band-b {
  right: -26%;
  bottom: 2%;
  background: linear-gradient(90deg, rgba(168, 85, 247, 0), rgba(168, 85, 247, 0.75), rgba(34, 211, 238, 0.55), rgba(99, 102, 241, 0));
  animation: bandB 19s ease-in-out 2s infinite alternate;
}
.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(110px);
}
.b1 {
  width: 640px;
  height: 640px;
  left: -180px;
  top: -220px;
  background: radial-gradient(circle, rgba(79, 70, 229, 0.85), transparent 62%);
  animation: drift1 16s ease-in-out infinite alternate;
}
.b2 {
  width: 560px;
  height: 560px;
  left: 26%;
  bottom: -260px;
  background: radial-gradient(circle, rgba(168, 85, 247, 0.6), transparent 62%);
  animation: drift2 20s ease-in-out infinite alternate;
}
.b3 {
  width: 520px;
  height: 520px;
  right: -160px;
  top: 22%;
  background: radial-gradient(circle, rgba(6, 182, 212, 0.5), transparent 62%);
  animation: drift3 24s ease-in-out infinite alternate;
}
.grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 52px 52px;
  -webkit-mask-image: radial-gradient(ellipse 90% 70% at 40% 30%, #000 20%, transparent 80%);
  mask-image: radial-gradient(ellipse 90% 70% at 40% 30%, #000 20%, transparent 80%);
  animation: gridPan 26s linear infinite;
}
.vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at 50% 42%, transparent 52%, rgba(3, 6, 18, 0.72) 100%);
}

/* ---------- hero ---------- */
.hero {
  position: relative;
  z-index: 1;
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 44px 56px 36px;
}
.hero-top {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}
.hero-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.mark {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 17px;
  color: #fff;
  background: var(--grad);
  box-shadow: 0 10px 22px -6px rgba(79, 70, 229, 0.75);
}
.mark span {
  color: #a5f3fc;
}
.wordmark {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.24em;
  color: #cbd5e1;
}
.badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 13px;
  border-radius: 999px;
  font-size: 12px;
  color: #dbe3f0;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
}
.badge-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #34d399;
  animation: pulseDot 2.2s ease-out infinite;
}

.hero-copy {
  margin-top: auto;
  margin-bottom: auto;
  padding: 44px 0;
  max-width: 520px;
  animation: fadeUp 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
  position: relative;
}
.hero-copy h1 {
  margin: 0;
  font-size: clamp(34px, 4.2vw, 56px);
  font-weight: 800;
  line-height: 1.16;
  letter-spacing: -0.02em;
}
.grad {
  background: linear-gradient(110deg, #a5b4fc 0%, #c4b5fd 30%, #67e8f9 60%, #a5b4fc 90%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  animation: gradientMove 6s ease infinite;
}
.line {
  display: inline-block;
  animation: lineIn 0.85s cubic-bezier(0.22, 1, 0.36, 1) both;
  will-change: transform, filter;
}
.line.l1 {
  animation-delay: 0.12s;
}
.line.l2 {
  animation: lineIn 0.85s 0.28s cubic-bezier(0.22, 1, 0.36, 1) both, gradientMove 5s ease infinite;
}
.line.l3 {
  animation-delay: 0.44s;
}
.sub {
  margin: 18px 0 0;
  max-width: 440px;
  font-size: 14.5px;
  line-height: 1.8;
  color: #94a3b8;
}

.features {
  list-style: none;
  margin: 32px 0 0;
  padding: 0;
  display: grid;
  gap: 12px;
  max-width: 460px;
  position: relative;
  z-index: 1;
}
.features li {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 11px 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.07);
  transition: transform 0.25s ease, background 0.25s ease, border-color 0.25s ease;
  animation: itemIn 0.65s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.features li:nth-child(1) {
  animation-delay: 0.34s;
}
.features li:nth-child(2) {
  animation-delay: 0.44s;
}
.features li:nth-child(3) {
  animation-delay: 0.54s;
}
.features li:nth-child(4) {
  animation-delay: 0.64s;
}
.features li:hover {
  transform: translateX(4px);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(165, 180, 252, 0.3);
  box-shadow: 0 12px 26px -18px rgba(99, 102, 241, 0.8);
}
.idx {
  flex: 0 0 auto;
  font-family: var(--mono);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #a5b4fc;
  padding: 5px 8px;
  border-radius: 8px;
  background: rgba(99, 102, 241, 0.16);
  border: 1px solid rgba(129, 140, 248, 0.25);
}
.features strong {
  display: block;
  font-size: 13.5px;
  font-weight: 600;
  color: #eef2ff;
}
.features small {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: #8b96ad;
}

.hero-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.hero-foot span {
  padding: 5px 11px;
  border-radius: 999px;
  font-family: var(--mono);
  font-size: 10.5px;
  letter-spacing: 0.03em;
  color: #9aa7bd;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

/* decorative live panel */
.visual {
  position: absolute;
  right: 22px;
  top: 54%;
  transform: translateY(-50%);
  width: 250px;
  z-index: 2;
  animation: fadeUp 0.8s 0.15s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.glass-card {
  border-radius: 20px;
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.12), rgba(255, 255, 255, 0.04));
  border: 1px solid rgba(255, 255, 255, 0.16);
  -webkit-backdrop-filter: blur(18px);
  backdrop-filter: blur(18px);
  box-shadow: 0 30px 60px -30px rgba(0, 0, 0, 0.85);
}
.v-main {
  padding: 16px 16px 14px;
  animation: floaty 6s ease-in-out infinite;
}
.v-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.v-title {
  font-size: 12px;
  font-weight: 600;
  color: #e2e8f0;
  letter-spacing: 0.04em;
}
.live {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-family: var(--mono);
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: #6ee7b7;
}
.live i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #34d399;
  animation: pulseDot 2s ease-out infinite;
}
.v-ring {
  position: relative;
  width: 104px;
  height: 104px;
  margin: 2px auto 10px;
}
.v-ring::before {
  content: '';
  position: absolute;
  inset: -14px;
  border-radius: 50%;
  background: conic-gradient(from 0deg, transparent 0 62%, rgba(129, 140, 248, 0.55), rgba(34, 211, 238, 0.65), transparent);
  filter: blur(10px);
  animation: spinSlow 7s linear infinite;
}
.v-ring::after {
  content: '';
  position: absolute;
  inset: -6px;
  border-radius: 50%;
  border: 1px dashed rgba(165, 180, 252, 0.28);
  animation: spinSlow 18s linear infinite reverse;
}
.v-ring svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
  position: relative;
  z-index: 1;
}
.ring-bg {
  fill: none;
  stroke: rgba(255, 255, 255, 0.12);
  stroke-width: 8;
}
.ring-fg {
  fill: none;
  stroke: url(#ringGrad);
  stroke-width: 8;
  stroke-linecap: round;
  stroke-dasharray: 301.6;
  filter: drop-shadow(0 0 6px rgba(129, 140, 248, 0.7));
}
.v-value {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 1px;
  color: #fff;
  z-index: 2;
  text-shadow: 0 0 18px rgba(129, 140, 248, 0.75);
}
.v-value strong {
  font-size: 26px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}
.v-value small {
  font-size: 12px;
  font-weight: 600;
  color: #a5b4fc;
  margin-top: 8px;
}
.v-bars {
  display: flex;
  align-items: flex-end;
  gap: 5px;
  height: 42px;
  padding: 0 4px;
}
.v-bars i {
  flex: 1;
  border-radius: 4px 4px 2px 2px;
  background: linear-gradient(180deg, #818cf8, #22d3ee);
  opacity: 0.85;
  transform-origin: bottom;
  animation: barPulse 2.8s ease-in-out infinite;
}
.v-chip {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 14px;
  white-space: nowrap;
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1), border-color 0.3s ease, box-shadow 0.3s ease;
}
.v-chip:hover {
  border-color: rgba(165, 180, 252, 0.45);
  box-shadow: 0 18px 40px -20px rgba(99, 102, 241, 0.9);
}
.v-chip b {
  display: block;
  font-size: 11.5px;
  font-weight: 600;
  color: #f1f5f9;
  line-height: 1.2;
}
.v-chip small {
  display: block;
  font-family: var(--mono);
  font-size: 9px;
  color: #94a3b8;
  margin-top: 1px;
}
.c-ico {
  width: 22px;
  height: 22px;
  border-radius: 7px;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 800;
}
.c-ico.ok {
  color: #6ee7b7;
  background: rgba(52, 211, 153, 0.16);
}
.c-ico.gear {
  color: #fcd34d;
  background: rgba(245, 158, 11, 0.16);
}
.c1 {
  top: -26px;
  right: -18px;
  animation: floaty 5.2s ease-in-out infinite;
}
.c2 {
  bottom: -24px;
  left: -26px;
  animation: floaty 6.4s ease-in-out 0.8s infinite;
}

/* ---------- form side ---------- */
.form-side {
  position: relative;
  z-index: 1;
  flex: 0 0 520px;
  display: grid;
  place-items: center;
  padding: 40px 44px;
  border-left: 1px solid rgba(255, 255, 255, 0.06);
  background: rgba(255, 255, 255, 0.02);
  -webkit-backdrop-filter: blur(6px);
  backdrop-filter: blur(6px);
  animation: fadeUp 0.65s 0.1s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.demo-switch {
  position: absolute;
  top: 18px;
  right: 22px;
  z-index: 5;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}
.demo-switch .ds-title {
  font-size: 10.5px;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.38);
}
.demo-switch a {
  font-size: 11.5px;
  padding: 5px 10px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  background: rgba(255, 255, 255, 0.05);
  color: #dbe4ff;
  text-decoration: none;
  white-space: nowrap;
  transition: border-color 0.15s ease, background 0.15s ease, color 0.15s ease;
}
.demo-switch a:hover {
  border-color: rgba(124, 92, 255, 0.7);
  background: rgba(124, 92, 255, 0.18);
  color: #fff;
}
.login-card {
  position: relative;
  width: 100%;
  max-width: 430px;
  padding: 34px 32px 26px;
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.97);
  color: #0f172a;
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 40px 90px -30px rgba(0, 0, 0, 0.7), 0 0 0 1px rgba(255, 255, 255, 0.06);
  overflow: hidden;
  transform: perspective(1100px) rotateX(var(--rx, 0deg)) rotateY(var(--ry, 0deg));
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.35s ease;
  will-change: transform;
  --gx: 50%;
  --gy: 25%;
  --rx: 0deg;
  --ry: 0deg;
}
.login-card:hover {
  transition: transform 0.08s linear, box-shadow 0.35s ease;
  box-shadow: 0 46px 100px -30px rgba(0, 0, 0, 0.75), 0 0 70px -20px rgba(99, 102, 241, 0.45);
}
.login-card > * {
  position: relative;
  z-index: 1;
}
.login-card::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: radial-gradient(360px circle at var(--gx) var(--gy), rgba(129, 140, 248, 0.24), transparent 62%);
  opacity: 0;
  transition: opacity 0.35s ease;
}
.login-card:hover::after {
  opacity: 1;
}
.login-card::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 3px;
  z-index: 2;
  background: linear-gradient(90deg, #4f46e5, #7c3aed, #06b6d4, #4f46e5);
  background-size: 300% 100%;
  animation: gradientMove 4s ease infinite;
}
.card-head {
  margin-bottom: 18px;
}
.eyebrow {
  font-family: var(--mono);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.2em;
  color: #6366f1;
}
.card-head h2 {
  margin: 6px 0 4px;
  font-size: 24px;
  font-weight: 800;
  letter-spacing: -0.01em;
  color: #0f172a;
}
.card-head p {
  margin: 0;
  font-size: 13px;
  color: #7b8497;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 16px;
}
.login-card :deep(.el-form-item__label) {
  font-size: 12.5px;
  font-weight: 600;
  color: #475569;
  margin-bottom: 5px;
  line-height: 1.4;
}
.login-card :deep(.el-input__wrapper) {
  height: 46px;
  border-radius: 12px;
  padding: 1px 14px;
  background: #f8fafc;
}
.login-card :deep(.el-input__wrapper.is-focus) {
  background: #fff;
}
.login-card :deep(.el-input__prefix) {
  color: #94a3b8;
  margin-right: 2px;
}

.submit-btn {
  position: relative;
  overflow: hidden;
  width: 100%;
  height: 48px;
  margin-top: 6px;
  border-radius: 13px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.02em;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.submit-btn::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: -45%;
  width: 40%;
  background: linear-gradient(100deg, transparent, rgba(255, 255, 255, 0.5), transparent);
  transform: skewX(-20deg);
  animation: btnShine 4.6s ease-in-out infinite;
  pointer-events: none;
}
.submit-btn :deep(.btn-arrow) {
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1);
}
.submit-btn:hover :deep(.btn-arrow) {
  transform: translateX(4px);
}

.accounts {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px dashed rgba(15, 23, 42, 0.1);
}
.accounts-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 9px;
}
.accounts-title span {
  font-size: 12px;
  font-weight: 700;
  color: #334155;
}
.accounts-title small {
  font-size: 11px;
  color: #94a3b8;
}
.account-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 7px;
}
.account {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 9px;
  border-radius: 12px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: #fff;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition: transform 0.2s cubic-bezier(0.22, 1, 0.36, 1), border-color 0.2s ease, box-shadow 0.2s ease,
    background 0.2s ease;
}
.account:hover {
  transform: translateY(-1px);
  border-color: rgba(99, 102, 241, 0.55);
  box-shadow: 0 8px 18px -10px rgba(79, 70, 229, 0.45);
}
.account:hover .a-avatar {
  transform: scale(1.1) rotate(-6deg);
}
.account:active {
  transform: translateY(0) scale(0.98);
}
.account.active {
  border-color: #6366f1;
  background: linear-gradient(135deg, rgba(79, 70, 229, 0.08), rgba(6, 182, 212, 0.06));
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.14);
}
.a-avatar {
  flex: 0 0 27px;
  width: 27px;
  height: 27px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  transition: transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.a-meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.25;
}
.a-meta b {
  font-size: 12px;
  font-weight: 600;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.a-meta code {
  font-family: var(--mono);
  font-size: 9.5px;
  color: #7b8497;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.card-foot {
  margin: 16px 0 0;
  text-align: center;
  font-size: 11px;
  color: #a0a8b8;
}

/* ---------- keyframes ---------- */
@keyframes drift1 {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(70px, 50px) scale(1.12); }
}
@keyframes drift2 {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(-80px, 40px) scale(1.1); }
}
@keyframes drift3 {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(-50px, -60px) scale(1.15); }
}
@keyframes gradientMove {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}
@keyframes pulseDot {
  0% { box-shadow: 0 0 0 0 rgba(52, 211, 153, 0.55); }
  70% { box-shadow: 0 0 0 7px rgba(52, 211, 153, 0); }
  100% { box-shadow: 0 0 0 0 rgba(52, 211, 153, 0); }
}
@keyframes floaty {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}
@keyframes barPulse {
  0%, 100% { transform: scaleY(0.72); }
  50% { transform: scaleY(1); }
}
@keyframes fadeUp {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes lineIn {
  0% { opacity: 0; transform: translateY(26px) scale(0.94); filter: blur(10px); }
  100% { opacity: 1; transform: translateY(0) scale(1); filter: blur(0); }
}
@keyframes itemIn {
  0% { opacity: 0; transform: translateX(-14px); }
  100% { opacity: 1; transform: translateX(0); }
}
@keyframes bandA {
  0% { transform: translate(-60px, 0) rotate(-18deg) scale(1); }
  100% { transform: translate(90px, 46px) rotate(-12deg) scale(1.08); }
}
@keyframes bandB {
  0% { transform: translate(40px, 0) rotate(16deg) scale(1); }
  100% { transform: translate(-70px, -50px) rotate(10deg) scale(1.1); }
}
@keyframes gridPan {
  from { background-position: 0 0, 0 0; }
  to { background-position: 52px 52px, 52px 52px; }
}
@keyframes spinSlow {
  to { transform: rotate(360deg); }
}
@keyframes btnShine {
  0%, 55% { left: -45%; }
  90%, 100% { left: 130%; }
}

/* ---------- responsive ---------- */
@media (max-width: 1320px) {
  .visual {
    display: none;
  }
}

@media (max-width: 1080px) {
  .form-side {
    flex-basis: 460px;
    padding: 32px 28px;
  }
  .hero {
    padding: 36px 36px 30px;
  }
}

@media (max-width: 860px) {
  .login-page {
    flex-direction: column;
    overflow-y: auto;
  }
  .hero {
    padding: 30px 24px 8px;
  }
  .hero-copy {
    padding: 26px 0 22px;
  }
  .hero-copy h1 {
    font-size: 32px;
  }
  .sub {
    margin-top: 12px;
  }
  .features {
    margin-top: 20px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .features li {
    padding: 9px 10px;
    gap: 9px;
  }
  .features small {
    display: none;
  }
  .hero-foot {
    display: none;
  }
  .form-side {
    flex: none;
    border-left: none;
    border-top: 1px solid rgba(255, 255, 255, 0.06);
    padding: 20px 18px 36px;
    background: transparent;
  }
  .login-card {
    padding: 28px 22px 22px;
  }
}

@media (max-width: 520px) {
  .features {
    display: none;
  }
  .account-grid {
    grid-template-columns: 1fr;
  }
}
</style>
