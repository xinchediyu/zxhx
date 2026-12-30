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
          <router-link to="/student/routes" class="st-nav-item" :class="{ active: isActive('/student/routes') }">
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
            <div class="st-avatar" @click.stop="menuOpen = !menuOpen">
              {{ (store.profile?.nickname || store.profile?.username || '?').charAt(0) }}
            </div>
            <div class="st-username" @click.stop="menuOpen = !menuOpen">
              {{ store.profile?.nickname || store.profile?.username }}
            </div>
            <div v-if="menuOpen" class="st-menu" @mouseleave="menuOpen = false">
              <div class="st-menu-item" @click="go('/student/my-records')">我的记录</div>
              <div class="st-menu-item" @click="go('/student/wrongbook')">我的错题</div>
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
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useStudentStore } from '@/stores/student'

const route = useRoute()
const router = useRouter()
const store = useStudentStore()
const menuOpen = ref(false)

function isActive(prefix) {
  return route.path === prefix || route.path.startsWith(prefix + '/')
}

function go(path) {
  menuOpen.value = false
  router.push(path)
}

async function onLogout() {
  menuOpen.value = false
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

function closeMenu() {
  menuOpen.value = false
}

onMounted(() => window.addEventListener('click', closeMenu))
onUnmounted(() => window.removeEventListener('click', closeMenu))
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
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--cyan);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
  cursor: pointer;
}
.st-username {
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}
.st-menu {
  position: absolute;
  right: 0;
  top: 44px;
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: 10px;
  box-shadow: var(--shadow-lg);
  min-width: 150px;
  padding: 6px;
  z-index: 50;
}
.st-menu-item {
  padding: 9px 12px;
  font-size: 13px;
  border-radius: 7px;
  cursor: pointer;
}
.st-menu-item:hover {
  background: var(--cyan-tint);
}
.st-menu-item.danger {
  color: var(--red);
}
.st-menu-divider {
  height: 1px;
  background: var(--line);
  margin: 5px 4px;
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
