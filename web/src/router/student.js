import StudentLogin from '@/views/student/login/login.vue'
import StudentRegister from '@/views/student/register/register.vue'
import StudentHome from '@/views/student/layout/home.vue'

// C 端路由（A1~A10 页面随阶段 2 批次逐步补齐）
export default [
  { path: '/student/login', name: 'student-login', component: StudentLogin },
  { path: '/student/register', name: 'student-register', component: StudentRegister },
  {
    path: '/student/home',
    name: 'student-home',
    component: StudentHome,
    meta: { requiresAuth: true, side: 'student' },
  },
]
