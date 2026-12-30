#!/usr/bin/env node
/**
 * 接口契约自检脚本（04 §5.4 开发期自检，随批次推进扩展 ID 清单）
 * 解析 04.API接口设计.md 接口块头（编号/方法/路径/权限码），与 server 控制器注解对账：
 *  1) 契约接口是否全部实现（method + path 一致，路径变量 {id} 归一）
 *  2) 按钮级权限码是否与 @RequirePermission 一致（契约有码的接口）
 *  3) 已覆盖模块内是否存在契约外多余端点（提示级）
 * 用法：node scripts/contract-check.js
 * 输出：total / pass / fail，fail>0 时退出码 1
 */
'use strict';
const fs = require('fs');
const path = require('path');

const ROOT = path.join(__dirname, '..');
const DOC = fs.readFileSync(path.join(ROOT, 'docs/design/04.API接口设计.md'), 'utf8');
const CTRL_DIR = path.join(ROOT, 'server/skillroute-server/src/main/java/com/skillroute/controller');

// 本批覆盖的接口编号（阶段 2 批 1：A1 注册改密 + B12 用户/角色/菜单 01~19；
// 批 2：C-A2-01 首页 + C-A3 路线课程 + B-B1 内容管理 + B-B2 B 站课程库；
// B-B12-20~25 日志/设置、C-A2-02/03（P1 归批 6）不属本批。批次推进时在此追加）
const BATCH_PREFIXES = ['C-A1-01', 'C-A1-02', 'C-A1-03', 'C-A1-04', 'C-A1-07',
  'B-B12-0', 'B-B12-1', 'C-A2-01', 'C-A3-', 'B-B1-', 'B-B2-'];

// ---------- 1. 解析契约接口块头 ----------
// 形如：**C-A1-01 注册** `POST /api/student/auth/register`｜匿名（IP+账号频控）｜P0｜FR-AUTH-01
//       **B-B12-06 用户新增** `POST /api/admin/users`｜`user:create`｜P0｜BR-SYS-01
//       **B-B2-05 批量导入预检** `POST .../import/preview`（multipart）｜`bili:add`｜P0（反引号后可有中缀说明）
const contract = new Map();
const headerRe = /\*\*([CB]-[A-Z0-9-]+)\s[^*]*\*\*\s*`(GET|POST|PUT|DELETE|PATCH)\s+([^`]+)`[^｜\n]*｜([^｜\n]*)/g;
let m;
while ((m = headerRe.exec(DOC)) !== null) {
  const [, id, method, rawPath, permBlock] = m;
  if (!BATCH_PREFIXES.some((p) => id.startsWith(p))) continue;
  const pathOnly = rawPath.split('?')[0].trim();
  const permMatch = permBlock.match(/`([a-z]+:[a-z:]+)`/);
  contract.set(id, { method, path: pathOnly, permission: permMatch ? permMatch[1] : null });
}

// ---------- 2. 扫描控制器注解 ----------
function* walk(dir) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) yield* walk(full);
    else if (entry.name.endsWith('.java')) yield full;
  }
}

const implemented = []; // {file, method, path, permission}
for (const file of walk(CTRL_DIR)) {
  const src = fs.readFileSync(file, 'utf8');
  const classMatch = src.match(/@RequestMapping\("([^"]+)"\)/);
  if (!classMatch) continue;
  const prefix = classMatch[1];
  // 逐方法注解扫描，权限码取注解后 600 字符窗口（@RequirePermission 紧随其上）
  for (const block of src.matchAll(/@(Get|Post|Put|Delete|Patch)Mapping(?:\("([^"]*)"\))?/g)) {
    const method = block[1].toUpperCase();
    const sub = block[2] || '';
    // 权限注解：取该方法注解到方法体之间的 @RequirePermission
    const tail = src.slice(block.index, block.index + 600);
    const perm = tail.match(/@RequirePermission\("([^"]+)"\)/);
    implemented.push({
      file: path.relative(ROOT, file).replace(/\\/g, '/'),
      method,
      path: (prefix + '/' + sub).replace(/\/+/g, '/'),
      permission: perm ? perm[1] : null,
    });
  }
}

// ---------- 3. 对账 ----------
const norm = (p) => p.replace(/\{[^}]+\}/g, '{id}').replace(/\/$/, '');
const implIndex = new Map();
for (const impl of implemented) {
  implIndex.set(impl.method + ' ' + norm(impl.path), impl);
}

let pass = 0;
const failures = [];

for (const [id, want] of contract) {
  const key = want.method + ' ' + norm(want.path);
  const got = implIndex.get(key);
  if (!got) {
    failures.push(`${id} 未实现：${want.method} ${want.path}`);
    continue;
  }
  if (want.permission && got.permission !== want.permission) {
    failures.push(
      `${id} 权限码不一致：契约 ${want.permission} / 代码 ${got.permission || '（无注解）'}（${got.file}）`
    );
    continue;
  }
  pass++;
}

// 已覆盖前缀下的契约外端点（提示级，不计 fail）
const coveredPrefixes = BATCH_PREFIXES.filter((p) => p.endsWith('-'));
const extra = implemented.filter((impl) => {
  const hitContract = [...contract.values()].some(
    (c) => c.method === impl.method && norm(c.path) === norm(impl.path)
  );
  return !hitContract;
});

console.log(`契约接口（本批前缀）：${contract.size}`);
console.log(`控制器端点（全部已扫描 controller）：${implemented.length}`);
console.log(`total=${contract.size} pass=${pass} fail=${failures.length}`);
for (const f of failures) console.log('  FAIL | ' + f);
if (extra.length) {
  console.log('提示（控制器中未出现在本批契约清单的端点，含登录线等已对账历史接口）：');
  for (const e of extra) console.log('  info | ' + e.method + ' ' + e.path + '  (' + e.file + ')');
}
process.exit(failures.length ? 1 : 0);
