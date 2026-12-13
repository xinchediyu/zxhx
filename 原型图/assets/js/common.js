/* ============================================================
   智学航线 SkillRoute AI — 原型图公共交互脚本
   Toast / 二次确认弹窗 / 模拟登录态 / 顶部导航 / Tab / 演示面板
   ============================================================ */

/* ---------- 工具 ---------- */
function qs(sel, root) { return (root || document).querySelector(sel); }
function qsa(sel, root) { return Array.from((root || document).querySelectorAll(sel)); }

function fmtDuration(sec) {
  sec = Math.max(0, Math.round(sec));
  const h = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), s = sec % 60;
  const mm = String(m).padStart(2, '0'), ss = String(s).padStart(2, '0');
  return h > 0 ? `${h}:${mm}:${ss}` : `${mm}:${ss}`;
}

/* ---------- Toast（三级：success / warning / error） ---------- */
const Toast = {
  _box: null,
  _getBox() {
    if (!this._box) {
      this._box = document.createElement('div');
      this._box.id = 'toast-box';
      document.body.appendChild(this._box);
    }
    return this._box;
  },
  show(msg, type = 'success', duration = 2600) {
    const icons = { success: '✓', warning: '⚠', error: '✕', info: 'ℹ' };
    const t = document.createElement('div');
    t.className = `toast ${type}`;
    t.innerHTML = `<span>${icons[type] || icons.info}</span><span>${msg}</span>`;
    this._getBox().appendChild(t);
    setTimeout(() => {
      t.classList.add('leaving');
      setTimeout(() => t.remove(), 260);
    }, duration);
  },
  success(msg) { this.show(msg, 'success'); },
  warning(msg) { this.show(msg, 'warning'); },
  error(msg) { this.show(msg, 'error'); },
  info(msg) { this.show(msg, 'info'); }
};

/* ---------- 二次确认弹窗 ---------- */
const Confirm = {
  open({ title = '确认操作', body = '', okText = '确定', cancelText = '取消', danger = false, onOk = null, onCancel = null }) {
    const overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    overlay.innerHTML = `
      <div class="modal">
        <div class="modal-head"><div class="modal-title">${title}</div></div>
        <div class="modal-body">${body}</div>
        <div class="modal-foot">
          <button class="btn btn-ghost" data-act="cancel">${cancelText}</button>
          <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" data-act="ok">${okText}</button>
        </div>
      </div>`;
    document.body.appendChild(overlay);
    const close = () => overlay.remove();
    overlay.addEventListener('click', (e) => {
      if (e.target === overlay) { close(); onCancel && onCancel(); }
    });
    qs('[data-act="cancel"]', overlay).addEventListener('click', () => { close(); onCancel && onCancel(); });
    qs('[data-act="ok"]', overlay).addEventListener('click', () => { close(); onOk && onOk(); });
  }
};

/* ---------- 模拟登录态（原型用，localStorage 持久化） ---------- */
const Auth = {
  KEY: 'sr-auth',
  get() {
    try { return JSON.parse(localStorage.getItem(this.KEY)) || { logged: false, name: '' }; }
    catch (e) { return { logged: false, name: '' }; }
  },
  isLogged() { return this.get().logged; },
  login(name = '林航同学') {
    localStorage.setItem(this.KEY, JSON.stringify({ logged: true, name }));
    return true;
  },
  logout() {
    localStorage.setItem(this.KEY, JSON.stringify({ logged: false, name: '' }));
  }
};

/* ---------- 登录门禁：未登录跳登录页并携带回跳地址 ---------- */
function requireLogin() {
  if (Auth.isLogged()) return true;
  const here = location.pathname.split('/').pop() + location.search;
  location.href = 'login.html?redirect=' + encodeURIComponent(here);
  return false;
}

/* ---------- 加载态 helper（验收 P0-08） ---------- */
/* 按钮 loading：点击后转圈禁用 ms 毫秒再执行 fn（模拟请求耗时） */
function btnLoading(btn, fn, ms = 800) {
  if (!btn || btn.disabled) return;
  const old = btn.innerHTML;
  btn.disabled = true;
  btn.innerHTML = `<span class="btn-spinner"></span>${btn.dataset.loadingText || '处理中…'}`;
  setTimeout(() => {
    btn.disabled = false;
    btn.innerHTML = old;
    fn && fn();
  }, ms);
}

/* 列表骨架行：n 行 × (主文本 + 次文本 + 尾块) */
function skeletonRows(n = 4) {
  let html = '';
  for (let i = 0; i < n; i++) {
    html += `<div class="skeleton-row">
      <div class="skeleton-cell w25"></div>
      <div class="skeleton-cell w40"></div>
      <div class="skeleton-cell w15"></div>
    </div>`;
  }
  return `<div class="skeleton-list">${html}</div>`;
}

/* 列表失败态块：具体错误 + 重试按钮（验收 P0-08 收口） */
function listFailHtml() {
  return `<div class="list-fail">
    <span>⚠ 加载失败，请检查网络后重试</span>
    <button class="btn btn-ghost btn-sm" data-act="list-retry">重试</button>
  </div>`;
}

/* 列表延迟渲染：先显骨架 ms 毫秒再渲染真实数据（模拟首屏加载）
   opts.failFirst：演示面板「请求失败」开启且首载 → 先显示失败态，点「重试」后成功渲染（忽略开关）
   host 为 tbody 时自动包 <tr><td colspan=opts.cols||5>，兼容表格页接入 */
function withListLoading(host, renderFn, ms = 400, opts = {}) {
  if (!host) { renderFn && renderFn(); return; }
  const wrap = (html) => host.tagName === 'TBODY'
    ? `<tr><td colspan="${opts.cols || 5}">${html}</td></tr>`
    : html;
  if (opts.failFirst && DemoPanel.isLoadFail() && !opts._retried) {
    host.innerHTML = wrap(listFailHtml());
    const retry = qs('[data-act="list-retry"]', host);
    if (retry) retry.addEventListener('click', () => {
      btnLoading(retry, () => withListLoading(host, renderFn, ms, Object.assign({}, opts, { _retried: true })), 600);
    });
    return;
  }
  host.innerHTML = wrap(skeletonRows(4));
  setTimeout(() => { renderFn && renderFn(); }, ms);
}

/* ---------- 错题本共享存储（供各页面读写同一份错题数据） ---------- */
const WrongStore = {
  KEY: 'sr-wrongbook',
  _norm(it) {
    if (it.reason == null) it.reason = '—';
    if (it.redoCount == null) it.redoCount = 0;
    return it;
  },
  _read() {
    const raw = localStorage.getItem(this.KEY);
    if (raw === null) return null;
    try {
      const arr = JSON.parse(raw);
      return Array.isArray(arr) ? arr : [];
    } catch (e) { return []; }
  },
  _write(arr) { localStorage.setItem(this.KEY, JSON.stringify(arr)); },
  list() {
    let arr = this._read();
    if (arr === null) {
      arr = (window.MOCK && MOCK.wrongBook) ? JSON.parse(JSON.stringify(MOCK.wrongBook)) : [];
      arr.forEach(it => this._norm(it));
      this._write(arr);
      return arr;
    }
    arr.forEach(it => this._norm(it));
    return arr;
  },
  byId(qid) {
    return this.list().find(it => it.id === qid) || null;
  },
  add(qid, reason) {
    const arr = this.list();
    let it = arr.find(x => x.id === qid);
    if (it) {
      it.wrongCount = (it.wrongCount || 0) + 1;
      it.corrected = 0;
      it.status = '薄弱';
      it.reason = reason;
      it.lastAt = '今天';
    } else {
      it = { id: qid, title: '', kps: [], wrongCount: 1, corrected: 0, status: '薄弱', reason, redoCount: 0, lastAt: '今天' };
      arr.push(it);
    }
    this._write(arr);
    return it;
  },
  hit(qid) {
    const arr = this.list();
    const it = arr.find(x => x.id === qid);
    if (!it) return null;
    it.corrected = (it.corrected || 0) + 1;
    if (it.corrected >= 3) it.status = '已掌握';
    this._write(arr);
    return { corrected: it.corrected, status: it.status };
  },
  miss(qid, reason) {
    const arr = this.list();
    const it = arr.find(x => x.id === qid);
    if (!it) return null;
    it.wrongCount = (it.wrongCount || 0) + 1;
    it.corrected = 0;
    it.status = '薄弱';
    it.reason = reason;
    this._write(arr);
    return it;
  },
  bumpRedo(qid) {
    const arr = this.list();
    const it = arr.find(x => x.id === qid);
    if (!it) return null;
    it.redoCount = (it.redoCount || 0) + 1;
    this._write(arr);
    return it;
  },
  has(qid) {
    return this.list().some(it => it.id === qid);
  }
};

/* ---------- C 端顶部导航注入 ---------- */
const NAV_ITEMS = [
  { key: 'home', text: '首页', href: 'home.html' },
  { key: 'routes', text: '学习路线', href: 'routes.html' },
  { key: 'quiz', text: '刷题练习', href: 'quiz-setup.html', auth: true },
  { key: 'interview', text: 'AI 面试', href: 'interview-create.html', auth: true }
];

/* 用户下拉菜单项（href 与页面文件名对应，用于当前页高亮） */
const NAV_USER_MENU = [
  { href: 'profile.html', text: '个人中心' },
  { href: 'my-records.html', text: '我的记录' },
  { href: 'wrongbook.html', text: '我的错题' },
  { href: 'interview-records.html', text: '面试记录' }
];

function renderTopNav(activeKey) {
  const host = qs('#top-nav');
  if (!host) return;
  const auth = Auth.get();
  const links = NAV_ITEMS.filter(it => !it.auth || auth.logged).map(it =>
    `<a class="nav-link ${it.key === activeKey ? 'active' : ''}" href="${it.href}">${it.text}</a>`
  ).join('');
  /* 下拉菜单：按当前页面高亮对应项 */
  const curPage = location.pathname.split('/').pop();
  const menuLinks = NAV_USER_MENU.map(it =>
    `<a class="nav-menu-item ${it.href === curPage ? 'active' : ''}" href="${it.href}">${it.text}</a>`
  ).join('');
  /* 访客「登录」带 redirect 回原页（验收 T-24 / P0-01）；登录页自身不带参防自我回跳 */
  const loginHref = curPage === 'login.html'
    ? 'login.html'
    : 'login.html?redirect=' + encodeURIComponent(curPage + location.search);
  const right = auth.logged
    ? `<div class="nav-user">
         <a href="profile.html" class="flex-center gap-8 nav-user-trigger">
           <div class="avatar">${auth.name.slice(0, 1)}</div>
           <span class="nav-username">${auth.name}</span>
         </a>
         <div class="nav-user-menu">
           ${menuLinks}
           <div class="nav-menu-sep"></div>
           <button class="nav-menu-item" id="nav-logout" type="button">退出登录</button>
         </div>
       </div>`
    : `<div class="nav-user">
         <a class="btn btn-ghost btn-sm" href="${loginHref}">登录</a>
         <a class="btn btn-primary btn-sm" href="register.html">注册</a>
       </div>`;
  host.innerHTML = `
    <div class="nav">
      <div class="nav-inner">
        <a class="brand" href="home.html">
          ${COMPASS_MARK}
          <div>
            <div class="brand-name">智学航线</div>
            <div class="brand-sub">SkillRoute AI</div>
          </div>
        </a>
        <div class="nav-links">${links}</div>
        ${right}
      </div>
    </div>`;
  const logoutBtn = qs('#nav-logout');
  if (logoutBtn) {
    logoutBtn.addEventListener('click', () => {
      Confirm.open({
        title: '退出登录',
        body: '确定要退出当前账号吗？',
        okText: '退出',
        onOk() {
          Auth.logout();
          Toast.success('已退出登录');
          setTimeout(() => location.href = 'home.html', 400);
        }
      });
    });
  }
}

/* 罗盘 Logo（航点 + 十字准星） */
const COMPASS_MARK = `
<svg class="brand-mark" viewBox="0 0 40 40" fill="none">
  <circle cx="20" cy="20" r="17" stroke="#12283F" stroke-width="2.2"/>
  <circle cx="20" cy="20" r="9.5" stroke="#0F8FA8" stroke-width="1.6" stroke-dasharray="3 2.6"/>
  <path d="M20 6.5V12M20 28V33.5M6.5 20H12M28 20H33.5" stroke="#12283F" stroke-width="2" stroke-linecap="round"/>
  <path d="M20 13.5L23.2 20L20 26.5L16.8 20L20 13.5Z" fill="#E39B2D" stroke="#E39B2D" stroke-width="1" stroke-linejoin="round"/>
  <circle cx="20" cy="20" r="2.4" fill="#12283F"/>
</svg>`;

/* 空态罗盘插画 */
const COMPASS_EMPTY = `
<svg width="64" height="64" viewBox="0 0 64 64" fill="none">
  <circle cx="32" cy="32" r="26" stroke="#C3B99F" stroke-width="2.4"/>
  <circle cx="32" cy="32" r="16" stroke="#0F8FA8" stroke-width="1.6" stroke-dasharray="4 3"/>
  <path d="M32 10V18M32 46V54M10 32H18M46 32H54" stroke="#C3B99F" stroke-width="2.4" stroke-linecap="round"/>
  <path d="M32 22L37 32L32 42L27 32L32 22Z" fill="#E39B2D" opacity="0.85"/>
</svg>`;

function renderEmpty(host, title, desc, actionHtml = '') {
  if (!host) return;
  host.innerHTML = `
    <div class="empty">
      ${COMPASS_EMPTY}
      <div class="empty-title">${title}</div>
      <div style="font-size:12.5px">${desc}</div>
      ${actionHtml}
    </div>`;
}

/* ---------- Tab 切换 ---------- */
function initTabs(container) {
  const root = container || document;
  qsa('.tabs', root).forEach(tabsEl => {
    const scope = tabsEl.parentElement;
    tabsEl.addEventListener('click', (e) => {
      const tab = e.target.closest('.tab');
      if (!tab) return;
      qsa('.tab', tabsEl).forEach(t => t.classList.remove('active'));
      tab.classList.add('active');
      const key = tab.dataset.tab;
      qsa('.tab-pane', scope).forEach(p => p.classList.toggle('active', p.dataset.pane === key));
    });
  });
}

/* ---------- 演示控制面板（原型专用） ---------- */
const DemoPanel = {
  KEY: 'sr-demo',
  get() {
    try { return JSON.parse(localStorage.getItem(this.KEY)) || { empty: false }; }
    catch (e) { return { empty: false }; }
  },
  set(patch) {
    const s = Object.assign(this.get(), patch);
    localStorage.setItem(this.KEY, JSON.stringify(s));
    return s;
  },
  isEmpty() { return this.get().empty; },
  /* 判分/统批异常演示开关（验收 P0-08：失败 → 自动重试 → 手动重试链路） */
  isFailScore() { return !!this.get().failScore; },
  /* 请求失败演示开关（验收 P0-08 收口：列表加载 / 创建 / 注册 / 组卷等失败 → 重试链路） */
  isLoadFail() { return !!this.get().loadFail; },
  init() {
    const fab = document.createElement('button');
    fab.className = 'demo-fab';
    fab.innerHTML = `⚙ 原型演示`;
    const panel = document.createElement('div');
    panel.className = 'demo-panel';
    panel.innerHTML = `
      <h4>原型演示控制台</h4>
      <div class="muted" style="font-size:11.5px;margin-bottom:10px">仅原型生效，用于切换状态查看不同效果</div>
      <div class="demo-row">
        <span>访客 / 登录态</span>
        <label class="switch">
          <input type="checkbox" id="demo-auth" ${Auth.isLogged() ? 'checked' : ''}>
          <span class="track"></span>
        </label>
      </div>
      <div class="demo-row">
        <span>空数据态</span>
        <label class="switch">
          <input type="checkbox" id="demo-empty" ${this.isEmpty() ? 'checked' : ''}>
          <span class="track"></span>
        </label>
      </div>
      <div class="demo-row">
        <span>判分异常（P0-08 演示）</span>
        <label class="switch">
          <input type="checkbox" id="demo-fail" ${this.isFailScore() ? 'checked' : ''}>
          <span class="track"></span>
        </label>
      </div>
      <div class="demo-row">
        <span>请求失败（P0-08 演示）</span>
        <label class="switch">
          <input type="checkbox" id="demo-loadfail" ${this.isLoadFail() ? 'checked' : ''}>
          <span class="track"></span>
        </label>
      </div>
      <div class="demo-row">
        <span>新手引导（P1）</span>
        <button class="btn btn-ghost btn-sm" id="demo-guide">重播</button>
      </div>
      <div class="demo-row">
        <span>清除断点进度</span>
        <button class="btn btn-ghost btn-sm" id="demo-clear">清除</button>
      </div>`;
    document.body.appendChild(fab);
    document.body.appendChild(panel);
    fab.addEventListener('click', () => panel.classList.toggle('open'));
    qs('#demo-auth', panel).addEventListener('change', (e) => {
      if (e.target.checked) Auth.login(); else Auth.logout();
      window.SRRefresh ? window.SRRefresh() : location.reload();
    });
    qs('#demo-empty', panel).addEventListener('change', (e) => {
      this.set({ empty: e.target.checked });
      window.SRRefresh ? window.SRRefresh() : location.reload();
    });
    qs('#demo-guide', panel).addEventListener('click', () => {
      window.SROpenGuide && window.SROpenGuide();
    });
    qs('#demo-fail', panel).addEventListener('change', (e) => {
      this.set({ failScore: e.target.checked });
      Toast.info(e.target.checked ? '已开启：下次判分/统批将演示失败重试链路' : '已关闭判分异常演示');
    });
    qs('#demo-loadfail', panel).addEventListener('change', (e) => {
      this.set({ loadFail: e.target.checked });
      Toast.info(e.target.checked ? '已开启：下次列表加载 / 请求将演示失败重试链路' : '已关闭请求失败演示');
    });
    qs('#demo-clear', panel).addEventListener('click', () => {
      localStorage.removeItem('sr-quiz-progress');
      Toast.success('断点进度已清除');
    });
  }
};

/* ---------- 管理后台外壳注入（侧边栏 + 顶栏） ---------- */
const ADMIN_MENU = [
  { group: '总览 Overview', items: [
    { key: 'dashboard', text: '数据看板', href: 'dashboard.html', p1: true }
  ]},
  { group: '内容 Content', items: [
    { key: 'content', text: '内容管理', href: 'content.html' },
    { key: 'bilibili', text: 'B 站课程库', href: 'bilibili.html' },
    { key: 'question-bank', text: '练习题库', href: 'question-bank.html' },
    { key: 'interview-bank', text: '面试题库', href: 'interview-bank.html' },
    { key: 'interview-templates', text: '面试模板', href: 'interview-templates.html' }
  ]},
  { group: 'AI 能力 AI', items: [
    { key: 'ai-config', text: 'AI 配置', href: 'ai-config.html' },
    { key: 'ai-assist', text: 'AI 辅助', href: 'ai-assist.html', p1: true },
    { key: 'model-eval', text: '模型评测', href: 'model-eval.html', p1: true },
    { key: 'experiments', text: '实验分组', href: 'experiments.html', p1: true }
  ]},
  { group: '运营 Ops', items: [
    { key: 'students', text: '学员管理', href: 'students.html' },
    { key: 'appeals', text: '申诉复核', href: 'appeals.html' }
  ]},
  { group: '系统 System', items: [
    { key: 'users', text: '用户管理', href: 'users.html' },
    { key: 'roles', text: '角色管理', href: 'roles.html' },
    { key: 'menus', text: '菜单管理', href: 'menus.html' },
    { key: 'logs', text: '操作日志', href: 'logs.html' },
    { key: 'ai-logs', text: 'AI 调用日志', href: 'logs.html#ai' },
    { key: 'system-settings', text: '系统设置', href: 'system-settings.html', p1: true }
  ]}
];

function renderAdminShell(activeKey, pageTitle) {
  const side = qs('#admin-sidebar');
  if (side) {
    side.innerHTML = `
      <a class="as-brand" href="dashboard.html" style="color:var(--paper)">
        ${COMPASS_MARK}
        <div>
          <div class="brand-name" style="font-size:15px">智学航线</div>
          <div class="brand-sub">Admin Console</div>
        </div>
      </a>
      ${ADMIN_MENU.map(g => `
        <div class="as-group">${g.group}</div>
        ${g.items.map(it => `
          <a class="as-item ${it.key === activeKey ? 'active' : ''}" href="${it.href}">
            <span>${it.text}</span>
            ${it.p1 ? '<span class="badge badge-amber" style="margin-left:auto;height:17px;font-size:9px;padding:0 6px">P1</span>' : ''}
          </a>`).join('')}
      `).join('')}`;
  }
  const top = qs('#admin-topbar');
  if (top) {
    top.innerHTML = `
      <div class="flex-center gap-12">
        <b style="font-size:15.5px">${pageTitle || ''}</b>
      </div>
      <div class="flex-center gap-16">
        <span class="badge badge-ink">演示角色：超级管理员（全权限视角）</span>
        <div class="flex-center gap-8">
          <div class="avatar" style="width:30px;height:30px;font-size:13px;border-color:var(--cyan)">管</div>
          <span style="font-size:13px;font-weight:600">admin</span>
        </div>
      </div>`;
  }
}
