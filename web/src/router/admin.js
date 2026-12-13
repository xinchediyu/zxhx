import AdminLogin from '../views/admin/login.vue'
import AdminDashboard from '../views/admin/dashboard.vue'

// B 端路由（B1~B12 页面随阶段 2 批次逐步补齐）
export default [
  { path: '/admin/login', name: 'admin-login', component: AdminLogin },
  {
    path: '/admin/dashboard',
    name: 'admin-dashboard',
    component: AdminDashboard,
    meta: { requiresAuth: true, side: 'admin' },
  },
]
