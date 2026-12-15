<template>
  <div class="forbidden">
    <div class="bg-orbs" aria-hidden="true">
      <i class="orb orb-1" />
      <i class="orb orb-2" />
      <i class="grid" />
    </div>

    <div class="card">
      <div class="code">403</div>
      <h2>没有操作权限</h2>
      <p>当前账号没有该功能的权限，请换有权限的账号，或联系管理员分配权限。</p>
      <div class="actions">
        <el-button type="primary" size="large" @click="$router.push('/devices')">
          返回首页
        </el-button>
        <el-button size="large" @click="$router.push('/login')">切换账号</el-button>
      </div>
      <div class="hint"><i class="dot" />权限由后端接口级校验，前端隐藏菜单只是体验</div>
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.forbidden {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  overflow: hidden;
  background: var(--paper);
}
.bg-orbs {
  position: absolute;
  inset: 0;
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
  bottom: -140px;
  background: radial-gradient(circle, #06b6d4, transparent 65%);
  opacity: 0.4;
  animation: drift2 22s ease-in-out infinite alternate;
}
.grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(15, 23, 42, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 23, 42, 0.045) 1px, transparent 1px);
  background-size: 44px 44px;
  -webkit-mask-image: radial-gradient(ellipse 80% 60% at 50% 40%, #000 30%, transparent 78%);
  mask-image: radial-gradient(ellipse 80% 60% at 50% 40%, #000 30%, transparent 78%);
}

.card {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 520px;
  padding: 44px 40px 32px;
  text-align: center;
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.8);
  -webkit-backdrop-filter: blur(20px) saturate(140%);
  backdrop-filter: blur(20px) saturate(140%);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 30px 70px -30px rgba(30, 41, 59, 0.5);
  animation: fadeUp 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.code {
  font-size: 88px;
  font-weight: 800;
  line-height: 1;
  letter-spacing: -0.04em;
  font-variant-numeric: tabular-nums;
  background: linear-gradient(120deg, #4f46e5 0%, #7c3aed 45%, #06b6d4 90%);
  background-size: 200% 200%;
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  animation: gradientMove 7s ease infinite;
}
.card h2 {
  margin: 14px 0 8px;
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}
.card p {
  margin: 0 auto;
  max-width: 380px;
  font-size: 13.5px;
  line-height: 1.8;
  color: #64748b;
}
.actions {
  margin-top: 26px;
  display: flex;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
}
.hint {
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px dashed rgba(15, 23, 42, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 11.5px;
  color: #8a93a6;
}
.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #6366f1;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.15);
}

@keyframes drift1 {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(60px, 40px) scale(1.12); }
}
@keyframes drift2 {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(-60px, 40px) scale(1.1); }
}
@keyframes gradientMove {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}
</style>
