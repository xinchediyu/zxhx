import { createRouter, createWebHashHistory } from 'vue-router'
import studentRoutes from './student'
import adminRoutes from './admin'

// 双端路由（02 §5.1：student/admin 前缀分组；hash 模式免 Nginx fallback 配置）
const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', redirect: '/student/login' },
    ...studentRoutes,
    ...adminRoutes,
    { path: '/:pathMatch(.*)*', redirect: '/student/login' },
  ],
})

// 登录守卫：按端别独立校验（D3 双 token 分离）
router.beforeEach((to) => {
  if (!to.meta.requiresAuth) {
    return true
  }
  const storageKey = to.meta.side === 'admin' ? 'admin_token' : 'student_token'
  if (!localStorage.getItem(storageKey)) {
    return { path: to.meta.side === 'admin' ? '/admin/login' : '/student/login' }
  }
  return true
})

export default router
