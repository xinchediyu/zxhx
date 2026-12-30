<template>
  <div>
    <!-- 页头 -->
    <div class="section-head flex-between wrap gap-12">
      <div>
        <div class="kicker">Routes · 学习路线</div>
        <h2>选择一条航线，开始你的学习旅程</h2>
        <p class="muted" style="margin-top: 6px; font-size: 13px">
          路线 = 阶段 + 课程的有序编排。加入即生效、无需审核，可同时在学多条路线。
        </p>
      </div>
      <span v-if="joinedIds.length" class="badge badge-cyan">
        在学 {{ joinedIds.length }} 条路线
      </span>
    </div>

    <!-- 访客通知 -->
    <div v-if="!store.isLoggedIn" class="notice notice-amber mb-16">
      <span class="icon">🔒</span>
      <div>
        当前为 <b>访客只读</b> 模式：可浏览路线与课程内容；
        <b>加入路线</b> 需要登录，点击按钮将引导你前往登录页。
      </div>
    </div>

    <!-- 路线卡网格 -->
    <div v-if="rows.length" class="route-grid">
      <div v-for="r in rows" :key="r.id" class="route-card">
        <div class="route-card-top">
          <div class="route-cover">{{ coverEmoji(r) }}</div>
          <span class="badge badge-green">已发布</span>
        </div>
        <h3 class="route-name">{{ r.route_name }}</h3>
        <p class="route-desc">{{ r.description || '暂无路线介绍' }}</p>
        <div class="route-meta">
          <span class="badge badge-cyan num">{{ r.stage_count ?? 0 }} 个阶段</span>
          <span class="badge badge-ink num">{{ r.course_count ?? 0 }} 门课程</span>
        </div>
        <div class="route-actions">
          <template v-if="joinedIds.includes(r.id)">
            <span class="badge badge-green">✓ 在学中</span>
            <button class="btn btn-accent btn-sm" @click="goDetail(r.id)">继续学习 →</button>
          </template>
          <button
            v-else
            class="btn btn-primary route-join-btn"
            @click="onJoin(r)"
          >加入路线</button>
        </div>
        <button class="route-more link-btn" @click="goDetail(r.id)">查看路线详情 →</button>
      </div>
    </div>
    <el-empty v-else-if="!loading" description="暂无学习路线——路线发布后会展示在这里，敬请期待">
      <button class="btn btn-ghost" @click="$router.push('/student/home')">回首页</button>
    </el-empty>
    <div v-else class="muted" style="padding: 40px 0; text-align: center">加载中…</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listRoutes, joinRoute, listMyRoutes } from '@/api/student/route'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const router = useRouter()

const rows = ref([])
const joinedIds = ref([])
const loading = ref(true)

const EMOJIS = ['🧭', '🌐', '☕', '📊', '🐍', '🚀', '📚', '🎯']

function coverEmoji(r) {
  if (r.cover_url && r.cover_url.length <= 4) return r.cover_url
  const idx = Math.abs(String(r.id).charCodeAt(0) || 0) % EMOJIS.length
  return EMOJIS[idx]
}

async function load() {
  loading.value = true
  try {
    const data = await listRoutes({ page: 1, pageSize: 100 })
    rows.value = data.list || []
    if (store.isLoggedIn) {
      try {
        const mine = await listMyRoutes({ status: 'joined', pageSize: 100 })
        joinedIds.value = (mine.list || []).map((m) => m.route.id)
      } catch {
        joinedIds.value = []
      }
    }
  } finally {
    loading.value = false
  }
}

async function onJoin(r) {
  if (!store.isLoggedIn) {
    ElMessage.warning('登录后可加入路线')
    setTimeout(() => router.push('/student/login?redirect=/student/routes'), 600)
    return
  }
  try {
    await joinRoute(r.id)
    ElMessage.success(`已加入路线「${r.route_name}」，无需审核`)
    joinedIds.value.push(r.id)
  } catch (err) {
    ElMessage.error(err.message || '加入失败')
  }
}

function goDetail(id) {
  router.push(`/student/routes/${id}`)
}

onMounted(load)
</script>

<style scoped>
/* 对齐原型 routes.html */
.notice-amber {
  background: var(--amber-tint);
  border: 1px solid rgba(227, 155, 45, 0.4);
  border-radius: var(--radius);
  padding: 11px 15px;
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: #6b5423;
}
.route-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}
@media (max-width: 960px) {
  .route-grid {
    grid-template-columns: 1fr;
  }
}
.route-card {
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 18px;
  display: flex;
  flex-direction: column;
  transition: box-shadow 0.15s, transform 0.15s;
}
.route-card:hover {
  box-shadow: var(--shadow);
  transform: translateY(-2px);
}
.route-card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.route-cover {
  width: 58px;
  height: 58px;
  border: 1.5px dashed var(--cyan);
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  background: var(--cyan-tint);
}
.route-name {
  margin: 12px 0 6px;
  font-size: 17px;
}
.route-desc {
  font-size: 12.5px;
  color: var(--ink-soft);
  line-height: 1.6;
  min-height: 62px;
  margin: 0 0 10px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.route-meta {
  display: flex;
  gap: 7px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.route-actions {
  border-top: 1px dashed var(--line);
  padding-top: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.route-join-btn {
  flex: 1;
}
.route-more {
  margin-top: 8px;
  text-align: center;
  width: 100%;
}
.btn-accent {
  background: var(--amber);
  color: #2b1b00;
  border: none;
}
</style>
