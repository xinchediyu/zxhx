<template>
  <div class="page page-wide">
    <div class="section-head flex-between wrap gap-12">
      <div>
        <div class="kicker">Menus · 菜单管理</div>
        <h2>菜单与按钮权限维护</h2>
      </div>
      <button v-if="hasPerm('menu:create')" class="btn btn-primary" @click="openCreate(null)">
        ＋ 新建节点
      </button>
    </div>

    <div class="notice notice-cyan mb-16">
      <span class="icon">🗂</span>
      <div>
        <div>
          菜单层级：<b>目录 → 菜单 → 按钮</b>；权限标识供接口按钮级鉴权使用，如
          <code class="perms-cell">question:audit</code>。
        </div>
        <div class="muted" style="font-size: 12px; margin-top: 3px">
          树形目录结构不适用批量操作，逐行维护（T-40）。
        </div>
      </div>
    </div>

    <!-- 统计卡（树全量返回，客户端实时计算） -->
    <div class="stat-grid mb-16">
      <div class="card stat-card chart-card">
        <div class="stat-label">目录数</div>
        <div class="stat-value num">{{ stats.directory }}</div>
        <div class="stat-foot">类型为「目录」的节点</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">菜单数</div>
        <div class="stat-value num cyan">{{ stats.menu }}</div>
        <div class="stat-foot">类型为「菜单」的节点</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">按钮数</div>
        <div class="stat-value num amber">{{ stats.button }}</div>
        <div class="stat-foot">类型为「按钮」的节点</div>
      </div>
    </div>

    <!-- 关键词筛选 -->
    <div class="card card-pad mb-16">
      <div class="filter-bar">
        <input v-model="keyword" class="input" style="width: 260px" placeholder="搜索菜单名称 / 权限标识">
        <button class="btn btn-ghost btn-sm" @click = "keyword = ''">重置筛选</button>
        <span class="muted" style="margin-left: auto; font-size: 12px">树形全量展示</span>
      </div>
    </div>

    <!-- 树形表格 -->
    <div v-if="visibleFlat.length" class="table-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>菜单名称</th>
            <th>类型</th>
            <th>权限标识</th>
            <th>路由</th>
            <th>排序</th>
            <th>状态</th>
            <th style="width: 200px">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="row in visibleFlat" :key="row.node.id">
            <tr>
              <td>
                <span class="tree-name" :style="{ paddingLeft: row.depth * 24 + 'px' }">
                  <span v-if="row.depth > 0" class="tree-branch">└─</span>
                  {{ row.node.menu_name }}
                </span>
              </td>
              <td>
                <span class="badge" :class="TYPE_BADGE[row.node.menu_type]">
                  {{ TYPE_LABEL[row.node.menu_type] }}
                </span>
              </td>
              <td>
                <code v-if="row.node.permission_code" class="perms-cell">
                  {{ row.node.permission_code }}
                </code>
                <span v-else class="muted">—</span>
              </td>
              <td class="num muted" style="font-size: 12px">{{ row.node.path || '—' }}</td>
              <td class="num">{{ row.node.sort_order }}</td>
              <td>
                <span
                  class="badge"
                  :class="row.node.status === 1 ? 'badge-green' : 'badge-red'"
                >{{ row.node.status === 1 ? '启用' : '停用' }}</span>
              </td>
              <td>
                <button
                  v-if="hasPerm('menu:create') && row.node.menu_type !== 'button'"
                  class="link-btn"
                  @click="openCreate(row.node)"
                >新建子级</button>
                <button
                  v-if="hasPerm('menu:update')"
                  class="link-btn"
                  @click="openEdit(row.node)"
                >编辑</button>
                <button
                  v-if="hasPerm('menu:delete')"
                  class="link-btn danger"
                  @click="onDelete(row.node)"
                >删除</button>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
    </div>
    <el-empty v-else description="没有匹配的菜单节点" />

    <div class="foot-note">
      <span>智学航线 SkillRoute AI · 管理后台</span>
      <span>需求口径：BR-SYS-03 菜单管理</span>
    </div>

    <!-- 新建 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑菜单节点' : '新建菜单节点'"
      width="520px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="上级节点" required>
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ label: 'menu_name', children: 'children' }"
            node-key="id"
            check-strictly
            :render-after-expand="false"
            placeholder="选择上级（根节点选「顶层」）"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="菜单名称" prop="menuName">
          <el-input v-model="form.menuName" placeholder="如 内容管理 / 新增内容" />
        </el-form-item>
        <el-form-item label="类型" prop="menuType">
          <el-radio-group v-model="form.menuType">
            <el-radio value="directory">目录</el-radio>
            <el-radio value="menu">菜单</el-radio>
            <el-radio value="button">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input
            v-model="form.permissionCode"
            placeholder="如 question:audit（button 建议必填，全局唯一；目录/菜单可空）"
          />
        </el-form-item>
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="如 /admin/content（按钮可空）" />
        </el-form-item>
        <div class="flex-between gap-12">
          <el-form-item label="排序号" style="flex: 1">
            <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="是否可见" style="flex: 1">
            <el-switch v-model="form.visible" active-text="显示" inactive-text="隐藏" />
          </el-form-item>
          <el-form-item label="状态" style="flex: 1">
            <el-switch
              v-model="form.status"
              active-text="启用"
              inactive-text="停用"
              :active-value="1"
              :inactive-value="2"
            />
          </el-form-item>
        </div>
      </el-form>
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
import { menuTree, createMenu, updateMenu, deleteMenu } from '@/api/admin/menus'
import { useAdminStore } from '@/stores/admin'

const store = useAdminStore()

const TYPE_BADGE = { directory: 'badge-amber', menu: 'badge-cyan', button: 'badge-ink' }
const TYPE_LABEL = { directory: '目录', menu: '菜单', button: '按钮' }

const tree = ref([])
const keyword = ref('')

const dialogVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const form = reactive({
  parentId: 0,
  menuName: '',
  menuType: 'menu',
  permissionCode: '',
  path: '',
  sortOrder: 0,
  visible: true,
  status: 1,
})

/** EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']；上级节点不入 rules——0=根节点会被 required 误伤） */
const formRef = ref()
const rules = {
  menuName: [{ required: true, whitespace: true, message: '请输入菜单名称', trigger: ['change'] }],
  menuType: [{ required: true, message: '请选择类型', trigger: ['change'] }],
}

/** 树 → 扁平行（深度缩进） */
const flatRows = computed(() => {
  const rows = []
  const walk = (nodes, depth) => {
    for (const node of nodes) {
      rows.push({ node, depth })
      if (node.children?.length) walk(node.children, depth + 1)
    }
  }
  walk(tree.value, 0)
  return rows
})

/** 关键词过滤：命中节点保留整支；父命中子未命中保留父原样（对齐原型 filterTree） */
const filteredTree = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return tree.value
  const filter = (nodes) => {
    const out = []
    for (const n of nodes) {
      const hit = n.menu_name.includes(kw)
        || (n.permission_code || '').includes(kw)
        || (n.path || '').includes(kw)
      if (hit) {
        out.push(n)
        continue
      }
      const kids = filter(n.children || [])
      if (kids.length) out.push({ ...n, children: kids })
    }
    return out
  }
  return filter(tree.value)
})

/** 扁平行随关键词过滤联动（按过滤树重新展平，缩进正确） */
const visibleFlat = computed(() => {
  const rows = []
  const walk = (nodes, depth) => {
    for (const node of nodes) {
      rows.push({ node, depth })
      if (node.children?.length) walk(node.children, depth + 1)
    }
  }
  walk(filteredTree.value, 0)
  return rows
})

const stats = computed(() => {
  const count = { directory: 0, menu: 0, button: 0 }
  for (const row of flatRows.value) {
    count[row.node.menu_type] = (count[row.node.menu_type] || 0) + 1
  }
  return count
})

/** 上级节点选项（编辑时排除自身与子孙防环） */
const parentOptions = computed(() => {
  const excluded = new Set()
  if (editing.value) {
    excluded.add(editing.value.id)
    const walk = (nodes) => {
      for (const n of nodes) {
        if (n.id === editing.value.id) {
          const mark = (kids) => kids.forEach((k) => { excluded.add(k.id); mark(k.children || []) })
          mark(n.children || [])
          return true
        }
        if (walk(n.children || [])) return true
      }
      return false
    }
    walk(tree.value)
  }
  const prune = (nodes) =>
    nodes.filter((n) => !excluded.has(n.id)).map((n) => ({ ...n, children: prune(n.children || []) }))
  return [{ id: 0, menu_name: '顶层（根节点）', children: prune(tree.value) }]
})

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

async function load() {
  tree.value = await menuTree()
}

function openCreate(parent) {
  editing.value = null
  form.parentId = parent ? parent.id : 0
  form.menuName = ''
  form.menuType = parent?.menu_type === 'directory' ? 'menu' : 'button'
  form.permissionCode = ''
  form.path = ''
  form.sortOrder = 0
  form.visible = true
  form.status = 1
  dialogVisible.value = true
}

function openEdit(node) {
  editing.value = node
  form.parentId = node.parent_id
  form.menuName = node.menu_name
  form.menuType = node.menu_type
  form.permissionCode = node.permission_code || ''
  form.path = node.path || ''
  form.sortOrder = node.sort_order
  form.visible = Boolean(node.visible)
  form.status = node.status
  dialogVisible.value = true
}

function resetForm() {
  editing.value = null
  formRef.value?.clearValidate()
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  saving.value = true
  const payload = {
    parent_id: form.parentId,
    menu_name: form.menuName.trim(),
    menu_type: form.menuType,
    permission_code: form.permissionCode.trim() || null,
    path: form.path.trim() || null,
    sort_order: form.sortOrder,
    visible: form.visible,
    status: form.status,
  }
  try {
    if (editing.value) {
      await updateMenu(editing.value.id, payload)
      ElMessage.success('菜单节点已更新')
    } else {
      await createMenu(payload)
      ElMessage.success('菜单节点已创建')
    }
    dialogVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function onDelete(node) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${node.menu_name}」吗？有子级将被拒绝；被角色引用时需二次确认（逻辑删除）。`,
      '删除菜单节点',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteMenu(node.id, 'true')
    ElMessage.success('菜单节点已删除')
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
    if (err.code === 30004) load() // 30004 有子级禁删，刷新以确认子级仍在
  }
}

onMounted(load)
</script>

<style scoped>
/* 页面结构与配色来自 styles/page.css（对齐原型） */
.perms-cell {
  font-family: Consolas, 'Courier New', monospace;
  font-size: 12px;
  background: var(--paper-3);
  color: var(--ink-2);
  padding: 2px 8px;
  border-radius: 4px;
  white-space: nowrap;
}
.tree-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.tree-branch {
  color: var(--line-strong);
  font-family: var(--font-num);
}
</style>
