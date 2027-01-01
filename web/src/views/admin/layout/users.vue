<template>
  <div class="page page-wide">
    <div class="section-head flex-between wrap gap-12">
      <div>
        <div class="kicker">Users · 用户管理</div>
        <h2>后台系统用户</h2>
      </div>
      <button v-if="hasPerm('user:create')" class="btn btn-primary" @click="openCreate">
        ＋ 新建用户
      </button>
    </div>

    <div class="notice notice-cyan mb-16">
      <span class="icon">ℹ</span>
      <div>首次登录提示修改密码；重置密码统一为 <b>123456</b>。</div>
    </div>

    <!-- 统计卡（B-B12-05 三个轻请求取 total，pageSize=1 不拉列表） -->
    <div class="stat-grid mb-16">
      <div class="card stat-card chart-card">
        <div class="stat-label">用户总数</div>
        <div class="stat-value num">{{ stats.total }}</div>
        <div class="stat-foot">全部后台系统用户</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">正常</div>
        <div class="stat-value num cyan">{{ stats.active }}</div>
        <div class="stat-foot">可正常登录后台</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">已禁用</div>
        <div class="stat-value num red">{{ stats.disabled }}</div>
        <div class="stat-foot">禁用后无法登录</div>
      </div>
    </div>

    <!-- 筛选（契约 B-B12-05：keyword/status；变更后页码重置第 1 页） -->
    <div class="card card-pad mb-16">
      <div class="filter-bar">
        <input
          v-model="filters.keyword"
          class="input"
          placeholder="搜索用户名 / 姓名"
          @input="reload"
        >
        <select v-model="filters.status" class="select" @change="reload">
          <option value="">全部状态</option>
          <option :value="1">正常</option>
          <option :value="2">已禁用</option>
        </select>
        <button class="btn btn-ghost btn-sm" @click="resetFilter">重置筛选</button>
      </div>
    </div>

    <!-- 表格 -->
    <div v-if="rows.length" class="table-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>用户名</th>
            <th>姓名</th>
            <th>角色</th>
            <th>状态</th>
            <th>最后登录</th>
            <th style="width: 300px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in rows" :key="u.id">
            <td class="num" style="font-weight: 700">{{ u.username }}</td>
            <td>{{ u.nickname }}</td>
            <td>
              <span
                v-for="r in u.roles"
                :key="r.role_code"
                class="badge"
                :class="ROLE_BADGE[r.role_code] || 'badge-ink'"
                style="margin-right: 4px"
              >{{ r.role_name }}</span>
              <span v-if="!u.roles?.length" class="muted">—</span>
            </td>
            <td>
              <span v-if="u.deleted === 1" class="badge badge-line">已删除</span>
              <span v-else-if="u.status === 1" class="badge badge-green">正常</span>
              <span v-else class="badge badge-red">已禁用</span>
            </td>
            <td class="num muted" style="font-size: 12px">{{ formatTime(u.last_login_at) }}</td>
            <td>
              <template v-if="u.deleted === 1">
                <button
                  v-if="hasPerm('user:update')"
                  class="link-btn"
                  @click="onRestore(u)"
                >恢复</button>
              </template>
              <template v-else>
                <button
                  v-if="hasPerm('user:update')"
                  class="link-btn"
                  @click="openEdit(u)"
                >编辑</button>
                <button
                  v-if="hasPerm('user:reset')"
                  class="link-btn"
                  @click="onReset(u)"
                >重置密码</button>
                <button
                  v-if="hasPerm('user:update')"
                  class="link-btn"
                  :class="{ danger: u.status === 1 }"
                  @click="onToggle(u)"
                >{{ u.status === 1 ? '禁用' : '启用' }}</button>
                <button
                  v-if="hasPerm('user:delete')"
                  class="link-btn danger"
                  @click="onDelete(u)"
                >删除</button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-empty
      v-else
      description="没有匹配的用户——调整筛选条件，或点击右上角「新建用户」添加后台账号"
    />

    <!-- 分页（EP 完整分页，服务端分页接通：翻页/改每页条数真实请求） -->
    <el-pagination
      v-if="total > 0"
      v-model:current-page="page"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[10, 20, 30, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="load"
      @size-change="onSizeChange"
    />

    <!-- 页脚注记（对齐原型） -->
    <div class="foot-note">
      <span>智学航线 SkillRoute AI · 管理后台</span>
      <span>需求口径：BR-SYS-01 用户管理</span>
    </div>

    <!-- 新建 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑用户' : '新建用户'"
      width="480px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            placeholder="登录用户名（全局唯一）"
            :disabled="!!editing"
          />
        </el-form-item>
        <el-form-item label="姓名" prop="nickname">
          <el-input v-model="form.nickname" placeholder="真实姓名 / 昵称" />
        </el-form-item>
        <el-form-item label="角色" prop="roleIds">
          <!-- 2027-01-01 拍板：单角色，一人一角色 -->
          <el-select v-model="form.roleIds" placeholder="请选择角色" clearable style="width: 100%">
            <el-option
              v-for="r in roleOptions"
              :key="r.id"
              :label="r.role_name"
              :value="r.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="notice notice-cyan" style="padding: 10px 13px">
        <span class="icon">🔑</span>
        <div style="font-size: 12px">初始密码说明：<b>默认 123456</b>，首次登录提示修改。</div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="dialogVisible = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="onSubmit">
          {{ saving ? '提交中…' : editing ? '保存' : '创建' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listUsers,
  createUser,
  updateUser,
  deleteUser,
  restoreUser,
  resetUserPassword,
} from '@/api/admin/users'
import { listRoles } from '@/api/admin/roles'
import { useAdminStore } from '@/stores/admin'

const store = useAdminStore()

// 角色徽章配色对齐原型 ROLE_BADGE（按 role_code）
const ROLE_BADGE = {
  super_admin: 'badge-amber',
  content_ops: 'badge-cyan',
  reviewer: 'badge-green',
  mentor: 'badge-ink',
}

const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const filters = reactive({ keyword: '', status: '' })
const roleOptions = ref([])
const stats = reactive({ total: 0, active: 0, disabled: 0 })

const dialogVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const form = reactive({ username: '', nickname: '', roleIds: '' })

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

async function load() {
  const data = await listUsers({
    keyword: filters.keyword || undefined,
    status: filters.status || undefined,
    page: page.value,
    pageSize: pageSize.value,
  })
  rows.value = data.list
  // 契约 Long→String（精度安全）；el-pagination total 需 Number
  total.value = Number(data.total)
}

/** 统计卡：三个轻请求只取 total（pageSize=1 不拉列表数据） */
async function loadStats() {
  try {
    const [all, active, disabled] = await Promise.all([
      listUsers({ page: 1, pageSize: 1 }),
      listUsers({ status: 1, page: 1, pageSize: 1 }),
      listUsers({ status: 2, page: 1, pageSize: 1 }),
    ])
    stats.total = all.total
    stats.active = active.total
    stats.disabled = disabled.total
  } catch {
    /* 统计失败不阻塞列表 */
  }
}

function reload() {
  page.value = 1
  load()
}

/** 每页条数变化：回第 1 页再请求（EP size-change 时机 page 已同步） */
function onSizeChange() {
  page.value = 1
  load()
}

function resetFilter() {
  filters.keyword = ''
  filters.status = ''
  reload()
}

function formatTime(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

/** 零缓存规定（2026-12-26）：角色选项打开弹框时实时拉取，不挂在页面挂载期 */
async function loadRoleOptions() {
  try {
    roleOptions.value = await listRoles()
  } catch {
    roleOptions.value = []
  }
}

async function openCreate() {
  editing.value = null
  await loadRoleOptions()
  dialogVisible.value = true
}

async function openEdit(user) {
  editing.value = user
  form.username = user.username
  form.nickname = user.nickname
  await loadRoleOptions()
  // 单角色口径：存量多角色用户取第一个展示，保存后收敛为一个
  const firstRole = (user.roles || [])[0]
  const opt = firstRole
    ? roleOptions.value.find((o) => o.role_code === firstRole.role_code)
    : null
  form.roleIds = opt?.id ?? ''
  dialogVisible.value = true
}

function resetForm() {
  form.username = ''
  form.nickname = ''
  form.roleIds = ''
  editing.value = null
  formRef.value?.clearValidate()
}

/** EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']） */
const formRef = ref()
const rules = {
  username: [{ required: true, whitespace: true, message: '请输入用户名', trigger: ['change'] }],
  nickname: [{ required: true, whitespace: true, message: '请输入姓名', trigger: ['change'] }],
  roleIds: [{ required: true, message: '请选择角色', trigger: ['change'] }],
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  saving.value = true
  try {
    if (editing.value) {
      await updateUser(editing.value.id, {
        nickname: form.nickname.trim(),
        role_ids: [form.roleIds],
      })
      ElMessage.success('用户信息已更新')
    } else {
      await createUser({
        username: form.username.trim(),
        nickname: form.nickname.trim(),
        role_ids: [form.roleIds],
      })
      ElMessage.success('用户已创建，初始密码 123456，首次登录提示修改')
    }
    dialogVisible.value = false
    load()
    loadStats()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function onToggle(user) {
  const disabling = user.status === 1
  try {
    await ElMessageBox.confirm(
      disabling
        ? `确定禁用用户「${user.nickname}（${user.username}）」吗？禁用后该账号无法登录后台，且现有会话立即失效。`
        : `确定启用用户「${user.nickname}（${user.username}）」吗？启用后账号恢复登录。`,
      disabling ? '禁用用户' : '启用用户',
      { confirmButtonText: disabling ? '禁用' : '启用', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await updateUser(user.id, { status: disabling ? 2 : 1 })
    ElMessage.success(disabling ? '用户已禁用' : '用户已启用')
    load()
    loadStats()
  } catch (err) {
    ElMessage.error(err.message || '操作失败')
  }
}

async function onDelete(user) {
  try {
    await ElMessageBox.confirm(
      `确定删除用户「${user.nickname}（${user.username}）」吗？删除后该用户不可登录，操作留痕（逻辑删除，可恢复）。`,
      '删除用户（逻辑删除）',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteUser(user.id, 'true')
    ElMessage.success('已删除：该用户不可登录，操作已留痕')
    load()
    loadStats()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
  }
}

async function onRestore(user) {
  try {
    await restoreUser(user.id, `restore-${user.id}-${Date.now()}`)
    ElMessage.success('用户已恢复，可正常登录')
    load()
    loadStats()
  } catch (err) {
    ElMessage.error(err.message || '恢复失败')
  }
}

async function onReset(user) {
  try {
    await ElMessageBox.confirm(
      `确定重置「${user.nickname}（${user.username}）」的密码吗？将重置为初始密码 123456。`,
      '重置密码',
      { confirmButtonText: '重置', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await resetUserPassword(user.id, `reset-${user.id}-${Date.now()}`)
    ElMessage.success('已重置为初始密码 123456，请提醒用户首次登录修改')
  } catch (err) {
    ElMessage.error(err.message || '重置失败')
  }
}

onMounted(async () => {
  load()
  loadStats()
  // 角色选项不在挂载期缓存，打开新增/编辑弹框时实时拉取（零缓存规定 2026-12-26）
})
</script>

<style scoped>
/* 页面结构与配色来自 styles/page.css（对齐原型） */
</style>
