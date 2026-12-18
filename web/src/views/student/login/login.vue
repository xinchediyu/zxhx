<template>
  <div class="auth-layout">
    <!-- 左侧品牌视觉（对齐原型 student/login.html） -->
    <div class="auth-visual">
      <div class="kicker">SkillRoute AI · 智学航线</div>
      <h1>沿着航线，<br>抵达你想成为的<span class="hl">样子</span></h1>
      <p class="slogan">
        学习路线 · B 站课程 · 刷题练习 · 错题复盘 · AI 模拟面试 · 面试报告 · 学习推荐，一站式学习闭环。
      </p>
      <div class="voyage-list">
        <div class="voyage-item"><div class="voyage-dot">01</div>访客只读浏览，找到心仪的学习方向</div>
        <div class="voyage-item"><div class="voyage-dot">02</div>注册登录，加入路线开始学习与刷题</div>
        <div class="voyage-item"><div class="voyage-dot">03</div>AI 模拟面试检验掌握度，报告驱动提升</div>
      </div>
      <svg class="deco-route" width="380" height="300" viewBox="0 0 380 300" fill="none">
        <path d="M20 260 C 120 260, 130 120, 230 120 S 350 200, 370 60" stroke="#E39B2D" stroke-width="3" stroke-dasharray="10 8" />
        <circle cx="230" cy="120" r="10" fill="#E39B2D" />
        <path d="M356 52l10-20 10 20-10 28-10-28z" fill="#E39B2D" />
      </svg>
    </div>

    <!-- 右侧表单 -->
    <div class="auth-form-side">
      <div class="auth-form-box">
        <div class="kicker">Sign In · 登录</div>
        <h2 class="box-title mt-12">欢迎回来</h2>
        <p class="muted mt-8 box-sub">登录后继续你的学习航线</p>

        <form class="mt-24" autocomplete="off" @submit.prevent="onSubmit">
          <div class="form-item" :class="{ 'has-error': errors.username }">
            <label class="form-label">账号<span class="req">*</span></label>
            <input
              v-model="form.username"
              class="input"
              :class="{ error: errors.username }"
              placeholder="请输入账号"
              @input="errors.username = ''"
              @blur="validateField('username')"
            >
            <div class="form-error">请输入账号</div>
          </div>

          <div class="form-item" :class="{ 'has-error': errors.password }">
            <label class="form-label">密码<span class="req">*</span></label>
            <div class="pw-wrap">
              <input
                v-model="form.password"
                class="input"
                :class="{ error: errors.password }"
                :type="passwordVisible ? 'text' : 'password'"
                placeholder="6-20 位密码"
                @input="errors.password = ''"
                @blur="validateField('password')"
                @keyup.enter="onSubmit"
              >
              <button type="button" class="pw-toggle" @click="passwordVisible = !passwordVisible">
                {{ passwordVisible ? '隐藏' : '显示' }}
              </button>
            </div>
            <div class="form-error">请输入密码</div>
          </div>

          <div class="flex-between">
            <label class="checkbox-row">
              <input v-model="form.remember" type="checkbox"> 记住登录状态
            </label>
            <a class="link-btn" href="javascript:void(0)" @click="onForgot">忘记密码？</a>
          </div>

          <button class="btn btn-primary btn-lg btn-block mt-24" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </form>

        <div class="flex-center gap-8 mt-16" style="font-size: 13px">
          <span class="muted">还没有账号？</span>
          <router-link class="link-btn" to="/student/register">立即注册（注册即登录）</router-link>
        </div>

        <div class="notice notice-cyan mt-24" style="padding: 10px 13px">
          <span class="icon">💡</span>
          <div style="font-size: 12px">
            <b>提示</b>：演示账号 <b>stu_demo / 123456</b>；连续输错 5 次账号将锁定 5 分钟。
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useStudentStore } from '@/stores/student'

const router = useRouter()
const route = useRoute()
const store = useStudentStore()

const loading = ref(false)
const passwordVisible = ref(false)
const form = reactive({ username: '', password: '', remember: true })
const errors = reactive({ username: '', password: '' })

function validateField(field) {
  errors[field] = form[field].trim() ? '' : `请输入${field === 'username' ? '账号' : '密码'}`
}

async function onSubmit() {
  validateField('username')
  validateField('password')
  if (errors.username || errors.password || loading.value) return

  loading.value = true
  try {
    await store.login(form.username.trim(), form.password, form.remember)
    ElMessage.success('登录成功，欢迎回来！')
    // FR-AUTH-05：登录回原意图页，默认首页
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' && redirect.startsWith('/student') ? redirect : '/student/home')
  } catch (err) {
    ElMessage.error(err.message || '登录失败')
  } finally {
    loading.value = false
  }
}

function onForgot() {
  ElMessage.info('找回密码随批 6 上线（P1，C-A1-08/09）')
}
</script>

<style scoped>
.auth-visual .hl {
  color: var(--amber);
}
.auth-visual h1 {
  font-size: 34px;
}
.auth-visual .slogan {
  font-size: 14.5px;
}
.voyage-list {
  margin-top: 34px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  position: relative;
}
.voyage-item {
  display: flex;
  align-items: center;
  gap: 13px;
  font-size: 13.5px;
  color: rgba(246, 242, 233, 0.85);
}
.voyage-dot {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  flex-shrink: 0;
  border: 1.5px dashed var(--amber);
  color: var(--amber);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-num);
  font-size: 12px;
  font-weight: 700;
}
.deco-route {
  position: absolute;
  right: -40px;
  bottom: -30px;
  opacity: 0.16;
  pointer-events: none;
}
.box-title {
  font-size: 26px;
  margin-bottom: 0;
}
.box-sub {
  font-size: 13px;
}
.pw-wrap {
  position: relative;
}
.pw-toggle {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  cursor: pointer;
  color: var(--ink-soft);
  font-size: 12px;
  background: none;
  border: none;
  font-family: var(--font);
}
.pw-toggle:hover {
  color: var(--cyan-2);
}
.flex-center {
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
