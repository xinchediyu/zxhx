/* ============================================================
   智学航线 SkillRoute AI — 原型图模拟数据
   路线 / 课程 / 题目（四题型）/ 错题 / 面试记录 / 推荐
   ============================================================ */

const MOCK = {
  /* ---------- 学习路线 ---------- */
  routes: [
    {
      id: 'r1', name: 'Agent 开发', desc: '从 LLM 基础到智能体工程：RAG、工具调用、工作流编排、记忆与评测，跑通完整 Agent 应用。',
      cover: '🧭', students: 328, stages: [
        { name: '基础奠基', courses: [
          { id: 'c11', title: '大模型基础与提示词工程', cover: 'c11.svg', dur: 2340, bv: 'BV1xx411c7mD', kps: ['LLM 基础', '提示词工程'], done: true },
          { id: 'c12', title: 'Embedding 与向量数据库', cover: 'c12.svg', dur: 1980, bv: 'BV1xx411c7mD', kps: ['向量检索', 'Embedding'], done: true },
          { id: 'c13', title: 'RAG 检索增强实战', cover: 'c13.svg', dur: 2760, bv: 'BV1xx411c7mD', kps: ['RAG', '向量检索'], done: false }
        ]},
        { name: '核心能力', courses: [
          { id: 'c21', title: 'Function Calling 与工具调用', cover: 'c21.svg', dur: 1860, bv: 'BV1xx411c7mD', kps: ['工具调用'], done: false },
          { id: 'c22', title: 'Agent 记忆与上下文管理', cover: 'c22.svg', dur: 2100, bv: 'BV1xx411c7mD', kps: ['记忆', '上下文'], done: false },
          { id: 'c23', title: '多智能体协作模式', cover: 'c23.svg', dur: 2520, bv: 'BV1xx411c7mD', kps: ['多智能体'], done: false }
        ]},
        { name: '工程落地', courses: [
          { id: 'c31', title: '工作流编排与可观测性', cover: 'c31.svg', dur: 2280, bv: 'BV1xx411c7mD', kps: ['工作流编排', '可观测性'], done: false },
          { id: 'c32', title: '模型评测与安全防护', cover: 'c32.svg', dur: 1920, bv: 'BV1xx411c7mD', kps: ['模型评测', '安全防护'], done: false }
        ]}
      ]
    },
    {
      id: 'r2', name: 'AI 全栈开发', desc: '前后端 + AI 能力一体化：Web 基础、API 设计、大模型接入、全栈项目实战。',
      cover: '🌐', students: 256, stages: [
        { name: '前端基础', courses: [
          { id: 'c41', title: 'HTML/CSS/JS 核心', cover: 'c41.svg', dur: 3120, bv: 'BV1xx411c7mD', kps: ['前端基础'], done: true },
          { id: 'c42', title: '现代前端框架入门', cover: 'c42.svg', dur: 2640, bv: 'BV1xx411c7mD', kps: ['前端基础'], done: false }
        ]},
        { name: '后端与 AI', courses: [
          { id: 'c51', title: 'RESTful API 与鉴权', cover: 'c51.svg', dur: 2040, bv: 'BV1xx411c7mD', kps: ['API 设计', 'JWT'], done: false },
          { id: 'c52', title: '大模型 API 接入实战', cover: 'c52.svg', dur: 1740, bv: 'BV1xx411c7mD', kps: ['LLM 基础'], done: false }
        ]}
      ]
    },
    {
      id: 'r3', name: 'Java 开发', desc: 'Java 语法、集合、并发、Spring 生态与面试高频题精讲。',
      cover: '☕', students: 189, stages: [
        { name: '语言核心', courses: [
          { id: 'c61', title: 'Java 语法与面向对象', cover: 'c61.svg', dur: 2880, bv: 'BV1xx411c7mD', kps: ['Java 基础'], done: false },
          { id: 'c62', title: '集合框架精讲', cover: 'c62.svg', dur: 2460, bv: 'BV1xx411c7mD', kps: ['集合', 'Java 基础'], done: false }
        ]},
        { name: '进阶', courses: [
          { id: 'c71', title: '并发编程实战', cover: 'c71.svg', dur: 2940, bv: 'BV1xx411c7mD', kps: ['并发'], done: false },
          { id: 'c72', title: 'Spring Boot 实战', cover: 'c72.svg', dur: 3060, bv: 'BV1xx411c7mD', kps: ['Spring'], done: false }
        ]}
      ]
    }
  ],

  /* ---------- 刷题题目（四题型） ---------- */
  questions: [
    {
      id: 'q1', type: 'judge', typeText: '判断题', difficulty: '简单', kp: 'LLM 基础', score: 10,
      stem: '大语言模型的温度（temperature）参数越高，输出的随机性越强。',
      answer: true, answerText: '对',
      explain: '温度参数控制采样分布的平滑程度：温度越高分布越平，输出越发散、随机性越强；温度趋近 0 时输出趋于贪心确定。'
    },
    {
      id: 'q2', type: 'single', typeText: '单选题', difficulty: '简单', kp: 'RAG', score: 10,
      stem: '在 RAG 系统中，"检索增强生成"里检索环节最常依赖的技术是？',
      options: ['向量相似度检索', 'SQL 全表扫描', '正则表达式匹配', '深度优先搜索'],
      answer: 0,
      explain: 'RAG 通常将文档切块并向量化存入向量数据库，查询时通过向量相似度（如余弦相似度）召回最相关的片段作为上下文。'
    },
    {
      id: 'q3', type: 'multi', typeText: '多选题', difficulty: '中等', kp: '工具调用', score: 10,
      stem: '以下哪些属于 Agent 工具调用（Function Calling）的必要环节？',
      options: ['工具 Schema 定义', '模型决策调用哪个工具', '工具执行结果回传', '向量数据库持久化', '调用参数合法性校验'],
      answer: [0, 1, 2, 4],
      explain: 'Function Calling 链路包含：定义工具 Schema → 模型决策并输出调用参数 → 参数校验 → 执行 → 结果回传。向量数据库持久化不是必要环节。'
    },
    {
      id: 'q4', type: 'short', typeText: '简答题', difficulty: '中等', kp: 'RAG', score: 10,
      stem: '请简述 RAG 系统中"文档切块（Chunking）"需要考虑的关键因素，并说明切块过大或过小分别会带来什么问题。',
      refAnswer: '关键因素：① 切块大小与重叠（overlap）；② 语义完整性（按段落/标题切分）；③ 元数据保留；④ 切块粒度与检索场景匹配。切块过大：单块包含多个主题，向量表示被稀释，检索精度下降、上下文浪费；切块过小：语义被割裂，召回片段缺乏完整上下文，模型难以准确作答，且块数增多增加检索开销。',
      points: ['切块大小与重叠', '语义完整性', '过大导致向量稀释/精度下降', '过小导致语义割裂/上下文不足'],
      explain: '切块是 RAG 质量的隐形地基，需要在"语义完整"与"检索精度"之间权衡，通常配合 overlap 保留跨块语义。'
    },
    {
      id: 'q5', type: 'judge', typeText: '判断题', difficulty: '简单', kp: '提示词工程', score: 10,
      stem: '在提示词中给出少样本示例（Few-shot）有助于稳定模型的输出格式。',
      answer: true, answerText: '对',
      explain: 'Few-shot 示例能隐式定义输出格式与推理模式，显著提升格式稳定性，是提示词工程的常用手段。'
    },
    {
      id: 'q6', type: 'single', typeText: '单选题', difficulty: '中等', kp: '记忆', score: 10,
      stem: 'Agent 的"长期记忆"与"会话上下文"最主要的区别是？',
      options: ['长期记忆跨会话持久保存，会话上下文仅在单次会话内有效', '长期记忆只能存文本', '会话上下文永久保存在向量库', '两者没有任何区别'],
      answer: 0,
      explain: '会话上下文（context）随会话生命周期存在；长期记忆（long-term memory）持久化存储，跨会话可检索复用，常结合向量检索与摘要压缩。'
    },
    {
      id: 'q7', type: 'multi', typeText: '多选题', difficulty: '中等', kp: '可观测性', score: 10,
      stem: 'AI 调用日志通常应记录哪些信息以支撑质量分析？',
      options: ['功能点标识', '耗时', '成功/失败状态', '重试次数', '用户家庭住址'],
      answer: [0, 1, 2, 3],
      explain: 'AI 调用日志记录功能点、耗时、成败、重试次数等，支撑成功率/平均耗时/重试率分析；敏感隐私信息（如家庭住址）不应记录。'
    },
    {
      id: 'q8', type: 'short', typeText: '简答题', difficulty: '困难', kp: '工作流编排', score: 10,
      stem: '请说明在 AI 面试应用中，"提问 → 作答 → 追问 → 评分 → 报告"工作流编排时，如何保证某一步失败后整体流程可控？',
      refAnswer: '① 每步设置失败重试（如自动重试 1 次）与超时；② 状态持久化（会话进度、问答历史落库），失败后可断点恢复；③ 失败分支有兜底（报错提示 + 手动重发/重试入口）；④ 关键节点幂等防重；⑤ 全链路日志记录便于定位。',
      points: ['失败重试与超时', '状态持久化/断点恢复', '失败分支兜底', '幂等防重', '链路日志'],
      explain: '工作流可控的核心是"状态可恢复 + 失败可兜底 + 操作可幂等"，与面试断线恢复、AI 失败重试的需求口径一致。'
    },
    {
      id: 'q9', type: 'single', typeText: '单选题', difficulty: '简单', kp: '向量检索', score: 10,
      stem: '衡量两个向量相似度最常用的指标是？',
      options: ['余弦相似度', '曼哈顿街区数', '汉明码距', '皮尔逊卡方'],
      answer: 0,
      explain: 'Embedding 检索中最常用余弦相似度衡量语义方向的一致性。'
    },
    {
      id: 'q10', type: 'short', typeText: '简答题', difficulty: '中等', kp: '安全防护', score: 10,
      stem: '什么是提示词注入（Prompt Injection）？系统应如何防护？',
      refAnswer: '提示词注入指攻击者通过输入诱导模型忽略系统指令、执行恶意操作。防护：① 输入检测与过滤（注入模式/敏感内容识别）；② 指令与数据分层隔离；③ 敏感操作需二次确认/白名单；④ 检测到注入拒绝执行并记录 AI 调用日志；⑤ 输出侧校验与审计。',
      points: ['注入定义', '输入检测过滤', '指令数据隔离', '拒绝执行并留日志', '输出校验审计'],
      explain: '防护遵循"检测 → 拒绝 → 留痕"闭环，与需求文档第 6 章安全防护口径一致。'
    }
  ],

  /* ---------- 错题本 ---------- */
  wrongBook: [
    { id: 'w1', qid: 'q4', stem: 'RAG 文档切块的关键因素与影响', kp: 'RAG', wrongCount: 3, status: '薄弱', corrected: 1, lastWrong: '11-26', reason: '简答未答出切块过大/过小带来的影响，要点覆盖不足', redoCount: 2 },
    { id: 'w2', qid: 'q8', stem: 'AI 面试工作流失败可控性设计', kp: '工作流编排', wrongCount: 2, status: '薄弱', corrected: 2, lastWrong: '11-25', reason: '只答出失败重试与超时，遗漏状态持久化与幂等防重要点', redoCount: 1 },
    { id: 'w3', qid: 'q3', stem: 'Function Calling 必要环节（多选）', kp: '工具调用', wrongCount: 1, status: '已掌握', corrected: 3, lastWrong: '11-22', reason: '多选题错选「向量数据库持久化」，错选零分判错', redoCount: 0 },
    { id: 'w4', qid: 'q10', stem: '提示词注入与防护', kp: '安全防护', wrongCount: 4, status: '薄弱', corrected: 0, lastWrong: '11-27', reason: '简答只写出注入定义，缺少检测过滤与指令数据隔离等防护要点', redoCount: 2 }
  ],

  /* ---------- 近期面试 ---------- */
  interviews: [
    { id: 'i1', date: '2026-11-26 20:15', direction: 'Agent 开发', difficulty: '中等', count: 10, duration: '32 分钟', score: 82, level: '良好' },
    { id: 'i2', date: '2026-11-23 19:40', direction: 'Agent 开发', difficulty: '中等', count: 5, duration: '18 分钟', score: 71, level: '良好' },
    { id: 'i3', date: '2026-11-20 21:02', direction: 'Java 开发', difficulty: '简单', count: 5, duration: '15 分钟', score: 65, level: '合格' }
  ],

  /* ---------- 首页轻推荐（规则） ---------- */
  lightRecs: [
    { reason: '因为你「RAG」知识点薄弱', title: 'RAG 检索增强实战', type: '课程', to: 'course-detail.html' },
    { reason: '因为你「安全防护」错题较多', title: '提示词注入专项练习 ×5', type: '练习', to: 'quiz-setup.html' },
    { reason: '你的「工具调用」已接近掌握', title: 'Function Calling 与工具调用', type: '课程', to: 'course-detail.html' }
  ],

  /* ---------- 面试报告（模拟） ---------- */
  report: {
    score: 82, level: '良好', duration: '32 分钟', answered: 9, total: 10,
    lastScore: 71, lastMeta: '11-23 · 5 题 · 中等', trend: 'up',
    dims: [
      { name: '知识深度', score: 86 },
      { name: '逻辑表达', score: 80 },
      { name: '实战经验', score: 74 },
      { name: '岗位匹配', score: 88 }
    ],
    strengths: ['RAG 与向量检索原理掌握扎实，能结合场景讲清权衡', '回答结构清晰，先结论后展开', '对 Agent 工具调用链路理解完整'],
    weaknesses: [
      { problem: '工作流容错设计只提到重试，缺少状态持久化视角', advice: '补充"断点恢复 + 幂等防重"的工程化表述' },
      { problem: '并发与性能优化的经验描述较泛', advice: '准备一个具体的性能瓶颈定位与优化案例' }
    ],
    holes: ['向量索引选型（HNSW / IVF）', '多智能体通信协议', '模型评测指标设计'],
    recs: [
      { reason: '基于你的知识漏洞「向量索引选型」', title: 'Embedding 与向量数据库', type: '课程' },
      { reason: '基于 JD 中"多智能体协作"要求与你的短板', title: '多智能体协作模式', type: '课程' },
      { reason: '基于本次面试错题知识点「工作流编排」', title: '工作流编排专项练习 ×5', type: '练习' }
    ]
  }
};

/* 题型工具 */
function questionTypeLabel(t) {
  return { judge: '判断题', single: '单选题', multi: '多选题', short: '简答题' }[t] || t;
}

/* 兼容：common.js 的 WrongStore 以 window.MOCK 读取种子数据，
   而 const 声明不会挂载到 window，此处补挂载保证首次播种成功。 */
if (typeof window !== 'undefined') window.MOCK = MOCK;

/* ============================================================
   错题本共享存储归一（WrongStore 对接）
   WrongStore.add/hit/miss 以 id === qid 查找条目，而种子数据
   id 为 w1/w2…，此处统一改为 qid 主键、合并同题重复条目，
   并从题库补齐题干 / 知识点等展示字段，保证跨页联动一致。
   ============================================================ */
function srNormalizeWrongStore() {
  if (typeof WrongStore === 'undefined' || !WrongStore || typeof WrongStore.list !== 'function') return;
  let list;
  try { list = WrongStore.list(); } catch (e) { return; }
  /* 兜底：历史空数组（播种失败）时按种子重新播种 */
  if ((!list || !list.length) && MOCK.wrongBook && MOCK.wrongBook.length) {
    try {
      localStorage.setItem(WrongStore.KEY, JSON.stringify(JSON.parse(JSON.stringify(MOCK.wrongBook))));
      list = WrongStore.list();
    } catch (e) { return; }
  }
  if (!Array.isArray(list) || !list.length) return;
  const qmap = {};
  (MOCK.questions || []).forEach(q => { qmap[q.id] = q; });
  const byQid = {};
  const out = [];
  list.forEach(it => {
    const qid = it.qid || (qmap[it.id] ? it.id : null);
    if (!qid || !qmap[qid]) { out.push(it); return; }
    const q = qmap[qid];
    const ev = Object.assign({}, it, { id: qid, qid: qid });
    if (!ev.stem) ev.stem = ev.title || q.stem;
    if (!ev.kp) ev.kp = (Array.isArray(ev.kps) && ev.kps[0]) || q.kp;
    const prev = byQid[qid];
    if (!prev) {
      byQid[qid] = ev;
      out.push(ev);
      return;
    }
    /* 同题合并：次数累加，较新一条的事件字段覆盖旧值 */
    prev.wrongCount = (prev.wrongCount || 0) + (ev.wrongCount || 0);
    prev.redoCount = (prev.redoCount || 0) + (ev.redoCount || 0);
    prev.status = ev.status || prev.status;
    prev.corrected = ev.corrected != null ? ev.corrected : prev.corrected;
    prev.reason = ev.reason || prev.reason;
    if (ev.lastAt) prev.lastAt = ev.lastAt;
    if (ev.lastWrong) prev.lastWrong = ev.lastWrong;
    else if (ev.lastAt) delete prev.lastWrong;
    if (!prev.stem) prev.stem = ev.stem;
    if (!prev.kp) prev.kp = ev.kp;
  });
  try {
    if (JSON.stringify(out) !== JSON.stringify(list)) {
      localStorage.setItem(WrongStore.KEY, JSON.stringify(out));
    }
  } catch (e) { /* 存储异常忽略，不影响页面 */ }
}
srNormalizeWrongStore();
