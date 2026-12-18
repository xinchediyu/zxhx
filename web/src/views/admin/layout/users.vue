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
          <option value="active">正常</option>
          <option value="disabled">已禁用</option>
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
              <span v-else-if="u.status === 'active'" class="badge badge-green">正常</span>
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
                  :class="{ danger: u.status === 'active' }"
                  @click="onToggle(u)"
                >{{ u.status === 'active' ? '禁用' : '启用' }}</button>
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

    <!-- 分页（04 §2.3：page 从 1 起，默认 10） -->
    <div v-if="total > pageSize" class="pagination">
      <button class="page-btn" :disabled="page <= 1" @click="goto(page - 1)">上一页</button>
      <button
        v-for="p in pageList"
        :key="p"
        class="page-btn"
        :class="{ active: p === page }"
        @click="goto(p)"
      >{{ p }}</button>
      <button class="page-btn" :disabled="page >= pageCount" @click="goto(page + 1)">下一页</button>
    </div>

    <!-- 新建 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑用户' : '新建用户'"
      width="480px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名" required>
          <el-input
            v-model="form.username"
            placeholder="登录用户名（全局唯一）"
            :disabled="!!editing"
          />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="form.nickname" placeholder="真实姓名 / 昵称" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleIds" multiple placeholder="请选择角色" style="width: 100%">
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
import { computed, onMounted, reactive, ref } from 'vue'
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
const pageSize = 10
const filters = reactive({ keyword: '', status: '' })
const roleOptions = ref([])

const dialogVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const form = reactive({ username: '', nickname: '', roleIds: [] })

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
const pageList = computed(() => {
  const list = []
  const start = Math.max(1, page.value - 2)
  const end = Math.min(pageCount.value, start + 4)
  for (let i = start; i <= end; i++) list.push(i)
  return list
})

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

async function load() {
  const data = await listUsers({
    keyword: filters.keyword || undefined,
    status: filters.status || undefined,
    page: page.value,
    pageSize,
  })
  rows.value = data.list
  total.value = data.total
}

function reload() {
  page.value = 1
  load()
}

function goto(p) {
  page.value = p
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

function openCreate() {
  editing.value = null
  dialogVisible.value = true
}

function openEdit(user) {
  editing.value = user
  form.username = user.username
  form.nickname = user.nickname
  form.roleIds = (user.roles || []).map((r) => {
    const opt = roleOptions.value.find((o) => o.role_code === r.role_code)
    return opt?.id
  }).filter(Boolean)
  dialogVisible.value = true
}

function resetForm() {
  form.username = ''
  form.nickname = ''
  form.roleIds = []
  editing.value = null
}

async function onSubmit() {
  if (!form.username.trim() || !form.nickname.trim() || !form.roleIds.length) {
    ElMessage.warning('请完善必填项：用户名、姓名、角色')
    return
  }
  saving.value = true
  try {
    if (editing.value) {
      await updateUser(editing.value.id, {
        nickname: form.nickname.trim(),
        role_ids: form.roleIds,
      })
      ElMessage.success('用户信息已更新')
    } else {
      await createUser({
        username: form.username.trim(),
        nickname: form.nickname.trim(),
        role_ids: form.roleIds,
      })
      ElMessage.success('用户已创建，初始密码 123456，首次登录提示修改')
    }
    dialogVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function onToggle(user) {
  const disabling = user.status === 'active'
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
    await updateUser(user.id, { status: disabling ? 'disabled' : 'active' })
    ElMessage.success(disabling ? '用户已禁用' : '用户已启用')
    load()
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
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
  }
}

async function onRestore(user) {
  try {
    await restoreUser(user.id, `restore-${user.id}-${Date.now()}`)
    ElMessage.success('用户已恢复，可正常登录')
    load()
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
  try {
    roleOptions.value = await listRoles()
  } catch {
    roleOptions.value = []
  }
})
</script>

<style scoped>
/* 页面结构与配色来自 styles/page.css（对齐原型） */
</style>
