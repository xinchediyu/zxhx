<template>
  <div class="page page-wide">
    <div class="section-head flex-between wrap gap-12">
      <div>
        <div class="kicker">Roles · 角色管理</div>
        <h2>角色与权限分配</h2>
      </div>
      <button v-if="hasPerm('role:create')" class="btn btn-primary" @click="openCreate">
        ＋ 新建角色
      </button>
    </div>

    <div class="notice notice-cyan mb-16">
      <span class="icon">🛡</span>
      <div>无权限的操作入口不展示，接口侧同样拒绝（按钮级权限校验）。</div>
    </div>

    <!-- 统计卡（角色列表不分页，客户端实时计算） -->
    <div class="stat-grid mb-16">
      <div class="card stat-card chart-card">
        <div class="stat-label">角色总数</div>
        <div class="stat-value num">{{ all.length }}</div>
        <div class="stat-foot">含系统内置角色</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">用户数合计</div>
        <div class="stat-value num cyan">{{ totalUsers }}</div>
        <div class="stat-foot">各角色下用户数之和</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">仅本人相关角色</div>
        <div class="stat-value num amber">{{ ownScopeCount }}</div>
        <div class="stat-foot">数据范围 = 仅本人相关</div>
      </div>
    </div>

    <!-- 筛选（客户端过滤：列表全量返回） -->
    <div class="card card-pad mb-16">
      <div class="filter-bar">
        <input v-model="keyword" class="input" placeholder="搜索角色名称 / 描述">
        <select v-model="scope" class="select" title="数据范围（BR-SYS-04）">
          <option value="">全部数据范围</option>
          <option value="all">全部</option>
          <option value="own">仅本人相关</option>
        </select>
        <button class="btn btn-ghost btn-sm" @click="keyword = ''; scope = ''">重置筛选</button>
      </div>
    </div>

    <!-- 表格 -->
    <div v-if="filtered.length" class="table-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>数据范围</th>
            <th>状态</th>
            <th>菜单数</th>
            <th>用户数</th>
            <th>描述</th>
            <th style="width: 220px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in filtered" :key="r.id">
            <td class="num" style="font-weight: 700">{{ r.role_code }}</td>
            <td>{{ r.role_name }}</td>
            <td>
              <span class="badge" :class="r.data_scope === 'all' ? 'badge-cyan' : 'badge-amber'">
                {{ r.data_scope === 'all' ? '全部' : '仅本人相关' }}
              </span>
            </td>
            <td>
              <span class="badge" :class="r.status === 1 ? 'badge-green' : 'badge-red'">
                {{ r.status === 1 ? '正常' : '已停用' }}
              </span>
            </td>
            <td class="num">{{ r.menu_count }}</td>
            <td class="num">{{ r.user_count }}</td>
            <td class="muted" style="font-size: 12.5px">{{ r.description || '—' }}</td>
            <td>
              <button
                v-if="hasPerm('role:update')"
                class="link-btn"
                @click="openEdit(r)"
              >编辑</button>
              <button
                v-if="hasPerm('role:assign')"
                class="link-btn"
                @click="openAssign(r)"
              >分配权限</button>
              <button
                v-if="hasPerm('role:delete')"
                class="link-btn danger"
                @click="onDelete(r)"
              >删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-empty v-else description="没有匹配的角色" />

    <div class="foot-note">
      <span>智学航线 SkillRoute AI · 管理后台</span>
      <span>需求口径：BR-SYS-02 / BR-SYS-04 角色与数据权限</span>
    </div>

    <!-- 新建 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑角色' : '新建角色'"
      width="480px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="角色编码" prop="roleCode">
          <el-input
            v-model="form.roleCode"
            placeholder="如 custom_editor（全局唯一，创建后不可改）"
            :disabled="!!editing"
          />
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="如 内容编辑" />
        </el-form-item>
        <el-form-item label="数据范围" prop="dataScope">
          <el-radio-group v-model="form.dataScope">
            <el-radio value="all">全部（all）</el-radio>
            <el-radio value="own">仅本人相关（own）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="2"
            placeholder="角色职责说明（选填）"
          />
        </el-form-item>
        <el-form-item v-if="editing" label="状态">
          <!-- 系统内置超管禁停（2027-01-01：停用会导致全部后台接口无权限，后端同款防护） -->
          <el-switch
            v-model="form.active"
            active-text="正常"
            inactive-text="停用"
            :active-value="1"
            :inactive-value="2"
            :disabled="editing.role_code === 'super_admin'"
          />
          <div
            v-if="editing.role_code === 'super_admin'"
            class="form-hint"
            style="font-size: 12px; color: var(--ink-soft); margin-top: 6px"
          >
            系统内置角色，不可停用
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="btn btn-ghost" @click="dialogVisible = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="onSubmit">
          {{ saving ? '提交中…' : editing ? '保存' : '创建' }}
        </button>
      </template>
    </el-dialog>

    <!-- 分配权限弹窗（menu_ids 全量覆盖，回显自 B-B12-11 menu_ids）
         destroy-on-close：el-tree 的 default-checked-keys 只在挂载时生效，
         不销毁则二次打开仍是上个角色的勾选态（2027-01-01 修复） -->
    <el-dialog
      v-model="assignVisible"
      title="分配菜单权限"
      width="520px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="checkedKeys = []"
    >
      <div class="muted mb-8" style="font-size: 12.5px">
        勾选角色可访问的菜单与按钮（全量覆盖保存）；当前已分配 <b>{{ checkedKeys.length }}</b> 项。
      </div>
      <div class="perm-tree-box">
        <el-tree
          ref="treeRef"
          :data="menuTreeData"
          node-key="id"
          show-checkbox
          default-expand-all
          :default-checked-keys="checkedKeys"
          :props="{ label: 'menu_name', children: 'children' }"
        />
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="assignVisible = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="onAssign">
          {{ saving ? '保存中…' : '保存分配' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listRoles,
  createRole,
  updateRole,
  deleteRole,
  assignRoleMenus,
} from '@/api/admin/roles'
import { menuTree } from '@/api/admin/menus'
import { useAdminStore } from '@/stores/admin'

const store = useAdminStore()

const all = ref([])
const keyword = ref('')
const scope = ref('')
const menuTreeData = ref([])
const treeRef = ref(null)

const dialogVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const form = reactive({
  roleCode: '',
  roleName: '',
  dataScope: 'all',
  description: '',
  active: 1,
})

const assignVisible = ref(false)
const assigning = ref(null)
const checkedKeys = ref([])

const totalUsers = computed(() => all.value.reduce((sum, r) => sum + Number(r.user_count || 0), 0))
const ownScopeCount = computed(() => all.value.filter((r) => r.data_scope === 'own').length)

const filtered = computed(() =>
  all.value.filter((r) => {
    const kw = keyword.value.trim()
    const hitKw = !kw
      || r.role_name.includes(kw)
      || (r.description || '').includes(kw)
      || r.role_code.includes(kw)
    const hitScope = !scope.value || r.data_scope === scope.value
    return hitKw && hitScope
  })
)

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

async function load() {
  all.value = await listRoles()
}

function openCreate() {
  editing.value = null
  dialogVisible.value = true
}

function openEdit(role) {
  editing.value = role
  form.roleCode = role.role_code
  form.roleName = role.role_name
  form.dataScope = role.data_scope
  form.description = role.description || ''
  form.active = role.status
  dialogVisible.value = true
}

/** EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']） */
const formRef = ref()
const rules = {
  roleCode: [{ required: true, whitespace: true, message: '请输入角色编码', trigger: ['change'] }],
  roleName: [{ required: true, whitespace: true, message: '请输入角色名称', trigger: ['change'] }],
  dataScope: [{ required: true, message: '请选择数据范围', trigger: ['change'] }],
}

function resetForm() {
  form.roleCode = ''
  form.roleName = ''
  form.dataScope = 'all'
  form.description = ''
  form.active = 1
  editing.value = null
  formRef.value?.clearValidate()
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  saving.value = true
  try {
    if (editing.value) {
      await updateRole(editing.value.id, {
        role_name: form.roleName.trim(),
        data_scope: form.dataScope,
        description: form.description.trim() || null,
        status: form.active,
      })
      ElMessage.success('角色已更新')
    } else {
      await createRole({
        role_code: form.roleCode.trim(),
        role_name: form.roleName.trim(),
        data_scope: form.dataScope,
        description: form.description.trim() || null,
      })
      ElMessage.success('角色已创建，可在「分配权限」中配置菜单')
    }
    dialogVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function onDelete(role) {
  try {
    await ElMessageBox.confirm(
      `确定删除角色「${role.role_name}」吗？已绑定该角色的用户将失去对应权限（逻辑删除，可占用不可见）。`,
      '删除角色',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteRole(role.id, 'true')
    ElMessage.success('角色已删除')
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
  }
}

/** 树中叶子节点（无 children）id 集合——用户实际勾选的最小单元 */
function leafIdSet() {
  const leaves = new Set()
  const walk = (nodes) => {
    for (const n of nodes || []) {
      if (n.children && n.children.length) walk(n.children)
      else leaves.add(String(n.id))
    }
  }
  walk(menuTreeData.value)
  return leaves
}

function openAssign(role) {
  assigning.value = role
  // 只回显叶子：父级由树级联自然推导（半勾保持半勾）。
  // 若把半勾父级目录直接进 default-checked-keys，会级联误勾其未分配的全部子分支
  // （2027-01-01 修复：导师「内容 Content」被整支打勾）；计数也随之=实际勾选数
  const leaves = leafIdSet()
  checkedKeys.value = (role.menu_ids || []).filter((id) => leaves.has(String(id)))
  assignVisible.value = true
}

async function onAssign() {
  if (!assigning.value) return
  const checked = treeRef.value.getCheckedKeys(false)
  const halfChecked = treeRef.value.getHalfCheckedKeys()
  const menuIds = [...new Set([...checked, ...halfChecked])]
  // 提示按叶子口径（与弹框计数、表列 menu_count 一致）
  const leaves = leafIdSet()
  const leafCount = menuIds.filter((id) => leaves.has(String(id))).length
  saving.value = true
  try {
    await assignRoleMenus(
      assigning.value.id,
      menuIds,
      `assign-${assigning.value.id}-${Date.now()}`
    )
    ElMessage.success(`已分配 ${leafCount} 项菜单权限`)
    assignVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '分配失败')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  load()
  try {
    menuTreeData.value = await menuTree()
  } catch {
    menuTreeData.value = []
  }
})
</script>

<style scoped>
/* 权限树容器对齐原型 .perm-tree 观感 */
.perm-tree-box {
  border: 1px solid var(--line);
  border-radius: var(--radius);
  padding: 6px 8px;
  max-height: 360px;
  overflow-y: auto;
  background: var(--paper-2);
}
.perm-tree-box :deep(.el-tree) {
  background: transparent;
  --el-tree-node-hover-bg-color: var(--cyan-tint);
}
.perm-tree-box :deep(.el-tree-node__label) {
  font-size: 13px;
}
</style>
