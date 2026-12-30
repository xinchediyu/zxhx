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
        <p class="hero-sub">
          {{ store.isLoggedIn
            ? '今天也要沿着航线前进。学 → 练 → 测 → 评 → 荐，一步一个脚印。'
            : '「学 → 练 → 测 → 评 → 荐」完整学习闭环，注册后开启个性化学习之旅。' }}
        </p>
        <div class="hero-stats">
          <template v-if="store.isLoggedIn && stats">
            <div class="hero-stat">
              <b class="num amber">{{ stats.learned_courses }}</b>
              <span>已学完课程</span>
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
        <!-- 左上：继续学习 -->
        <div class="card card-pad">
          <div class="kicker">Continue · 继续学习</div>
          <template v-if="continueLearning">
            <h3 class="block-title">
              {{ continueLearning.route_name }} · {{ continueLearning.stage_name }}
            </h3>
            <p class="muted" style="font-size: 13px; margin: 6px 0 14px">
              上次学到：{{ continueLearning.course_name }}
            </p>
            <button
              class="btn btn-primary"
              @click="$router.push(`/student/courses/${continueLearning.course_id}`)"
            >继续学习 →</button>
            <div class="block-foot muted">
              当前状态：{{ continueLearning.progress_status === 'completed' ? '已学完' : '已开始' }}
            </div>
          </template>
          <div v-else class="empty-block">
            <div>还没有学习记录</div>
            <button class="btn btn-ghost btn-sm" @click="$router.push('/student/routes')">
              去选路线
            </button>
          </div>
        </div>

        <!-- 右上：待复习错题 -->
        <div class="card card-pad">
          <div class="kicker">Review · 待复习错题</div>
          <template v-if="wrongReview">
            <div class="review-head">
              <b class="num amber" style="font-size: 34px">{{ wrongReview.today_count }}</b>
              <span class="muted" style="font-size: 13px"> 道待复习</span>
              <div style="flex: 1"></div>
              <button class="btn btn-accent btn-sm" @click="$router.push('/student/wrongbook')">
                去复习
              </button>
            </div>
            <div
              v-for="it in wrongReview.top_items"
              :key="it.question_id"
              class="review-item"
            >
              <span class="muted" style="font-size: 12px">⏰ 入本满 3 天</span>
              <span class="review-content">{{ it.content || `题目 #${it.question_id}` }}</span>
            </div>
            <div v-if="!wrongReview.top_items.length" class="empty-block">
              暂无错题——刷题答错的题目会自动进入错题本
            </div>
          </template>
          <div v-else class="empty-block">加载中…</div>
        </div>

        <!-- 左下：学习进度概览（契约 learning_stats 五计数） -->
        <div class="card card-pad">
          <div class="kicker">Progress · 学习进度概览</div>
          <div v-if="stats" class="stat-mini-grid">
            <div class="stat-mini">
              <b class="num cyan">{{ stats.learned_courses }}/{{ stats.total_courses }}</b>
              <span>已学完 / 总课程</span>
            </div>
            <div class="stat-mini">
              <b class="num">{{ stats.practice_count }}</b>
              <span>练习会话</span>
            </div>
            <div class="stat-mini">
              <b class="num">{{ stats.wrong_count }}</b>
              <span>错题本</span>
            </div>
            <div class="stat-mini">
              <b class="num">{{ stats.interview_count }}</b>
              <span>面试场次</span>
            </div>
          </div>
          <div v-else class="empty-block">加载中…</div>
        </div>

        <!-- 右下：近期面试 -->
        <div class="card card-pad">
          <div class="kicker">Interview · 近期面试</div>
          <template v-if="aiInterview">
            <div class="review-head">
              <b class="num cyan" style="font-size: 34px">{{ aiInterview.quota_remaining }}</b>
              <span class="muted" style="font-size: 13px"> / 5 今日剩余次数</span>
            </div>
            <div v-if="aiInterview.last_session_id" class="interview-row">
              <div>
                <b>最近一场面试</b>
                <div class="muted" style="font-size: 12px; margin-top: 4px">
                  会话 #{{ aiInterview.last_session_id }}
                </div>
              </div>
              <b
                class="num"
                :style="{ fontSize: '20px', color: scoreColor(aiInterview.last_overall_score) }"
              >{{ aiInterview.last_overall_score ?? '—' }}</b>
            </div>
            <div v-else class="empty-block">
              暂无面试记录——发起 AI 模拟面试，检验你的技能掌握度
            </div>
            <div style="margin-top: 10px">
              <button class="btn btn-ghost btn-sm" @click="$router.push('/student/interview-records')">
                全部记录 →
              </button>
            </div>
          </template>
          <div v-else class="empty-block">加载中…</div>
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
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getHome } from '@/api/student/home'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const router = useRouter()

const home = ref(null)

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
const aiInterview = computed(() => {
  const a = home.value?.ai_interview
  return a && !a.login_required ? a : null
})
const recommendations = computed(() => {
  const r = home.value?.recommendations
  return r && !r.login_required ? r : null
})
const publicRoutes = computed(() => home.value?.public_routes || [])
const totalCourses = computed(() =>
  publicRoutes.value.reduce((n, r) => n + (r.course_count || 0), 0))

function scoreColor(score) {
  if (score == null) return 'var(--ink-soft)'
  if (score >= 85) return 'var(--green)'
  if (score >= 70) return 'var(--amber-deep)'
  return 'var(--red)'
}

function gotoRef(refPath) {
  if (!refPath) return
  // 前端路由为 hash 模式且带 /student 前缀，按契约 target_ref 映射
  const path = refPath.startsWith('/student') ? refPath : `/student${refPath}`
  router.push(path)
}

onMounted(async () => {
  try {
    home.value = await getHome()
  } catch {
    home.value = { login: false, public_routes: [] }
  }
  // 登录态补全 profile（hero 昵称）
  if (store.isLoggedIn && !store.profile) {
    store.loadProfile().catch(() => {})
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
}
@media (max-width: 960px) {
  .home-grid {
    grid-template-columns: 1fr;
  }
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
</style>
