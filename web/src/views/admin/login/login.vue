<template>
  <div class="auth-layout">
    <!-- 左侧深色视觉区：对齐原型 admin/login.html（罗盘 / 航线 SVG 装饰） -->
    <div class="auth-visual">
      <div class="kicker">Admin Console · 管理后台</div>
      <h1>掌舵智学航线，<br>让每段学习路径<span class="hl">清晰可控</span></h1>
      <p class="slogan">
        内容管理 · B 站课程库 · 练习 / 面试题库 · 学员运营 · AI 配置 · 审计日志，一站式后台管控。
      </p>
      <div class="console-list">
        <div class="console-item">
          <div class="console-dot">01</div>内容组织：学科 → 阶段 → 课程 → 知识点，路线有序编排
        </div>
        <div class="console-item">
          <div class="console-dot">02</div>课程入库：BV 号校验、元数据拉取、Excel 批量导入
        </div>
        <div class="console-item">
          <div class="console-dot">03</div>状态机管控：草稿 / 已发布 / 已下线，删除受引用约束
        </div>
      </div>

      <!-- 罗盘 + 航线装饰（原型同款 SVG） -->
      <svg class="deco-compass" width="360" height="360" viewBox="0 0 360 360" fill="none">
        <circle cx="180" cy="180" r="150" stroke="#F6F2E9" stroke-width="2.5" />
        <circle cx="180" cy="180" r="96" stroke="#0F8FA8" stroke-width="2" stroke-dasharray="8 6" />
        <path d="M180 42V92M180 268V318M42 180H92M268 180H318" stroke="#F6F2E9" stroke-width="3" stroke-linecap="round" />
        <path d="M180 110L208 180L180 250L152 180L180 110Z" fill="#E39B2D" stroke="#E39B2D" stroke-width="2" stroke-linejoin="round" />
        <circle cx="180" cy="180" r="12" fill="#F6F2E9" />
      </svg>
      <svg class="deco-route" width="340" height="220" viewBox="0 0 340 220" fill="none">
        <path d="M10 190 C 90 190, 110 90, 190 90 S 300 150, 330 30" stroke="#E39B2D" stroke-width="3" stroke-dasharray="10 8" />
        <circle cx="190" cy="90" r="9" fill="#E39B2D" />
        <path d="M318 22l9-18 9 18-9 26-9-26z" fill="#E39B2D" />
      </svg>
    </div>

    <!-- 右侧登录表单 -->
    <div class="auth-form-side">
      <div class="auth-form-box">
        <div class="kicker">Sign In · 后台登录</div>
        <h2 class="box-title mt-12">管理后台登录</h2>
        <p class="muted mt-8 box-sub">请使用管理员账号登录后台控制台</p>

        <form class="mt-24" autocomplete="off" @submit.prevent="onSubmit">
          <div class="form-item" :class="{ 'has-error': errors.account }">
            <label class="form-label">账号<span class="req">*</span></label>
            <input
              v-model="form.username"
              class="input"
              :class="{ error: errors.account }"
              placeholder="请输入管理员账号"
              @input="errors.account = ''"
              @blur="validateField('account')"
            >
            <div class="form-error">请输入管理员账号</div>
          </div>

          <div class="form-item" :class="{ 'has-error': errors.password }">
            <label class="form-label">密码<span class="req">*</span></label>
            <div class="pw-wrap">
              <input
                v-model="form.password"
                class="input"
                :class="{ error: errors.password }"
                :type="passwordVisible ? 'text' : 'password'"
                placeholder="请输入密码"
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
          </div>

          <button class="btn btn-primary btn-lg btn-block mt-24" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </form>

        <!-- 演示账号卡（seed 真实账号，点击快速填入） -->
        <div class="demo-accounts">
          <h4>演示账号（密码均为 123456，点击快速填入）</h4>
          <div
            v-for="acct in demoAccounts"
            :key="acct.name"
            class="demo-acct-row"
            @click="fillAccount(acct.name)"
          >
            <code>{{ acct.name }}</code><span class="muted">{{ acct.desc }}</span>
          </div>
        </div>

        <div class="notice notice-cyan mt-16">
          <span class="icon">💡</span>
          <div class="notice-text">
            <b>提示</b>：ops 为首次登录改密演示账号，登录后会提示修改初始密码；改密功能随批 1（A1）上线。
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminStore } from '@/stores/admin'
import '@/styles/auth.css'

const router = useRouter()
const store = useAdminStore()

const loading = ref(false)
const passwordVisible = ref(false)
const form = reactive({ username: '', password: '', remember: true })
const errors = reactive({ account: '', password: '' })

// seed 4 账号（scripts/seed/01_system.sql，密码均 123456）
const demoAccounts = [
  { name: 'admin', desc: '超级管理员 · 全权限视角' },
  { name: 'ops', desc: '内容运营 · 首次登录改密演示' },
  { name: 'reviewer', desc: '审核员 · 题目审核上下架' },
  { name: 'mentor', desc: '导师 · 申诉复核' },
]

function validateField(field) {
  // errors 键名与表单字段名不同：account → form.username
  const value = field === 'account' ? form.username : form.password
  errors[field] = value.trim() ? '' : field === 'account' ? '请输入管理员账号' : '请输入密码'
}

function validateAll() {
  validateField('account')
  validateField('password')
  return !errors.account && !errors.password
}

function fillAccount(name) {
  form.username = name
  errors.account = ''
}

async function onSubmit() {
  if (loading.value) return
  if (!validateAll()) return

  loading.value = true
  try {
    const data = await store.login(form.username.trim(), form.password, form.remember)
    if (data.must_change_password) {
      await ElMessageBox.alert(
        '检测到首次登录，请及时修改初始密码（默认密码 123456，密码长度 6-20 位）。改密功能随批 1 上线，届时可到「用户管理」体验。',
        '检测到首次登录',
        { confirmButtonText: '进入后台', type: 'warning' }
      )
    } else {
      ElMessage.success('登录成功，正在进入管理后台…')
    }
    router.push('/admin/dashboard')
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') {
      ElMessage.error(err.message || '登录失败')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* 页面特有样式：布局与表单体系在 styles/auth.css（对齐原型） */
.auth-visual .hl {
  color: var(--amber);
}
.console-list {
  margin-top: 34px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  position: relative;
}
.console-item {
  display: flex;
  align-items: center;
  gap: 13px;
  font-size: 13.5px;
  color: rgba(246, 242, 233, 0.85);
}
.console-dot {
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
.deco-compass {
  position: absolute;
  right: -30px;
  top: 50%;
  transform: translateY(-50%);
  opacity: 0.14;
  pointer-events: none;
}
.deco-route {
  position: absolute;
  left: 40px;
  bottom: -40px;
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

.demo-accounts {
  margin-top: 18px;
  border: 1.5px dashed var(--cyan);
  border-radius: var(--radius);
  padding: 14px 16px;
  background: rgba(15, 143, 168, 0.05);
}
.demo-accounts h4 {
  font-size: 13px;
  color: var(--cyan-2);
  margin: 0 0 8px;
}
.demo-acct-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 5px 0;
  font-size: 12.5px;
  cursor: pointer;
  border-radius: 5px;
}
.demo-acct-row:hover {
  background: var(--cyan-tint);
}
.demo-acct-row code {
  font-family: var(--font-num);
  background: var(--paper-3);
  border: 1px solid var(--line);
  border-radius: 4px;
  padding: 1px 8px;
  font-size: 12px;
  color: var(--ink);
}
.notice-text {
  font-size: 12px;
}
</style>
