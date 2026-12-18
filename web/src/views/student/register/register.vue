<template>
  <div class="auth-layout">
    <!-- 左侧品牌视觉（对齐原型 student/register.html） -->
    <div class="auth-visual">
      <div class="kicker">SkillRoute AI · 智学航线</div>
      <h1>起锚注册，<br>开启属于你的<span class="hl">学习航线</span></h1>
      <p class="slogan">
        学习路线 · B 站课程 · 刷题练习 · 错题复盘 · AI 模拟面试 · 面试报告 · 学习推荐，一站式学习闭环。
      </p>
      <div class="voyage-list">
        <div class="voyage-item"><div class="voyage-dot">01</div>注册即为学员角色，注册成功自动登录</div>
        <div class="voyage-item"><div class="voyage-dot">02</div>加入学习路线，跟随阶段与课程稳步前进</div>
        <div class="voyage-item"><div class="voyage-dot">03</div>刷题 + AI 面试检验，报告驱动精准提升</div>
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
        <div class="kicker">Sign Up · 注册</div>
        <h2 class="box-title mt-12">创建账号</h2>
        <p class="muted mt-8 box-sub">注册成功后自动登录，无需再次登录</p>

        <form class="mt-24" autocomplete="off" @submit.prevent="onSubmit">
          <div class="form-item" :class="{ 'has-error': errors.username }">
            <label class="form-label">账号<span class="req">*</span></label>
            <input
              v-model="form.username"
              class="input"
              :class="{ error: errors.username }"
              placeholder="5-50 位，登录与展示同一字段"
              @input="errors.username = ''"
              @blur="validateField('username')"
            >
            <div class="form-hint">登录凭证，注册后不可修改（FR-AUTH-01 拍板：账号=用户名）</div>
            <div class="form-error">请输入账号</div>
          </div>

          <div class="form-item" :class="{ 'has-error': errors.password }">
            <label class="form-label">密码<span class="req">*</span></label>
            <input
              v-model="form.password"
              class="input"
              :class="{ error: errors.password }"
              type="password"
              placeholder="6-20 位密码"
              @input="onPasswordInput"
              @blur="validateField('password')"
            >
            <div class="pw-strength" :class="pwStrength.level"><i></i><i></i><i></i></div>
            <div class="pw-strength-label" :class="pwStrength.level">{{ pwStrength.label }}</div>
            <div class="form-error">请输入密码</div>
          </div>

          <div class="form-item" :class="{ 'has-error': errors.confirmPassword }">
            <label class="form-label">确认密码<span class="req">*</span></label>
            <input
              v-model="form.confirmPassword"
              class="input"
              :class="{ error: errors.confirmPassword }"
              type="password"
              placeholder="再次输入密码"
              @input="errors.confirmPassword = ''"
              @blur="validateField('confirmPassword')"
            >
            <div class="form-error">两次输入的密码不一致</div>
          </div>

          <div class="form-item" :class="{ 'has-error': errors.email }">
            <label class="form-label">邮箱（选填）</label>
            <input
              v-model="form.email"
              class="input"
              :class="{ error: errors.email }"
              placeholder="用于找回密码，全局唯一"
              @input="errors.email = ''"
              @blur="validateField('email')"
            >
            <div class="form-error">邮箱格式不正确或已被绑定</div>
          </div>

          <label class="checkbox-row">
            <input v-model="form.agreed" type="checkbox" @change="errors.agreed = ''">
            <span>
              我已阅读并同意
              <a class="link-btn" href="javascript:void(0)" @click.stop.prevent="showTerms">《用户协议》</a>
              与
              <a class="link-btn" href="javascript:void(0)" @click.stop.prevent="showPrivacy">《隐私政策》</a>
            </span>
          </label>
          <div v-if="errors.agreed" class="form-error" style="display: block">
            {{ errors.agreed }}
          </div>

          <button class="btn btn-primary btn-lg btn-block mt-24" type="submit" :disabled="loading">
            {{ loading ? '提交中…' : '注 册' }}
          </button>
        </form>

        <div class="flex-center gap-8 mt-16" style="font-size: 13px">
          <span class="muted">已有账号？</span>
          <router-link class="link-btn" to="/student/login">直接登录</router-link>
        </div>

        <div class="notice notice-cyan mt-24" style="padding: 10px 13px">
          <span class="icon">💡</span>
          <div style="font-size: 12px">
            <b>提示</b>：用户名/邮箱全局唯一，重复会提示更换；密码加盐哈希存储，任何接口不回显。
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useStudentStore } from '@/stores/student'

const router = useRouter()
const store = useStudentStore()

const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  agreed: false,
})
const errors = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  agreed: '',
})

// 密码强度（对齐原型 pwLevel 口径）
const pwStrength = computed(() => {
  const pw = form.password
  if (!pw) return { level: '', label: '密码强度：未输入' }
  let score = 0
  if (pw.length >= 6) score++
  if (pw.length >= 10) score++
  if (/[a-z]/.test(pw)) score++
  if (/[A-Z]/.test(pw)) score++
  if (/\d/.test(pw)) score++
  if (/[^\w\s]/.test(pw)) score++
  if (score <= 2) return { level: 'weak', label: '密码强度：弱' }
  if (score <= 4) return { level: 'medium', label: '密码强度：中' }
  return { level: 'strong', label: '密码强度：强' }
})

function onPasswordInput() {
  errors.password = ''
}

function validateField(field) {
  const v = typeof form[field] === 'string' ? form[field].trim() : form[field]
  if (field === 'username') {
    errors.username = v ? '' : '请输入账号'
  } else if (field === 'password') {
    if (!v) {
      errors.password = '请输入密码'
    } else if (v.length < 6 || v.length > 20) {
      errors.password = '密码需为 6-20 位'
    } else {
      errors.password = ''
    }
  } else if (field === 'confirmPassword') {
    errors.confirmPassword = v === form.password ? '' : '两次输入的密码不一致'
  } else if (field === 'email') {
    if (!v) {
      errors.email = '' // 选填留空不报错
    } else if (!/^\S+@\S+\.\S+$/.test(v)) {
      errors.email = '邮箱格式不正确'
    } else {
      errors.email = ''
    }
  }
}

function validateAll() {
  validateField('username')
  validateField('password')
  validateField('confirmPassword')
  validateField('email')
  errors.agreed = form.agreed ? '' : '请先阅读并勾选《用户协议》与《隐私政策》'
  return !errors.username && !errors.password && !errors.confirmPassword
    && !errors.email && !errors.agreed
}

async function onSubmit() {
  if (loading.value || !validateAll()) return
  loading.value = true
  try {
    await store.register({
      username: form.username.trim(),
      password: form.password,
      email: form.email.trim() || null,
      agreed: true,
    })
    ElMessage.success('注册成功，已自动登录')
    router.push('/student/home')
  } catch (err) {
    if (err.fieldErrors?.length) {
      ElMessage.error(err.fieldErrors[0].message || err.message)
    } else {
      ElMessage.error(err.message || '注册失败')
    }
  } finally {
    loading.value = false
  }
}

function showTerms() {
  ElMessageBox.alert(
    '《用户协议》（占位）：注册即成为学员角色，可加入学习路线、刷题练习与 AI 模拟面试；请文明使用平台功能。',
    '用户协议',
    { confirmButtonText: '我已知晓' }
  )
}

function showPrivacy() {
  ElMessageBox.alert(
    '《隐私政策》（占位）：密码加盐哈希存储不明文保存不回显；邮箱仅用于找回密码；学习与练习数据仅用于个性化学习推荐。',
    '隐私政策',
    { confirmButtonText: '我已知晓' }
  )
}
</script>

<style scoped>
.auth-visual .hl {
  color: var(--amber);
}
.auth-visual h1 {
  font-size: 32px;
}
.auth-visual .slogan {
  font-size: 14.5px;
}
.voyage-list {
  margin-top: 30px;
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
.flex-center {
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 密码强度条（原型 pw-strength 体系） */
.pw-strength {
  display: flex;
  gap: 5px;
  margin-top: 8px;
}
.pw-strength i {
  flex: 1;
  height: 5px;
  border-radius: 3px;
  background: var(--line);
  transition: background 0.2s;
}
.pw-strength.weak i:nth-child(1) {
  background: var(--red);
}
.pw-strength.medium i:nth-child(-n + 2) {
  background: var(--amber);
}
.pw-strength.strong i {
  background: var(--green);
}
.pw-strength-label {
  font-size: 11.5px;
  margin-top: 4px;
  font-weight: 600;
  color: var(--ink-soft);
}
.pw-strength-label.weak {
  color: var(--red);
}
.pw-strength-label.medium {
  color: var(--amber-deep);
}
.pw-strength-label.strong {
  color: var(--green);
}
</style>
