<template>
  <div class="st-layout">
    <!-- 顶部导航（对齐原型 renderTopNav：Logo + 导航项 + 访客/登录态右侧区） -->
    <header class="st-topbar">
      <div class="st-topbar-inner">
        <router-link to="/student/home" class="st-logo">
          <svg width="30" height="30" viewBox="0 0 40 40" fill="none" aria-hidden="true">
            <circle cx="20" cy="20" r="18" stroke="#12283f" stroke-width="2.5" />
            <circle cx="20" cy="20" r="12" stroke="#0f8fa8" stroke-width="1.5" stroke-dasharray="3 3" />
            <path d="M20 8 L23 20 L20 32 L17 20 Z" fill="#e39b2d" />
            <circle cx="20" cy="20" r="2.6" fill="#12283f" />
          </svg>
          <span class="st-brand">
            <b>智学航线</b>
            <i>SkillRoute AI</i>
          </span>
        </router-link>
        <nav class="st-nav">
          <router-link to="/student/home" class="st-nav-item" :class="{ active: isActive('/student/home') }">
            首页
          </router-link>
          <router-link
            to="/student/routes"
            class="st-nav-item"
            :class="{ active: isActive('/student/routes') || isActive('/student/courses') }"
          >
            学习路线
          </router-link>
          <span v-if="store.isLoggedIn" class="st-nav-item muted" style="cursor: default">
            刷题练习
          </span>
          <span v-if="store.isLoggedIn" class="st-nav-item muted" style="cursor: default">
            AI 面试
          </span>
        </nav>
        <div class="st-user">
          <template v-if="store.isLoggedIn">
            <div class="st-avatar">
              <img
                v-if="store.profile?.avatar_url"
                :src="store.profile.avatar_url"
                alt="头像"
              >
              <span v-else>{{ (store.profile?.nickname || store.profile?.username || '?').charAt(0) }}</span>
            </div>
            <div class="st-username">
              {{ store.profile?.nickname || store.profile?.username }}
            </div>
            <!-- 用户下拉（对齐原型 NAV_USER_MENU：hover 展开 + 当前页高亮；页面未做的项点击占位） -->
            <div class="st-menu">
              <div
                v-for="it in userMenu"
                :key="it.text"
                class="st-menu-item"
                :class="{ active: it.path && route.path === it.path }"
                @click="onMenuClick(it)"
              >{{ it.text }}</div>
              <div class="st-menu-divider"></div>
              <div class="st-menu-item danger" @click="onLogout">退出登录</div>
            </div>
          </template>
          <template v-else>
            <router-link to="/student/login" class="btn btn-ghost btn-sm">登录</router-link>
            <router-link to="/student/register" class="btn btn-primary btn-sm">注册</router-link>
          </template>
        </div>
      </div>
    </header>

    <!-- 页面主体（嵌套路由出口） -->
    <main class="st-main">
      <router-view />
    </main>

    <!-- 页脚 -->
    <footer class="st-foot">
      <span>智学航线 SkillRoute AI · 学员端</span>
      <span class="muted">学 → 练 → 测 → 评 → 荐 · 完整学习闭环</span>
    </footer>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useStudentStore } from '@/stores/student'

const route = useRoute()
const router = useRouter()
const store = useStudentStore()

// 任意页面刷新时补载 profile（store 刷新即空；原仅首页加载 → 其它页头像显示「?」，2026-12-30 修）
onMounted(() => {
  if (store.isLoggedIn && !store.profile) {
    store.loadProfile().catch(() => {})
  }
})

/** 用户下拉菜单（对齐原型 NAV_USER_MENU；path=null 表示功能页面未做，点击占位） */
const userMenu = [
  { text: '个人中心', path: '/student/profile' },
  { text: '我的记录', path: null },
  { text: '我的错题', path: null },
  { text: '面试记录', path: null },
]

function isActive(prefix) {
  return route.path === prefix || route.path.startsWith(prefix + '/')
}

function onMenuClick(it) {
  if (it.path) {
    router.push(it.path)
    return
  }
  // 功能页面先不做（2026-12-30 拍板），占位提示
  ElMessage.info('该功能暂未实现，敬请期待')
}

async function onLogout() {
  try {
    await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  await store.logout()
  router.push('/student/home')
}
</script>

<style scoped>
.st-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.st-topbar {
  background: var(--paper-2);
  border-bottom: 1px solid var(--line);
  position: sticky;
  top: 0;
  z-index: 40;
}
.st-topbar-inner {
  max-width: 1120px;
  margin: 0 auto;
  padding: 0 20px;
  height: 60px;
  display: flex;
  align-items: center;
  gap: 26px;
}
.st-logo {
  display: flex;
  align-items: center;
  gap: 9px;
  text-decoration: none;
  color: var(--ink);
}
.st-brand b {
  display: block;
  font-size: 15px;
  line-height: 1.15;
}
.st-brand i {
  display: block;
  font-style: normal;
  font-size: 10px;
  letter-spacing: 1.5px;
  color: var(--cyan);
}
.st-nav {
  display: flex;
  gap: 4px;
  flex: 1;
}
.st-nav-item {
  padding: 8px 14px;
  font-size: 14px;
  color: var(--ink-soft);
  text-decoration: none;
  border-radius: 8px;
}
.st-nav-item.active {
  color: var(--cyan);
  font-weight: 700;
  background: var(--cyan-tint);
}
.st-user {
  position: relative;
  display: flex;
  align-items: center;
  gap: 9px;
}
.st-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: var(--ink);
  color: var(--paper);
  border: 2px solid var(--amber);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 15px;
  cursor: pointer;
  overflow: hidden;
}
.st-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.st-username {
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}
/* 用户下拉（对齐原型 .nav-user-menu：hover 展开 + 桥接区防闪 + 过渡） */
.st-menu {
  position: absolute;
  right: 0;
  top: 44px;
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius, 8px);
  box-shadow: 0 12px 28px rgba(18, 40, 63, 0.14);
  min-width: 168px;
  padding: 6px;
  z-index: 50;
  opacity: 0;
  visibility: hidden;
  transform: translateY(-6px);
  transition: all 0.15s;
}
.st-menu::before {
  /* 桥接触发区与菜单的间隙，保证鼠标移入不消失 */
  content: '';
  position: absolute;
  top: -14px;
  left: 0;
  right: 0;
  height: 14px;
}
.st-user:hover .st-menu,
.st-menu:hover {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}
.st-menu-item {
  padding: 9px 12px;
  font-size: 13.5px;
  border-radius: 6px;
  cursor: pointer;
  color: var(--ink);
}
.st-menu-item:hover {
  background: var(--cyan-tint);
  color: var(--cyan-2);
}
.st-menu-item.active,
.st-menu-item.active:hover {
  background: var(--amber-tint);
  color: var(--amber-deep);
  font-weight: 700;
  box-shadow: inset 3px 0 0 var(--amber);
}
.st-menu-item.danger {
  color: var(--red);
}
.st-menu-divider {
  height: 1px;
  background: var(--line);
  margin: 5px 8px;
}
.st-main {
  flex: 1;
  max-width: 1120px;
  width: 100%;
  margin: 0 auto;
  padding: 26px 20px 44px;
}
.st-foot {
  border-top: 1px solid var(--line);
  background: var(--paper-2);
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-soft);
  max-width: 100%;
}
.st-foot span:first-child {
  max-width: 1120px;
  margin: 0 auto;
  width: 100%;
  display: flex;
  justify-content: space-between;
}
</style>
