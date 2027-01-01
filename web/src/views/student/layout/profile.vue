<template>
  <div v-if="profile">
    <!-- 页头（对齐原型 section-head） -->
    <div class="section-head">
      <div class="kicker">Profile · 个人中心</div>
      <h2>{{ profile.username }} 的航海日志</h2>
      <div class="muted" style="font-size: 13px; margin-top: 8px">
        资料维护与学习画像在这里；密码、简历、申诉与列表通过按钮打开。
      </div>
    </div>

    <!-- 统计卡 ×3（C-A1-04 stats 计算字段，真实数据） -->
    <div class="stat-grid">
      <div class="card card-pad stat-card">
        <div class="stat-label">做题数</div>
        <div class="stat-value cyan">{{ stats?.practice_count ?? 0 }}<span class="unit">题</span></div>
        <div class="stat-foot">练习 + 考试累计</div>
      </div>
      <div class="card card-pad stat-card">
        <div class="stat-label">面试数</div>
        <div class="stat-value">{{ stats?.interview_count ?? 0 }}<span class="unit">场</span></div>
        <div class="stat-foot">AI 模拟面试场次</div>
      </div>
      <div class="card card-pad stat-card">
        <div class="stat-label">错题数</div>
        <div class="stat-value amber">{{ stats?.wrong_count ?? 0 }}<span class="unit">题</span></div>
        <div class="stat-foot">当前错题本存量</div>
      </div>
    </div>

    <!-- 功能宫格 ×4（对齐原型 action-card；仅修改密码真实，其余占位） -->
    <div class="action-grid">
      <button class="action-card" @click="openPw">
        <span class="action-icon">🔑</span>
        <span class="action-body">
          <span class="action-title">修改密码</span>
          <span class="action-desc">定期更换密码，保护账号安全</span>
        </span>
        <span class="action-arrow">→</span>
      </button>
      <button class="action-card" @click="placeholder">
        <span class="action-icon">📄</span>
        <span class="action-body">
          <span class="action-title">简历管理</span>
          <span class="action-desc">上传简历，用于面试生成与岗位推荐</span>
        </span>
        <span class="action-arrow">→</span>
      </button>
      <button class="action-card" @click="placeholder">
        <span class="action-icon">⚖️</span>
        <span class="action-body">
          <span class="action-title">我的申诉</span>
          <span class="action-desc">对 AI 判分有异议？发起申诉复核</span>
        </span>
        <span class="action-arrow">→</span>
      </button>
      <button class="action-card" @click="placeholder">
        <span class="action-icon">📋</span>
        <span class="action-body">
          <span class="action-title">申诉列表</span>
          <span class="action-desc">查看复核进度与导师意见</span>
        </span>
        <span class="action-arrow">→</span>
      </button>
    </div>

    <!-- 双栏：基本资料（C-A1-05/06 可编辑） + 学习画像（P1 占位） -->
    <div class="two-col">
      <!-- 基本资料（保存走 C-A1-05，头像走 C-A1-06 OSS） -->
      <div class="card card-pad">
        <div class="kicker">Profile · 基本资料</div>
        <div class="avatar-upload">
          <div class="avatar-big">
            <img v-if="profile.avatar_url" :src="profile.avatar_url" alt="头像">
            <span v-else>{{ (profile.username || '?').charAt(0) }}</span>
          </div>
          <div>
            <input
              ref="avatarInputRef"
              type="file"
              accept="image/jpeg,image/png"
              style="display: none"
              @change="onAvatarChange"
            >
            <button
              class="btn btn-ghost btn-sm"
              :disabled="avatarUploading"
              @click="avatarInputRef?.click()"
            >
              {{ avatarUploading ? '上传中…' : '上传头像' }}
            </button>
            <div class="form-hint">支持 JPG / PNG，不超过 2MB</div>
          </div>
        </div>

        <el-form
          ref="infoFormRef"
          class="mt-16"
          :model="profile"
          :rules="infoRules"
          label-position="top"
        >
          <el-form-item label="账号" prop="username">
            <el-input v-model.trim="profile.username" placeholder="5-50 位，全局唯一" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input
              v-model.trim="profile.email"
              placeholder="选填 · 全局唯一，未绑定可通过管理员重置密码"
            />
          </el-form-item>
          <el-form-item label="性别" prop="gender">
            <el-select v-model="genderValue" placeholder="请选择">
              <el-option label="男" value="male" />
              <el-option label="女" value="female" />
            </el-select>
          </el-form-item>
        </el-form>

        <div class="save-row">
          <span class="muted">用户名必填且全局唯一；邮箱选填，未绑定邮箱可通过管理员重置密码</span>
          <button class="btn btn-primary" :disabled="saving" @click="saveInfo">
            {{ saving ? '保存中…' : '保存资料' }}
          </button>
        </div>
      </div>

      <!-- 学习画像与偏好（P1，接口批 5 未实现 → 占位） -->
      <div class="card card-pad">
        <div class="portrait-head">
          <div class="kicker">Portrait · 学习画像与偏好</div>
          <span class="badge badge-amber">P1</span>
        </div>
        <div class="empty-block">
          <div>该功能暂未实现，敬请期待</div>
        </div>
      </div>
    </div>

    <!-- 修改密码弹窗（Element Plus el-dialog，2026-12-30 拍板：弹框一律用 EP） -->
    <el-dialog
      v-model="pwVisible"
      title="修改密码"
      width="440px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetPw"
    >
      <div class="kicker kicker-amber">Password · 修改密码</div>
      <el-form
        ref="pwFormRef"
        class="mt-12"
        :model="pw"
        :rules="pwRules"
        label-position="top"
      >
        <el-form-item label="原密码" prop="old">
          <el-input
            v-model="pw.old"
            type="password"
            show-password
            placeholder="请输入原密码"
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item label="新密码" prop="new">
          <el-input
            v-model="pw.new"
            type="password"
            show-password
            placeholder="6-20 位"
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="re">
          <el-input
            v-model="pw.re"
            type="password"
            show-password
            placeholder="再次输入新密码"
            autocomplete="new-password"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="btn btn-ghost" @click="closePw">取消</button>
        <button class="btn btn-primary" :disabled="pwSubmitting" @click="submitPw">
          {{ pwSubmitting ? '提交中…' : '修改密码' }}
        </button>
      </template>
    </el-dialog>
  </div>
  <div v-else class="muted" style="padding: 60px 0; text-align: center">
    {{ loadError || '加载中…' }}
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchProfile, changePassword, updateProfile, uploadAvatar } from '@/api/student/auth'
import { useStudentStore } from '@/stores/student'

const store = useStudentStore()
const profile = ref(null)
const loadError = ref('')

const stats = computed(() => profile.value?.stats || null)

/** 未实现功能统一占位（简历/申诉等批 5+ 未开工项） */
function placeholder() {
  ElMessage.info('该功能暂未实现，敬请期待')
}

/* ---- 资料卡 change 即时校验（账号 5-50 / 邮箱选填格式，口径对齐 C-A1-01） ---- */
/* ---- EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']，提交 validate() 兜底） ---- */
const infoFormRef = ref()
const EMAIL_RE = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.[a-zA-Z]{2,}$/

const infoRules = {
  username: [
    { required: true, message: '账号不能为空', trigger: ['change'] },
    { min: 5, max: 50, message: '账号长度须为 5-50 位', trigger: ['change'] },
  ],
  email: [
    // 选填：空值时 async-validator 跳过非 required 规则
    { pattern: EMAIL_RE, message: '邮箱格式不正确', trigger: ['change'] },
    { max: 100, message: '邮箱长度不能超过 100 位', trigger: ['change'] },
  ],
}

/* ---- 性别（2027-01-01 拍板：仅男/女；存量 secret 显示为未选择，选了才随保存提交） ---- */
const genderValue = computed({
  get: () => (['male', 'female'].includes(profile.value?.gender) ? profile.value.gender : ''),
  set: (v) => {
    if (profile.value) profile.value.gender = v
  },
})

/* ---- 保存资料（C-A1-05：仅 username/email/gender；直取后端返回刷新展示） ---- */
const saving = ref(false)

async function saveInfo() {
  const valid = await infoFormRef.value?.validate().catch(() => false)
  if (!valid || saving.value) return // EP form-item 红字反馈
  const payload = {
    username: profile.value.username,
    email: profile.value.email ?? '',
  }
  // 性别未选择（含存量 secret）不提交 → 后端缺省不修改
  if (['male', 'female'].includes(profile.value.gender)) {
    payload.gender = profile.value.gender
  }
  saving.value = true
  try {
    const data = await updateProfile(payload)
    profile.value = data
    store.profile = data // 顶栏昵称/头像联动
    ElMessage.success('资料保存成功')
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

/* ---- 上传头像（C-A1-06：本地先验类型/大小，再传 OSS） ---- */
const avatarInputRef = ref(null)
const avatarUploading = ref(false)

function onAvatarChange(e) {
  const file = e.target.files?.[0]
  e.target.value = '' // 允许连续选同一文件
  if (!file) return
  if (!['image/jpeg', 'image/png'].includes(file.type)) {
    ElMessage.error('头像格式仅支持 JPG/PNG')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('头像大小不能超过 2MB')
    return
  }
  doUploadAvatar(file)
}

async function doUploadAvatar(file) {
  avatarUploading.value = true
  try {
    const data = await uploadAvatar(file)
    profile.value.avatar_url = data.avatar_url
    if (store.profile) store.profile.avatar_url = data.avatar_url
    ElMessage.success('头像上传成功')
  } catch (err) {
    ElMessage.error(err.message || '头像上传失败')
  } finally {
    avatarUploading.value = false
  }
}

/* ---- 修改密码（C-A1-07） ---- */
const pwVisible = ref(false)
const pwSubmitting = ref(false)
const pw = ref({ old: '', new: '', re: '' })
const pwFormRef = ref()

const pwRules = {
  old: [
    { required: true, message: '请输入原密码', trigger: ['change'] },
    { min: 6, max: 20, message: '原密码长度须为 6-20 位', trigger: ['change'] },
  ],
  new: [
    { required: true, message: '请输入新密码', trigger: ['change'] },
    { min: 6, max: 20, message: '新密码长度需为 6-20 位', trigger: ['change'] },
  ],
  re: [
    { required: true, message: '请再次输入新密码', trigger: ['change'] },
    { min: 6, max: 20, message: '确认新密码长度须为 6-20 位', trigger: ['change'] },
    {
      validator: (rule, value, callback) => {
        if (value && value !== pw.value.new) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: ['change'],
    },
  ],
}

function openPw() {
  pw.value = { old: '', new: '', re: '' }
  pwVisible.value = true
}

function closePw() {
  pwVisible.value = false
}

/** 弹窗关闭动画结束后清空表单与校验红字（el-dialog @closed） */
function resetPw() {
  pw.value = { old: '', new: '', re: '' }
  pwFormRef.value?.clearValidate()
}

async function submitPw() {
  const valid = await pwFormRef.value?.validate().catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  pwSubmitting.value = true
  try {
    await changePassword(pw.value.old, pw.value.new)
    ElMessage.success('修改密码成功')
    closePw()
  } catch (err) {
    ElMessage.error(err.message || '修改失败')
  } finally {
    pwSubmitting.value = false
  }
}

onMounted(async () => {
  try {
    profile.value = await fetchProfile()
  } catch (err) {
    loadError.value = err.message || '加载失败'
  }
})
</script>

<style scoped>
/* 对齐原型 profile.html */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-top: 16px;
}
@media (max-width: 960px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
}
.stat-card {
  background: var(--paper-2);
}
.action-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
  margin-top: 14px;
}
.action-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  text-align: left;
  background: var(--paper-2);
  border: 1.5px solid var(--line);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}
.action-card:hover {
  border-color: var(--cyan);
  transform: translateY(-3px);
  box-shadow: var(--shadow-lg);
}
.action-icon {
  width: 50px;
  height: 50px;
  border-radius: 10px;
  flex-shrink: 0;
  background: var(--cyan-tint);
  border: 1.5px dashed var(--cyan);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 23px;
}
.action-card:nth-child(2) .action-icon {
  background: var(--amber-tint);
  border-color: var(--amber);
}
.action-card:nth-child(3) .action-icon {
  background: var(--red-tint, rgba(214, 69, 69, 0.12));
  border-color: var(--red);
}
.action-card:nth-child(4) .action-icon {
  background: var(--paper-3);
  border-color: var(--line-strong);
}
.action-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.action-title {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
}
.action-desc {
  font-size: 12px;
  color: var(--ink-soft);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.action-arrow {
  color: var(--ink-soft);
  font-size: 16px;
  flex-shrink: 0;
  transition: transform 0.15s, color 0.15s;
}
.action-card:hover .action-arrow {
  transform: translateX(4px);
  color: var(--cyan-2);
}
@media (max-width: 960px) {
  .action-grid {
    grid-template-columns: 1fr;
  }
}
.two-col {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 18px;
  margin-top: 18px;
}
@media (max-width: 960px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}
.avatar-upload {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 16px;
}
.avatar-big {
  width: 76px;
  height: 76px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  background: var(--ink);
  color: var(--paper);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 28px;
  border: 2.5px solid var(--amber);
}
.avatar-big img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.form-hint {
  font-size: 11.5px;
  color: var(--ink-soft);
  margin-top: 7px;
}
.form-item {
  margin-top: 16px;
}
.form-label {
  display: block;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
  margin-bottom: 7px;
}
.req {
  color: var(--red);
  margin-left: 2px;
}
.pf-input,
.pf-select {
  width: 100%;
  height: 40px;
  padding: 0 13px;
  background: var(--paper);
  border: 1.5px solid var(--line);
  border-radius: var(--radius);
  font-size: 14px;
  font-family: inherit;
  color: var(--ink);
  outline: none;
  transition: border-color 0.15s;
}
.pf-input:focus,
.pf-select:focus {
  border-color: var(--cyan);
}
.pf-input[readonly] {
  background: var(--paper-3);
  color: var(--ink-2);
}
.pf-select:disabled {
  background: var(--paper-3);
  color: var(--ink-2);
  cursor: not-allowed;
}
.form-error {
  font-size: 12px;
  color: var(--red);
  margin-top: 6px;
}
.save-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
  margin-top: 18px;
}
.save-row .muted {
  font-size: 11.5px;
  flex: 1;
}
.portrait-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.empty-block {
  padding: 46px 0;
  text-align: center;
  font-size: 13px;
  color: var(--ink-soft);
}
</style>
