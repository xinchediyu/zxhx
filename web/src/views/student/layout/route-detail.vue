<template>
  <div v-if="route">
    <!-- 深色 Hero 头卡 -->
    <div class="rd-hero">
      <div class="rd-cover">{{ coverEmoji }}</div>
      <div class="rd-hero-body">
        <div class="rd-hero-head">
          <div>
            <div class="kicker kicker-amber">Route · 学习路线</div>
            <h1 class="rd-title">{{ route.route_name }}</h1>
          </div>
          <div class="rd-actions">
            <template v-if="!store.isLoggedIn">
              <button class="btn btn-accent" @click="goLogin">登录后可加入路线</button>
              <div class="rd-guest-note">访客只读浏览 · 加入 / 退出 / 标记需登录</div>
            </template>
            <template v-else-if="joinStatus === 1">
              <span class="badge badge-green">✓ 在学中</span>
              <button class="btn btn-ghost rd-ghost" @click="onExit">退出路线</button>
            </template>
            <button
              v-else
              class="btn btn-accent"
              @click="onJoin"
            >加入路线</button>
          </div>
        </div>
        <p class="rd-desc">{{ route.description || '暂无路线介绍' }}</p>
        <div class="rd-progress">
          <span>路线总进度</span>
          <b class="num">{{ doneCount }} / {{ totalCount }} 门课程 · {{ progressPercent }}%</b>
        </div>
        <div class="progress-track">
          <div class="progress-fill amber" :style="{ width: progressPercent + '%' }"></div>
        </div>
        <div class="rd-badges">
          <span class="badge badge-ink num">{{ stageCount }} 个阶段</span>
          <span class="badge badge-ink num">{{ totalCount }} 门课程</span>
          <span class="badge badge-green">已发布</span>
        </div>
      </div>
    </div>

    <!-- 访客通知 -->
    <div v-if="!store.isLoggedIn" class="notice notice-amber mb-16">
      <span class="icon">🔒</span>
      <div>
        当前为 <b>访客只读</b> 模式，可浏览阶段与课程；加入路线、记录进度需
        <a href="javascript:;" class="link-inline" @click="goLogin">登录后操作</a>。
      </div>
    </div>

    <!-- 阶段与课程 -->
    <div class="section-head">
      <div>
        <div class="kicker">Stages · 阶段与课程</div>
        <h2>按阶段循序渐进</h2>
      </div>
    </div>

    <div v-for="(st, i) in route.stages" :key="st.id" class="stage-card mb-16">
      <div class="stage-head">
        <div class="stage-head-left">
          <span class="stage-no">{{ i + 1 }}</span>
          <b>{{ st.stage_name }}</b>
          <span v-if="st.subject_name" class="subject-tag">{{ st.subject_name }}</span>
          <span class="muted" style="font-size: 12px">
            阶段完成度 {{ stagePercent(st) }}%（{{ stageDone(st) }}/{{ st.courses.length }} 门课程）
          </span>
        </div>
        <div class="progress-track stage-track">
          <div class="progress-fill" :style="{ width: stagePercent(st) + '%' }"></div>
        </div>
      </div>
      <div
        v-for="c in st.courses"
        :key="c.id"
        class="course-row"
        @click="openCourse(c)"
      >
        <div class="course-cover">
          <!-- 封面只用 B 站视频封面 video.cover_url（已转存 OSS）；缺失/加载失败用默认 SVG 占位 -->
          <img
            :src="c.video?.cover_url || '/default-cover.svg'"
            alt=""
            @error="onCoverError"
          >
          <i class="status-dot" :class="progressOf(c)"></i>
        </div>
        <div class="course-info">
          <div class="course-title">{{ c.course_name }}</div>
          <div class="course-sub">
            <span v-if="c.video?.duration_sec">⏱ {{ fmtDuration(c.video.duration_sec) }}</span>
            <span
              v-for="kp in (c.knowledge_points || []).slice(0, 4)"
              :key="kp.id"
              class="kp-tag"
            >{{ kp.kp_name }}</span>
          </div>
        </div>
        <span
          class="badge"
          :class="progressBadge(progressOf(c))"
        >{{ progressText(progressOf(c)) }}</span>
        <span class="course-arrow">→</span>
      </div>
      <el-empty
        v-if="!st.courses.length"
        description="该阶段的课程正在加紧筹备中..."
        :image-size="70"
      />
    </div>

    <!-- 页脚口径（对齐原型 foot-note：居中两行排版） -->
    <div class="st-foot-note">
      <span>
        完成度口径：阶段 / 路线完成度 = 阶段内课程完成比例（学员手动标记「已学完」计为完成）；
        <b>失效隐藏的课程不计入分母</b>，即视频失效课程前台直接隐藏，不影响完成度统计。
      </span>
      <span>智学航线 SkillRoute AI · 学员端</span>
    </div>
  </div>
  <div v-else class="muted" style="padding: 60px 0; text-align: center">
    {{ loadError || '加载中…' }}
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute as useRouteStore, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRouteDetail, joinRoute, exitRoute, markCourseStart } from '@/api/student/route'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const router = useRouter()
const routeParam = useRouteStore()

const route = ref(null)
const loadError = ref('')

const EMOJIS = ['🧭', '🌐', '☕', '📊', '🐍', '🚀', '📚', '🎯']

const coverEmoji = computed(() => {
  if (!route.value) return '🧭'
  const cv = route.value.cover_url
  if (cv && cv.length <= 4) return cv
  const idx = Math.abs(String(route.value.id).charCodeAt(0) || 0) % EMOJIS.length
  return EMOJIS[idx]
})

const joinStatus = computed(() => {
  const js = route.value?.join_status
  if (js == null) return null
  if (typeof js === 'object') return null
  return js
})

const stageCount = computed(() => route.value?.stages?.length || 0)
const totalCount = computed(() =>
  (route.value?.stages || []).reduce((n, s) => n + s.courses.length, 0))
const doneCount = computed(() =>
  (route.value?.stages || []).reduce(
    (n, s) => n + s.courses.filter((c) => progressOf(c) === 'done').length, 0))
const progressPercent = computed(() =>
  totalCount.value ? Math.round((doneCount.value / totalCount.value) * 100) : 0)

function progressOf(course) {
  const p = course.progress
  if (!p || typeof p === 'object' && p.login_required) return 'none'
  if (p.status === 2) return 'done'
  if (p.status === 1) return 'started'
  return 'none'
}

/** 封面加载失败（B 站原地址 404 / OSS 异常）→ 切默认 SVG 占位（dataset 防死循环） */
function onCoverError(e) {
  const img = e.target
  if (img.dataset.fallback) return
  img.dataset.fallback = '1'
  img.src = '/default-cover.svg'
}

function progressText(state) {
  return { done: '已学完', started: '已开始', none: '未开始' }[state]
}

function progressBadge(state) {
  return { done: 'badge-green', started: 'badge-cyan', none: 'badge-line' }[state]
}

function stageDone(st) {
  return st.courses.filter((c) => progressOf(c) === 'done').length
}

function stagePercent(st) {
  return st.courses.length ? Math.round((stageDone(st) / st.courses.length) * 100) : 0
}

function fmtDuration(sec) {
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)
  return h > 0 ? `${h}h ${m}min` : `${m}min`
}

async function load() {
  loadError.value = ''
  try {
    route.value = await getRouteDetail(routeParam.params.id)
  } catch (err) {
    loadError.value = err.message || '路线不存在或不可见'
  }
}

function goLogin() {
  router.push(`/student/login?redirect=/student/routes/${routeParam.params.id}`)
}

async function onJoin() {
  try {
    await joinRoute(route.value.id)
    ElMessage.success(`已加入路线「${route.value.route_name}」，无需审核`)
    load()
  } catch (err) {
    ElMessage.error(err.message || '加入失败')
  }
}

async function onExit() {
  try {
    await ElMessageBox.confirm(
      `确定退出路线「${route.value.route_name}」吗？退出后学习进度保留，重新加入后可继续学习。`,
      '退出路线',
      { confirmButtonText: '退出路线', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await exitRoute(route.value.id)
    ElMessage.success('已退出路线，学习进度已保留')
    load()
  } catch (err) {
    ElMessage.error(err.message || '退出失败')
  }
}

async function openCourse(c) {
  // 携带 routeId 供课程详情聚合「路线总进度」（原型形态）；直链进入则降级
  const target = { path: `/student/courses/${c.id}`, query: { route: route.value.id } }
  if (!store.isLoggedIn) {
    ElMessage.warning('登录后才会记录你的学习进度')
    setTimeout(() => router.push(target), 700)
    return
  }
  // 总是调用（后端幂等刷 update_time）：点开即最近活动，供「继续学习」排序（2026-12-30 拍板）
  const wasNone = progressOf(c) === 'none'
  try {
    await markCourseStart(c.id)
    ElMessage.success(wasNone ? '已记录学习开始' : '已记录最近学习')
  } catch {
    /* 进度记录失败不阻断跳转 */
  }
  setTimeout(() => router.push(target), 300)
}

watch(() => routeParam.params.id, load)
onMounted(load)
</script>

<style scoped>
/* 对齐原型 route-detail.html */
.rd-hero {
  background: var(--ink);
  background-image:
    linear-gradient(rgba(246, 242, 233, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(246, 242, 233, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  border-radius: var(--radius-lg);
  padding: 24px;
  display: flex;
  gap: 22px;
  color: var(--paper);
  margin-bottom: 20px;
}
.rd-cover {
  width: 66px;
  height: 66px;
  flex-shrink: 0;
  border: 1.5px dashed var(--amber);
  border-radius: var(--radius);
  background: rgba(246, 242, 233, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
}
.rd-hero-body {
  flex: 1;
  min-width: 0;
}
.rd-hero-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}
.rd-title {
  margin: 4px 0 0;
  font-size: 25px;
  color: var(--paper);
}
.rd-actions {
  text-align: right;
  flex-shrink: 0;
}
.rd-guest-note {
  font-size: 11px;
  color: rgba(246, 242, 233, 0.6);
  margin-top: 7px;
}
.rd-ghost {
  border-color: rgba(246, 242, 233, 0.4);
  color: var(--paper);
  background: transparent;
}
.rd-desc {
  font-size: 13px;
  color: rgba(246, 242, 233, 0.75);
  max-width: 640px;
  line-height: 1.7;
  margin: 10px 0 14px;
}
.rd-progress {
  max-width: 560px;
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 6px;
}
.rd-progress b {
  color: var(--amber);
}
.progress-track {
  height: 8px;
  background: rgba(246, 242, 233, 0.18);
  border-radius: 999px;
  overflow: hidden;
  max-width: 560px;
}
.progress-fill {
  height: 100%;
  background: var(--cyan);
  border-radius: 999px;
  transition: width 0.3s;
}
.progress-fill.amber {
  background: var(--amber);
}
.rd-badges {
  display: flex;
  gap: 7px;
  margin-top: 13px;
  flex-wrap: wrap;
}
.rd-badges .badge-ink {
  background: rgba(246, 242, 233, 0.16);
  color: var(--paper);
}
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
.link-inline {
  color: var(--cyan);
  font-weight: 700;
  cursor: pointer;
}
.stage-card {
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  overflow: hidden;
}
.stage-head {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 13px 18px;
  border-bottom: 1px dashed var(--line);
}
.stage-head-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  font-size: 15px;
  flex-wrap: wrap;
}
.stage-no {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--ink);
  color: var(--paper);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
}
.subject-tag {
  background: var(--cyan-tint);
  border: 1px solid rgba(15, 143, 168, 0.35);
  color: var(--cyan-2);
  border-radius: 999px;
  padding: 1px 9px;
  font-size: 11px;
  font-weight: 600;
  flex-shrink: 0;
}
.stage-track {
  width: 180px;
  max-width: 180px;
  background: var(--paper-3);
}
.course-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 18px;
  cursor: pointer;
  border-bottom: 1px solid rgba(220, 213, 194, 0.5);
  transition: background 0.12s;
}
.course-row:last-child {
  border-bottom: none;
}
.course-row:hover {
  background: var(--cyan-tint);
  box-shadow: inset 0 0 0 1px var(--cyan);
}
.course-cover {
  width: 96px;
  height: 54px;
  border-radius: 7px;
  border: 1px solid var(--line);
  background: var(--paper-3);
  position: relative;
  overflow: visible;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}
.course-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 6px;
}
.status-dot {
  position: absolute;
  right: -4px;
  bottom: -4px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #b0a894;
  border: 2px solid var(--paper-2);
}
.status-dot.started {
  background: var(--cyan);
}
.status-dot.done {
  background: var(--green);
}
.course-info {
  flex: 1;
  min-width: 0;
}
.course-title {
  font-size: 13.5px;
  font-weight: 700;
}
.course-sub {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-soft);
}
.kp-tag {
  background: var(--paper-3);
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 1px 8px;
  font-size: 11px;
  color: var(--ink-soft);
}
.course-arrow {
  color: var(--ink-soft);
  font-size: 16px;
}
.btn-accent {
  background: var(--amber);
  color: #2b1b00;
  border: none;
}
.st-foot-note {
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: center;
  text-align: center;
  font-size: 12px;
  color: var(--ink-soft);
  margin-top: 18px;
  line-height: 1.7;
}
</style>
