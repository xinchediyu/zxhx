<template>
  <div v-if="course">
    <!-- 深色课程头卡 -->
    <div class="cd-head">
      <div class="cd-cover">
        <!-- 封面只用 B 站视频封面 video.cover_url（已转存 OSS）；缺失/加载失败用默认 SVG 占位 -->
        <img
          :src="course.video?.cover_url || '/default-cover.svg'"
          alt=""
          @error="onCoverError"
        >
      </div>
      <div class="cd-head-body">
        <div class="kicker kicker-amber">Course · 课程详情</div>
        <h1 class="cd-title">{{ course.course_name }}</h1>
        <div class="cd-badges">
          <span v-if="course.video?.bv_code" class="cd-chip num">BV：{{ course.video.bv_code }}</span>
          <span v-if="course.video?.up_name" class="cd-chip">UP 主：{{ course.video.up_name }}</span>
          <span v-if="course.video?.duration_sec" class="cd-chip num">
            时长：{{ fmtDuration(course.video.duration_sec) }}
          </span>
          <span class="badge" :class="progressBadge">{{ progressText }}</span>
          <span class="badge badge-green">本课程视频有效</span>
        </div>
      </div>
    </div>

    <!-- 双栏信息区 -->
    <div class="cd-grid">
      <!-- 左：课程信息 -->
      <div class="card card-pad">
        <div class="kicker">Info · 课程信息</div>
        <div class="info-list">
          <div class="info-row">
            <span>课程标题</span>
            <b>{{ course.course_name }}</b>
          </div>
          <div class="info-row">
            <span>B 站视频</span>
            <b class="num" style="font-family: Consolas">{{ course.video?.bv_code || '—' }}</b>
          </div>
          <div class="info-row">
            <span>UP 主</span>
            <b>{{ course.video?.up_name || '—' }}</b>
          </div>
          <div class="info-row">
            <span>视频时长</span>
            <b>{{ fmtDuration(course.video?.duration_sec) }}</b>
          </div>
          <div v-if="routeIdFromQuery && ownerRoute" class="info-row">
            <span>所属路线</span>
            <b>
              <a href="javascript:;" class="route-link" @click="$router.push(`/student/routes/${ownerRoute.id}`)">
                🧭 {{ ownerRoute.route_name }}
              </a>
            </b>
          </div>
          <div class="info-row">
            <span>所属阶段</span>
            <b>{{ stageName }}</b>
          </div>
          <div class="info-row">
            <span>知识点</span>
            <span class="kp-list">
              <span
                v-for="kp in course.knowledge_points || []"
                :key="kp.id"
                class="tag"
              >{{ kp.kp_name }}</span>
              <span v-if="!course.knowledge_points?.length" class="muted">—</span>
            </span>
          </div>
        </div>
        <p v-if="course.description" class="muted" style="font-size: 13px; line-height: 1.7; margin-top: 12px">
          {{ course.description }}
        </p>
      </div>

      <!-- 右列 -->
      <div class="cd-side">
        <!-- 操作框 -->
        <div class="action-box">
          <template v-if="store.isLoggedIn">
            <div class="kicker">Actions · 学习操作</div>
            <button class="btn btn-accent btn-lg action-main" @click="watchVideo">
              ▶ 去 B 站观看
            </button>
            <button
              class="btn btn-primary action-main"
              :disabled="isDone"
              @click="markComplete"
            >{{ isDone ? '已标记学完 ✓' : '标记已学完' }}</button>
            <div class="action-note">点击跳转即记「已开始」；学完后手动标记「已学完」计入进度</div>
          </template>
          <template v-else>
            <div class="kicker">Guest · 访客只读</div>
            <button class="btn btn-accent btn-lg action-main" @click="watchVideoGuest">
              ▶ 去 B 站观看
            </button>
            <button class="btn btn-primary action-main" @click="goLogin">
              登录后可标记已学完
            </button>
            <div class="action-note">B 站外链对访客放行；学习进度记录需登录</div>
          </template>
        </div>

        <!-- 进度联动（带 routeId：原型「路线总进度」形态；直链降级：本课程学习状态） -->
        <div class="card card-pad">
          <div class="kicker">Progress · 进度联动</div>
          <template v-if="routeStat && ownerRoute">
            <div class="prog-label">路线「{{ ownerRoute.route_name }}」总进度</div>
            <div class="prog-value num">
              {{ routeStat.pct }}<small>%</small>
            </div>
            <div class="muted" style="font-size: 12px; margin-bottom: 8px">
              {{ routeStat.done }} / {{ routeStat.total }} 门课程已完成
            </div>
            <div class="progress-track" style="background: var(--paper-3)">
              <div class="progress-fill" :style="{ width: routeStat.pct + '%' }"></div>
            </div>
          </template>
          <template v-else>
            <div class="prog-label">本课程学习状态</div>
            <div class="prog-value num">
              {{ isDone ? '100' : progressState === 'started' ? '进行中' : '0' }}
              <small v-if="isDone">%</small>
            </div>
            <div class="muted" style="font-size: 12px; margin-bottom: 8px">
              {{ isDone ? '已完成本课程' : progressState === 'started' ? '已开始，待标记学完' : '尚未开始学习' }}
            </div>
            <div class="progress-track" style="background: var(--paper-3)">
              <div
                class="progress-fill"
                :style="{ width: isDone ? '100%' : progressState === 'started' ? '50%' : '0%' }"
              ></div>
            </div>
          </template>
        </div>

        <!-- 失效口径提示 -->
        <div class="notice notice-cyan">
          <span class="icon">🛡</span>
          <div style="font-size: 12px">
            <b>失效隐藏口径</b>：课程视频失效时前台<b>直接隐藏</b>该课程（不展示、不可学），且
            <b>不计入</b> 阶段 / 路线完成度分母。本课程状态：<span class="badge badge-green">本课程视频有效</span>
          </div>
        </div>
      </div>
    </div>

    <div class="muted" style="font-size: 12px; margin-top: 18px; line-height: 1.7">
      进度口径：点击跳转 B 站记「已开始」；学员手动标记「已学完」计课程完成；
      阶段 / 路线完成度 = 课程完成比例（失效隐藏课程不计入分母）。
    </div>
  </div>
  <div v-else class="muted" style="padding: 60px 0; text-align: center">
    {{ loadError || '加载中…' }}
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute as useRouteStore, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCourseDetail, getRouteDetail, markCourseStart, markCourseComplete } from '@/api/student/route'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const router = useRouter()
const routeParam = useRouteStore()

const course = ref(null)
const ownerRoute = ref(null)
const loadError = ref('')

/** 路线详情跳转携带的 routeId（直链进入为 null → 进度卡降级为课程状态） */
const routeIdFromQuery = computed(() => routeParam.query.route || null)

/** 所属阶段（在路线详情 stages 中找含本课程的阶段） */
const ownerStage = computed(() => {
  if (!ownerRoute.value || !course.value) return null
  return (ownerRoute.value.stages || []).find(
    (s) => (s.courses || []).some((c) => c.id === course.value.id)) || null
})

const stageName = computed(() => {
  if (ownerStage.value) return ownerStage.value.stage_name
  // 契约 C-A3-03 不返回阶段名，仅 stage_id；直链进入时占位提示
  return course.value?.stage_id ? `阶段 #${course.value.stage_id}` : '—'
})

/** 路线总进度（原型 Progress 卡：N/M 门课程 · P%） */
const routeStat = computed(() => {
  if (!ownerRoute.value) return null
  const all = (ownerRoute.value.stages || []).flatMap((s) => s.courses || [])
  if (!all.length) return { done: 0, total: 0, pct: 0 }
  const done = all.filter((c) => {
    const p = c.progress
    return p && typeof p === 'object' && !p.login_required && p.status === 2
  }).length
  return { done, total: all.length, pct: Math.round((done / all.length) * 100) }
})

const progressState = computed(() => {
  const p = course.value?.progress
  if (!p || (typeof p === 'object' && p.login_required)) return 'none'
  return p.status === 2 ? 'done' : p.status === 1 ? 'started' : 'none'
})

const isDone = computed(() => progressState.value === 'done')
const progressText = computed(() =>
  ({ done: '已学完', started: '已开始', none: '未开始' })[progressState.value])
const progressBadge = computed(() =>
  ({ done: 'badge-green', started: 'badge-cyan', none: 'badge-line' })[progressState.value])

function fmtDuration(sec) {
  if (sec == null) return '—'
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)
  return h > 0 ? `${h}h ${m}min` : `${m}min`
}

/** 封面加载失败（B 站原地址 404 / OSS 异常）→ 切默认 SVG 占位（dataset 防死循环） */
function onCoverError(e) {
  const img = e.target
  if (img.dataset.fallback) return
  img.dataset.fallback = '1'
  img.src = '/default-cover.svg'
}

async function load() {
  loadError.value = ''
  ownerRoute.value = null
  try {
    course.value = await getCourseDetail(routeParam.params.id)
  } catch (err) {
    loadError.value = err.message || '课程不存在或不可见（可能视频已失效）'
    return
  }
  // 带 routeId 进入：拉路线详情聚合「路线总进度 / 所属阶段名 / 所属路线」（原型形态）
  const rid = routeParam.query.route
  if (rid) {
    ownerRoute.value = await getRouteDetail(rid).catch(() => null)
  }
}

function openBilibili() {
  const bv = course.value?.video?.bv_code
  if (bv) window.open(`https://www.bilibili.com/video/${bv}`, '_blank')
}

async function watchVideo() {
  // 总是调用（后端幂等刷 update_time）：点开即最近活动，供「继续学习」排序（2026-12-30 拍板）
  const wasNone = progressState.value === 'none'
  try {
    await markCourseStart(course.value.id)
    if (wasNone) {
      ElMessage.success('已记录学习开始')
      course.value.progress = { status: 1, start_time: new Date().toISOString(), complete_time: null }
    }
  } catch {
    /* 不阻断外链 */
  }
  openBilibili()
}

function watchVideoGuest() {
  ElMessage.warning('登录后才会记录你的学习进度')
  openBilibili()
}

async function markComplete() {
  try {
    await markCourseComplete(course.value.id)
    ElMessage.success('已标记学完')
    setTimeout(() => ElMessage.success('进度已联动，回到路线详情可查看完成度更新'), 800)
    const doneProgress = {
      status: 2,
      start_time: course.value.progress?.start_time || new Date().toISOString(),
      complete_time: new Date().toISOString(),
    }
    course.value.progress = doneProgress
    // 同步路线详情快照中本课程的进度 → 「路线总进度」卡实时重算（2026-12-30 修：原需手动刷新）
    if (ownerRoute.value) {
      for (const st of (ownerRoute.value.stages || [])) {
        const hit = (st.courses || []).find((c) => c.id === course.value.id)
        if (hit) hit.progress = doneProgress
      }
    }
  } catch (err) {
    ElMessage.error(err.message || '标记失败')
  }
}

function goLogin() {
  router.push(`/student/login?redirect=/student/courses/${routeParam.params.id}`)
}

watch(() => routeParam.params.id, load)
watch(() => routeParam.query.route, load)
onMounted(load)
</script>

<style scoped>
/* 对齐原型 course-detail.html */
.cd-head {
  background: var(--ink);
  background-image:
    linear-gradient(rgba(246, 242, 233, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(246, 242, 233, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  border-radius: var(--radius-lg);
  padding: 22px;
  display: flex;
  gap: 22px;
  color: var(--paper);
  margin-bottom: 20px;
}
.cd-cover {
  width: 220px;
  height: 124px;
  flex-shrink: 0;
  border-radius: 10px;
  border: 1px solid rgba(246, 242, 233, 0.35);
  overflow: hidden;
  background: rgba(246, 242, 233, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34px;
}
.cd-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cd-head-body {
  flex: 1;
  min-width: 0;
}
.cd-title {
  margin: 5px 0 12px;
  font-size: 24px;
  color: var(--paper);
}
.cd-badges {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.cd-chip {
  background: rgba(246, 242, 233, 0.14);
  border-radius: 999px;
  padding: 4px 12px;
  font-size: 12px;
  color: var(--paper);
}
.cd-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 18px;
  align-items: start;
}
@media (max-width: 960px) {
  .cd-grid {
    grid-template-columns: 1fr;
  }
}
.info-list {
  margin-top: 12px;
}
.info-row {
  display: flex;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
  align-items: center;
}
.info-row:last-child {
  border-bottom: none;
}
.info-row > span:first-child {
  width: 92px;
  color: var(--ink-soft);
  flex-shrink: 0;
}
.kp-list {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.tag {
  background: var(--cyan-tint);
  border: 1px solid rgba(15, 143, 168, 0.35);
  color: var(--cyan-2);
  border-radius: 999px;
  font-size: 11.5px;
  padding: 2px 9px;
}
.cd-side {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.action-box {
  border: 1.5px dashed var(--line-strong);
  border-radius: var(--radius-lg);
  background: rgba(255, 253, 248, 0.7);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.action-main {
  width: 100%;
}
.btn-lg {
  padding: 13px 18px;
  font-size: 15px;
}
.action-note {
  font-size: 11.5px;
  color: var(--ink-soft);
  text-align: center;
}
.prog-label {
  font-size: 13px;
  color: var(--ink-soft);
  margin-top: 10px;
}
.prog-value {
  font-size: 40px;
  font-weight: 700;
  color: var(--cyan);
  line-height: 1.1;
}
.prog-value small {
  font-size: 18px;
}
.progress-track {
  height: 9px;
  background: var(--paper-3);
  border-radius: 999px;
  overflow: hidden;
}
.progress-fill {
  height: 100%;
  background: var(--cyan);
  border-radius: 999px;
  transition: width 0.3s;
}
.notice-cyan {
  background: var(--cyan-tint);
  border: 1px solid rgba(15, 143, 168, 0.35);
  border-radius: var(--radius);
  padding: 11px 15px;
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: var(--cyan-2);
}
.btn-accent {
  background: var(--amber);
  color: #2b1b00;
  border: none;
}
.route-link {
  color: var(--cyan-2);
  cursor: pointer;
  font-weight: 700;
}
</style>
