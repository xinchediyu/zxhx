import AdminLayout from '@/views/admin/layout/layout.vue'
import AdminLogin from '@/views/admin/login/login.vue'
import Dashboard from '@/views/admin/layout/dashboard.vue'
import Content from '@/views/admin/layout/content.vue'
import Bilibili from '@/views/admin/layout/bilibili.vue'
import QuestionBank from '@/views/admin/layout/question-bank.vue'
import QuestionEdit from '@/views/admin/layout/question-edit.vue'
import InterviewBank from '@/views/admin/layout/interview-bank.vue'
import InterviewTemplates from '@/views/admin/layout/interview-templates.vue'
import AiConfig from '@/views/admin/layout/ai-config.vue'
import AiAssist from '@/views/admin/layout/ai-assist.vue'
import ModelEval from '@/views/admin/layout/model-eval.vue'
import Experiments from '@/views/admin/layout/experiments.vue'
import Students from '@/views/admin/layout/students.vue'
import Appeals from '@/views/admin/layout/appeals.vue'
import Users from '@/views/admin/layout/users.vue'
import Roles from '@/views/admin/layout/roles.vue'
import Menus from '@/views/admin/layout/menus.vue'
import Logs from '@/views/admin/layout/logs.vue'
import SystemSettings from '@/views/admin/layout/system-settings.vue'

// B 端路由（02 §5.1）：login 布局外，其余挂 AdminLayout 统一布局
// 菜单分组与路径对齐 scripts/seed/01_system.sql（目录 1-5 / 菜单 101-118）
export default [
  { path: '/admin/login', name: 'admin-login', component: AdminLogin },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, side: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', component: Dashboard, meta: { title: '数据看板' } },
      { path: 'content', name: 'admin-content', component: Content, meta: { title: '内容管理' } },
      { path: 'bilibili', name: 'admin-bilibili', component: Bilibili, meta: { title: 'B 站课程库' } },
      { path: 'question-bank', name: 'admin-question-bank', component: QuestionBank, meta: { title: '练习题库' } },
      { path: 'question-edit', name: 'admin-question-edit', component: QuestionEdit, meta: { title: '题目编辑' } },
      { path: 'interview-bank', name: 'admin-interview-bank', component: InterviewBank, meta: { title: '面试题库' } },
      { path: 'interview-templates', name: 'admin-interview-templates', component: InterviewTemplates, meta: { title: '面试模板' } },
      { path: 'ai-config', name: 'admin-ai-config', component: AiConfig, meta: { title: 'AI 配置' } },
      { path: 'ai-assist', name: 'admin-ai-assist', component: AiAssist, meta: { title: 'AI 辅助' } },
      { path: 'model-eval', name: 'admin-model-eval', component: ModelEval, meta: { title: '模型评测' } },
      { path: 'experiments', name: 'admin-experiments', component: Experiments, meta: { title: '实验分组' } },
      { path: 'students', name: 'admin-students', component: Students, meta: { title: '学员管理' } },
      { path: 'appeals', name: 'admin-appeals', component: Appeals, meta: { title: '申诉复核' } },
      { path: 'users', name: 'admin-users', component: Users, meta: { title: '用户管理' } },
      { path: 'roles', name: 'admin-roles', component: Roles, meta: { title: '角色管理' } },
      { path: 'menus', name: 'admin-menus', component: Menus, meta: { title: '菜单管理' } },
      { path: 'logs', name: 'admin-logs', component: Logs, meta: { title: '操作日志' } },
      { path: 'system-settings', name: 'admin-system-settings', component: SystemSettings, meta: { title: '系统设置' } },
      { path: ':pathMatch(.*)*', redirect: '/admin/dashboard' },
    ],
  },
]
