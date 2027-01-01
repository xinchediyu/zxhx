import StudentLayout from '@/components/student/StudentLayout.vue'
import StudentLogin from '@/views/student/login/login.vue'
import StudentRegister from '@/views/student/register/register.vue'
import StudentHome from '@/views/student/layout/home.vue'
import StudentRoutes from '@/views/student/layout/routes.vue'
import StudentRouteDetail from '@/views/student/layout/route-detail.vue'
import StudentCourseDetail from '@/views/student/layout/course-detail.vue'
import StudentProfile from '@/views/student/layout/profile.vue'

// C 端路由（A1~A10 页面随阶段 2 批次逐步补齐）
// 批 2：首页/路线/课程详情匿名可调（04 FR-AUTH-05，不设 requiresAuth），统一挂学员布局壳
export default [
  { path: '/student/login', name: 'student-login', component: StudentLogin },
  { path: '/student/register', name: 'student-register', component: StudentRegister },
  {
    path: '/student',
    component: StudentLayout,
    meta: { side: 'student' },
    children: [
      { path: 'home', name: 'student-home', component: StudentHome },
      { path: 'routes', name: 'student-routes', component: StudentRoutes },
      { path: 'routes/:id', name: 'student-route-detail', component: StudentRouteDetail },
      { path: 'courses/:id', name: 'student-course-detail', component: StudentCourseDetail },
      // 个人中心（C-A1-04 查看资料 + C-A1-07 改密；个人信息需登录，P0-02）
      { path: 'profile', name: 'student-profile', component: StudentProfile, meta: { requiresAuth: true } },
      { path: '', redirect: '/student/home' },
    ],
  },
]
