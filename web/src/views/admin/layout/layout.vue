<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <a class="brand" href="javascript:void(0)" @click="$router.push('/admin/dashboard')">
        <svg class="brand-mark" viewBox="0 0 40 40" fill="none">
          <circle cx="20" cy="20" r="17" stroke="#F6F2E9" stroke-width="2.2" />
          <circle cx="20" cy="20" r="9.5" stroke="#0F8FA8" stroke-width="1.6" stroke-dasharray="3 2.6" />
          <path d="M20 6.5V12M20 28V33.5M6.5 20H12M28 20H33.5" stroke="#F6F2E9" stroke-width="2" stroke-linecap="round" />
          <path d="M20 13.5L23.2 20L20 26.5L16.8 20L20 13.5Z" fill="#E39B2D" stroke="#E39B2D" stroke-width="1" stroke-linejoin="round" />
          <circle cx="20" cy="20" r="2.4" fill="#F6F2E9" />
        </svg>
        <div>
          <div class="brand-name">智学航线</div>
          <div class="brand-sub">Admin Console</div>
        </div>
      </a>

      <el-menu
        :default-active="activeMenu"
        router
        background-color="transparent"
        text-color="rgba(246, 242, 233, 0.78)"
        active-text-color="#E39B2D"
      >
        <el-sub-menu v-for="group in menuTree" :key="group.key" :index="group.key">
          <template #title>
            <el-icon><component :is="group.icon" /></el-icon>
            <span>{{ group.title }}</span>
          </template>
          <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>
    </aside>

    <div class="main">
      <header class="topbar">
        <b class="topbar-title">{{ currentTitle }}</b>
        <div class="topbar-right">
          <span class="role-badge" v-if="primaryRole">{{ primaryRole }}</span>
          <!-- 用户区：hover 展开下拉（对齐学员端 st-menu 设计） -->
          <div class="user">
            <div class="avatar">{{ avatarText }}</div>
            <span class="username">{{ displayName }}</span>
            <div class="user-menu">
              <div class="user-menu-item" @click="pwdDialogVisible = true">修改密码</div>
              <div class="user-menu-item danger" @click="onLogout">退出登录</div>
            </div>
          </div>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>

    <!-- 修改本人密码（B-B12-04；首登 must_change 时由下方强制弹窗引导） -->
    <el-dialog
      v-model="pwdDialogVisible"
      title="修改密码"
      width="440px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetPwdForm"
    >
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-position="top">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="pwdForm.oldPassword"
            type="password"
            show-password
            placeholder="请输入原密码"
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            show-password
            placeholder="6-20 位"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            placeholder="再次输入新密码"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="btn btn-ghost" @click="pwdDialogVisible = false">取消</button>
        <button class="btn btn-primary" :disabled="pwdSaving" @click="onChangePassword">
          {{ pwdSaving ? '提交中…' : '确认修改' }}
        </button>
      </template>
    </el-dialog>

    <!-- 首次登录改密引导（BR-SYS-01；后端同步门禁：未改密时写操作 403 10005） -->
    <el-dialog
      v-model="forcePwdVisible"
      title="检测到首次登录"
      width="440px"
      :close-on-click-modal="false"
      :show-close="false"
      :close-on-press-escape="false"
    >
      <div class="notice notice-cyan">
        <span class="icon">🔑</span>
        <div style="font-size: 13px">
          检测到首次登录，请及时修改初始密码（默认密码 <b>123456</b>，密码长度 6-20 位）。
          未修改前，后台写操作将被拒绝。
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="forcePwdVisible = false">稍后再说</button>
        <button class="btn btn-primary" @click="goChangePassword">去修改</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DataLine,
  FolderOpened,
  Cpu,
  User,
  Setting,
  Odometer,
  Document,
  VideoCamera,
  EditPen,
  Tickets,
  CopyDocument,
  Tools,
  ChatDotRound,
  TrendCharts,
  MagicStick,
  UserFilled,
  Bell,
  Key,
  Notebook,
  DataAnalysis,
} from '@element-plus/icons-vue'
import { useAdminStore } from '@/stores/admin'
import { changePassword } from '@/api/admin/auth'
import { getRecheckNotice } from '@/api/admin/bilibili'

// 侧边栏菜单：结构对齐原型 renderAdminShell + scripts/seed/01_system.sql（目录 1-5 / 菜单 101-118）
// 一级标题纯中文 + 双级图标（主人 2026-12-17 拍板）；分组保留折叠
// 2026-12-18 主人拍板（Q2-A）：本批保持静态菜单树；动态渲染 store.menus 留待
// 种子目录名纯中文化后再切换（种子现为「总览 Overview」中英混排，直接切换会打破纯中文拍板）
const menuTree = [
  {
    key: 'overview',
    title: '总览',
    icon: DataLine,
    items: [{ title: '数据看板', path: '/admin/dashboard', icon: Odometer }],
  },
  {
    key: 'content',
    title: '内容',
    icon: FolderOpened,
    items: [
      { title: '内容管理', path: '/admin/content', icon: Document },
      { title: 'B 站课程库', path: '/admin/bilibili', icon: VideoCamera },
      { title: '练习题库', path: '/admin/question-bank', icon: EditPen },
      { title: '面试题库', path: '/admin/interview-bank', icon: Tickets },
      { title: '面试模板', path: '/admin/interview-templates', icon: CopyDocument },
    ],
  },
  {
    key: 'ai',
    title: 'AI 能力',
    icon: Cpu,
    items: [
      { title: 'AI 配置', path: '/admin/ai-config', icon: Tools },
      { title: 'AI 辅助', path: '/admin/ai-assist', icon: ChatDotRound },
      { title: '模型评测', path: '/admin/model-eval', icon: TrendCharts },
      { title: '实验分组', path: '/admin/experiments', icon: MagicStick },
    ],
  },
  {
    key: 'ops',
    title: '运营',
    icon: User,
    items: [
      { title: '学员管理', path: '/admin/students', icon: UserFilled },
      { title: '申诉复核', path: '/admin/appeals', icon: Bell },
    ],
  },
  {
    key: 'system',
    title: '系统',
    icon: Setting,
    items: [
      { title: '用户管理', path: '/admin/users', icon: User },
      { title: '角色管理', path: '/admin/roles', icon: Key },
      { title: '操作日志', path: '/admin/logs', icon: Notebook },
      { title: 'AI 调用日志', path: '/admin/logs#ai', icon: DataAnalysis },
      { title: '系统设置', path: '/admin/system-settings', icon: Setting },
    ],
  },
]

const route = useRoute()
const router = useRouter()
const store = useAdminStore()

const activeMenu = computed(() => route.fullPath)
const currentTitle = computed(() => {
  if (route.fullPath === '/admin/logs#ai') return 'AI 调用日志'
  return route.meta.title || '数据看板'
})
const displayName = computed(
  () => store.user?.nickname || store.user?.username || '管理员'
)
const primaryRole = computed(() => store.roles[0]?.role_name || '')
const avatarText = computed(() => displayName.value.slice(0, 1))

onMounted(async () => {
  try {
    await store.loadMe()
    // 首登改密引导（BR-SYS-01）：must_change_password=1 时强制弹出
    if (store.user?.must_change_password) {
      forcePwdVisible.value = true
    }
  } catch {
    // token 失效等情况由各页面按需提示；布局顶栏保持占位显示
  }
  // 定时失效检测通知（读后即清的轻提示，2026-12-28）：无权限/失败静默
  try {
    const n = await getRecheckNotice()
    if (n?.invalid_count > 0) {
      ElMessage.info(`定时检测发现 ${n.invalid_count} 个失效视频，请及时处理`)
    }
  } catch {
    // 通知为可选信息，查询失败不打扰
  }
})

async function onLogout() {
  try {
    await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return // 用户取消
  }
  await store.logout()
  ElMessage.success('已退出登录')
  router.push('/admin/login')
}

// ---- 修改本人密码（B-B12-04） ----
const pwdDialogVisible = ref(false)
const forcePwdVisible = ref(false)
const pwdSaving = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

/** EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']，提交 validate() 兜底） */
const pwdFormRef = ref()

const pwdRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: ['change'] },
    { min: 6, max: 20, message: '原密码长度须为 6-20 位', trigger: ['change'] },
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: ['change'] },
    { min: 6, max: 20, message: '新密码长度须为 6-20 位', trigger: ['change'] },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: ['change'] },
    { min: 6, max: 20, message: '确认新密码长度须为 6-20 位', trigger: ['change'] },
    {
      validator: (rule, value, callback) => {
        if (value && value !== pwdForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: ['change'],
    },
  ],
}

function goChangePassword() {
  forcePwdVisible.value = false
  pwdDialogVisible.value = true
}

function resetPwdForm() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdFormRef.value?.clearValidate()
}

async function onChangePassword() {
  const valid = await pwdFormRef.value?.validate().catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  pwdSaving.value = true
  try {
    await changePassword({
      old_password: pwdForm.oldPassword,
      new_password: pwdForm.newPassword,
    })
    pwdDialogVisible.value = false
    ElMessage.success('密码修改成功，会话保持有效')
    await store.loadMe() // 刷新 must_change_password 标记
  } catch (err) {
    ElMessage.error(err.message || '修改失败')
  } finally {
    pwdSaving.value = false
  }
}
</script>

<style scoped>
.admin-layout {
  display: flex;
  height: 100vh;
}

/* ---------- 侧边栏（对齐原型 #admin-sidebar：232px 墨蓝底） ---------- */
.sidebar {
  width: 232px;
  flex-shrink: 0;
  background: var(--ink);
  overflow-y: auto;
  padding: 16px 0 30px;
}
.sidebar::-webkit-scrollbar {
  width: 0;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 20px 16px;
  margin-bottom: 10px;
  border-bottom: 1px dashed rgba(246, 242, 233, 0.18);
  cursor: pointer;
}
.brand-mark {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
}
.brand-name {
  font-size: 20px;
  font-weight: 800;
  color: var(--paper);
  letter-spacing: 0.04em;
  line-height: 1.2;
}
.brand-sub {
  font-family: var(--font-num);
  font-size: 9.5px;
  letter-spacing: 0.26em;
  color: var(--cyan);
  text-transform: uppercase;
  line-height: 1.4;
}

/* ---------- 菜单（原型 .as-group / .as-item 观感 + 双级图标 + 分组折叠） ---------- */
:deep(.el-menu) {
  border-right: none;
  background: transparent;
}
:deep(.el-menu--inline) {
  background: transparent !important;
}
:deep(.el-sub-menu__title) {
  height: auto;
  min-height: 40px;
  padding: 14px 16px 6px 22px !important;
  font-size: 15px;
  letter-spacing: 0.18em;
  color: rgba(246, 242, 233, 0.45) !important;
  line-height: 1.4;
}
:deep(.el-sub-menu__title:hover) {
  color: rgba(246, 242, 233, 0.8) !important;
  background: transparent !important;
}
:deep(.el-sub-menu__title .el-icon) {
  margin-right: 8px;
  font-size: 14px;
}
:deep(.el-sub-menu__icon-arrow) {
  color: rgba(246, 242, 233, 0.4);
}
:deep(.el-menu-item) {
  height: 40px;
  line-height: 40px;
  margin: 2px 10px;
  padding: 0 13px 0 24px !important;
  border-radius: 6px;
  font-size: 13px;
  color: rgba(246, 242, 233, 0.78) !important;
  transition: all 0.15s;
}
:deep(.el-menu-item:hover) {
  background: rgba(246, 242, 233, 0.09) !important;
  color: #fff !important;
}
:deep(.el-menu-item.is-active) {
  background: rgba(227, 155, 45, 0.16) !important;
  color: var(--amber) !important;
  font-weight: 700;
  box-shadow: inset 3px 0 0 var(--amber);
}
:deep(.el-menu-item .el-icon) {
  margin-right: 9px;
  font-size: 15px;
}

/* ---------- 顶栏（对齐原型 #admin-topbar：60px 暖纸半透明底） ---------- */
.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.topbar {
  height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: rgba(246, 242, 233, 0.92);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line);
  /* backdrop-filter 形成层叠上下文但自身无 z-index 时，后续绘制的 .content
     会整层压住顶栏内 z-index 下拉（2027-01-01 修复：用户菜单被内容区覆盖） */
  position: relative;
  z-index: 100;
}
.topbar-title {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink);
}
.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}
.role-badge {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(18, 40, 63, 0.08);
  color: var(--ink-2);
  font-family: var(--font-num);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  white-space: nowrap;
}
.user {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--ink);
  color: var(--paper);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-num);
  font-weight: 700;
  font-size: 13px;
  border: 2px solid var(--amber);
}
.username {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
}
/* 用户下拉（对齐学员端 .st-menu：hover 展开 + 桥接区防闪 + 过渡） */
.user-menu {
  position: absolute;
  right: 0;
  top: 40px;
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius, 8px);
  box-shadow: 0 12px 28px rgba(18, 40, 63, 0.14);
  min-width: 148px;
  padding: 6px;
  z-index: 50;
  opacity: 0;
  visibility: hidden;
  transform: translateY(-6px);
  transition: all 0.15s;
}
.user-menu::before {
  /* 桥接触发区与菜单的间隙，保证鼠标移入不消失 */
  content: '';
  position: absolute;
  top: -14px;
  left: 0;
  right: 0;
  height: 14px;
}
.user:hover .user-menu,
.user-menu:hover {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}
.user-menu-item {
  padding: 9px 12px;
  font-size: 13.5px;
  border-radius: 6px;
  cursor: pointer;
  color: var(--ink);
}
.user-menu-item:hover {
  background: var(--cyan-tint);
  color: var(--cyan-2);
}
.user-menu-item.danger {
  color: var(--red);
}
.user-menu-item.danger:hover {
  background: rgba(214, 69, 45, 0.08);
  color: var(--red);
}

/* ---------- 内容区：暖纸底 + 子页面卡片对齐原型 .card ---------- */
.content {
  flex: 1;
  overflow-y: auto;
  padding: 28px 24px 60px;
}
.content :deep(.el-card) {
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}
.content :deep(.el-card__header) {
  border-bottom: 1px solid var(--line);
}
</style>
