#!/usr/bin/env node
/**
 * 数据库设计全量核对脚本（开发启动清单第 1 步）
 * 1) database-rules 2.6：schema.sql 全部标识符 × MySQL 8.0 保留字扫描
 * 2) 03.数据库设计.md §3 字段表 × schema.sql 逐表逐字段比对（字段名/类型/可空）
 * 用法：node scripts/check_schema_doc.js
 */
'use strict';
const fs = require('fs');
const path = require('path');

const ROOT = path.join(__dirname, '..');
const SCHEMA = fs.readFileSync(path.join(ROOT, 'scripts/sql/schema.sql'), 'utf8');
const DOC = fs.readFileSync(path.join(ROOT, 'docs/design/03.数据库设计.md'), 'utf8');

// ---------- MySQL 8.0 保留字（reserved words，使用须反引号） ----------
const RESERVED = new Set(`ACCESSIBLE ADD ALL ALTER ANALYZE AND AS ASC ASENSITIVE BEFORE BETWEEN BIGINT
BINARY BLOB BY CALL CASCADE CASE CHANGE CHAR CHARACTER CHECK COLLATE COLUMN CONDITION CONNECTION
CONSTRAINT CONTINUE CONVERT CREATE CROSS CURRENT_DATE CURRENT_TIME CURRENT_TIMESTAMP CURRENT_USER
CURSOR DATABASE DATABASES DAY_HOUR DAY_MICROSECOND DAY_MINUTE DAY_SECOND DEC DECIMAL DECLARE
DEFAULT DELAYED DELETE DESC DESCRIBE DETERMINISTIC DISTINCT DISTINCTROW DIV DOUBLE DROP DUAL EACH
ELSE ELSEIF ENCLOSED ESCAPED EXISTS EXIT EXPLAIN FALSE FETCH FLOAT FLOAT4 FLOAT8 FOR FORCE FOREIGN
FROM FULLTEXT GENERATED GRANT GROUP HAVING HIGH_PRIORITY HOUR_MICROSECOND HOUR_MINUTE HOUR_SECOND
IF IGNORE IN INDEX INFILE INNER INOUT INSENSITIVE INSERT INT INT1 INT2 INT3 INT4 INT8 INTEGER
INTERSECT INTERVAL INTO IO_AFTER_GTIDS IO_BEFORE_GTIDS IS ITERATE JOIN KEY KEYS KILL LEADING
LEAVE LEFT LIKE LIMIT LINEAR LINES LOAD LOCALTIME LOCALTIMESTAMP LOCK LONG LONGBLOB LONGTEXT
LOW_PRIORITY MASTER_BIND MATCH MAXVALUE MEDIUMBLOB MEDIUMINT MEDIUMTEXT MIDDLEINT
MINUTE_MICROSECOND MINUTE_SECOND MOD MODIFIES NATURAL NOT NO_WRITE_TO_BINLOG NCHAR NCLOB NUMERIC
ON OPTIMIZE OPTIMIZER_COSTS OPTION OPTIONALLY OR ORDER OUT OUTER OUTFILE OVER PARTITION PRECISION
PRIMARY PROCEDURE PURGE RANGE READ READS READ_WRITE REAL RECURSIVE REFERENCES REGEXP RELEASE
RENAME REPEAT REPLACE REQUIRE RESIGNAL RESTRICT RETURN REVOKE RIGHT RLIKE SCHEMA SCHEMAS
SECOND_MICROSECOND SELECT SENSITIVE SEPARATOR SET SHOW SIGNAL SMALLINT SPATIAL SPECIFIC SQL
SQLEXCEPTION SQLSTATE SQLWARNING SQL_BIG_RESULT SQL_CALC_FOUND_ROWS SQL_SMALL_RESULT SSL
STARTING STORED STRAIGHT_JOIN TABLE TERMINATED THEN TINYBLOB TINYINT TINYTEXT TO TRAILING
TRIGGER TRUE UNDO UNION UNIQUE UNLOCK UNSIGNED UPDATE USAGE USE USING UTC_DATE UTC_TIME
UTC_TIMESTAMP VALUES VARBINARY VARCHAR VARCHARACTER VARYING WHEN WHERE WHILE WITH WRITE XOR
YEAR_MONTH ZEROFILL ARRAY ASYNC CUME_DIST DENSE_RANK EMPTY EXCEPT FIRST_VALUE FUNCTION GROUPING
GROUPS JSON_TABLE LAG LAST_VALUE LATERAL LEAD NTH_VALUE NTILE OF PERSIST PERSIST_ONLY RANK
ROW ROW_NUMBER ROWS SYSTEM WINDOW`.split(/\s+/));

const TYPE_RE = /^(BIGINT UNSIGNED|BIGINT|VARCHAR\(\d+\)|TINYINT\(\d+\)|TINYINT|INT|DECIMAL\(\d+,\s*\d+\)|DATETIME\(\d+\)|TEXT|JSON)/;

// ---------- 1. schema.sql 解析 ----------
const tables = new Map();
const tableBlocks = SCHEMA.split(/CREATE TABLE IF NOT EXISTS /).slice(1);
for (const block of tableBlocks) {
  const name = block.match(/^(\w+)/)[1];
  const end = block.indexOf(') ENGINE');
  const body = block.slice(0, end);
  const t = { cols: new Map(), uniques: [], indexes: [], checks: [] };
  for (const line of body.split('\n')) {
    const col = line.match(/^  (\w+)\s+(BIGINT UNSIGNED|BIGINT|VARCHAR\(\d+\)|TINYINT\(\d+\)|TINYINT|INT|DECIMAL\(\d+,\s*\d+\)|DATETIME\(\d+\)|TEXT|JSON)(?![\w(])(.*)/);
    if (col) {
      const rest = col[3];
      t.cols.set(col[1], {
        type: col[2].replace(/\s+/g, ' '),
        nullable: !/NOT NULL/.test(rest),
        def: (rest.match(/DEFAULT\s+('[^']*'|\w+(?:\(\d+\))?)/) || [])[1] || null,
      });
      continue;
    }
    let m;
    if ((m = line.match(/UNIQUE KEY (\w+)/))) t.uniques.push(m[1]);
    else if ((m = line.match(/^\s+KEY (\w+)/))) t.indexes.push(m[1]);
    else if ((m = line.match(/CONSTRAINT (\w+)/))) t.checks.push(m[1]);
  }
  tables.set(name, t);
}

// ---------- 2. 保留字扫描 ----------
const violations = [];
function checkIdent(kind, ident, where) {
  if (RESERVED.has(ident.toUpperCase())) violations.push(`${kind}: "${ident}" (${where})`);
}
checkIdent('DATABASE', 'zxhx', 'CREATE DATABASE');
for (const [tname, t] of tables) {
  checkIdent('TABLE', tname, 'CREATE TABLE');
  for (const c of t.cols.keys()) checkIdent('COLUMN', c, tname);
  for (const n of [...t.uniques, ...t.indexes, ...t.checks]) checkIdent('INDEX/CONSTRAINT', n, tname);
}

// ---------- 3. 03 §3 字段表解析 ----------
const sec3 = DOC.slice(DOC.indexOf('## 3. 分域表设计明细'), DOC.indexOf('## 4. 逻辑关联关系'));
const docFields = new Map();
const parseWarn = [];
function addField(tbl, raw, nullCell, typeCell) {
  if (!tables.has(tbl)) { parseWarn.push(`未知表上下文: ${tbl}`); return; }
  // 先剥注释括号（UNIQUE/✓/JSON/枚举列表），再判定
  let f = raw.trim().replace(/\(.*?\)/g, '').trim();
  if (f === '时间' || f === '时间戳') {
    addField(tbl, 'create_time', nullCell, typeCell);
    addField(tbl, 'update_time', nullCell, typeCell);
    return;
  }
  if (!/^[a-z][a-z0-9_]*$/.test(f)) { parseWarn.push(`非字段 token [${tbl}]: "${raw}"`); return; }
  if (!docFields.has(tbl)) docFields.set(tbl, new Map());
  const m = docFields.get(tbl);
  const type = (typeCell || '').match(TYPE_RE);
  const perFieldNull = /\(✓\)/.test(raw);
  const nullable = perFieldNull || (nullCell || '').trim() === '✓' ? true
    : (nullCell || '').trim() === '' && type ? false : null;
  m.set(f, { nullable, type: type ? type[1].replace(/\s+/g, ' ') : null });
}
function fieldsOf(cell) {
  // 先剥括号（枚举/注释），再按 / 拆分
  return cell.replace(/\(.*?\)/g, '').split('/').map(s => s.trim()).filter(Boolean);
}

let mode = null;
let currentTables = [];
let boldTable = null;
for (const [i, line] of sec3.split('\n').entries()) {
  if (line.startsWith('#### ')) {
    const heading = line.slice(5);
    currentTables = [...tables.keys()].filter(t => new RegExp(`\\b${t}\\b`).test(heading));
    boldTable = null;
    continue;
  }
  const bold = line.match(/^\*\*(\w+)\*\*/);
  if (bold && tables.has(bold[1])) { boldTable = bold[1]; currentTables = [bold[1]]; continue; }
  if (!line.startsWith('|')) continue;
  const cells = line.split('|').slice(1, -1).map(s => s.trim());
  if (cells.length < 2) continue;
  if (cells[0] === '字段') { mode = 'field'; continue; }
  if (cells[0] === '表') { mode = 'compact'; continue; }
  if (/^-+$/.test(cells[0])) continue;
  if (mode === 'compact') {
    const tbl = cells[0];
    if (tables.has(tbl)) for (const f of fieldsOf(cells[1] || '')) addField(tbl, f, '', '');
    continue;
  }
  if (mode === 'field') {
    const tbl = boldTable || (currentTables.length === 1 ? currentTables[0] : null);
    if (!tbl) { parseWarn.push(`L${i + 1} 无表上下文: ${line.slice(0, 70)}`); continue; }
    const typeCell = cells[1] || '';
    const nullCell = cells[2] || '';
    // 类型列按 / 拆分时须与字段数一致（如 VARCHAR(200)/VARCHAR(50)）
    const typeParts = (typeCell.match(/[A-Za-z]+\([^)]*\)|[A-Za-z]+(?:\s+UNSIGNED)?/g) || []);
    const fs_ = fieldsOf(cells[0]);
    const useParts = typeParts.length === fs_.length && fs_.length > 1;
    fs_.forEach((f, idx) => addField(tbl, f, nullCell, useParts ? typeParts[idx] : typeCell));
  }
}

// ---------- 4. 比对 ----------
const diffs = [];
for (const t of tables.keys()) if (!docFields.has(t)) diffs.push(`[表缺失] 03 §3 未出现表: ${t}`);
for (const t of docFields.keys()) if (!tables.has(t)) diffs.push(`[表多余] 03 有但 schema 无: ${t}`);
for (const [tname, t] of tables) {
  const d = docFields.get(tname);
  if (!d) continue;
  for (const c of t.cols.keys()) {
    if (c === 'create_time' || c === 'update_time') continue; // §3 开头总注覆盖
    if (!d.has(c)) diffs.push(`[字段缺失-03] ${tname}.${c} 在 schema 有、03 字段表未列`);
  }
  for (const f of d.keys()) {
    if (!t.cols.has(f)) diffs.push(`[字段多余-03] ${tname}.${f} 在 03 有、schema 无`);
  }
  for (const [f, meta] of d) {
    const sc = t.cols.get(f);
    if (!sc) continue;
    if (meta.type && meta.type !== sc.type) diffs.push(`[类型不一致] ${tname}.${f}: 03=${meta.type} schema=${sc.type}`);
    if (meta.nullable !== null && meta.nullable !== sc.nullable)
      diffs.push(`[可空不一致] ${tname}.${f}: 03可空=${meta.nullable} schema可空=${sc.nullable}`);
  }
}

// ---------- 5. 输出 ----------
console.log('=== 1. 保留字扫描 (database-rules 2.6) ===');
console.log(`表 ${tables.size} 张，标识符扫描完成：${violations.length === 0 ? '✅ 0 违规' : violations.join('\n')}`);
console.log('\n=== 2. 03 §3 ↔ schema.sql 比对 ===');
console.log(`schema 表数=${tables.size}，03 覆盖表数=${docFields.size}`);
const real = diffs.filter(d => !d.includes('可空不一致'));
const nullDiff = diffs.filter(d => d.includes('可空不一致'));
console.log(`字段/表/类型差异（不含可空）：${real.length}`);
real.forEach(d => console.log('  ' + d));
console.log(`可空标注差异：${nullDiff.length}`);
nullDiff.forEach(d => console.log('  ' + d));
console.log(`\n解析警告：${parseWarn.length}`);
parseWarn.forEach(w => console.log('  ' + w));
console.log('\n=== 3. schema CHECK 约束清单（对照 03 §5/DQ-15 提及项） ===');
for (const [t, tt] of tables) if (tt.checks.length) console.log(`  ${t}: ${tt.checks.join(', ')}`);
console.log('\n=== 4. 仅 create_time 无 update_time 的表（核对 03 §3 总注口径） ===');
const noUpd = [...tables].filter(([, tt]) => tt.cols.has('create_time') && !tt.cols.has('update_time')).map(([t]) => t);
console.log(`  (${noUpd.length}) ${noUpd.join(', ')}`);
