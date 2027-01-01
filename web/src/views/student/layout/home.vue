<template>
  <div>
    <!-- Hero 头卡（登录/访客两态） -->
    <div class="home-hero">
      <div class="hero-body">
        <div class="kicker kicker-amber">
          {{ store.isLoggedIn ? 'Welcome Aboard · 欢迎回来' : 'Guest Voyage · 访客浏览' }}
        </div>
        <h1 class="hero-title">
          {{ store.isLoggedIn
            ? `${displayName}，继续你的学习航线`
            : '规划你的学习航线' }}
        </h1>
        <p class="hero-sub">{{ heroSub }}</p>
        <div class="hero-stats">
          <template v-if="store.isLoggedIn && stats">
            <div class="hero-stat">
              <b class="num amber">{{ studyRate }}%</b>
              <span>在学路线进度</span>
            </div>
            <div class="hero-stat">
              <b class="num amber">{{ stats.practice_count }}</b>
              <span>累计刷题</span>
            </div>
            <div class="hero-stat">
              <b class="num amber">{{ stats.interview_count }}</b>
              <span>模拟面试场次</span>
            </div>
          </template>
          <template v-else>
            <div class="hero-stat">
              <b class="num amber">{{ publicRoutes.length }}</b>
              <span>精品学习路线</span>
            </div>
            <div class="hero-stat">
              <b class="num amber">{{ totalCourses }}</b>
              <span>配套课程</span>
            </div>
            <div class="hero-stat">
              <b class="num amber">AI</b>
              <span>模拟面试官</span>
            </div>
          </template>
        </div>
      </div>
      <router-link v-if="!store.isLoggedIn" to="/student/register" class="btn btn-accent hero-cta">
        立即注册 →
      </router-link>
    </div>

    <!-- 学习概览 -->
    <div class="section-head">
      <div>
        <div class="kicker">Overview · 学习概览</div>
        <h2>{{ store.isLoggedIn ? '你的学习甲板' : '个性化区块（登录后可见）' }}</h2>
      </div>
    </div>

    <!-- 登录态：双栏 + 通栏 -->
    <template v-if="store.isLoggedIn">
      <div class="home-grid">
        <div class="home-col">
<!-- 左上：继续学习（对齐原型：左内容右按钮 + 路线总进度条） -->
        <div class="card card-pad">
          <template v-if="continueLearning">
            <div class="continue-head">
              <div>
                <div class="kicker">Continue · 继续学习</div>
                <h3 class="block-title">
                  {{ continueLearning.route_name }} · {{ continueLearning.stage_name }}
                </h3>
                <p class="muted" style="font-size: 12.5px; margin: 6px 0 0">
                  上次学到：{{ continueLearning.course_name }}
                </p>
              </div>
              <button
                class="btn btn-primary"
                @click="$router.push(`/student/courses/${continueLearning.course_id}?route=${continueLearning.route_id}`)"
              >继续学习 →</button>
            </div>
            <div v-if="continueRouteStat" class="continue-progress">
              <div class="continue-progress-head">
                <span class="muted" style="font-size: 12px">路线总进度</span>
                <b class="num" style="font-size: 12.5px; color: var(--cyan-2)">
                  {{ continueRouteStat.completed_count }} / {{ continueRouteStat.total_count }} 门课程 ·
                  {{ pct(continueRouteStat.rate) }}%
                </b>
              </div>
              <div class="progress-track" style="background: var(--paper-3)">
                <div class="progress-fill" :style="{ width: pct(continueRouteStat.rate) + '%' }"></div>
              </div>
            </div>
            <div v-else class="block-foot muted">
              当前状态：{{ continueLearning.progress_status === 2 ? '已学完' : '已开始' }}
            </div>
          </template>
          <div v-else class="empty-block">
            <div>还没有学习记录，快去学习吧</div>
            <!-- 已选路线（在学非空）只差开始学，不再引导去选路线 -->
            <button
              v-if="!myRoutes.length"
              class="btn btn-ghost btn-sm"
              @click="$router.push('/student/routes')"
            >
              去选路线
            </button>
          </div>
        </div>

<!-- 左下：学习进度概览（对齐原型：在学路线进度条列表） -->
        <div class="card card-pad">
          <div class="kicker">Progress · 学习进度概览</div>
          <div v-if="routeMinis.length" class="route-mini-list">
            <div v-for="r in routeMinis" :key="r.id" class="route-mini">
              <div class="route-icon">{{ routeEmoji(r.id) }}</div>
              <div class="route-mini-body">
                <div class="route-mini-head">
                  <b style="font-size: 13.5px">{{ r.name }}</b>
                  <span class="num" style="font-size: 12.5px; color: var(--cyan-2); font-weight: 700">
                    {{ r.rate }}%
                  </span>
                </div>
                <div class="progress-track" style="background: var(--paper-3)">
                  <div class="progress-fill" :style="{ width: r.rate + '%' }"></div>
                </div>
              </div>
            </div>
          </div>
          <div v-else class="empty-block">
            暂无在学路线——加入路线后这里会展示进度概览
          </div>
        </div>
        </div>
        <div class="home-col">
<!-- 右上：待复习错题（对齐原型：大数字 + 去复习 + ⏰今日复习 notice） -->
        <div class="card card-pad">
          <div class="kicker">Review · 待复习错题</div>
          <template v-if="wrongReview && Number(wrongReview.today_count) > 0">
            <div class="review-head">
              <div>
                <div class="stat-value amber" style="font-size: 34px">
                  {{ wrongReview.today_count }} <span class="unit" style="font-size: 14px">道待复习</span>
                </div>
                <div class="muted" style="font-size: 11.5px; margin-top: 4px">
                  刷题答错的题目会自动进入错题本
                </div>
              </div>
              <div style="flex: 1"></div>
              <button class="btn btn-accent btn-sm" @click="gotoWrongbook">去复习</button>
            </div>
            <div class="notice notice-amber" style="margin-top: 14px; padding: 10px 13px">
              <span class="icon">⏰</span>
              <div>
                <b>建议今日复习</b>（固定间隔 3 天）<br>
                <span style="font-size: 12px">
                  {{ wrongReview.top_items?.length
                    ? `「${wrongReview.top_items[0].content || `题目 #${wrongReview.top_items[0].question_id}`}」已到期，建议今天巩固。`
                    : '错题已到期，建议今天巩固。' }}
                </span>
              </div>
            </div>
          </template>
          <div v-else-if="wrongReview" class="empty-block">
            <div>暂无错题</div>
            <div class="muted" style="font-size: 12.5px">刷题答错的题目会自动进入错题本</div>
          </div>
          <div v-else class="empty-block">加载中…</div>
        </div>

<!-- 右下：近期面试（记录列表接口 C-A7 属批 4 未实现 → 占位） -->
        <div class="card card-pad">
          <div class="kicker">Interview · 近期面试</div>
          <div class="empty-block">
            <div>该功能暂未实现，敬请期待</div>
            <div class="muted" style="font-size: 12.5px">发起 AI 模拟面试，检验你的技能掌握度</div>
          </div>
        </div>
        </div>
      </div>
      <!-- 通栏：轻推荐 -->
      <div class="card card-pad mt-16">
        <div class="kicker">Recommend · 轻推荐</div>
        <template v-if="recommendations?.items?.length">
          <div
            v-for="(it, i) in recommendations.items"
            :key="i"
            class="reco-row"
          >
            <div class="reco-icon">{{ it.target_type === 'route' ? '🧭' : '📺' }}</div>
            <div class="reco-body">
              <div class="reco-reason">{{ it.reason }}</div>
              <div class="reco-title">
                {{ it.target_name }}
                <span class="badge badge-cyan">{{ it.target_type === 'route' ? '路线' : it.target_type }}</span>
              </div>
            </div>
            <button class="btn btn-ghost btn-sm" @click="gotoRef(it.target_ref)">去学习</button>
          </div>
          <div class="muted" style="font-size: 12px; margin-top: 10px">
            * 规则推荐兜底（source=rule）：错题知识点 → 对应课程 / 练习
          </div>
        </template>
        <div v-else class="empty-block">暂无推荐——学习、刷题后这里会出现个性化推荐</div>
      </div>
    </template>

    <!-- 访客态：两个锁定卡 -->
    <template v-else>
      <div class="home-grid">
        <div class="lock-card">
          <div class="lock-icon">🔒</div>
          <b>继续学习 / 学习进度</b>
          <p class="muted">登录后可一键回到上次学习的路线与课程</p>
          <router-link to="/student/login?redirect=/student/home" class="btn btn-ghost btn-sm">
            登录后可见
          </router-link>
        </div>
        <div class="lock-card">
          <div class="lock-icon">🔒</div>
          <b>待复习错题 / 近期面试 / 轻推荐</b>
          <p class="muted">登录后查看你的错题、面试报告与个性化推荐</p>
          <router-link to="/student/login?redirect=/student/home" class="btn btn-ghost btn-sm">
            登录后可见
          </router-link>
        </div>
      </div>

      <!-- 热门学习路线（访客只读） -->
      <div class="section-head mt-16">
        <div>
          <div class="kicker">Routes · 学习路线速览</div>
          <h2>热门学习路线（只读浏览）</h2>
        </div>
      </div>
      <div v-if="publicRoutes.length" class="route-grid">
        <div
          v-for="r in publicRoutes"
          :key="r.id"
          class="route-card"
          @click="$router.push(`/student/routes/${r.id}`)"
        >
          <div class="route-card-top">
            <div class="route-cover">🧭</div>
          </div>
          <h3 class="route-name">{{ r.route_name }}</h3>
          <p class="route-desc">{{ r.description || '暂无路线介绍' }}</p>
          <div class="route-meta">
            <span class="badge badge-cyan num">{{ r.stage_count ?? 0 }} 个阶段</span>
            <span class="badge badge-line num">{{ r.course_count ?? 0 }} 门课程</span>
          </div>
        </div>
      </div>
      <div v-else class="muted" style="padding: 24px 0">路线上架后会展示在这里，敬请期待</div>
    </template>

    <!-- 新手引导（P1 · FR-HOME-06，对齐原型 openGuide 三步卡片） -->
    <div v-if="guideVisible" class="guide-overlay" @click.self="closeGuide(false)">
      <div class="guide-modal">
        <div class="kicker">Onboarding · 新手引导</div>
        <h3 class="guide-title">三步开启你的学习航线</h3>
        <div class="guide-steps">
          <div class="guide-step">
            <div class="n">1</div>
            <h4>选择技术方向</h4>
            <p>挑选一条学习路线，系统为你编排阶段与课程</p>
          </div>
          <div class="guide-step">
            <div class="n">2</div>
            <h4>开始刷题练习</h4>
            <p>按知识点练习，暴露薄弱点、沉淀错题本</p>
          </div>
          <div class="guide-step">
            <div class="n">3</div>
            <h4>AI 面试检验</h4>
            <p>模拟真实面试拿反馈，报告驱动精准提升</p>
          </div>
        </div>
        <div class="guide-foot">
          <button class="btn btn-ghost" @click="skipGuide">跳过引导</button>
          <button class="btn btn-primary" @click="startGuide">开始学习</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getHome } from '@/api/student/home'
import { listMyRoutes } from '@/api/student/route'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const router = useRouter()

const home = ref(null)
const myRoutes = ref([])

const displayName = computed(() =>
  store.profile?.nickname || store.profile?.username || '同学')
const login = computed(() => home.value?.login || false)
const stats = computed(() => home.value?.learning_stats || null)
const continueLearning = computed(() => {
  const c = home.value?.continue_learning
  return c && !c.login_required ? c : null
})
const wrongReview = computed(() => {
  const w = home.value?.wrong_review
  return w && !w.login_required ? w : null
})
const recommendations = computed(() => {
  const r = home.value?.recommendations
  return r && !r.login_required ? r : null
})
const publicRoutes = computed(() => home.value?.public_routes || [])
const totalCourses = computed(() =>
  publicRoutes.value.reduce((n, r) => n + Number(r.course_count || 0), 0))

/** 继续学习对应路线的进度（hero 文案 % + 继续学习卡进度条） */
const continueRouteStat = computed(() => {
  const rid = continueLearning.value?.route_id
  if (!rid) return null
  const hit = myRoutes.value.find((m) => m.route?.id === rid)
  return hit?.progress || null
})

/** 后端 progress.rate 为 0~1 比例（4/11=0.3636）→ 显示用整数百分比 */
function pct(rate) {
  return Math.round((rate ?? 0) * 100)
}

/** hero 登录态副文案（对齐原型：你的「XX」路线已航行 N%） */
const heroSub = computed(() => {
  if (!store.isLoggedIn) {
    return '「学 → 练 → 测 → 评 → 荐」完整学习闭环，注册后开启个性化学习之旅。'
  }
  const stat = continueRouteStat.value
  const name = continueLearning.value?.route_name
  if (stat && name) {
    return `今天也要沿着航线前进。你的「${name}」路线已航行 ${pct(stat.rate)}%。`
  }
  return '今天也要沿着航线前进。学 → 练 → 测 → 评 → 荐，一步一个脚印。'
})

/** hero stats 第一项：在学路线进度（myRoutes 平均完成率，整数百分比） */
const studyRate = computed(() => {
  const list = myRoutes.value.map((m) => m.progress?.rate ?? 0)
  if (!list.length) return 0
  return Math.round((list.reduce((a, b) => a + b, 0) / list.length) * 100)
})

/** 路线进度条列表（进度概览卡，对齐原型 route-mini；rate 已转整数百分比） */
const routeMinis = computed(() =>
  myRoutes.value.filter((m) => m.route).map((m) => ({
    id: m.route.id,
    name: m.route.route_name,
    rate: pct(m.progress?.rate),
  })))

const EMOJIS = ['🧭', '🌐', '☕', '📊', '🐍', '🚀', '📚', '🎯']
function routeEmoji(id) {
  const idx = Math.abs(String(id).charCodeAt(0) || 0) % EMOJIS.length
  return EMOJIS[idx]
}

function gotoRef(refPath) {
  if (!refPath) return
  // 前端路由为 hash 模式且带 /student 前缀，按契约 target_ref 映射
  const path = refPath.startsWith('/student') ? refPath : `/student${refPath}`
  router.push(path)
}

/** 错题本页面未做（批 3），入口占位 */
function gotoWrongbook() {
  ElMessage.info('该功能暂未实现，敬请期待')
}

/** 新手引导（P1 · FR-HOME-06，对齐原型 openGuide：三步卡片，首次进入弹出） */
const guideVisible = ref(false)
const GUIDE_KEY = 'sr-guide-done'
function openGuide() {
  guideVisible.value = true
}
function closeGuide(mark) {
  guideVisible.value = false
  if (mark) localStorage.setItem(GUIDE_KEY, '1')
}
function skipGuide() {
  closeGuide(true)
  ElMessage.success('已跳过引导，可从演示面板重播')
}
function startGuide() {
  closeGuide(true)
  router.push('/student/routes')
}

onMounted(async () => {
  try {
    home.value = await getHome()
  } catch {
    home.value = { login: false, public_routes: [] }
  }
  // 登录态补全 profile（hero 昵称）+ 在学路线进度（hero%/进度条列表）
  if (store.isLoggedIn) {
    if (!store.profile) store.loadProfile().catch(() => {})
    listMyRoutes({ status: 1, pageSize: 100 })
      .then((d) => { myRoutes.value = d.list || [] })
      .catch(() => { myRoutes.value = [] })
    // 首次进入弹出新手引导（仅已登录学员，同原型）
    if (!localStorage.getItem(GUIDE_KEY)) setTimeout(openGuide, 600)
  }
})
</script>

<style scoped>
/* 对齐原型 home.html */
.home-hero {
  position: relative;
  background: var(--ink);
  background-image:
    linear-gradient(rgba(246, 242, 233, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(246, 242, 233, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  border-radius: var(--radius-lg);
  padding: 30px 28px;
  color: var(--paper);
  margin-bottom: 26px;
}
.hero-title {
  margin: 7px 0 8px;
  font-size: 27px;
  color: var(--paper);
}
.hero-sub {
  font-size: 13.5px;
  color: rgba(246, 242, 233, 0.75);
  max-width: 560px;
  line-height: 1.7;
  margin: 0;
}
.hero-stats {
  display: flex;
  gap: 44px;
  margin-top: 22px;
}
.hero-stat {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.hero-stat b {
  font-size: 34px;
  line-height: 1;
}
.hero-stat b.amber {
  color: var(--amber);
}
.hero-stat span {
  font-size: 12px;
  color: rgba(246, 242, 233, 0.65);
}
.hero-cta {
  position: absolute;
  right: 30px;
  top: 50%;
  transform: translateY(-50%);
}
.home-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
  align-items: start;
}
/* 两列结构（对齐原型 two-col：列内卡自然高度，避免行拉伸留白） */
.home-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}
@media (max-width: 960px) {
  .home-grid {
    grid-template-columns: 1fr;
  }
}
/* 进度条（对齐原型 progress-track/fill） */
.progress-track {
  height: 8px;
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
.block-title {
  margin: 10px 0 0;
  font-size: 16px;
}
.block-foot {
  font-size: 12px;
  margin-top: 12px;
  border-top: 1px dashed var(--line);
  padding-top: 9px;
}
.review-head {
  display: flex;
  align-items: baseline;
  margin-top: 10px;
}
.review-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  background: var(--amber-tint);
  border: 1px solid rgba(227, 155, 45, 0.35);
  border-radius: var(--radius);
  padding: 9px 12px;
  margin-top: 9px;
  font-size: 13px;
}
.review-content {
  font-weight: 700;
}
.stat-mini-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 12px;
}
.stat-mini {
  background: var(--paper-3);
  border-radius: var(--radius);
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.stat-mini b {
  font-size: 22px;
}
.stat-mini b.cyan {
  color: var(--cyan);
}
.stat-mini span {
  font-size: 11.5px;
  color: var(--ink-soft);
}
.interview-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--paper-3);
  border-radius: var(--radius);
  padding: 12px 14px;
  margin-top: 10px;
  font-size: 13px;
}
.reco-row {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}
.reco-row:last-of-type {
  border-bottom: none;
}
.reco-icon {
  width: 38px;
  height: 38px;
  border-radius: var(--radius);
  background: var(--cyan-tint);
  border: 1px solid rgba(15, 143, 168, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}
.reco-body {
  flex: 1;
  min-width: 0;
}
.reco-reason {
  font-size: 12px;
  color: var(--amber-deep);
  font-weight: 700;
}
.reco-title {
  font-size: 14px;
  font-weight: 700;
  margin-top: 3px;
  display: flex;
  gap: 8px;
  align-items: center;
}
.lock-card {
  border: 1.5px dashed var(--line-strong);
  border-radius: var(--radius-lg);
  background: rgba(255, 253, 248, 0.7);
  padding: 26px 22px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 9px;
}
.lock-icon {
  font-size: 30px;
}
.lock-card p {
  font-size: 13px;
  margin: 0;
}
.route-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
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
  padding: 17px;
  cursor: pointer;
  transition: box-shadow 0.15s, transform 0.15s;
}
.route-card:hover {
  box-shadow: var(--shadow);
  transform: translateY(-2px);
}
.route-cover {
  width: 54px;
  height: 54px;
  border: 1.5px dashed var(--cyan);
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  background: var(--cyan-tint);
}
.route-name {
  margin: 11px 0 5px;
  font-size: 16px;
}
.route-desc {
  font-size: 12.5px;
  color: var(--ink-soft);
  line-height: 1.6;
  min-height: 40px;
  margin: 0 0 10px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.route-meta {
  display: flex;
  gap: 7px;
}
.empty-block {
  padding: 22px 0;
  text-align: center;
  font-size: 13px;
  color: var(--ink-soft);
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: center;
}
.btn-accent {
  background: var(--amber);
  color: #2b1b00;
  border: none;
}
.mt-16 {
  margin-top: 16px;
}
/* 继续学习卡（原型：左内容右按钮 + 路线总进度条） */
.continue-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
}
.continue-progress {
  margin-top: 16px;
}
.continue-progress-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 12px;
  margin-bottom: 8px;
}
/* 进度概览卡（原型 route-mini 列表） */
.route-mini-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
}
.route-mini {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 13px 0;
  border-bottom: 1px dashed var(--line);
}
.route-mini:last-child {
  border-bottom: none;
}
.route-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  flex-shrink: 0;
  background: var(--cyan-tint);
  border: 1.5px dashed var(--cyan);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}
.route-mini-body {
  flex: 1;
  min-width: 0;
}
.route-mini-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
}
/* 今日复习 notice（原型 notice-amber） */
.notice-amber {
  background: var(--amber-tint);
  border: 1px solid rgba(227, 155, 45, 0.4);
  border-radius: var(--radius);
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: #6b5423;
}
.stat-value.amber {
  color: var(--amber);
  font-weight: 700;
}
/* 新手引导弹窗（对齐原型 modal） */
.guide-overlay {
  position: fixed;
  inset: 0;
  background: rgba(18, 40, 63, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  padding: 20px;
}
.guide-modal {
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  max-width: 720px;
  width: 100%;
  padding: 26px 28px;
}
.guide-title {
  margin: 8px 0 0;
  font-size: 19px;
}
.guide-steps {
  display: flex;
  gap: 14px;
  margin-top: 18px;
}
.guide-step {
  flex: 1;
  padding: 16px 14px;
  text-align: center;
  border: 1.5px solid var(--line);
  border-radius: var(--radius);
  background: var(--paper);
}
.guide-step .n {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  margin: 0 auto 10px;
  background: var(--ink);
  color: var(--paper);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 13px;
}
.guide-step h4 {
  font-size: 13.5px;
  margin: 0 0 5px;
}
.guide-step p {
  font-size: 11.5px;
  color: var(--ink-soft);
  line-height: 1.6;
  margin: 0;
}
.guide-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}
@media (max-width: 720px) {
  .guide-steps {
    flex-direction: column;
  }
}
</style>
