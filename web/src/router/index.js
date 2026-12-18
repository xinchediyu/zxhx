import { createRouter, createWebHashHistory } from 'vue-router'
import studentRoutes from '@/router/student'
import adminRoutes from '@/router/admin'
import { getAdminToken } from '@/utils/admin/token'
import { getStudentToken } from '@/utils/student/token'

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

// 全局前置：标签标题按端区分（主人 2026-12-17 定，如图「智学航线 管理端 / 学员端」）
router.beforeEach((to) => {
  document.title = to.path.startsWith('/admin') ? '智学航线 管理端' : '智学航线 学员端'

  // 登录守卫：按端别独立校验（D3 双 token 分离）
  if (!to.meta.requiresAuth) {
    return true
  }
  // 双端 token 均支持 remember 双存储键，经各自 token 工具统一读取
  const hasToken =
    to.meta.side === 'admin' ? Boolean(getAdminToken()) : Boolean(getStudentToken())
  if (!hasToken) {
    return { path: to.meta.side === 'admin' ? '/admin/login' : '/student/login' }
  }
  return true
})

export default router
