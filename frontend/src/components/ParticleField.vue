<template>
  <canvas ref="cv" class="particle-canvas" aria-hidden="true"></canvas>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

/**
 * Lightweight constellation / particle network drawn on a canvas.
 * - runs on requestAnimationFrame with pointer-reactive links and gentle drift
 * - honours prefers-reduced-motion (renders one static frame)
 * - pauses when the tab is hidden
 */
const props = defineProps({
  variant: { type: String, default: 'light' },
  density: { type: Number, default: 1 },
  linkDistance: { type: Number, default: 120 }
})

const PALETTES = {
  dark: { dot: '165, 180, 252', link: '129, 140, 248', hot: '103, 232, 249', alpha: 0.55 },
  light: { dot: '79, 70, 229', link: '99, 102, 241', hot: '6, 182, 212', alpha: 0.42 }
}

const cv = ref(null)
let ctx = null
let W = 0
let H = 0
let dpr = 1
let particles = []
let raf = 0
let running = false
let visible = true
let reduced = false
let ro = null
let mq = null
const mouse = { x: -9999, y: -9999 }

function palette() {
  return PALETTES[props.variant] || PALETTES.light
}

function resize() {
  const el = cv.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  W = Math.max(1, rect.width)
  H = Math.max(1, rect.height)
  dpr = Math.min(window.devicePixelRatio || 1, 2)
  el.width = Math.round(W * dpr)
  el.height = Math.round(H * dpr)
  if (ctx) ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  seed()
  if (reduced || !running) draw()
}

function seed() {
  const target = Math.round(Math.min(120, Math.max(26, (W * H) / 16000)) * props.density)
  const cur = particles.length
  if (cur > target) particles.splice(target)
  for (let i = cur; i < target; i++) particles.push(makeParticle())
}

function makeParticle() {
  const speed = reduced ? 0 : 0.12 + Math.random() * 0.28
  const angle = Math.random() * Math.PI * 2
  return {
    x: Math.random() * W,
    y: Math.random() * H,
    vx: Math.cos(angle) * speed,
    vy: Math.sin(angle) * speed,
    r: 0.8 + Math.random() * 1.6,
    phase: Math.random() * Math.PI * 2,
    tw: 0.01 + Math.random() * 0.02
  }
}

function draw() {
  if (!ctx) return
  const p = palette()
  ctx.clearRect(0, 0, W, H)
  const linkD = props.linkDistance
  const linkD2 = linkD * linkD
  const n = particles.length

  for (let i = 0; i < n; i++) {
    const a = particles[i]
    for (let j = i + 1; j < n; j++) {
      const b = particles[j]
      const dx = a.x - b.x
      const dy = a.y - b.y
      const d2 = dx * dx + dy * dy
      if (d2 < linkD2) {
        const alpha = (1 - Math.sqrt(d2) / linkD) * p.alpha * 0.55
        ctx.strokeStyle = `rgba(${p.link}, ${alpha.toFixed(3)})`
        ctx.lineWidth = 1
        ctx.beginPath()
        ctx.moveTo(a.x, a.y)
        ctx.lineTo(b.x, b.y)
        ctx.stroke()
      }
    }
    // pointer links
    const mdx = a.x - mouse.x
    const mdy = a.y - mouse.y
    const md = 170
    const md2 = mdx * mdx + mdy * mdy
    if (md2 < md * md) {
      const alpha = (1 - Math.sqrt(md2) / md) * 0.5
      ctx.strokeStyle = `rgba(${p.hot}, ${alpha.toFixed(3)})`
      ctx.lineWidth = 1
      ctx.beginPath()
      ctx.moveTo(a.x, a.y)
      ctx.lineTo(mouse.x, mouse.y)
      ctx.stroke()
    }
  }

  for (let i = 0; i < n; i++) {
    const a = particles[i]
    const twinkle = reduced ? 0.5 : 0.5 + 0.5 * Math.sin(a.phase)
    const alpha = (0.35 + 0.55 * twinkle) * p.alpha
    const near = Math.hypot(a.x - mouse.x, a.y - mouse.y) < 150
    ctx.fillStyle = `rgba(${near ? p.hot : p.dot}, ${(alpha + (near ? 0.15 : 0)).toFixed(3)})`
    ctx.beginPath()
    ctx.arc(a.x, a.y, a.r, 0, Math.PI * 2)
    ctx.fill()
  }
}

function step() {
  if (!running) return
  for (let i = 0; i < particles.length; i++) {
    const a = particles[i]
    a.x += a.vx
    a.y += a.vy
    if (a.x < -20) a.x = W + 20
    if (a.x > W + 20) a.x = -20
    if (a.y < -20) a.y = H + 20
    if (a.y > H + 20) a.y = -20
    // gentle pointer repulsion
    const dx = a.x - mouse.x
    const dy = a.y - mouse.y
    const d = Math.hypot(dx, dy)
    if (d > 0.01 && d < 110) {
      const force = ((110 - d) / 110) * 0.35
      a.x += (dx / d) * force
      a.y += (dy / d) * force
    }
    a.phase += a.tw
  }
  draw()
  raf = requestAnimationFrame(step)
}

function start() {
  if (running || reduced || !visible) return
  running = true
  raf = requestAnimationFrame(step)
}

function stop() {
  running = false
  cancelAnimationFrame(raf)
}

function onPointerMove(e) {
  const el = cv.value
  if (!el) return
  const r = el.getBoundingClientRect()
  mouse.x = e.clientX - r.left
  mouse.y = e.clientY - r.top
}

function onPointerLeave() {
  mouse.x = -9999
  mouse.y = -9999
}

function onVisibility() {
  visible = document.visibilityState === 'visible'
  if (visible) start()
  else stop()
}

function onReducedChange(e) {
  reduced = e.matches
  if (reduced) {
    stop()
    draw()
  } else {
    start()
  }
}

onMounted(() => {
  const el = cv.value
  if (!el) return
  ctx = el.getContext('2d')
  if (!ctx) return
  if (window.matchMedia) {
    mq = window.matchMedia('(prefers-reduced-motion: reduce)')
    reduced = mq.matches
    mq.addEventListener?.('change', onReducedChange)
  }
  resize()
  window.addEventListener('resize', resize)
  window.addEventListener('pointermove', onPointerMove, { passive: true })
  document.documentElement.addEventListener('mouseleave', onPointerLeave)
  document.addEventListener('visibilitychange', onVisibility)
  if (typeof ResizeObserver !== 'undefined') {
    ro = new ResizeObserver(resize)
    ro.observe(el)
  }
  if (reduced) draw()
  else start()
})

onBeforeUnmount(() => {
  stop()
  if (ro) ro.disconnect()
  if (mq) mq.removeEventListener?.('change', onReducedChange)
  window.removeEventListener('resize', resize)
  window.removeEventListener('pointermove', onPointerMove)
  document.documentElement.removeEventListener('mouseleave', onPointerLeave)
  document.removeEventListener('visibilitychange', onVisibility)
})
</script>
