import { createRouter, createWebHistory } from 'vue-router'
import { userStore } from '../store/user'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layout/AppLayout.vue'),
    redirect: '/devices',
    children: [
      {
        path: 'devices',
        name: 'devices',
        component: () => import('../views/Devices.vue'),
        meta: { title: '设备台账', perm: 'device:list' }
      },
      {
        path: 'my-borrows',
        name: 'my-borrows',
        component: () => import('../views/MyBorrows.vue'),
        meta: { title: '我的借用', perm: 'borrow:mine' }
      },
      {
        path: 'approvals',
        name: 'approvals',
        component: () => import('../views/Approvals.vue'),
        meta: { title: '借用审批', perm: 'borrow:list' }
      },
      {
        path: 'repairs',
        name: 'repairs',
        component: () => import('../views/Repairs.vue'),
        meta: { title: '维修工单', perm: 'repair:list' }
      },
      {
        path: 'my-repairs',
        name: 'my-repairs',
        component: () => import('../views/MyRepairs.vue'),
        meta: { title: '我的报修', perm: 'repair:mine' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('../views/Users.vue'),
        meta: { title: '用户管理', perm: 'user:list' }
      },
      {
        path: 'roles',
        name: 'roles',
        component: () => import('../views/Roles.vue'),
        meta: { title: '角色权限', perm: 'role:list' }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('../views/Logs.vue'),
        meta: { title: '操作日志', perm: 'log:list' }
      }
    ]
  },
  { path: '/403', name: 'forbidden', component: () => import('../views/Forbidden.vue'), meta: { public: true } },
  { path: '/:pathMatch(.*)*', redirect: '/devices' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) {
    return true
  }
  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  // 前端按权限隐藏菜单只是体验，真正的拦截在后端
  if (to.meta.perm && !userStore.has(to.meta.perm)) {
    return '/403'
  }
  return true
})

export default router
