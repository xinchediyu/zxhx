<template>
  <div class="page page-wide">
    <div class="section-head flex-between wrap gap-12">
      <!-- flex:1 占满剩余宽度，把操作按钮钉在右上角（防长描述挤占换行） -->
      <div style="flex: 1; min-width: 280px">
        <div class="kicker">Bilibili Library · B 站课程库</div>
        <h2>B 站课程入库管理</h2>
        <p class="muted" style="margin-top: 6px; font-size: 13px">
          以 BV 号为唯一键，支持手工录入与 Excel 批量导入（BR-BILI-01~04）；导入遵循 4.9 通用口径：校验失败整份拒绝、报行号与原因、一行不写入。
        </p>
      </div>
      <div class="flex-between gap-12" style="flex-shrink: 0">
        <button class="btn btn-ghost" @click="openImport">⬆ Excel 批量导入</button>
        <button v-if="hasPerm('bili:add')" class="btn btn-primary" @click="openCreate">
          ＋ 手工录入
        </button>
      </div>
    </div>

    <div class="notice notice-amber mb-16">
      <span class="icon">⏱</span>
      <div>
        <b>失效检测口径（BR-BILI-05）</b>：定时任务<b>每日批量校验 1 次</b>视频可达性；失效视频
        <b>后台列表标红提示</b>，学员前台<b>直接隐藏</b>（不展示、不计入路线完成度分母）。
      </div>
    </div>

    <!-- 统计卡 -->
    <div class="stat-grid mb-16">
      <div class="card stat-card chart-card">
        <div class="stat-label">课程总数</div>
        <div class="stat-value">{{ allRows.length }}</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">有效</div>
        <div class="stat-value cyan">{{ allRows.filter((v) => v.video_status === 'normal').length }}</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">失效</div>
        <div class="stat-value red">{{ allRows.filter((v) => v.video_status === 'invalid').length }}</div>
      </div>
      <div class="card stat-card chart-card">
        <div class="stat-label">今日新增</div>
        <div class="stat-value amber">{{ todayCount }}</div>
      </div>
    </div>

    <!-- 筛选 -->
    <div class="card card-pad mb-16">
      <div class="filter-bar">
        <input
          v-model="filters.keyword"
          class="input"
          style="width: 240px"
          placeholder="搜索 BV 号 / 名称 / UP 主…"
          @input="page = 1"
        >
        <select v-model="filters.status" class="select" @change="page = 1">
          <option value="">全部状态</option>
          <option value="normal">有效</option>
          <option value="invalid">失效</option>
        </select>
        <select v-model="filters.upName" class="select" @change="page = 1">
          <option value="">全部 UP 主</option>
          <option v-for="u in upOptions" :key="u" :value="u">{{ u }}</option>
        </select>
        <button class="btn btn-ghost btn-sm" @click="resetFilter">重置筛选</button>
        <div style="flex: 1"></div>
        <button
          v-if="hasPerm('bili:check')"
          class="btn btn-ghost btn-sm"
          :disabled="rechecking"
          @click="onRecheckAll"
        >{{ rechecking ? '检测中…' : '⟳ 全量失效检测' }}</button>
      </div>
    </div>

    <!-- 批量条 -->
    <div v-if="selectedIds.length" class="batch-bar mb-16">
      <span>已选 <b>{{ selectedIds.length }}</b> 项</span>
      <button v-if="hasPerm('bili:delete')" class="btn btn-danger btn-sm" @click="batchDelete">
        批量删除
      </button>
      <button class="link-btn" @click="selectedIds = []">清空勾选</button>
    </div>

    <!-- 表格 -->
    <div v-if="pagedRows.length" class="table-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th style="width: 36px">
              <input type="checkbox" :checked="allPageChecked" @change="togglePageAll">
            </th>
            <th>BV 号</th>
            <th>名称</th>
            <th>封面</th>
            <th>时长</th>
            <th>UP 主</th>
            <th>状态</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="v in pagedRows"
            :key="v.id"
            :class="{ 'row-invalid': v.video_status === 'invalid' }"
          >
            <td>
              <input
                type="checkbox"
                :checked="selectedIds.includes(v.id)"
                @change="toggleRow(v.id)"
              >
            </td>
            <td class="num" style="font-weight: 700; font-family: Consolas, monospace">
              {{ v.bv_code }}
            </td>
            <td style="font-weight: 700">{{ v.title }}</td>
            <td>
              <!-- 封面缺失/加载失败用默认 SVG 占位（与学员端同口径） -->
              <img
                class="cover-thumb"
                :src="v.cover_url || '/default-cover.svg'"
                alt=""
                @error="onCoverError"
              >
            </td>
            <td class="num">{{ fmtDuration(v.duration_sec) }}</td>
            <td class="muted">{{ v.up_name || '—' }}</td>
            <td>
              <span class="badge" :class="v.video_status === 'normal' ? 'badge-green' : 'badge-red'">
                {{ v.video_status === 'normal' ? '有效' : '失效' }}
              </span>
            </td>
            <td class="num muted" style="font-size: 12px">{{ formatTime(v.create_time) }}</td>
            <td style="white-space: nowrap">
              <button class="link-btn" @click="openPreview(v)">预览</button>
              <button
                v-if="hasPerm('bili:update')"
                class="link-btn"
                @click="openEdit(v)"
              >编辑</button>
              <button
                v-if="hasPerm('bili:check')"
                class="link-btn"
                @click="onRecheck(v)"
              >检测</button>
              <button
                v-if="hasPerm('bili:delete')"
                class="link-btn danger"
                @click="onDelete(v)"
              >删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-empty
      v-else
      description="暂无匹配课程——试试调整筛选条件，或录入一条 B 站课程"
    >
      <div style="display: flex; gap: 10px; justify-content: center">
        <button class="btn btn-primary" @click="openCreate">＋ 手工录入</button>
        <button class="btn btn-ghost" @click="openImport">Excel 导入</button>
      </div>
    </el-empty>

    <!-- 分页（EP 完整分页：总计 + 每页条数 + 页码 + 跳页；有数据即显示） -->
    <el-pagination
      v-if="total > 0"
      v-model:current-page="page"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[6, 12, 24, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="page = 1"
    />

    <!-- 页脚注记（对齐原型） -->
    <div v-if="total > 0" class="foot-note">
      <span>智学航线 SkillRoute AI · 管理后台</span>
      <span>重复提交幂等防重 · 删除为逻辑删除</span>
    </div>

    <!-- 手工录入 / 编辑弹窗 -->
    <el-dialog
      v-model="editVisible"
      :title="editing ? `编辑 · ${editing.bv_code}` : '手工录入 B 站课程'"
      width="520px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form label-position="top">
        <el-form-item label="BV 号" required>
          <el-input
            v-model="form.bvCode"
            placeholder="格式：BV + 10 位字母数字，如 BV1xx411c7mD"
            :disabled="!!editing"
            @blur="checkBvFormat"
          />
          <div class="muted" style="font-size: 12px">
            失焦自动校验格式；以 BV 号为唯一键，重复入库将被拒绝。入库时自动拉取 B 站元数据（封面 / 时长 / UP 主）。
          </div>
          <div v-if="bvError" style="color: #ce4b34; font-size: 12px">{{ bvError }}</div>
        </el-form-item>
        <el-form-item v-if="editing" label="名称（可手工修正元数据）">
          <el-input v-model="form.title" placeholder="请输入课程名称" />
        </el-form-item>
        <template v-if="editing">
          <div class="meta-fill">
            <div class="meta-cell">
              <span>封面</span>
              <el-input v-model="form.coverUrl" placeholder="接口未返回，可手填" disabled />
            </div>
            <div class="meta-cell">
              <span>时长</span>
              <el-input :model-value="fmtDuration(form.durationSec)" disabled />
            </div>
            <div class="meta-cell">
              <span>UP 主</span>
              <el-input v-model="form.upName" disabled />
            </div>
          </div>
        </template>
      </el-form>
      <div class="notice notice-cyan" style="padding: 10px 13px">
        <span class="icon">💡</span>
        <div style="font-size: 12px">
          入库时服务端自动拉取 B 站元数据；接口不可用会明确报错（503），可稍后重试。元数据入库后可编辑名称修正。
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="editVisible = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="onSubmit">
          {{ saving ? (editing ? '保存中…' : '拉取并入库中…') : editing ? '保存' : '入库' }}
        </button>
      </template>
    </el-dialog>

    <!-- 预览弹窗 -->
    <el-dialog v-model="previewVisible" :title="`预览 · ${previewRow?.bv_code || ''}`" width="480px">
      <div class="preview-box">
        <div class="preview-row"><span>BV 号</span><b class="num" style="font-family: Consolas">{{ previewRow?.bv_code }}</b></div>
        <div class="preview-row"><span>名称</span>{{ previewRow?.title }}</div>
        <div class="preview-row"><span>封面</span>
          <img
            class="cover-large"
            :src="previewRow?.cover_url || '/default-cover.svg'"
            alt=""
            @error="onCoverError"
          >
        </div>
        <div class="preview-row"><span>时长</span>{{ fmtDuration(previewRow?.duration_sec) }}</div>
        <div class="preview-row"><span>UP 主</span>{{ previewRow?.up_name || '—' }}</div>
        <div class="preview-row"><span>状态</span>
          <span class="badge" :class="previewRow?.video_status === 'normal' ? 'badge-green' : 'badge-red'">
            {{ previewRow?.video_status === 'normal' ? '有效' : '失效' }}
          </span>
        </div>
        <div class="preview-row"><span>创建时间</span>{{ formatTime(previewRow?.create_time) }}</div>
      </div>
      <div
        v-if="previewRow?.video_status === 'invalid'"
        class="notice notice-red"
        style="padding: 10px 13px; margin-top: 12px"
      >
        <span class="icon">⚠</span>
        <div style="font-size: 12px">该视频已失效：后台标红提示，学员前台直接隐藏。</div>
      </div>
    </el-dialog>

    <!-- Excel 导入向导（3 步） -->
    <el-dialog
      v-model="importVisible"
      title="Excel 批量导入 B 站课程"
      width="720px"
      :close-on-click-modal="false"
      @closed="resetImport"
    >
      <div class="wizard-steps">
        <span :class="{ on: importStep === 1, done: importStep > 1 }">① 上传文件</span>
        <span :class="{ on: importStep === 2, done: importStep > 2 }">② 校验结果</span>
        <span :class="{ on: importStep === 3 }">③ 预览并导入</span>
      </div>

      <!-- 第 1 步：上传 -->
      <template v-if="importStep === 1">
        <div class="flex-between mb-16" style="font-size: 13px">
          <span class="muted">表头按列名识别（列序可变）；单次上限 2000 行、文件 ≤5MB，超出请分批导入。</span>
          <button class="link-btn" @click="downloadTemplate">⬇ 下载导入模板</button>
        </div>
        <div class="upload-zone" @click="fileInput?.click()">
          <input
            ref="fileInput"
            type="file"
            accept=".xlsx,.xls"
            style="display: none"
            @change="onFileChange"
          >
          <!-- 选中文件后切换图标与主文案，明确上传就绪状态 -->
          <div style="font-size: 26px">{{ pickedFile ? '✅' : '📄' }}</div>
          <div style="font-weight: 700; margin-top: 6px">
            {{ pickedFile ? '文件已就绪，点击可重新选择' : '点击选择 Excel 文件（.xlsx / .xls）' }}
          </div>
          <div class="muted" style="font-size: 12px; margin-top: 4px">
            {{ pickedFile ? `已选择：${pickedFile.name}（${Math.ceil(pickedFile.size / 1024)} KB）` : '单次上限 2000 行、文件 ≤5MB' }}
          </div>
        </div>
        <div class="notice notice-amber" style="padding: 10px 13px; margin-top: 12px">
          <span class="icon">⚠</span>
          <div style="font-size: 12px">
            重复与覆盖口径：B 站课程库重复 BV 号按错误处理、整份拒绝（无「覆盖」选项）；校验失败一行都不写入，修正后重新上传。
          </div>
        </div>
        <div style="display: flex; justify-content: flex-end; margin-top: 16px">
          <button
            class="btn btn-primary"
            :disabled="!pickedFile || previewing"
            @click="doPreview"
          >{{ previewing ? '校验中…' : '下一步：开始校验' }}</button>
        </div>
      </template>

      <!-- 第 2 步：校验结果 -->
      <template v-else-if="importStep === 2">
        <div
          v-if="previewResult?.error_rows?.length"
          class="notice notice-red"
          style="padding: 10px 13px"
        >
          <span class="icon">✕</span>
          <div style="font-size: 12px">
            校验失败，整份拒绝：共 {{ previewResult.error_rows.length }} 处阻断错误，一行都不写入。请按行号修正后重新上传。
          </div>
        </div>
        <div v-else class="notice notice-amber" style="padding: 10px 13px">
          <span class="icon">⚠</span>
          <div style="font-size: 12px">
            校验通过（含 {{ previewResult?.warning_rows?.length || 0 }} 条警告）：警告不阻断导入，将在预览中提示、确认后可导入。
          </div>
        </div>
        <div class="table-wrap" style="max-height: 260px; overflow: auto; margin-top: 12px">
          <table class="tbl">
            <thead>
              <tr><th>行号</th><th>BV 号</th><th>名称</th><th>级别</th><th>原因</th></tr>
            </thead>
            <tbody>
              <tr
                v-for="e in resultRows"
                :key="`${e.row_no}-${e.field || e.message}`"
                :class="{ 'row-error': e.level === '错误', 'row-warn': e.level === '警告' }"
              >
                <td class="num">第 {{ e.row_no }} 行</td>
                <td class="num" style="font-family: Consolas">{{ e.bv_code || '—' }}</td>
                <td>{{ e.title || '（空）' }}</td>
                <td>
                  <span
                    class="badge"
                    :class="e.level === '错误' ? 'badge-red' : e.level === '警告' ? 'badge-amber' : 'badge-green'"
                  >{{ e.level }}</span>
                </td>
                <td>{{ e.message }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="muted" style="font-size: 12px; margin-top: 8px">
          明细分级：错误（阻断：BV 格式非法 / 重复 / 超出上限）、警告（不阻断：名称为空等非关键字段缺失）。
        </div>
        <div style="display: flex; justify-content: space-between; margin-top: 16px">
          <button class="btn btn-ghost" @click="importStep = 1">重新上传</button>
          <button
            v-if="!previewResult?.error_rows?.length"
            class="btn btn-primary"
            @click="importStep = 3"
          >下一步：预览</button>
        </div>
      </template>

      <!-- 第 3 步：预览并导入 -->
      <template v-else>
        <div class="notice notice-cyan" style="padding: 10px 13px">
          <span class="icon">🔍</span>
          <div style="font-size: 12px">
            导入前预览：新增 {{ previewResult?.items?.length || 0 }} 条、警告
            {{ previewResult?.warning_rows?.length || 0 }} 条。重复 BV 号按错误处理，无「覆盖」选项。
          </div>
        </div>
        <div style="font-weight: 700; margin: 12px 0 6px; font-size: 13px">新增明细</div>
        <div class="table-wrap" style="max-height: 240px; overflow: auto">
          <table class="tbl">
            <thead>
              <tr><th>行号</th><th>BV 号</th><th>名称</th><th>备注</th></tr>
            </thead>
            <tbody>
              <tr
                v-for="it in previewResult?.items || []"
                :key="it.row_no"
                :class="{ 'row-warn': warningOf(it.row_no) }"
              >
                <td class="num">第 {{ it.row_no }} 行</td>
                <td class="num" style="font-family: Consolas">{{ it.bv_code }}</td>
                <td>{{ it.title || '（导入时自动获取）' }}</td>
                <td>{{ warningOf(it.row_no) || '正常新增' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="notice notice-amber" style="padding: 10px 13px; margin-top: 12px">
          <span class="icon">🛡</span>
          <div style="font-size: 12px">幂等防重：重复提交同一份导入以首次结果为准，不会重复写入。</div>
        </div>
        <div style="display: flex; justify-content: space-between; margin-top: 16px">
          <button class="btn btn-ghost" @click="importStep = 2">上一步</button>
          <button
            class="btn btn-accent"
            :disabled="importing"
            @click="doCommit"
          >{{ importing ? '导入中…' : '确认导入' }}</button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listVideos, createVideo, updateVideo, deleteVideo,
  previewImport, commitImport, downloadImportTemplate,
  recheckVideo, recheckAllVideos,
} from '@/api/admin/bilibili'
import { useAdminStore } from '@/stores/admin'

const store = useAdminStore()

const allRows = ref([])
const page = ref(1)
const pageSize = ref(6)
const filters = reactive({ keyword: '', status: '', upName: '' })
const selectedIds = ref([])

const editVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const form = reactive({ bvCode: '', title: '', coverUrl: '', durationSec: null, upName: '' })
const bvError = ref('')

const previewVisible = ref(false)
const previewRow = ref(null)

const importVisible = ref(false)
const importStep = ref(1)
const pickedFile = ref(null)
const fileInput = ref(null)
const previewing = ref(false)
const previewResult = ref(null)
const importing = ref(false)

const rechecking = ref(false)

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

/** 时长口径对齐原型：h:mm:ss（如 2:15:30） */
function fmtDuration(sec) {
  if (sec == null) return '—'
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)
  const s = Math.floor(sec % 60)
  const pad = (n) => String(n).padStart(2, '0')
  return `${h}:${pad(m)}:${pad(s)}`
}

/** 封面加载失败 → 切默认 SVG 占位（dataset 防死循环，与学员端同口径） */
function onCoverError(e) {
  const img = e.target
  if (img.dataset.fallback) return
  img.dataset.fallback = '1'
  img.src = '/default-cover.svg'
}

function formatTime(v) {
  return v ? v.replace('T', ' ').slice(0, 16) : '—'
}

async function load() {
  const data = await listVideos({ pageSize: 100 })
  allRows.value = data.list || []
}

const todayCount = computed(() => {
  const today = new Date().toISOString().slice(0, 10)
  return allRows.value.filter((v) => (v.create_time || '').startsWith(today)).length
})

const upOptions = computed(() =>
  [...new Set(allRows.value.map((v) => v.up_name).filter(Boolean))])

const filteredRows = computed(() => {
  let rows = allRows.value
  const kw = filters.keyword.trim().toLowerCase()
  if (kw) {
    rows = rows.filter((v) =>
      (v.bv_code || '').toLowerCase().includes(kw)
      || (v.title || '').toLowerCase().includes(kw)
      || (v.up_name || '').toLowerCase().includes(kw))
  }
  if (filters.status) rows = rows.filter((v) => v.video_status === filters.status)
  if (filters.upName) rows = rows.filter((v) => v.up_name === filters.upName)
  return rows
})

const total = computed(() => filteredRows.value.length)
const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})

const allPageChecked = computed(() =>
  pagedRows.value.length > 0 && pagedRows.value.every((v) => selectedIds.value.includes(v.id)))

function toggleRow(id) {
  const i = selectedIds.value.indexOf(id)
  if (i >= 0) selectedIds.value.splice(i, 1)
  else selectedIds.value.push(id)
}

function togglePageAll() {
  if (allPageChecked.value) {
    const ids = new Set(pagedRows.value.map((v) => v.id))
    selectedIds.value = selectedIds.value.filter((id) => !ids.has(id))
  } else {
    pagedRows.value.forEach((v) => {
      if (!selectedIds.value.includes(v.id)) selectedIds.value.push(v.id)
    })
  }
}

function resetFilter() {
  filters.keyword = ''
  filters.status = ''
  filters.upName = ''
  page.value = 1
  ElMessage.success('筛选条件已重置')
}

// ---- 手工录入 / 编辑 ----

function openCreate() {
  editing.value = null
  form.bvCode = ''
  form.title = ''
  form.coverUrl = ''
  form.durationSec = null
  form.upName = ''
  bvError.value = ''
  editVisible.value = true
}

function openEdit(v) {
  editing.value = v
  form.bvCode = v.bv_code
  form.title = v.title
  form.coverUrl = v.cover_url || ''
  form.durationSec = v.duration_sec
  form.upName = v.up_name || ''
  bvError.value = ''
  editVisible.value = true
}

function resetForm() {
  editing.value = null
  bvError.value = ''
}

function checkBvFormat() {
  bvError.value = form.bvCode && !/^BV[0-9A-Za-z]{10}$/.test(form.bvCode.trim())
    ? 'BV 号格式非法，应为 BV + 10 位字母数字'
    : ''
}

async function onSubmit() {
  checkBvFormat()
  if (bvError.value) {
    ElMessage.error('请检查必填项与 BV 号格式')
    return
  }
  if (!form.bvCode.trim()) {
    ElMessage.error('请检查必填项与 BV 号格式')
    return
  }
  saving.value = true
  try {
    if (editing.value) {
      await updateVideo(editing.value.id, { title: form.title.trim() || null })
      ElMessage.success('已保存（含手填元数据）')
    } else {
      await createVideo({
        bv_code: form.bvCode.trim(),
        title: form.title.trim() || undefined,
      })
      ElMessage.success('录入成功，已入库')
    }
    editVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// ---- 预览 / 删除 / 检测 ----

function openPreview(v) {
  previewRow.value = v
  previewVisible.value = true
}

async function onDelete(v) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${v.title}」（${v.bv_code}）吗？删除为逻辑删除，数据保留可恢复。`,
      '删除课程',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  try {
    await deleteVideo(v.id, 'true')
    ElMessage.success('已逻辑删除，数据保留可恢复')
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
  }
}

async function batchDelete() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选要操作的条目')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定删除已勾选的 ${selectedIds.value.length} 条课程吗？删除为逻辑删除，数据保留可恢复。`,
      '批量删除',
      { confirmButtonText: '批量删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  try {
    for (const id of selectedIds.value) {
      await deleteVideo(id, 'true')
    }
    ElMessage.success('已逻辑删除，数据保留可恢复')
    selectedIds.value = []
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
    load()
  }
}

async function onRecheck(v) {
  try {
    await recheckVideo(v.id)
    ElMessage.success('检测完成，视频有效')
    load()
  } catch (err) {
    ElMessage.error(err.message || '检测失败')
  }
}

async function onRecheckAll() {
  rechecking.value = true
  try {
    const r = await recheckAllVideos()
    ElMessage.success(`检测完成：有效 ${r.normal}、失效 ${r.invalid}、跳过 ${r.skipped}`)
    load()
  } catch (err) {
    ElMessage.error(err.message || '检测失败')
  } finally {
    rechecking.value = false
  }
}

// ---- Excel 导入向导 ----

function openImport() {
  importStep.value = 1
  pickedFile.value = null
  previewResult.value = null
  importVisible.value = true
}

function resetImport() {
  importStep.value = 1
  pickedFile.value = null
  previewResult.value = null
}

function onFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('文件超过 5MB，请分批导入')
    e.target.value = ''
    return
  }
  pickedFile.value = file
}

async function downloadTemplate() {
  try {
    const blob = await downloadImportTemplate()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'B站视频导入模板.xlsx'
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导入模板已下载：列名 = BV号 / 名称')
  } catch (err) {
    ElMessage.error(err.message || '模板下载失败')
  }
}

async function doPreview() {
  if (!pickedFile.value) return
  previewing.value = true
  try {
    const result = await previewImport(pickedFile.value)
    previewResult.value = result
    importStep.value = 2
  } catch (err) {
    ElMessage.error(err.message || '校验失败')
  } finally {
    previewing.value = false
  }
}

/** 第 2 步明细：error_rows/warning_rows/items 合并为逐行级别视图 */
const resultRows = computed(() => {
  const r = previewResult.value
  if (!r) return []
  const rows = []
  const itemByRow = new Map((r.items || []).map((i) => [i.row_no, i]))
  for (const e of r.error_rows || []) {
    rows.push({ ...e, level: '错误', ...(itemByRow.get(e.row_no) || {}) })
  }
  for (const w of r.warning_rows || []) {
    rows.push({ row_no: w.row_no, message: w.message, level: '警告', ...(itemByRow.get(w.row_no) || {}) })
  }
  for (const it of r.items || []) {
    if (!rows.some((x) => x.row_no === it.row_no)) {
      rows.push({ ...it, message: '校验通过', level: '通过' })
    }
  }
  return rows.sort((a, b) => a.row_no - b.row_no)
})

function warningOf(rowNo) {
  return previewResult.value?.warning_rows?.find((w) => w.row_no === rowNo)?.message || ''
}

async function doCommit() {
  importing.value = true
  try {
    const r = await commitImport(
      previewResult.value.batch_id,
      `bili-import-${Date.now()}`
    )
    ElMessage.success(`导入成功，新增 ${r.imported_count} 条`)
    importVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '导入失败')
  } finally {
    importing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
/* 对齐原型 bilibili.html（styles/page.css 令牌） */
.notice-amber {
  background: rgba(227, 155, 45, 0.12);
  border: 1px solid rgba(227, 155, 45, 0.4);
  border-radius: 8px;
  padding: 11px 15px;
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: #6b5423;
}
.notice-red {
  background: rgba(206, 75, 52, 0.1);
  border: 1px solid rgba(206, 75, 52, 0.4);
  border-radius: 8px;
  padding: 11px 15px;
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: #8a3324;
}
.batch-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  background: rgba(15, 143, 168, 0.08);
  border: 1.5px dashed #0f8fa8;
  border-radius: 8px;
  font-size: 13px;
}
.batch-bar b {
  color: #0f8fa8;
}
.row-invalid td {
  background: rgba(206, 75, 52, 0.08);
  color: #ce4b34;
}
.row-error td {
  background: rgba(206, 75, 52, 0.1);
  color: #8a3324;
}
.row-warn td {
  background: rgba(227, 155, 45, 0.12);
}
.cover-thumb {
  width: 76px;
  height: 43px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #dcd5c2;
}
.cover-large {
  width: 192px;
  height: 108px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid #dcd5c2;
}
.meta-fill {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 10px;
  margin-bottom: 8px;
}
.meta-cell {
  border: 1px dashed #c3b99f;
  border-radius: 8px;
  padding: 8px 10px;
  background: #fffdf8;
}
.meta-cell > span {
  display: block;
  font-size: 12px;
  color: #6b7a8d;
  margin-bottom: 5px;
}
.preview-box {
  border: 1px solid #dcd5c2;
  border-radius: 8px;
  padding: 4px 14px;
  background: #fffdf8;
}
.preview-row {
  display: flex;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 1px dashed #e7e1d0;
  font-size: 13px;
  align-items: center;
}
.preview-row:last-child {
  border-bottom: none;
}
.preview-row > span:first-child {
  width: 72px;
  color: #6b7a8d;
  flex-shrink: 0;
}
.wizard-steps {
  display: flex;
  gap: 26px;
  margin-bottom: 16px;
  font-size: 13px;
  font-weight: 700;
  color: #b0a894;
}
.wizard-steps .on {
  color: #0f8fa8;
}
.wizard-steps .done {
  color: #2f8a5f;
}
.upload-zone {
  border: 2px dashed #c3b99f;
  border-radius: 12px;
  padding: 30px 16px;
  text-align: center;
  cursor: pointer;
  background: #fffdf8;
  transition: border-color 0.15s;
}
.upload-zone:hover {
  border-color: #0f8fa8;
}
.btn-accent {
  background: #e39b2d;
  color: #2b1b00;
  border: none;
  border-radius: 8px;
  font-weight: 700;
  padding: 9px 18px;
  cursor: pointer;
}
.btn-accent:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
</style>
