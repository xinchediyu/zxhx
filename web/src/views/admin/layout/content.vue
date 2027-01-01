<template>
  <div class="page page-wide">
    <div class="section-head">
      <div>
        <div class="kicker">Content · 内容管理</div>
        <h2>内容池与路线编排</h2>
        <p class="muted" style="margin-top: 6px; font-size: 13px">
          内容组织：学科 → 阶段 → 课程 → 知识点；路线 = 对阶段的有序引用编排。统一状态机：草稿 → 已发布 → 已下线（已下线可重新发布）；删除均为逻辑删除，关键引用禁止删除（BR-CONT-07）。
        </p>
      </div>
    </div>

    <!-- 5 类资源 Tab（文件夹凸起式，对齐原型 style.css .tab） -->
    <div class="tabs">
      <button
        v-for="t in TABS"
        :key="t.key"
        class="tab-btn"
        :class="{ on: activeTab === t.key }"
        @click="switchTab(t.key)"
      >{{ t.label }}</button>
    </div>

    <!-- 统计卡（全量数据本地计数，pageSize=100 演示口径） -->
    <div class="stat-grid mb-16">
      <div v-for="s in stats" :key="s.label" class="card stat-card chart-card">
        <div class="stat-label">{{ s.label }}</div>
        <div class="stat-value" :class="s.tone">{{ s.value }}</div>
      </div>
    </div>

    <!-- 路线 notice（仅路线编排 tab，对齐原型 tab-pane 结构） -->
    <div v-if="activeTab === 'route'" class="notice notice-cyan mb-16">
      <span class="icon">🧭</span>
      <div>路线 = 对阶段的有序引用编排（阶段可跨路线共享）。编排可调整阶段顺序、路线说明与封面 emoji；路线发布后前台学员可见。</div>
    </div>

    <!-- 筛选 -->
    <div class="card card-pad mb-16">
      <div class="filter-bar">
        <input
          v-model="filters.keyword"
          class="input"
          :placeholder="`搜索${activeLabel}名称…`"
          @input="page = 1"
        >
        <!-- 课程：先选学科才能选阶段（级联门控） -->
        <select
          v-if="activeTab === 'course'"
          v-model="filters.subjectId"
          class="select"
          @change="onFilterSubjectChange"
        >
          <option value="">全部学科</option>
          <option v-for="s in subjectOptions" :key="s.id" :value="String(s.id)">
            {{ s.subject_name }}
          </option>
        </select>
        <select
          v-if="activeTab === 'stage' || activeTab === 'course'"
          v-model="filters.parentId"
          class="select stage-select"
          :disabled="activeTab === 'course' && !filters.subjectId"
          @change="page = 1"
        >
          <option value="">{{ activeTab === 'stage' ? '全部学科' : (filters.subjectId ? '全部阶段' : '请先选择学科') }}</option>
          <option v-for="p in parentOptions" :key="p.id" :value="String(p.id)">
            {{ p.name }}
          </option>
        </select>
        <select
          v-if="activeTab === 'knowledge'"
          v-model="filters.level"
          class="select"
          @change="page = 1"
        >
          <option value="">全部层级</option>
          <option value="1">知识域（父级）</option>
          <option value="2">最小标签（子级）</option>
        </select>
        <select v-model="filters.status" class="select" @change="page = 1">
          <option value="">全部状态</option>
          <option :value="1">草稿</option>
          <option :value="2">已发布</option>
          <option :value="3">已下线</option>
        </select>
        <button class="btn btn-ghost btn-sm" @click="resetFilters">重置筛选</button>
        <button
          v-if="hasPerm('content:create')"
          class="btn btn-primary btn-sm"
          @click="openCreate"
        >＋ 新增{{ activeLabel }}</button>
      </div>
    </div>

    <!-- 批量操作条（勾选后显示） -->
    <div v-if="selectedIds.length" class="batch-bar mb-16">
      <span>已选 <b>{{ selectedIds.length }}</b> 项</span>
      <button class="btn btn-ghost btn-sm" @click="batchStatus(2)">批量发布</button>
      <button class="btn btn-ghost btn-sm" @click="batchStatus(3)">批量下线</button>
      <button class="btn btn-danger btn-sm" @click="batchDelete">批量删除</button>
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
            <template v-if="activeTab === 'knowledge'">
              <th>名称</th><th>归属</th><th>层级</th><th>状态</th><th>更新时间</th>
            </template>
            <template v-else-if="activeTab === 'route'">
              <th>路线</th><th>阶段引用顺序</th><th>引用学员</th><th>状态</th><th>更新时间</th>
            </template>
            <template v-else>
              <th>名称</th><th>归属</th><th>状态</th><th>更新时间</th>
            </template>
            <th style="width: 260px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in pagedRows" :key="row.id">
            <td>
              <input
                type="checkbox"
                :checked="selectedIds.includes(row.id)"
                @change="toggleRow(row.id)"
              >
            </td>
            <template v-if="activeTab === 'knowledge'">
              <td :class="{ 'tree-child': row.kp_level === 2 }" style="font-weight: 700">
                {{ row.kp_name }}
              </td>
              <td class="muted">{{ parentNameOf(row) }}</td>
              <td>
                <span class="badge" :class="row.kp_level === 1 ? 'badge-cyan' : 'badge-line'">
                  {{ row.kp_level === 1 ? '知识域' : '最小标签' }}
                </span>
              </td>
              <td><span class="badge" :class="statusTone(row.status)">{{ statusText(row.status) }}</span></td>
              <td class="num muted" style="font-size: 12px">{{ formatTime(row.update_time) }}</td>
            </template>
            <template v-else-if="activeTab === 'route'">
              <td style="font-weight: 700">{{ row.route_name }}</td>
              <td>
                <span v-for="(s, i) in row.stageRefs || []" :key="i" class="stage-chip">
                  <i>{{ i + 1 }}</i>{{ s.name }}
                </span>
                <span v-if="!row.stageRefs?.length" class="muted">—</span>
              </td>
              <td class="num">{{ row.student_count ?? 0 }} <span class="muted" style="font-size: 12px">人</span></td>
              <td><span class="badge" :class="statusTone(row.status)">{{ statusText(row.status) }}</span></td>
              <td class="num muted" style="font-size: 12px">{{ formatTime(row.update_time) }}</td>
            </template>
            <template v-else>
              <td style="font-weight: 700">{{ nameOf(row) }}</td>
              <td class="muted">{{ parentNameOf(row) }}</td>
              <td><span class="badge" :class="statusTone(row.status)">{{ statusText(row.status) }}</span></td>
              <td class="num muted" style="font-size: 12px">{{ formatTime(row.update_time) }}</td>
            </template>
            <td>
              <button v-if="hasPerm('content:update')" class="link-btn" @click="openEdit(row)">
                {{ activeTab === 'route' ? '编排' : '编辑' }}
              </button>
              <button class="link-btn" @click="openPreview(row)">预览</button>
              <button
                v-if="hasPerm('content:publish') && row.status !== 2"
                class="link-btn"
                @click="onPublish(row)"
              >{{ row.status === 3 ? '重新发布' : '发布' }}</button>
              <button
                v-if="hasPerm('content:publish') && row.status === 2"
                class="link-btn"
                @click="onOffline(row)"
              >下线</button>
              <button
                v-if="hasPerm('content:delete')"
                class="link-btn danger"
                @click="onDelete(row)"
              >删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-empty
      v-else
      :description="`暂无匹配内容——试试调整筛选条件，或点击右上角「新增${activeLabel}」`"
    />

    <!-- 分页（EP 完整分页：总计 + 每页条数 + 页码 + 跳页；有数据即显示） -->
    <el-pagination
      v-if="total > 0"
      v-model:current-page="page"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[5, 10, 20, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="page = 1"
    />

    <!-- 页脚注记（对齐原型） -->
    <div v-if="total > 0" class="foot-note">
      <span>智学航线 SkillRoute AI · 管理后台</span>
      <span>状态机：草稿 → 已发布 → 已下线 · 删除均为逻辑删除</span>
    </div>

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog
      v-model="editVisible"
      :title="previewMode ? `预览 · ${editingName}` : editing ? `编辑 · ${editingName}` : `新增${activeLabel}`"
      width="520px"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <!-- 知识点：层级 radio -->
        <el-form-item v-if="activeTab === 'knowledge'" label="层级" prop="kpLevel">
          <el-radio-group v-model="form.kpLevel" :disabled="!!editing" @change="onKpLevelChange">
            <el-radio :value="1">知识域（父级）</el-radio>
            <el-radio :value="2">最小标签（子级）</el-radio>
          </el-radio-group>
          <div class="muted" style="font-size: 12px">
            「最小标签」须挂在某个「知识域」下，列表按层级展示徽章与树形缩进。
          </div>
        </el-form-item>
        <!-- 知识域：先选学科 → 再选阶段（新增可选；编辑回显不可改，契约 B-B1-16），名称=阶段名 -->
        <el-form-item
          v-if="activeTab === 'knowledge' && form.kpLevel === 1"
          label="关联学科"
          prop="domainSubjectId"
          required
        >
          <el-select
            v-model="form.domainSubjectId"
            placeholder="先选学科"
            style="width: 100%"
            :disabled="previewMode || !!editing"
            @change="onDomainSubjectChange"
          >
            <el-option v-for="s in subjectOptions" :key="s.id" :label="s.subject_name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="activeTab === 'knowledge' && form.kpLevel === 1"
          label="关联阶段"
          prop="domainStageId"
          required
        >
          <el-select
            v-model="form.domainStageId"
            :disabled="previewMode || !!editing || !form.domainSubjectId"
            :placeholder="form.domainSubjectId ? '选择还未创建知识域的阶段' : '请先选择学科'"
            style="width: 100%"
            @change="onDomainStageChange"
          >
            <el-option
              v-for="st in domainStageOptions"
              :key="st.id"
              :label="st.stage_name"
              :value="st.id"
            />
          </el-select>
          <div class="muted" style="font-size: 12px">
            {{ editing
              ? '归属层级与学科不可修改（B-B1-16），此处仅回显；名称可修改，保存后将同步修改对应阶段名。'
              : '知识域名称自动取所选阶段名；已创建知识域的阶段不再显示。' }}
          </div>
        </el-form-item>
        <!-- 学科/阶段/课程/知识点(编辑或最小标签)/路线 名称 -->
        <el-form-item
          v-if="!(activeTab === 'knowledge' && form.kpLevel === 1 && !editing)"
          :label="nameFieldLabel"
          prop="name"
          required
        >
          <el-input v-model="form.name" :placeholder="`请输入${nameFieldLabel}`" :disabled="previewMode" />
        </el-form-item>
        <!-- 归属 -->
        <el-form-item v-if="activeTab === 'stage'" label="归属学科" prop="parentId" required>
          <el-select v-model="form.parentId" placeholder="请选择归属学科" style="width: 100%" :disabled="previewMode">
            <el-option v-for="s in subjectOptions" :key="s.id" :label="s.subject_name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="activeTab === 'course'" label="归属学科" prop="subjectId" required>
          <el-select
            v-model="form.subjectId"
            placeholder="请选择归属学科"
            style="width: 100%"
            :disabled="previewMode"
            @change="onCourseSubjectChange"
          >
            <el-option v-for="s in subjectOptions" :key="s.id" :label="s.subject_name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="activeTab === 'course'" label="归属阶段" prop="parentId" required>
          <el-select
            v-model="form.parentId"
            :disabled="previewMode || !form.subjectId"
            :placeholder="form.subjectId ? '请选择归属阶段' : '请先选择归属学科'"
            style="width: 100%"
            @change="form.kpIds = []"
          >
            <el-option
              v-for="s in courseStageOptions"
              :key="s.id"
              :label="s.stage_name"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <!-- 最小标签：先选学科 → 再选该学科下已建知识域的阶段（与知识域创建同款级联） -->
        <el-form-item
          v-if="activeTab === 'knowledge' && form.kpLevel === 2"
          label="所属学科"
          prop="kpSubjectId"
          required
        >
          <el-select
            v-model="form.kpSubjectId"
            placeholder="先选学科"
            style="width: 100%"
            :disabled="previewMode || !!editing"
            @change="form.parentId = null"
          >
            <el-option v-for="s in subjectOptions" :key="s.id" :label="s.subject_name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="activeTab === 'knowledge' && form.kpLevel === 2"
          label="所属知识域"
          prop="parentId"
          required
        >
          <el-select
            v-model="form.parentId"
            :disabled="previewMode || !!editing || !form.kpSubjectId"
            :placeholder="form.kpSubjectId ? '请选择所属知识域' : '请先选择学科'"
            style="width: 100%"
          >
            <el-option
              v-for="k in kpDomainOptions"
              :key="k.id"
              :label="k.kp_name"
              :value="k.id"
            />
          </el-select>
          <div class="muted" style="font-size: 12px">
            {{ editing
              ? '归属不可修改（B-B1-16），此处仅回显。'
              : '先选学科，再选该学科下已作为知识域的阶段。' }}
          </div>
        </el-form-item>
        <!-- 课程：视频 + 知识点标签 -->
        <el-form-item v-if="activeTab === 'course'" label="关联 B 站视频" prop="videoId" required>
          <el-select
            v-model="form.videoId"
            filterable
            placeholder="请选择 B 站视频（按 BV 号 / 名称搜索）"
            style="width: 100%"
            :disabled="previewMode"
          >
            <el-option
              v-for="v in videoOptions"
              :key="v.id"
              :label="`${v.bv_code} · ${v.title}`"
              :value="v.id"
            />
          </el-select>
          <div class="muted" style="font-size: 12px">
            视频须先在「B 站课程库」入库；失效视频前台将隐藏该课程。
          </div>
        </el-form-item>
        <el-form-item v-if="activeTab === 'course'" label="知识点标签（点选添加 / 移除）">
          <div class="kp-pool">
            <button
              v-for="k in courseKpPool"
              :key="k.id"
              type="button"
              class="kp-tag"
              :class="{ on: form.kpIds.includes(k.id) }"
              :disabled="previewMode"
              @click="toggleKp(k.id)"
            >{{ k.kp_name }}</button>
            <span v-if="!form.parentId" class="muted">请先选择归属阶段，再选择知识点标签</span>
            <span v-else-if="!courseKpPool.length" class="muted">目前阶段课程暂无知识点</span>
          </div>
        </el-form-item>
        <!-- 路线：编排序列 -->
        <template v-if="activeTab === 'route'">
          <el-form-item label="阶段引用顺序（上移 / 下移排序，阶段可跨路线共享）">
            <div v-if="form.stages.length" style="width: 100%">
              <div v-for="(s, i) in form.stages" :key="s.stage_id" class="sort-row">
                <span class="sort-no">{{ i + 1 }}</span>
                <span style="flex: 1">
                  {{ stageNameOf(s.stage_id) }}
                  <span v-if="subjectNameOfStage(s.stage_id)" class="muted" style="font-size: 12px"> · {{ subjectNameOfStage(s.stage_id) }}</span>
                </span>
                <button
                  class="btn btn-ghost btn-sm"
                  :disabled="previewMode || i === 0"
                  @click="moveStage(i, -1)"
                >上移</button>
                <button
                  class="btn btn-ghost btn-sm"
                  :disabled="previewMode || i === form.stages.length - 1"
                  @click="moveStage(i, 1)"
                >下移</button>
                <button
                  class="link-btn danger"
                  :disabled="previewMode"
                  @click="form.stages.splice(i, 1)"
                >移除</button>
              </div>
            </div>
            <div v-else class="muted" style="font-size: 13px; padding: 8px 0">
              尚未引用任何阶段，请从下方选择加入
            </div>
            <div style="display: flex; gap: 8px; width: 100%; margin-top: 8px">
              <el-select
                v-model="form.routeSubjectId"
                placeholder="先选学科"
                style="width: 160px"
                :disabled="previewMode"
                @change="form.stagePick = null"
              >
                <el-option v-for="s in subjectOptions" :key="s.id" :label="s.subject_name" :value="s.id" />
              </el-select>
              <el-select
                v-model="form.stagePick"
                :disabled="previewMode || !form.routeSubjectId"
                :placeholder="form.routeSubjectId ? '＋ 选择阶段加入编排…' : '请先选择学科'"
                style="flex: 1"
              >
                <el-option
                  v-for="s in routeStageOptions"
                  :key="s.id"
                  :label="s.stage_name"
                  :value="s.id"
                />
              </el-select>
              <button class="btn btn-ghost" :disabled="previewMode" @click="addStage">加入</button>
            </div>
          </el-form-item>
          <el-form-item label="路线说明">
            <el-input v-model="form.description" type="textarea" :rows="3" :disabled="previewMode" />
          </el-form-item>
        </template>
        <el-form-item v-if="activeTab !== 'route'" label="描述（选填）">
          <el-input v-model="form.description" type="textarea" :rows="2" :disabled="previewMode" />
        </el-form-item>
      </el-form>
      <div class="notice notice-cyan" style="padding: 10px 13px">
        <span class="icon">💡</span>
        <div style="font-size: 12px">
          {{ previewMode
            ? '预览为只读展示，不可修改数据；如需调整请点击「编辑」。'
            : editing && editing.status === 2
              ? '该内容为「已发布」状态，修改即生效（题目除外）。'
              : '新增内容默认为「草稿」状态，发布后前台可见。' }}
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="editVisible = false">{{ previewMode ? '关闭' : '取消' }}</button>
        <button v-if="!previewMode" class="btn btn-primary" :disabled="saving" @click="onSubmit">
          {{ saving ? '提交中…' : activeTab === 'route' ? '保存编排' : '保存' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listSubjects, createSubject, updateSubject, deleteSubject,
  listStages, createStage, updateStage, deleteStage,
  listCourses, createCourse, updateCourse, deleteCourse,
  listKnowledgePoints, createKnowledgePoint, updateKnowledgePoint, deleteKnowledgePoint,
  listRoutes, createRoute, updateRoute, deleteRoute,
  changeContentStatus,
} from '@/api/admin/content'
import { listVideos } from '@/api/admin/bilibili'
import { useAdminStore } from '@/stores/admin'

const store = useAdminStore()

const TABS = [
  { key: 'subject', label: '学科' },
  { key: 'stage', label: '阶段' },
  { key: 'course', label: '课程' },
  { key: 'knowledge', label: '知识点' },
  { key: 'route', label: '路线编排' },
]
const activeTab = ref('subject')
const allRows = ref([])
const page = ref(1)
const pageSize = ref(5)
const filters = reactive({ keyword: '', status: '', parentId: '', level: '', subjectId: '' })
const selectedIds = ref([])

const subjectOptions = ref([])
const stageOptions = ref([])
const knowledgeOptions = ref([])
const videoOptions = ref([])
/** 课程弹窗知识点标签池：按所选阶段的学科联动（独立于知识点 tab 的 knowledgeOptions） */
const courseKpPool = ref([])

const editVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
/** 预览态：复用编辑弹框只读展示，不提供保存 */
const previewMode = ref(false)
const form = reactive({
  name: '', description: '', parentId: null, kpLevel: 1, kpIds: [],
  videoId: null, stages: [], stagePick: null,
  subjectId: null,        // 课程弹窗：归属学科（级联过滤阶段）
  routeSubjectId: null,   // 路线编排：加入阶段的学科过滤
  domainSubjectId: null,  // 知识域：学科（级联过滤阶段）
  domainStageId: null,    // 知识域：所选阶段（名称=阶段名）
  kpSubjectId: null,      // 最小标签：所属知识域级联的学科
})

/** EP 表单校验（2026-12-31 拍板：trigger 统一 ['change']；多 tab 条件字段按 tab 传入 validate） */
const formRef = ref()

const rules = {
  kpLevel: [{ required: true, message: '请选择层级', trigger: ['change'] }],
  // 注意：required 键必须显式带上——el-form-item 的 required 属性在 rules 无 required 键时
  // 会让 EP 追加一条无 message/trigger 的裸 {required:true} 规则，blur 时吐 async-validator 默认英文
  name: [
    {
      required: true,
      validator: (rule, value, callback) => {
        if (value && value.trim()) callback()
        else callback(new Error(`${nameFieldLabel.value}不能为空`))
      },
      trigger: ['change'],
    },
  ],
  parentId: [
    {
      required: true,
      validator: (rule, value, callback) => {
        if (value) return callback()
        if (activeTab.value === 'stage') callback(new Error('请选择归属学科'))
        else if (activeTab.value === 'course') callback(new Error('请选择归属阶段'))
        else callback(new Error('请选择所属知识域'))
      },
      trigger: ['change'],
    },
  ],
  subjectId: [{ required: true, message: '请选择归属学科', trigger: ['change'] }],
  videoId: [{ required: true, message: '请选择关联视频', trigger: ['change'] }],
  domainSubjectId: [{ required: true, message: '请先选择学科', trigger: ['change'] }],
  domainStageId: [{ required: true, message: '请选择还未创建知识域的阶段', trigger: ['change'] }],
  kpSubjectId: [{ required: true, message: '请先选择学科', trigger: ['change'] }],
}

/** 当前 tab 需要校验的字段（隐藏项不参与，避免误报） */
function tabFields() {
  const t = activeTab.value
  if (t === 'subject') return ['name']
  if (t === 'stage') return ['name', 'parentId']
  if (t === 'course') return ['name', 'subjectId', 'parentId', 'videoId']
  if (t === 'knowledge') {
    if (form.kpLevel === 1) {
      // 知识域新增：名称由所选阶段自动带出，不校验 name
      return editing.value ? ['name'] : ['domainSubjectId', 'domainStageId']
    }
    return ['name', 'kpSubjectId', 'parentId']
  }
  if (t === 'route') return ['name']
  return []
}

const activeLabel = computed(() => TABS.find((t) => t.key === activeTab.value)?.label || '')
const editingName = computed(() => (editing.value ? nameOf(editing.value) : ''))
const nameFieldLabel = computed(() =>
  activeTab.value === 'route' ? '路线名称' : `${activeLabel.value.replace('编排', '')}名称`)

function hasPerm(code) {
  return store.permissionCodes.includes(code)
}

/** 按当前 tab 取本级名称：接口 join 会带回上级名（阶段带 subject_name、课程带 stage_name），|| 链会误取上级 */
function nameOf(row) {
  const field = {
    subject: 'subject_name',
    stage: 'stage_name',
    course: 'course_name',
    knowledge: 'kp_name',
    route: 'route_name',
  }[activeTab.value]
  return row[field] || ''
}

function statusText(s) {
  return { 1: '草稿', 2: '已发布', 3: '已下线' }[s] || s
}

/** 同名约定比较：忽略所有空白字符（防种子/手工数据空格失配，2026-12-27 拍板） */
function sameName(a, b) {
  return String(a ?? '').replace(/\s+/g, '') === String(b ?? '').replace(/\s+/g, '')
}

function statusTone(s) {
  return { 1: 'badge-amber', 2: 'badge-green', 3: 'badge-red' }[s] || 'badge-ink'
}

function formatTime(v) {
  return v ? v.replace('T', ' ').slice(0, 16) : '—'
}

// ---- 数据加载（全量 pageSize=100：统计/筛选/分页本地化，演示数据量口径） ----

async function load() {
  try {
    const p = { pageSize: 100 }
    // 零缓存规定（2026-12-26）：学科/阶段选项每次加载都取后端最新数据，不做「非空不刷」缓存
    const [subs, sts] = await Promise.all([listSubjects(p), listStages(p)])
    subjectOptions.value = subs.list || []
    stageOptions.value = sts.list || []
    let data
    if (activeTab.value === 'subject') {
      data = subs
    } else if (activeTab.value === 'stage') {
      data = sts
    } else if (activeTab.value === 'course') {
      data = await listCourses(p)
      videoOptions.value = (await listVideos(p)).list || []
      // 知识点标签池由 watch(form.parentId) 按所选阶段的学科联动加载
    } else if (activeTab.value === 'knowledge') {
      // 契约 B-B1-14 单次必填 subject_id；原型为跨学科平铺 → 遍历全部学科合并
      const merged = await Promise.all(
        subjectOptions.value.map((s) =>
          listKnowledgePoints({ subject_id: s.id, pageSize: 100 })
            .then((d) => d.list || [])
            .catch(() => []))
      )
      const list = merged.flat()
      // 契约 B-B1-14 按学科分查后本地合并，需自行按更新时间倒序（接口在单学科内已倒序）
      list.sort((a, b) => String(b.update_time || '').localeCompare(String(a.update_time || '')))
      knowledgeOptions.value = list // 归属列解析父级知识域名
      data = { list, total: list.length }
    } else {
      data = await listRoutes(p)
      // 补阶段引用（id+name 来自详情接口，编辑/预览按 id 组装，不按名字反查）
      const detailCache = await Promise.all(
        data.list.slice(0, 100).map((r) => listRoutesDetail(r.id).catch(() => null))
      )
      data.list.forEach((r, i) => {
        const d = detailCache[i]
        r.stageRefs = d?.stages?.map((s) => ({ id: s.stage_id, name: s.stage_name })) || []
      })
    }
    allRows.value = data.list || []
  } catch (err) {
    // 失败兜底：清空防残留上个 tab 数据错位渲染
    allRows.value = []
    ElMessage.error(err.message || '列表加载失败')
  }
}

async function listRoutesDetail(id) {
  const { getRoute } = await import('@/api/admin/content')
  return getRoute(id)
}

// ---- 筛选 / 分页 / 统计（本地） ----

const filteredRows = computed(() => {
  let rows = allRows.value
  const kw = filters.keyword.trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => nameOf(r).toLowerCase().includes(kw))
  }
  if (filters.status) rows = rows.filter((r) => r.status === filters.status)
  if (filters.level) rows = rows.filter((r) => String(r.kp_level) === filters.level)
  if (filters.parentId && activeTab.value === 'stage') {
    rows = rows.filter((r) => String(r.subject_id) === filters.parentId)
  }
  if (filters.parentId && activeTab.value === 'course') {
    rows = rows.filter((r) => String(r.stage_id) === filters.parentId)
  }
  // 课程学科筛选：由阶段反查所属学科
  if (filters.subjectId && activeTab.value === 'course') {
    rows = rows.filter((r) => {
      const st = stageOptions.value.find((s) => String(s.id) === String(r.stage_id))
      return st && String(st.subject_id) === filters.subjectId
    })
  }
  return rows
})

const total = computed(() => filteredRows.value.length)
const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})

const stats = computed(() => {
  const rows = allRows.value
  const published = rows.filter((r) => r.status === 2).length
  const draft = rows.filter((r) => r.status === 1).length
  const offline = rows.filter((r) => r.status === 3).length
  if (activeTab.value === 'knowledge') {
    return [
      { label: '知识点总数', value: rows.length, tone: '' },
      { label: '知识域（父级）', value: rows.filter((r) => r.kp_level === 1).length, tone: 'cyan' },
      { label: '最小标签（子级）', value: rows.filter((r) => r.kp_level === 2).length, tone: 'amber' },
      { label: '已发布', value: published, tone: '' },
    ]
  }
  const unit = activeTab.value === 'route' ? '路线' : activeLabel.value
  return [
    { label: `${unit}总数`, value: rows.length, tone: '' },
    { label: '已发布', value: published, tone: '' },
    { label: '草稿', value: draft, tone: 'amber' },
    { label: '已下线', value: offline, tone: 'red' },
  ]
})

const allPageChecked = computed(() =>
  pagedRows.value.length > 0 && pagedRows.value.every((r) => selectedIds.value.includes(r.id)))

function toggleRow(id) {
  const i = selectedIds.value.indexOf(id)
  if (i >= 0) selectedIds.value.splice(i, 1)
  else selectedIds.value.push(id)
}

function togglePageAll() {
  if (allPageChecked.value) {
    const ids = new Set(pagedRows.value.map((r) => r.id))
    selectedIds.value = selectedIds.value.filter((id) => !ids.has(id))
  } else {
    pagedRows.value.forEach((r) => {
      if (!selectedIds.value.includes(r.id)) selectedIds.value.push(r.id)
    })
  }
}

const parentOptions = computed(() => {
  if (activeTab.value === 'stage') {
    return subjectOptions.value.map((s) => ({ id: s.id, name: s.subject_name }))
  }
  if (activeTab.value === 'course') {
    // 选了学科才展示该学科下的阶段（未选学科时下拉已禁用）
    const list = filters.subjectId
      ? stageOptions.value.filter((s) => String(s.subject_id) === filters.subjectId)
      : stageOptions.value
    return list.map((s) => ({ id: s.id, name: s.stage_name }))
  }
  return []
})

/** 课程弹窗：已选学科下的阶段（级联） */
const courseStageOptions = computed(() => {
  if (!form.subjectId) return []
  return stageOptions.value.filter((s) => String(s.subject_id) === String(form.subjectId))
})

/** 路线编排：已选学科下的可加入阶段（级联 + 排除已引用） */
const routeStageOptions = computed(() => {
  if (!form.routeSubjectId) return []
  return stageOptions.value.filter(
    (s) => String(s.subject_id) === String(form.routeSubjectId)
      && !form.stages.some((x) => String(x.stage_id) === String(s.id))
  )
})

/** 知识域候选：已选学科下还未创建知识域的阶段（同学科内 kp_name≈stage_name 视为已建，比对忽略空白） */
const domainStageOptions = computed(() => {
  if (!form.domainSubjectId) return []
  const used = new Set(
    knowledgeOptions.value
      .filter((k) => Number(k.kp_level) === 1)
      .map((k) => `${k.subject_id}|${String(k.kp_name ?? '').replace(/\s+/g, '')}`)
  )
  const list = stageOptions.value.filter(
    (s) => String(s.subject_id) === String(form.domainSubjectId)
      && !used.has(`${s.subject_id}|${String(s.stage_name ?? '').replace(/\s+/g, '')}`)
  )
  // 编辑回显：自身阶段已建知识域默认被排除，补进列表保证选中值有对应项
  if (editing.value && form.domainStageId != null
    && !list.some((s) => String(s.id) === String(form.domainStageId))) {
    const cur = stageOptions.value.find((s) => String(s.id) === String(form.domainStageId))
    if (cur) list.unshift(cur)
  }
  return list
})

/** 最小标签级联：已选学科下已作为知识域的一级知识点 */
const kpDomainOptions = computed(() => {
  if (!form.kpSubjectId) return []
  return knowledgeOptions.value.filter(
    (k) => Number(k.kp_level) === 1 && String(k.subject_id) === String(form.kpSubjectId)
  )
})

function parentNameOf(row) {
  // 零缓存规定：直取接口返回的本行上级名字段，不经选项缓存反查
  if (activeTab.value === 'stage') {
    return row.subject_name || '—'
  }
  if (activeTab.value === 'course') {
    return row.stage_name || '—'
  }
  if (activeTab.value === 'knowledge') {
    // 知识域（一级）与阶段一致：标注所属学科（契约 B-B1-14 知识点挂 subject_id）
    if (row.kp_level === 1) {
      return subjectOptions.value.find((s) => s.id === row.subject_id)?.subject_name || '—'
    }
    return knowledgeOptions.value.find((k) => k.id === row.parent_id)?.kp_name
      || `知识域 #${row.parent_id}`
  }
  return '—'
}

function stageNameOf(id) {
  return stageOptions.value.find((s) => s.id === id)?.stage_name || `#${id}`
}

/** 路线编排行的阶段所属学科标注（找不到返回空串则不渲染） */
function subjectNameOfStage(id) {
  const st = stageOptions.value.find((s) => String(s.id) === String(id))
  if (!st) return ''
  return subjectOptions.value.find((x) => String(x.id) === String(st.subject_id))?.subject_name || ''
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  filters.parentId = ''
  filters.level = ''
  filters.subjectId = ''
  page.value = 1
}

/** 课程学科筛选变化：清空已选阶段（原阶段可能不属于新学科） */
function onFilterSubjectChange() {
  filters.parentId = ''
  page.value = 1
}

function switchTab(key) {
  activeTab.value = key
  selectedIds.value = []
  resetFilters()
  load()
}

// ---- 状态流转与删除 ----

function publishPayload(row) {
  return changeContentStatus(typeOf(), row.id, 2)
}

function typeOf() {
  return { subject: 'subject', stage: 'stage', course: 'course', knowledge: 'knowledge-point', route: 'route' }[activeTab.value]
}

/** 发布/重新发布确认文案（级联口径 2026-12-24/25：按内容类型提示将一并恢复的下级，含题目） */
function publishConfirmText(row) {
  const n = nameOf(row)
  if (activeTab.value === 'subject') {
    return `确定发布「${n}」吗？其下阶段及各阶段的课程、知识域、最小标签、题目与关联路线将一并恢复上线，前台立即可见。`
  }
  if (activeTab.value === 'stage') {
    return `确定发布「${n}」吗？其下课程、知识域（含最小标签）、题目与关联路线将一并恢复上线，前台立即可见。`
  }
  if (activeTab.value === 'knowledge' && row.kp_level === 1) {
    return `确定发布「${n}」吗？其下最小标签及关联题目将一并恢复上线，前台立即可见。`
  }
  if (activeTab.value === 'knowledge' && row.kp_level === 2) {
    return `确定发布「${n}」吗？其关联题目将一并恢复上架，前台立即可见。`
  }
  return `确定发布「${n}」吗？发布后前台立即可见；已发布内容修改即生效。`
}

/** 下线确认文案（与发布对称） */
function offlineConfirmText(row) {
  const n = nameOf(row)
  if (activeTab.value === 'subject') {
    return `确定下线「${n}」吗？其下阶段及各阶段的课程、知识域、最小标签、题目与关联路线将一并下线，前台不可见；可随时重新发布恢复。`
  }
  if (activeTab.value === 'stage') {
    return `确定下线「${n}」吗？其下课程、知识域（含最小标签）、题目与关联路线将一并下线，前台不可见；可随时重新发布恢复。`
  }
  if (activeTab.value === 'knowledge' && row.kp_level === 1) {
    return `确定下线「${n}」吗？其下最小标签及关联题目将一并下线，前台不可见；可随时重新发布恢复。`
  }
  if (activeTab.value === 'knowledge' && row.kp_level === 2) {
    return `确定下线「${n}」吗？其关联题目将一并下架，前台不可见；可随时重新发布恢复。`
  }
  return `确定下线「${n}」吗？下线后前台不可见，可随时重新发布恢复。`
}

async function onPublish(row) {
  try {
    await ElMessageBox.confirm(
      publishConfirmText(row),
      '发布内容',
      { confirmButtonText: '发布', cancelButtonText: '取消' }
    )
  } catch { return }
  try {
    await publishPayload(row)
    ElMessage.success('已发布，前台立即可见')
    load()
  } catch (err) {
    ElMessage.error(err.message || '发布失败')
  }
}

async function onOffline(row) {
  try {
    await ElMessageBox.confirm(
      offlineConfirmText(row),
      '下线内容',
      { confirmButtonText: '下线', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  try {
    await changeContentStatus(typeOf(), row.id, 3)
    ElMessage.success('已下线')
    load()
  } catch (err) {
    ElMessage.error(err.message || '下线失败')
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${nameOf(row)}」吗？删除为逻辑删除，数据保留可恢复。`,
      '删除内容',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  try {
    await removeRow(row.id, 'true')
    ElMessage.success('已逻辑删除，数据保留可恢复')
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
  }
}

function removeRow(id, confirm) {
  const m = { subject: deleteSubject, stage: deleteStage, course: deleteCourse, knowledge: deleteKnowledgePoint, route: deleteRoute }
  return m[activeTab.value](id, confirm)
}

async function batchStatus(target) {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选要操作的条目')
    return
  }
  const label = target === 2 ? '批量发布' : '批量下线'
  try {
    await ElMessageBox.confirm(
      `确定对已勾选的 ${selectedIds.value.length} 项执行「${label}」吗？`,
      label,
      { confirmButtonText: label, cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  try {
    for (const id of selectedIds.value) {
      await changeContentStatus(typeOf(), id, target)
    }
    ElMessage.success(target === 2
      ? `已发布 ${selectedIds.value.length} 项，前台立即可见`
      : `已下线 ${selectedIds.value.length} 项`)
    selectedIds.value = []
    load()
  } catch (err) {
    ElMessage.error(err.message || '操作失败')
    load()
  }
}

async function batchDelete() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选要操作的条目')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定对已勾选的 ${selectedIds.value.length} 项执行「批量删除」吗？<br>删除为逻辑删除，数据保留可恢复。`,
      '批量删除',
      { confirmButtonText: '批量删除', cancelButtonText: '取消', type: 'warning', dangerouslyUseHTMLString: true }
    )
  } catch { return }
  try {
    for (const id of selectedIds.value) {
      await removeRow(id, 'true')
    }
    ElMessage.success('已逻辑删除，数据保留可恢复')
    selectedIds.value = []
    load()
  } catch (err) {
    ElMessage.error(err.message || '删除失败')
    load()
  }
}

// ---- 新增 / 编辑 ----

function openCreate() {
  previewMode.value = false
  editing.value = null
  form.name = ''
  form.description = ''
  form.parentId = null
  form.kpLevel = 1
  form.kpIds = []
  form.videoId = null
  form.stages = []
  form.stagePick = null
  form.subjectId = null
  form.routeSubjectId = null
  form.domainSubjectId = null
  form.domainStageId = null
  form.kpSubjectId = null
  editVisible.value = true
}

function openEdit(row) {
  previewMode.value = false
  fillForm(row)
}

/** 预览：复用编辑弹框只读展示（数据填充与编辑共用） */
function openPreview(row) {
  previewMode.value = true
  fillForm(row)
}

function fillForm(row) {
  editing.value = row
  form.name = nameOf(row)
  form.description = row.description || ''
  form.kpLevel = row.kp_level || 1
  form.kpIds = []
  form.videoId = row.video_id || null
  // 阶段编排按详情接口返回的 id 组装（不做名字反查，防止改名后丢阶段）
  form.stages = (row.stageRefs || []).map((s, i) => ({
    stage_id: s.id,
    sort_order: i + 1,
  }))
  form.stagePick = null
  form.routeSubjectId = null
  form.kpSubjectId = null
  form.domainSubjectId = null
  form.domainStageId = null
  // 归属按 tab 定向取本级字段（接口 join 会带回上级名，不能用 || 链）
  if (activeTab.value === 'stage') form.parentId = row.subject_id ?? null
  else if (activeTab.value === 'course') form.parentId = row.stage_id ?? null
  else if (activeTab.value === 'knowledge') form.parentId = row.kp_level === 2 ? row.parent_id : null
  else form.parentId = null
  // 课程编辑：由阶段反查学科预选，级联可用
  form.subjectId = activeTab.value === 'course' && row.stage_id
    ? stageOptions.value.find((s) => String(s.id) === String(row.stage_id))?.subject_id || null
    : null
  // 知识域编辑回显：学科 + 按同名约定反查所属阶段（契约 B-B1-16 归属不可改，只回显；比对忽略空白）
  if (activeTab.value === 'knowledge' && row.kp_level === 1) {
    form.domainSubjectId = row.subject_id ?? null
    const st = stageOptions.value.find(
      (s) => String(s.subject_id) === String(row.subject_id) && sameName(s.stage_name, row.kp_name)
    )
    form.domainStageId = st?.id ?? null
  }
  // 最小标签编辑回显：学科（所属知识域经 form.parentId 回显）
  if (activeTab.value === 'knowledge' && row.kp_level === 2) {
    form.kpSubjectId = row.subject_id ?? null
  }
  if (activeTab.value === 'course') loadCourseKpIds(row.id)
  editVisible.value = true
}

/** 课程：换学科 → 清空阶段与已选知识点标签 */
function onCourseSubjectChange() {
  form.parentId = null
  form.kpIds = []
}

/** 知识域：换学科 → 清空阶段与名称 */
function onDomainSubjectChange() {
  form.domainStageId = null
  form.name = ''
}

/** 知识域：所选阶段名即知识域名 */
function onDomainStageChange() {
  const st = stageOptions.value.find((s) => String(s.id) === String(form.domainStageId))
  form.name = st?.stage_name || ''
}

/** 切层级：清掉另一层级的专属选择 */
function onKpLevelChange() {
  form.domainSubjectId = null
  form.domainStageId = null
  form.kpSubjectId = null
  form.parentId = null
  form.name = ''
}

async function loadCourseKpIds(id) {
  try {
    const { getCourse } = await import('@/api/admin/content')
    const detail = await getCourse(id)
    form.kpIds = (detail.knowledge_points || []).map((k) => k.id)
  } catch { form.kpIds = [] }
  // 已选标签加载后再刷一次池，保证跨域/历史标签以 extras 形式回显
  loadCourseKpPool()
}

/** 课程知识点池：该阶段同名知识域（已发布）下的已发布最小标签；历史跨域已选标签追加展示防丢失 */
async function loadCourseKpPool() {
  courseKpPool.value = []
  if (activeTab.value !== 'course' || !form.parentId) return
  try {
    // 零缓存：阶段选项每次进函数都取后端最新数据
    stageOptions.value = (await listStages({ pageSize: 100 })).list || []
    const stage = stageOptions.value.find((s) => String(s.id) === String(form.parentId))
    if (!stage?.subject_id) return
    const d = await listKnowledgePoints({ subject_id: stage.subject_id, pageSize: 100 })
    const all = d.list || []
    // 同名知识域须已发布（比对忽略空白）；域不存在/已下线/已删除 → 池为空（前端提示「目前阶段课程暂无知识点」）
    const domain = all.find((k) => Number(k.kp_level) === 1
      && sameName(k.kp_name, stage.stage_name) && k.status === 2)
    const pool = domain
      ? all.filter((k) => Number(k.kp_level) === 2
        && String(k.parent_id) === String(domain.id) && k.status === 2)
      : []
    // 编辑回显：已选但不在池中的标签（跨域/已下线的历史数据）追加展示，提交不丢
    const extras = all.filter((k) => form.kpIds.includes(k.id) && !pool.some((p) => p.id === k.id))
    courseKpPool.value = [...pool, ...extras]
  } catch {
    courseKpPool.value = []
  }
}

function resetForm() {
  editing.value = null
  previewMode.value = false
  formRef.value?.clearValidate()
}

function toggleKp(id) {
  const i = form.kpIds.indexOf(id)
  if (i >= 0) form.kpIds.splice(i, 1)
  else form.kpIds.push(id)
}

function addStage() {
  if (!form.stagePick) {
    ElMessage.warning('请先选择要加入的阶段')
    return
  }
  form.stages.push({ stage_id: form.stagePick, sort_order: form.stages.length + 1 })
  form.stagePick = null
  ElMessage.success('已加入阶段')
}

function moveStage(i, dir) {
  const arr = form.stages
  const j = i + dir
  if (j < 0 || j >= arr.length) return
  ;[arr[i], arr[j]] = [arr[j], arr[i]]
}

async function onSubmit() {
  // EP 按 tab 校验条件字段（validateField=字段级；路线编排列表为自定义组件，保留原生检查）
  const valid = await formRef.value?.validateField(tabFields()).catch(() => false)
  if (!valid) return // EP form-item 红字反馈
  if (activeTab.value === 'route' && !form.stages.length) {
    ElMessage.error('请至少加入一个阶段')
    return
  }
  saving.value = true
  try {
    const payload = buildPayload()
    if (editing.value) {
      await updateRow(editing.value.id, payload)
      ElMessage.success(editing.value.status === 2
        ? '保存成功，已发布内容修改即生效' : '保存成功')
    } else {
      const created = await createRow(payload)
      ElMessage.success(activeTab.value === 'route'
        ? '编排已保存' : `已新增（草稿）：${form.name.trim()}`)
      // 路线新增后立即发布可走行内按钮；课程新增后回填知识点（create 已带）
      if (created?.id && activeTab.value === 'course' && form.kpIds.length) {
        await updateCourse(created.id, { knowledge_point_ids: form.kpIds })
      }
    }
    editVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function buildPayload() {
  const name = form.name.trim()
  switch (activeTab.value) {
    case 'subject':
      return editing.value ? { subject_name: name, description: form.description || null }
        : { subject_name: name, description: form.description || null }
    case 'stage':
      return editing.value ? { stage_name: name, description: form.description || null }
        : { subject_id: form.parentId, stage_name: name, description: form.description || null }
    case 'course': {
      const base = {
        course_name: name, stage_id: form.parentId, description: form.description || null,
        video_id: form.videoId, knowledge_point_ids: form.kpIds,
      }
      return editing.value ? base : { ...base }
    }
    case 'knowledge': {
      if (editing.value) {
        return { kp_name: name, description: form.description || null }
      }
      // 知识域（一级）：学科取自所选阶段，名称=阶段名（契约 B-B1-15 parent_id=0）
      if (form.kpLevel === 1 && form.domainStageId) {
        const st = stageOptions.value.find((s) => String(s.id) === String(form.domainStageId))
        return {
          subject_id: st?.subject_id, parent_id: 0,
          kp_name: st?.stage_name || name, kp_level: 1, description: form.description || null,
        }
      }
      return {
        subject_id: subjectOfKnowledge(), parent_id: form.kpLevel === 1 ? 0 : form.parentId,
        kp_name: name, kp_level: form.kpLevel, description: form.description || null,
      }
    }
    case 'route':
      return editing.value
        ? { route_name: name, description: form.description || null, stages: reseq(form.stages) }
        : { route_name: name, description: form.description || null, stages: reseq(form.stages) }
  }
}

function subjectOfKnowledge() {
  // 最小标签学科以所选知识域为准（级联先选的学科与父级同学科）
  if (form.kpLevel === 2 && form.parentId) {
    const parent = knowledgeOptions.value.find((k) => k.id === form.parentId)
    if (parent) return parent.subject_id
  }
  if (form.kpSubjectId) return form.kpSubjectId
  return subjectOptions.value[0]?.id
}

function reseq(stages) {
  return stages.map((s, i) => ({ stage_id: s.stage_id, sort_order: i + 1 }))
}

function createRow(payload) {
  const m = { subject: createSubject, stage: createStage, course: createCourse, knowledge: createKnowledgePoint, route: createRoute }
  return m[activeTab.value](payload)
}

function updateRow(id, payload) {
  const m = { subject: updateSubject, stage: updateStage, course: updateCourse, knowledge: updateKnowledgePoint, route: updateRoute }
  return m[activeTab.value](id, payload)
}

watch(activeTab, () => { /* switchTab 已处理 */ })

// 课程弹窗：所选阶段变化 → 按该阶段学科重载知识点标签池（内部已按 course tab 守卫）
watch(() => form.parentId, () => { loadCourseKpPool() })

onMounted(() => {
  // 选项与列表统一由 load() 实时拉取（零缓存规定 2026-12-26），此处不再单独请求
  load()
})
</script>

<style scoped>
/* 结构与配色对齐原型 content.html（styles/page.css 令牌） */
.tabs {
  display: flex;
  gap: 4px;
  border-bottom: 2px solid var(--line);
  margin-bottom: 18px;
}
.tab-btn {
  padding: 10px 18px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-soft, #6b7a8d);
  border-radius: 8px 8px 0 0;
  position: relative;
  top: 2px;
  border: 1.5px solid transparent;
  border-bottom: none;
  background: none;
  user-select: none;
}
.tab-btn:hover {
  color: var(--ink, #12283f);
  background: var(--cyan-tint, rgba(15, 143, 168, 0.1));
}
.tab-btn.on {
  color: var(--ink, #12283f);
  background: var(--paper-2, #fffdf8);
  border-color: var(--line, #dcd5c2);
  border-bottom: 2px solid var(--paper-2, #fffdf8);
}
.tab-btn.on::after {
  content: "";
  position: absolute;
  top: -2px;
  left: 12px;
  right: 12px;
  height: 3px;
  background: var(--amber, #e39b2d);
  border-radius: 2px;
}
/* 搜索框对齐原型 .kw 宽度 */
.filter-bar .input {
  width: 220px;
}
/* 阶段下拉禁用态（未选学科）专用光标，只作用于此下拉 */
.stage-select:disabled {
  cursor: not-allowed;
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
.stage-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: #12283f;
  color: #fff;
  border-radius: 999px;
  font-size: 12px;
  padding: 2px 9px 2px 3px;
  margin-right: 5px;
}
.stage-chip i {
  display: inline-flex;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #0f8fa8;
  font-style: normal;
  font-size: 10px;
  align-items: center;
  justify-content: center;
}
.tree-child {
  padding-left: 22px;
  position: relative;
}
.tree-child::before {
  content: '';
  position: absolute;
  left: 8px;
  top: -8px;
  bottom: 50%;
  width: 1px;
  border-left: 1px dashed #b9b19a;
}
.sort-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 10px;
  border: 1px solid #dcd5c2;
  border-radius: 8px;
  margin-bottom: 6px;
  background: #fffdf8;
  font-size: 13px;
}
.sort-no {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #0f8fa8;
  color: #fff;
  font-size: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.kp-pool {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.kp-tag {
  border: 1px solid #0f8fa8;
  background: rgba(15, 143, 168, 0.1);
  color: #0b6e83;
  border-radius: 999px;
  font-size: 12px;
  padding: 4px 12px;
  cursor: pointer;
}
.kp-tag.on {
  background: #0f8fa8;
  color: #fff;
}
/* 预览只读态：知识点标签不可点 */
.kp-tag:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
</style>
