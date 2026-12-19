-- =====================================================================
-- Flyway 迁移：V1__init_schema.sql（智学航线数据库结构初始化）
-- 来源：scripts/sql/schema.sql（结构基准稿），2026-12-13 开发启动第 2 步转化
-- 约定：03 附录 A —— 移除 CREATE DATABASE/USE（库由连接 URL 指定）；
--       schema.sql 与本文件为同源双轨，结构变更须同步修改两处；
--       种子数据不入迁移历史，走 scripts/seed/ 独立导入（02 §5.2 要点 8）。
-- =====================================================================

-- =====================================================================
-- 智学航线（SkillRoute AI）数据库建表脚本 schema.sql
-- 所属阶段：项目设计第三阶段 — 数据库设计
-- 事实依据：《智学航线-需求文档》V1.5；docs/design/01.功能模块梳理.md；
--           docs/design/02.整体架构设计.md；docs/rules/database-rules.md
-- 编写日期：2026-12-09
--
-- 【全局约定】
--   1. 存储引擎 InnoDB，字符集 utf8mb4，排序规则 utf8mb4_general_ci；
--   2. 主键统一 id BIGINT UNSIGNED 自增（database-rules 4.1）；
--   3. 禁止物理外键（database-rules 4.2），表间以 xxx_id 逻辑关联，
--      完整性由应用层维护（MyBatis-Plus + 服务层校验）；
--   4. 时间统一 DATETIME(3)，按 UTC 存储，展示层转 Asia/Shanghai（D7）；
--      部署约定：MySQL 存储时区固定 time_zone='+00:00'（列默认时间戳写入即 UTC）；
--   5. 业务可独立管理的实体表设 deleted 逻辑删除列，分两种语义（2026-12-09 拍板）：
--      ① 允许删除后重建的表（student/resume/subject/stage/course/knowledge_point/
--         route/bilibili_video/ai_score_dimension/experiment）：deleted BIGINT UNSIGNED
--         存本行 id（0=未删除），业务唯一键含 deleted 以释放唯一键；
--      ② 删除后保持占用的表（sys_user/sys_role/sys_menu/question_version/
--         wrong_question/appeal/interview_report）：deleted 保持 TINYINT(1) 0/1，唯一键不含 deleted；
--      从属明细/关联/流水/日志表不设 deleted，随主表级联处理或只读留痕；
--   6. 状态类字段统一 VARCHAR(20) 英文枚举码，取值集合见
--      docs/design/03.数据库设计.md §7 枚举值对照表；
--   7. 多值内容统一子表或 JSON 明确约定的结构化存储（database-rules 3.7）；
--   8. 本脚本只含结构，不含种子数据（种子走 scripts/seed/ 独立导入）；
--   9. 审计字段命名（2026-12-09 拍板）：create_time / update_time / create_user /
--      update_user（最近修改人；updated_by 一律命名为 update_user）；
--  10. 索引命名：uk_表缩写_字段 / idx_表缩写_字段（表缩写对照表见
--      docs/design/03.数据库设计.md 附录 D）。
-- =====================================================================



-- =====================================================================
-- 一、账号域
-- =====================================================================

-- ----------------------------
-- 1. 学员（C 端注册用户）
-- ----------------------------
CREATE TABLE IF NOT EXISTS student (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  username          VARCHAR(50)     NOT NULL COMMENT '用户名=登录账号同一字段（FR-AUTH-01/04，2026-12-09 拍板），全局唯一，可编辑',
  password_hash     VARCHAR(255)    NOT NULL COMMENT '密码哈希（加盐哈希存储，不回显；列宽兼容 BCrypt/Argon2id，算法实现阶段定）',
  email             VARCHAR(100)    DEFAULT NULL COMMENT '邮箱（全局唯一，找回密码依据，可空）',
  avatar_url        VARCHAR(500)    DEFAULT NULL COMMENT '头像 URL（阿里云 OSS，JPG/PNG ≤2MB）',
  gender            VARCHAR(10)     NOT NULL DEFAULT 'secret' COMMENT '性别：male=男 female=女 secret=保密',
  status            VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=正常 disabled=已禁用（禁用 token 立即失效）',
  guide_completed   TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '新手引导完成标记（P1）：0=未完成 1=已完成',
  memory_enabled    TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '跨会话记忆开关（P1）：0=关闭 1=开启',
  last_login_at     DATETIME(3)     DEFAULT NULL COMMENT '最近登录时间（UTC）',
  deleted           BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user        BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stu_username (username, deleted),
  UNIQUE KEY uk_stu_email (email, deleted),
  KEY idx_stu_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学员表';

-- ----------------------------
-- 2. 后台用户（B 端机构运营人员）
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  username             VARCHAR(50)     NOT NULL COMMENT '登录账号（全局唯一）',
  password_hash        VARCHAR(255)    NOT NULL COMMENT '密码哈希（加盐哈希，默认密码 123456 重置后同规则；列宽兼容 BCrypt/Argon2id）',
  nickname             VARCHAR(50)     NOT NULL COMMENT '昵称/姓名',
  status               VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=正常 disabled=已禁用',
  must_change_password TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '首次登录/重置后须改密标记：0=否 1=是',
  last_login_at        DATETIME(3)     DEFAULT NULL COMMENT '最近登录时间（UTC）',
  deleted              TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除（可恢复）',
  create_time           DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time           DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sysu_username (username),
  KEY idx_sysu_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='后台用户表';

-- ----------------------------
-- 3. 角色（RBAC）
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_role (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_code   VARCHAR(50)     NOT NULL COMMENT '角色编码：super_admin/content_ops/reviewer/mentor',
  role_name   VARCHAR(50)     NOT NULL COMMENT '角色名称：超级管理员/内容运营/审核员/导师',
  data_scope  VARCHAR(20)     NOT NULL DEFAULT 'all' COMMENT '数据范围（BR-SYS-04）：all=全部 own=仅本人相关',
  description VARCHAR(200)    DEFAULT NULL COMMENT '角色描述',
  status      VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=正常 disabled=停用',
  deleted     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sysr_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色表';

-- ----------------------------
-- 4. 用户-角色关联
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id    BIGINT UNSIGNED NOT NULL COMMENT '后台用户 ID（逻辑关联 sys_user.id）',
  role_id    BIGINT UNSIGNED NOT NULL COMMENT '角色 ID（逻辑关联 sys_role.id）',
  create_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sur_user_role (user_id, role_id),
  KEY idx_sur_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户-角色关联表';

-- ----------------------------
-- 5. 菜单/按钮权限
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id       BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父级 ID（0=根节点，树形目录）',
  menu_name       VARCHAR(50)     NOT NULL COMMENT '菜单/按钮名称',
  menu_type       VARCHAR(20)     NOT NULL COMMENT '类型：directory=目录 menu=菜单 button=按钮',
  permission_code VARCHAR(100)    DEFAULT NULL COMMENT '按钮权限点编码（如 question:audit），菜单/目录可空',
  path            VARCHAR(200)    DEFAULT NULL COMMENT '前端路由地址（按钮可空）',
  icon            VARCHAR(50)     DEFAULT NULL COMMENT '图标标识',
  sort_order      INT             NOT NULL DEFAULT 0 COMMENT '排序号（同级升序）',
  visible         TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否可见：0=隐藏 1=显示',
  status          VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=正常 disabled=停用',
  deleted         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sysm_permission (permission_code),
  KEY idx_sysm_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='菜单/按钮权限表（树形，批量操作豁免）';

-- ----------------------------
-- 6. 角色-菜单关联
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_id    BIGINT UNSIGNED NOT NULL COMMENT '角色 ID（逻辑关联 sys_role.id）',
  menu_id    BIGINT UNSIGNED NOT NULL COMMENT '菜单/按钮 ID（逻辑关联 sys_menu.id）',
  create_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_srm_role_menu (role_id, menu_id),
  KEY idx_srm_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色-菜单关联表';

-- ----------------------------
-- 7. 学员长期记忆/画像数据（P1，FR-P1-01）
-- ----------------------------
CREATE TABLE IF NOT EXISTS user_memory (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id  BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  memory_type VARCHAR(20)     NOT NULL COMMENT '记忆类型：profile=画像 preference=偏好 experience=经验',
  content     TEXT            NOT NULL COMMENT '记忆内容（学员可查看；开关由 student.memory_enabled 控制）',
  source_type VARCHAR(20)     DEFAULT NULL COMMENT '来源类型：learning/practice/interview/report',
  deleted     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除（学员申请删除后由管理员处理）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_um_student_type (student_id, memory_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学员长期记忆/画像表（P1）';

-- ----------------------------
-- 8. 学员简历（P1，FR-P1-04：仅存脱敏解析结果，不留原文）
-- ----------------------------
CREATE TABLE IF NOT EXISTS resume (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id     BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id，一人一份）',
  parsed_content TEXT            NOT NULL COMMENT '脱敏后简历内容（仅面试生成用，不留原文）',
  parsed_summary JSON            DEFAULT NULL COMMENT '结构化脱敏字段 JSON（脱敏范围实现阶段确定）',
  deleted        BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user     BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_res_student (student_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学员简历脱敏表（P1）';

-- =====================================================================
-- 二、内容域（内容池 + 路线编排）
-- =====================================================================

-- ----------------------------
-- 9. 学科
-- ----------------------------
CREATE TABLE IF NOT EXISTS subject (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  subject_name VARCHAR(100)    NOT NULL COMMENT '学科名称（全局唯一）',
  description  VARCHAR(500)    DEFAULT NULL COMMENT '学科描述',
  status       VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线',
  create_user   BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  deleted      BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user   BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sub_name (subject_name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学科表（内容池顶层）';

-- ----------------------------
-- 10. 阶段（归属学科）
-- ----------------------------
CREATE TABLE IF NOT EXISTS stage (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  subject_id  BIGINT UNSIGNED NOT NULL COMMENT '所属学科 ID（逻辑关联 subject.id）',
  stage_name  VARCHAR(100)    NOT NULL COMMENT '阶段名称',
  description VARCHAR(500)    DEFAULT NULL COMMENT '阶段描述',
  status      VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线',
  create_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  deleted     BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stg_subject_name (subject_id, stage_name, deleted),
  KEY idx_stg_subject (subject_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='阶段表（归属学科）';

-- ----------------------------
-- 11. B 站视频（B 站课程库）
-- ----------------------------
CREATE TABLE IF NOT EXISTS bilibili_video (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  bv_code       VARCHAR(20)     NOT NULL COMMENT 'BV 号（唯一键，BR-BILI-04 重复检测）',
  title         VARCHAR(200)    NOT NULL COMMENT '视频名称（元数据拉取或手填）',
  cover_url     VARCHAR(500)    DEFAULT NULL COMMENT '封面 URL（B 站元数据）',
  duration_sec  INT             DEFAULT NULL COMMENT '时长（秒，B 站元数据）',
  up_name       VARCHAR(100)    DEFAULT NULL COMMENT 'UP 主名称（B 站元数据）',
  video_status  VARCHAR(20)     NOT NULL DEFAULT 'normal' COMMENT '视频状态：normal=正常 invalid=已失效（失效前台隐藏、后台标红）',
  last_check_at DATETIME(3)     DEFAULT NULL COMMENT '最近失效检测时间（UTC，每日 1 次定时任务）',
  create_user    BIGINT UNSIGNED DEFAULT NULL COMMENT '录入人（逻辑关联 sys_user.id）',
  deleted       BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user    BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_bv_code (bv_code, deleted),
  KEY idx_bv_status_check (video_status, last_check_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='B 站视频表（B 站课程库）';

-- ----------------------------
-- 12. 课程（归属阶段，关联 B 站视频）
-- ----------------------------
CREATE TABLE IF NOT EXISTS course (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  stage_id    BIGINT UNSIGNED NOT NULL COMMENT '所属阶段 ID（逻辑关联 stage.id）',
  course_name VARCHAR(100)    NOT NULL COMMENT '课程名称',
  description TEXT            DEFAULT NULL COMMENT '课程描述',
  video_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '关联 B 站视频 ID（逻辑关联 bilibili_video.id，可空）',
  cover_url   VARCHAR(500)    DEFAULT NULL COMMENT '课程封面 URL（阿里云 OSS）',
  status      VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线',
  create_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  deleted     BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_crs_stage_name (stage_id, course_name, deleted),
  KEY idx_crs_stage_status (stage_id, status),
  KEY idx_crs_video (video_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程表（归属阶段，课程/题目挂子级知识点）';

-- ----------------------------
-- 13. 知识点（归属学科，固定两级：父级=知识域 / 子级=最小标签）
-- ----------------------------
CREATE TABLE IF NOT EXISTS knowledge_point (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  subject_id  BIGINT UNSIGNED NOT NULL COMMENT '所属学科 ID（逻辑关联 subject.id，知识点挂学科）',
  parent_id   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父级 ID（0=父级知识域本身）',
  kp_level    TINYINT         NOT NULL COMMENT '层级：1=知识域（父级） 2=最小标签（子级，课程/题目挂此级）',
  kp_name     VARCHAR(100)    NOT NULL COMMENT '知识点名称',
  description VARCHAR(500)    DEFAULT NULL COMMENT '知识点描述',
  status      VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线',
  create_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  deleted     BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_kp_subject_parent_name (subject_id, parent_id, kp_name, deleted),
  KEY idx_kp_subject (subject_id, kp_level, status),
  CONSTRAINT chk_kp_level CHECK (kp_level >= 1 AND kp_level <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识点表（归属学科，按学科组织固定两级树）';

-- ----------------------------
-- 14. 课程-知识点关联
-- ----------------------------
CREATE TABLE IF NOT EXISTS course_knowledge_rel (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  course_id         BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 course.id）',
  knowledge_point_id BIGINT UNSIGNED NOT NULL COMMENT '知识点 ID（逻辑关联 knowledge_point.id，须为子级且与课程同学科）',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ckr_course_kp (course_id, knowledge_point_id),
  KEY idx_ckr_kp (knowledge_point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程-知识点关联表';

-- ----------------------------
-- 15. 学习路线（对阶段的有序引用编排）
-- ----------------------------
CREATE TABLE IF NOT EXISTS route (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  route_name  VARCHAR(100)    NOT NULL COMMENT '路线名称（即方向名，如 AI 全栈开发，全局唯一）',
  description TEXT            DEFAULT NULL COMMENT '路线说明',
  cover_url   VARCHAR(500)    DEFAULT NULL COMMENT '路线封面 URL（阿里云 OSS）',
  status      VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线',
  create_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  deleted     BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rt_name (route_name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学习路线表（引用非复制，内容改动对所有引用路线生效）';

-- ----------------------------
-- 16. 路线-阶段编排（有序引用，多路线可共享阶段）
-- ----------------------------
CREATE TABLE IF NOT EXISTS route_stage (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  route_id   BIGINT UNSIGNED NOT NULL COMMENT '路线 ID（逻辑关联 route.id）',
  stage_id   BIGINT UNSIGNED NOT NULL COMMENT '阶段 ID（逻辑关联 stage.id，可被多条路线共享）',
  sort_order INT             NOT NULL DEFAULT 0 COMMENT '阶段在路线内的顺序（升序）',
  create_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rs_route_stage (route_id, stage_id),
  KEY idx_rs_stage (stage_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='路线-阶段编排表';

-- ----------------------------
-- 17. 学员-路线在学关系（FR-ROUTE-08 加入/退出，退出进度保留）
-- ----------------------------
CREATE TABLE IF NOT EXISTS student_route_rel (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id  BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  route_id    BIGINT UNSIGNED NOT NULL COMMENT '路线 ID（逻辑关联 route.id）',
  status      VARCHAR(20)     NOT NULL DEFAULT 'joined' COMMENT '在学状态：joined=在学（已加入，可多条） exited=已退出（进度保留，可重新加入）',
  join_time   DATETIME(3)     NOT NULL COMMENT '加入时间（UTC，最近一次加入）',
  exit_time   DATETIME(3)     DEFAULT NULL COMMENT '退出时间（UTC，未退出为 NULL，重新加入清空）',
  create_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_srr_student_route (student_id, route_id),
  KEY idx_srr_student_status (student_id, status),
  KEY idx_srr_route_status (route_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学员-路线在学关系表（加入即生效可多条在学；退出二次确认，进度保留，重新加入延续进度）';

-- ----------------------------
-- 18. 课程学习进度（FR-ROUTE-05 点击记已开始 / 手动标已学完）
-- ----------------------------
CREATE TABLE IF NOT EXISTS course_progress (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id    BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  course_id     BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 course.id）',
  status        VARCHAR(20)     NOT NULL DEFAULT 'started' COMMENT '学习状态：started=已开始（点击跳转记录） completed=已学完（手动标记）',
  start_time    DATETIME(3)     NOT NULL COMMENT '开始时间（UTC，首次点击跳转；重复点击幂等不覆盖）',
  complete_time DATETIME(3)     DEFAULT NULL COMMENT '学完时间（UTC，手动标记已学完；未学完为 NULL）',
  create_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cp_student_course (student_id, course_id),
  KEY idx_cp_student_status (student_id, status),
  KEY idx_cp_course (course_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程学习进度表（每学员每课程一行；完成度=课程完成比例的聚合依据）';

-- =====================================================================
-- 三、题库域（练习题库 + 面试题库合并一套表，bank_type 分池）
-- =====================================================================

-- ----------------------------
-- 19. 逻辑题目（稳定标识，当前生效版本指针）
-- ----------------------------
CREATE TABLE IF NOT EXISTS question (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键（题目 ID，Excel 回灌覆盖以此匹配）',
  bank_type          VARCHAR(20)     NOT NULL COMMENT '题池：practice=练习题库 interview=面试题库（两池独立管理、抽题互不可见）',
  current_version_id BIGINT UNSIGNED DEFAULT NULL COMMENT '当前生效（已上架）版本 ID（逻辑关联 question_version.id；无上架版本为 NULL）',
  create_user         BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  update_user         BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  deleted            TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_q_bank_deleted (bank_type, deleted),
  KEY idx_q_current_version (current_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='逻辑题目表（版本载体的稳定标识）';

-- ----------------------------
-- 20. 题目版本（内容快照 + 审核状态机；改后重审期间旧版本继续服务）
-- ----------------------------
CREATE TABLE IF NOT EXISTS question_version (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_id     BIGINT UNSIGNED NOT NULL COMMENT '所属逻辑题目 ID（逻辑关联 question.id）',
  version_no      INT             NOT NULL COMMENT '版本号（从 1 递增）',
  question_type   VARCHAR(20)     NOT NULL COMMENT '题型：judge=判断 single=单选 multi=多选 short=简答',
  subject_id      BIGINT UNSIGNED NOT NULL COMMENT '学科 ID（直接关联字段，逻辑关联 subject.id）',
  stage_id        BIGINT UNSIGNED NOT NULL COMMENT '阶段 ID（直接关联字段，逻辑关联 stage.id；学科随阶段联动校验）',
  difficulty      VARCHAR(20)     NOT NULL COMMENT '难度：easy=简单 medium=中等 hard=困难',
  content         TEXT            NOT NULL COMMENT '题干（纯文本，不含图片）',
  answer          TEXT            NOT NULL COMMENT '答案：判断填 对/错；单选填大写字母；多选大写字母连写（如 ABC）；简答填参考答案全文',
  analysis        TEXT            DEFAULT NULL COMMENT '解析（可空，导入时缺失为警告级）',
  status          VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 pending=待审核 rejected=已驳回 onshelf=已上架 offshelf=已下架（审核一步制：通过即上架，无独立审核通过态）',
  review_note     VARCHAR(500)    DEFAULT NULL COMMENT '审核备注/驳回理由',
  reviewed_by     BIGINT UNSIGNED DEFAULT NULL COMMENT '审核人（逻辑关联 sys_user.id，审核员/超管）',
  reviewed_at     DATETIME(3)     DEFAULT NULL COMMENT '审核时间（UTC，审核留痕）',
  source          VARCHAR(20)     NOT NULL DEFAULT 'manual' COMMENT '来源：manual=手工录入 import=Excel 导入 ai=AI 辅助草稿（P1，须人工审核）',
  create_user      BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  update_user      BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  deleted         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除（随题目级联）',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_qv_question_version (question_id, version_no),
  KEY idx_qv_question_status (question_id, status),
  KEY idx_qv_scope (status, subject_id, stage_id, difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目版本表（状态机宿主；修改生成新版本，旧上架版本继续服务至新版本上架替换）';

-- ----------------------------
-- 21. 题目选项（版本级，单选/多选，选项 A~F）
-- ----------------------------
CREATE TABLE IF NOT EXISTS question_option (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '题目版本 ID（逻辑关联 question_version.id）',
  option_label       VARCHAR(5)      NOT NULL COMMENT '选项标号：A/B/C/D/E/F（取值由应用层校验）',
  option_content     VARCHAR(1000)   NOT NULL COMMENT '选项内容',
  sort_order         TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_qo_version_label (question_version_id, option_label)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目选项表（版本级）';

-- ----------------------------
-- 22. 简答评分要点清单（版本级，AI 判分 RAG 检索依据）
-- ----------------------------
CREATE TABLE IF NOT EXISTS question_scoring_point (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '题目版本 ID（逻辑关联 question_version.id）',
  point_text          VARCHAR(500)    NOT NULL COMMENT '评分要点内容',
  sort_order          TINYINT         NOT NULL DEFAULT 0 COMMENT '要点顺序',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_qsp_version (question_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='简答评分要点清单表（BR-QB-02）';

-- ----------------------------
-- 23. 题目-知识点标签关联（版本级）
-- ----------------------------
CREATE TABLE IF NOT EXISTS question_knowledge_rel (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '题目版本 ID（逻辑关联 question_version.id）',
  knowledge_point_id  BIGINT UNSIGNED NOT NULL COMMENT '知识点 ID（逻辑关联 knowledge_point.id，须为子级且与题目同学科）',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_qkr_version_kp (question_version_id, knowledge_point_id),
  KEY idx_qkr_kp (knowledge_point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目-知识点标签关联表（版本级）';

-- =====================================================================
-- 四、练习域（练习/考试/重做 + 错题本）
-- =====================================================================

-- ----------------------------
-- 24. 练习会话（练习/模拟考试/错题重做三种模式）
-- ----------------------------
CREATE TABLE IF NOT EXISTS practice_session (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id      BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  mode            VARCHAR(20)     NOT NULL COMMENT '模式：practice=练习 exam=模拟考试 redo=错题重做',
  filter_snapshot JSON            DEFAULT NULL COMMENT '筛选条件快照 JSON：{order, question_types, subject_id, stage_id, knowledge_point_ids, difficulty, wrong_question_ids}（按模式取用，redo 存 wrong_question_ids；04 C-A4-02 口径）',
  question_count  INT             NOT NULL DEFAULT 0 COMMENT '实际组卷/抽题数（题库不足按实际题量）',
  correct_count   INT             NOT NULL DEFAULT 0 COMMENT '答对题数（单题得分 ≥6 计对，小结/统计用）',
  total_score     DECIMAL(6,1)    DEFAULT NULL COMMENT '总得分（各题得分合计，百分制=total_score/(question_count*10)*100）',
  duration_sec    INT             DEFAULT NULL COMMENT '用时（秒，小结/统计用）',
  status          VARCHAR(20)     NOT NULL DEFAULT 'in_progress' COMMENT '状态：in_progress=进行中 completed=已完成 abandoned=提前结束（已作答保留计入统计）',
  auto_submit     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '考试到时自动交卷标记：0=手动交卷 1=自动交卷（D20 懒检查+定时兜底）',
  deadline_at     DATETIME(3)     DEFAULT NULL COMMENT '考试截止时间（UTC，=实际组卷题量×3 分钟；练习/重做为 NULL）',
  started_at      DATETIME(3)     NOT NULL COMMENT '开始时间（UTC）',
  finished_at     DATETIME(3)     DEFAULT NULL COMMENT '结束时间（UTC）',
  deleted         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_ps_student_mode (student_id, mode, status),
  KEY idx_ps_deadline (status, deadline_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='练习会话表（含模拟考试与错题重做）';

-- ----------------------------
-- 25. 练习会话题目（组卷/抽题快照，题序固定）
-- ----------------------------
CREATE TABLE IF NOT EXISTS practice_session_question (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id         BIGINT UNSIGNED NOT NULL COMMENT '会话 ID（逻辑关联 practice_session.id）',
  question_id        BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 question.id）',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '抽题时版本 ID（逻辑关联 question_version.id，作答判分基准快照）',
  seq                INT             NOT NULL COMMENT '题序（1..N，断点续做定位基准）',
  create_time         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_psq_session_seq (session_id, seq),
  UNIQUE KEY uk_psq_session_question (session_id, question_id),
  KEY idx_psq_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='练习会话题目快照表';

-- ----------------------------
-- 26. 作答记录（每题一条最终记录；简答含首次共 3 次，仅落最后一次，中间重答不落库）
-- ----------------------------
CREATE TABLE IF NOT EXISTS practice_answer (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id          BIGINT UNSIGNED NOT NULL COMMENT '会话 ID（逻辑关联 practice_session.id）',
  session_question_id BIGINT UNSIGNED NOT NULL COMMENT '会话题目 ID（逻辑关联 practice_session_question.id）',
  student_id          BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（冗余，逻辑关联 student.id，便于统计）',
  question_id         BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（冗余，逻辑关联 question.id）',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '判分基准版本 ID（逻辑关联 question_version.id）',
  answer_content      TEXT            NOT NULL COMMENT '作答内容（客观题存选项字母/对错；简答存最后一次作答；考试未作答补空串）',
  score               DECIMAL(4,1)    NOT NULL DEFAULT 0 COMMENT '得分（单题满分 10，0~10；保留 1 位小数四舍五入，答对/入本判定以舍入后为准）',
  is_correct          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否答对：1=得分≥6（视为掌握） 0=得分<6（记错入本）',
  unanswered          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '考试未作答标记：1=未作答计 0 分（错误原因标 考试未作答，计 0 分）',
  duration_sec        INT             DEFAULT NULL COMMENT '本题用时（秒）',
  grader_type         VARCHAR(20)     NOT NULL DEFAULT 'rule' COMMENT '判分方式：rule=规则引擎 ai=AI 判分 mock=Mock 降级（D6 标记）',
  grading_status      VARCHAR(20)     NOT NULL DEFAULT 'graded' COMMENT '判分状态：pending=评分中 graded=已判分 failed=判分失败（可手动重试）',
  ai_result           JSON            DEFAULT NULL COMMENT '简答 AI 判分结果 JSON：{hit_points, miss_points, ref_answer, confidence, comment}',
  error_reason_code   VARCHAR(30)     DEFAULT NULL COMMENT '入本原因码：wrong=答错 unanswered_exam=考试未作答 short_fail=简答 3 次未过',
  answered_at         DATETIME(3)     NOT NULL COMMENT '提交时间（UTC，埋点时间戳）',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pa_session_question (session_question_id),
  KEY idx_pa_student_time (student_id, answered_at),
  KEY idx_pa_session (session_id),
  KEY idx_pa_question (question_id),
  CONSTRAINT chk_pa_score CHECK (score >= 0 AND score <= 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作答记录表（每题一条最终记录，统计/申诉/入本判定基准）';

-- ----------------------------
-- 27. 错题本（连对 3 次掌握流转）
-- ----------------------------
CREATE TABLE IF NOT EXISTS wrong_question (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id        BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  question_id       BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 question.id，展示/重做取当前生效版本）',
  error_count       INT             NOT NULL DEFAULT 1 COMMENT '累计错误次数（徽章：1=偶尔错误 2=多次错误 >=3=高频易错）',
  redo_count        INT             NOT NULL DEFAULT 0 COMMENT '重做次数（重做模式作答累计）',
  correct_streak    TINYINT         NOT NULL DEFAULT 0 COMMENT '连续答对计数（0~3，展示 已纠正 N/3；答错清零重计）',
  mastery_status    VARCHAR(20)     NOT NULL DEFAULT 'weak' COMMENT '掌握状态：weak=薄弱 mastered=已掌握（连对 3 次自动流转）',
  error_reason_code VARCHAR(30)     DEFAULT NULL COMMENT '首次入本原因码：wrong=答错 unanswered_exam=考试未作答 short_fail=简答 3 次未过',
  first_wrong_at    DATETIME(3)     NOT NULL COMMENT '首次入本时间（UTC）',
  last_wrong_at     DATETIME(3)     NOT NULL COMMENT '最近答错时间（UTC，排序/复习用）',
  deleted           TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=在本中 1=已移除（移除后再错恢复本行并累计错误次数）',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_wq_student_question (student_id, question_id),
  KEY idx_wq_student_status (student_id, mastery_status, last_wrong_at),
  KEY idx_wq_question (question_id, error_count),
  CONSTRAINT chk_wq_streak CHECK (correct_streak >= 0 AND correct_streak <= 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='错题本表（自动入本/手动修正/批量操作；改状态与纠正进度同口径联动）';

-- =====================================================================
-- 五、面试域（模板 / 会话 / 报告 / 推荐）
-- =====================================================================

-- ----------------------------
-- 28. 面试模板（六要素配置，引用关系）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_template (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_name    VARCHAR(100)    NOT NULL COMMENT '模板名称',
  route_id         BIGINT UNSIGNED NOT NULL COMMENT '方向=路线 ID（逻辑关联 route.id）',
  stage_id         BIGINT UNSIGNED NOT NULL COMMENT '阶段 ID（逻辑关联 stage.id）',
  difficulty       VARCHAR(20)     NOT NULL DEFAULT 'medium' COMMENT '难度：easy=简单 medium=中等 hard=困难',
  question_count   INT             NOT NULL DEFAULT 10 COMMENT '题目数量档位：3/5/8/10/15（默认 10，档位取值由应用层校验）',
  scope_mode       VARCHAR(10)     NOT NULL DEFAULT 'all' COMMENT '题目范围：all=全部知识点 spec=指定知识点（限定抽题池）',
  followup_enabled TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '追问开关：0=普通模式 1=追问模式（AI 追问 1~2 轮）',
  followup_rounds  TINYINT         NOT NULL DEFAULT 1 COMMENT '追问轮数：1~2',
  status           VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 published=已发布 offline=已下线（模板池空态拦截创建）',
  create_user       BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  update_user       BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  deleted          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_it_route_status (route_id, status),
  KEY idx_it_stage (stage_id, difficulty),
  CONSTRAINT chk_it_followup CHECK (followup_rounds >= 1 AND followup_rounds <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试模板表（修改模板不影响历史面试记录）';

-- ----------------------------
-- 29. 模板评分维度（多选，引用维度库并快照名称）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_template_dimension (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_id   BIGINT UNSIGNED NOT NULL COMMENT '模板 ID（逻辑关联 interview_template.id）',
  dimension_id  BIGINT UNSIGNED NOT NULL COMMENT '评分维度 ID（逻辑关联 ai_score_dimension.id，仅取维度库，2026-12-09 拍板不设自由维度）',
  dimension_name VARCHAR(50)    NOT NULL COMMENT '维度名称快照（改维度库不影响模板与历史报告）',
  sort_order    TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_itd_template_name (template_id, dimension_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试模板评分维度表';

-- ----------------------------
-- 30. 模板题目范围-指定知识点（scope_mode=spec 时生效）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_template_scope (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_id       BIGINT UNSIGNED NOT NULL COMMENT '模板 ID（逻辑关联 interview_template.id）',
  knowledge_point_id BIGINT UNSIGNED NOT NULL COMMENT '知识点 ID（逻辑关联 knowledge_point.id，圈选限定抽题池）',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_its_template_kp (template_id, knowledge_point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试模板题目范围表（指定知识点圈选）';

-- ----------------------------
-- 31. 面试会话（创建即扣配额；模板配置快照；状态机宿主=主服务）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_session (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id          BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  template_id         BIGINT UNSIGNED NOT NULL COMMENT '引用模板 ID（逻辑关联 interview_template.id，改模板不影响本会话）',
  route_id            BIGINT UNSIGNED NOT NULL COMMENT '方向快照：路线 ID（逻辑关联 route.id）',
  stage_id            BIGINT UNSIGNED NOT NULL COMMENT '阶段快照：阶段 ID（逻辑关联 stage.id）',
  route_name          VARCHAR(100)    NOT NULL COMMENT '方向名称快照（报告 同方向对比 口径依据）',
  stage_name          VARCHAR(100)    NOT NULL COMMENT '阶段名称快照',
  difficulty          VARCHAR(20)     NOT NULL COMMENT '难度快照：easy/medium/hard',
  question_count      INT             NOT NULL DEFAULT 10 COMMENT '实际题目数（组卷成功后的题量）',
  followup_enabled    TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '追问模式快照：0=普通 1=追问',
  followup_rounds     TINYINT         NOT NULL DEFAULT 1 COMMENT '追问轮数快照：1~2',
  scope_mode          VARCHAR(10)     NOT NULL DEFAULT 'all' COMMENT '题目范围快照：all/spec',
  jd_text             TEXT            DEFAULT NULL COMMENT '粘贴的 JD 文本（画像+JD 生成面试依据）',
  status              VARCHAR(20)     NOT NULL DEFAULT 'in_progress' COMMENT '会话状态：in_progress=进行中 completed=已完成 terminated=已终止（提前结束/异常终止）',
  current_seq         INT             NOT NULL DEFAULT 1 COMMENT '当前题号（断线恢复/超时推进定位）',
  question_deadline_at DATETIME(3)    DEFAULT NULL COMMENT '当前题作答截止时间（UTC，单题 5 分钟；D20 懒检查+每分钟兜底扫描）',
  answered_count      INT             NOT NULL DEFAULT 0 COMMENT '已作答题数',
  total_duration_sec  INT             DEFAULT NULL COMMENT '面试用时（秒）',
  overall_score       DECIMAL(5,2)    DEFAULT NULL COMMENT '综合评分（百分制=各题得分均值×10，未作答计 0 分入均值）',
  grade               VARCHAR(20)     DEFAULT NULL COMMENT '等级：excellent=优秀（≥85） good=良好（70~84） pass=合格（60~69） needs_improvement=待提升（<60）',
  end_reason          VARCHAR(20)     DEFAULT NULL COMMENT '结束原因：all_done=全部答完 early_end=提前结束 timeout=末题超时 error=异常终止',
  started_at          DATETIME(3)     NOT NULL COMMENT '开始时间（UTC）',
  finished_at         DATETIME(3)     DEFAULT NULL COMMENT '结束时间（UTC）',
  deleted             TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_isn_student_status (student_id, status),
  KEY idx_isn_timeout_scan (status, question_deadline_at),
  KEY idx_isn_trend (student_id, route_id, finished_at),
  CONSTRAINT chk_isn_followup CHECK (followup_rounds >= 1 AND followup_rounds <= 2),
  CONSTRAINT chk_isn_overall CHECK (overall_score IS NULL OR (overall_score >= 0 AND overall_score <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试会话表（每日配额 5 次存 Redis 日期 key，不落库；创建成功即扣）';

-- ----------------------------
-- 32. 面试题目行（题干快照 + 逐题评分 + 低置信度标注）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_question (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id          BIGINT UNSIGNED NOT NULL COMMENT '会话 ID（逻辑关联 interview_session.id）',
  seq                 INT             NOT NULL COMMENT '题序（1..N）',
  question_id         BIGINT UNSIGNED NOT NULL COMMENT '抽题来源题目 ID（逻辑关联 question.id，面试题库已上架题）',
  question_version_id BIGINT UNSIGNED NOT NULL COMMENT '抽题版本 ID（逻辑关联 question_version.id）',
  question_stem       TEXT            NOT NULL COMMENT '题干快照（历史回看/报告核对不受题库变更影响）',
  score               DECIMAL(4,1)    NOT NULL DEFAULT 0 COMMENT '本题得分（0~10；未作答/超时计 0 分入均值）',
  is_answered         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否作答：0=未作答 1=已作答',
  is_timeout          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否超时未作答（单题 5 分钟）',
  answer_content      TEXT            DEFAULT NULL COMMENT '学员最终作答内容快照（报告核对/申诉依据）',
  answer_duration_sec INT             DEFAULT NULL COMMENT '作答用时（秒）',
  ai_feedback         TEXT            DEFAULT NULL COMMENT '逐题反馈：作答评价与改进建议',
  hit_points          JSON            DEFAULT NULL COMMENT '命中要点 JSON 数组（简答 AI 判分）',
  miss_points         JSON            DEFAULT NULL COMMENT '遗漏要点 JSON 数组（简答 AI 判分）',
  confidence          DECIMAL(3,2)    DEFAULT NULL COMMENT 'AI 判分置信度 0~1（简答）',
  is_low_confidence   TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '低置信度判分标注：1=报告显示标注并引导申诉（FR-RPT-03）',
  scoring_status      VARCHAR(20)     NOT NULL DEFAULT 'pending' COMMENT '判分状态：pending=评分中 graded=已判分 failed=判分失败（可手动重试）',
  answered_at         DATETIME(3)     DEFAULT NULL COMMENT '作答时间（UTC）',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_iq_session_seq (session_id, seq),
  KEY idx_iq_question (question_id),
  CONSTRAINT chk_iq_score CHECK (score >= 0 AND score <= 10),
  CONSTRAINT chk_iq_confidence CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试题目行表（追问不建行，作为消息挂本行）';

-- ----------------------------
-- 33. 面试逐题维度分（AI 逐题输出，报告分项分聚合依据）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_question_dim_score (
  id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  interview_question_id BIGINT UNSIGNED NOT NULL COMMENT '面试题目行 ID（逻辑关联 interview_question.id）',
  dimension_name       VARCHAR(50)     NOT NULL COMMENT '评分维度名称快照',
  dim_score            DECIMAL(4,1)    NOT NULL COMMENT '该题本维度得分（0~10）',
  create_time           DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_iqds_question_dim (interview_question_id, dimension_name),
  CONSTRAINT chk_iqds_score CHECK (dim_score >= 0 AND dim_score <= 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试逐题维度分表';

-- ----------------------------
-- 34. 面试消息（对话流：提问/追问/作答/反馈/结束语；回放与断线恢复依据）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_message (
  id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id           BIGINT UNSIGNED NOT NULL COMMENT '会话 ID（逻辑关联 interview_session.id）',
  seq                  INT             NOT NULL COMMENT '消息序号（会话内递增）',
  interview_question_id BIGINT UNSIGNED DEFAULT NULL COMMENT '所属题目行 ID（逻辑关联 interview_question.id；开场白/结束语为 NULL）',
  role                 VARCHAR(20)     NOT NULL COMMENT '角色：ai=AI 面试官 student=学员',
  msg_type             VARCHAR(20)     NOT NULL COMMENT '消息类型：question=提问 followup=追问 answer=作答 feedback=反馈 end=结束语 system=系统提示',
  content              TEXT            NOT NULL COMMENT '消息内容（流式输出完成后落库全文）',
  create_time           DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_im_session_seq (session_id, seq),
  KEY idx_im_question (interview_question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试消息表（面试回放 P1 同源）';

-- ----------------------------
-- 35. 面试报告（即时生成，无需人工审核；改分联动重算标记）
-- ----------------------------
CREATE TABLE IF NOT EXISTS interview_report (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id     BIGINT UNSIGNED NOT NULL COMMENT '会话 ID（逻辑关联 interview_session.id，一场一份）',
  student_id     BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（冗余，逻辑关联 student.id）',
  overall_score  DECIMAL(5,2)    NOT NULL COMMENT '综合评分（百分制=各题均值×10）',
  grade          VARCHAR(20)     NOT NULL COMMENT '等级：excellent/good/pass/needs_improvement',
  answered_count INT             NOT NULL DEFAULT 0 COMMENT '答题数量',
  total_count    INT             NOT NULL DEFAULT 0 COMMENT '总题数',
  duration_sec   INT             DEFAULT NULL COMMENT '面试时长（秒）',
  trend_vs_prev  VARCHAR(20)     DEFAULT NULL COMMENT '相比上次趋势：up=提升 down=下降 flat=持平（同方向最近一场）',
  prev_session_id BIGINT UNSIGNED DEFAULT NULL COMMENT '对比场次 ID（逻辑关联 interview_session.id）',
  prev_score     DECIMAL(5,2)    DEFAULT NULL COMMENT '对比场次综合评分快照',
  is_rescored    TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '申诉改分联动重算标记：1=已按复核改分重算（DQ-1=A；对应 review_result=rescored）',
  generated_at   DATETIME(3)     NOT NULL COMMENT '报告生成时间（UTC）',
  deleted        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ir_session (session_id),
  KEY idx_ir_student (student_id, generated_at),
  CONSTRAINT chk_ir_overall CHECK (overall_score >= 0 AND overall_score <= 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='面试报告表（报告整体评分不支持人工复核）';

-- ----------------------------
-- 36. 报告分项（维度）分
-- ----------------------------
CREATE TABLE IF NOT EXISTS report_dimension_score (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  report_id       BIGINT UNSIGNED NOT NULL COMMENT '报告 ID（逻辑关联 interview_report.id）',
  dimension_name  VARCHAR(50)     NOT NULL COMMENT '评分维度名称快照',
  dimension_score DECIMAL(5,2)    DEFAULT NULL COMMENT '分项分（百分制=该维度各题维度分均值×10；无作答题为 NULL 显示 —）',
  sort_order      TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rds_report_dim (report_id, dimension_name),
  CONSTRAINT chk_rds_score CHECK (dimension_score IS NULL OR (dimension_score >= 0 AND dimension_score <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='报告分项评分表';

-- ----------------------------
-- 37. 报告优势与待提升条目
-- ----------------------------
CREATE TABLE IF NOT EXISTS report_advice (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  report_id  BIGINT UNSIGNED NOT NULL COMMENT '报告 ID（逻辑关联 interview_report.id）',
  advice_type VARCHAR(20)    NOT NULL COMMENT '类型：strength=优势 weakness=待提升',
  content    VARCHAR(500)    NOT NULL COMMENT '内容（待提升=问题描述）',
  suggestion VARCHAR(500)    DEFAULT NULL COMMENT '指导性建议（待提升项一句建议；优势项可空）',
  sort_order TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_ra_report (report_id, advice_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='报告优势/待提升条目表';

-- ----------------------------
-- 38. 报告知识漏洞
-- ----------------------------
CREATE TABLE IF NOT EXISTS report_knowledge_gap (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  report_id         BIGINT UNSIGNED NOT NULL COMMENT '报告 ID（逻辑关联 interview_report.id）',
  knowledge_point_id BIGINT UNSIGNED DEFAULT NULL COMMENT '关联知识点 ID（逻辑关联 knowledge_point.id，可空）',
  gap_name          VARCHAR(100)    NOT NULL COMMENT '知识漏洞名称快照（知识点标签）',
  suggestion        VARCHAR(500)    DEFAULT NULL COMMENT '编号式改进建议',
  sort_order        TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_rkg_report (report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='报告知识漏洞表';

-- ----------------------------
-- 39. 报告推荐项（AI+RAG 带理由，跳转路线/课程/练习）
-- ----------------------------
CREATE TABLE IF NOT EXISTS report_recommendation (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  report_id   BIGINT UNSIGNED NOT NULL COMMENT '报告 ID（逻辑关联 interview_report.id）',
  target_type VARCHAR(20)     NOT NULL COMMENT '推荐目标类型：route=路线 course=课程 practice=练习 knowledge=知识点',
  target_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '目标实体 ID（逻辑关联 route/course/knowledge_point.id；练习跳转为 NULL）',
  target_name VARCHAR(200)    NOT NULL COMMENT '目标名称快照',
  target_ref  VARCHAR(100)    DEFAULT NULL COMMENT '练习跳转参数串（如知识点筛选参数，FR-REC-03）',
  reason      TEXT            NOT NULL COMMENT '推荐理由（必须附理由；依据=画像+面试表现+JD，RAG 检索）',
  source      VARCHAR(20)     NOT NULL DEFAULT 'ai' COMMENT '来源：ai=AI 生成 rule=规则兜底',
  sort_order  TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_rr_report (report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='报告推荐项表（首页轻推荐为规则实时生成，不落库）';

-- =====================================================================
-- 六、申诉域
-- =====================================================================

-- ----------------------------
-- 40. 申诉工单（范围仅限简答题 AI 判分）
-- ----------------------------
CREATE TABLE IF NOT EXISTS appeal (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id     BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  source_type    VARCHAR(20)     NOT NULL COMMENT '申诉来源：practice=练习/考试简答 interview=面试简答',
  source_id      BIGINT UNSIGNED NOT NULL COMMENT '来源记录 ID（practice=interview 时分别为 practice_answer.id / interview_question.id；挂最终判分记录）',
  question_id    BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（冗余，逻辑关联 question.id，统计用）',
  original_score DECIMAL(4,1)    NOT NULL COMMENT '原判分（留痕五字段之一）',
  appeal_reason  VARCHAR(1000)   NOT NULL COMMENT '申诉理由（必填）',
  status         VARCHAR(20)     NOT NULL DEFAULT 'pending' COMMENT '状态：pending=待复核 reviewed=已复核',
  review_result  VARCHAR(20)     DEFAULT NULL COMMENT '复核结果：maintained=维持原判分 rescored=已改分',
  final_score    DECIMAL(4,1)    DEFAULT NULL COMMENT '最终得分（改分后=改判分；维持=原判分）',
  review_reason  VARCHAR(1000)   DEFAULT NULL COMMENT '复核理由（status=reviewed 时必填，应用层校验）',
  reviewer_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '复核人（逻辑关联 sys_user.id，留痕五字段之一）',
  reviewed_at    DATETIME(3)     DEFAULT NULL COMMENT '复核时间（UTC，留痕五字段之一）',
  deleted        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ap_source (source_type, source_id),
  KEY idx_ap_status (status, create_time),
  KEY idx_ap_student (student_id),
  KEY idx_ap_reviewer (reviewer_id),
  CONSTRAINT chk_ap_original CHECK (original_score >= 0 AND original_score <= 10),
  CONSTRAINT chk_ap_final CHECK (final_score IS NULL OR (final_score >= 0 AND final_score <= 10))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='申诉工单表（改分联动修正错题本/练习统计/面试报告）';

-- =====================================================================
-- 七、AI 配置域
-- =====================================================================

-- ----------------------------
-- 41. AI 功能点配置（开关/模型参数/当前提示词版本）
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_function_config (
  id                     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  function_code          VARCHAR(50)     NOT NULL COMMENT '功能点编码：grading=判分 interview_chat=面试提问追问 report_gen=报告生成 recommendation=推荐',
  function_name          VARCHAR(50)     NOT NULL COMMENT '功能点名称',
  enabled                TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '功能开关：0=关闭（前台入口隐藏并提示功能暂不可用） 1=开启',
  current_prompt_version_id BIGINT UNSIGNED DEFAULT NULL COMMENT '当前生效提示词版本 ID（逻辑关联 ai_prompt_version.id；切换仅对新会话生效）',
  model_name             VARCHAR(50)     DEFAULT NULL COMMENT '模型名（通义千问，可切换）',
  temperature            DECIMAL(3,2)    DEFAULT NULL COMMENT '温度参数 0~2',
  max_tokens             INT             DEFAULT NULL COMMENT '最大输出 token 数',
  extra_params           JSON            DEFAULT NULL COMMENT '其余模型参数 JSON（明确约定的结构化存储）',
  update_user            BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time             DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time             DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_afc_function (function_code),
  CONSTRAINT chk_afc_temperature CHECK (temperature IS NULL OR (temperature >= 0 AND temperature <= 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 功能点配置表';

-- ----------------------------
-- 42. AI 提示词版本（历史版本不可变，切换留痕走操作日志）
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_prompt_version (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  function_code VARCHAR(50)     NOT NULL COMMENT '功能点编码（同 ai_function_config.function_code）',
  version_no    INT             NOT NULL COMMENT '版本号（功能点内从 1 递增）',
  prompt_content TEXT           NOT NULL COMMENT '提示词全文',
  remark        VARCHAR(500)    DEFAULT NULL COMMENT '版本说明',
  create_user    BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  create_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_apv_function_version (function_code, version_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 提示词版本表';

-- ----------------------------
-- 43. 评分维度库（BR-AI-02 评分维度与评分标准维护）
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_score_dimension (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  dimension_code   VARCHAR(50)     NOT NULL COMMENT '维度编码（如 knowledge_depth）',
  dimension_name   VARCHAR(50)     NOT NULL COMMENT '维度名称（如 知识深度/逻辑表达/实战经验/岗位匹配）',
  scoring_standard TEXT            DEFAULT NULL COMMENT '评分标准说明',
  sort_order       TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  status           VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=正常 disabled=停用',
  deleted          BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  create_user       BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人（逻辑关联 sys_user.id）',
  update_user       BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_asd_code (dimension_code, deleted),
  UNIQUE KEY uk_asd_name (dimension_name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 评分维度库表';

-- =====================================================================
-- 八、可观测域（操作日志 / AI 调用日志 / 行为埋点）
-- =====================================================================

-- ----------------------------
-- 44. 操作日志（关键操作审计，只读留痕）
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_oper_log (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  module         VARCHAR(50)     NOT NULL COMMENT '操作模块：content/question/interview/student/appeal/system 等',
  action         VARCHAR(50)     NOT NULL COMMENT '操作动作：create/update/delete/audit/publish/import/export/reset 等',
  method         VARCHAR(10)     DEFAULT NULL COMMENT 'HTTP 方法',
  url            VARCHAR(200)    DEFAULT NULL COMMENT '请求 URL',
  request_params TEXT            DEFAULT NULL COMMENT '请求参数摘要（敏感字段应用层脱敏）',
  operator_type  VARCHAR(20)     NOT NULL COMMENT '操作人类型：student=学员 admin=后台用户 system=系统任务',
  operator_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '操作人 ID（逻辑关联 student.id / sys_user.id）',
  operator_name  VARCHAR(50)     DEFAULT NULL COMMENT '操作人名称快照',
  ip             VARCHAR(50)     DEFAULT NULL COMMENT '请求 IP',
  duration_ms    INT             DEFAULT NULL COMMENT '耗时（毫秒）',
  exec_status    VARCHAR(20)     NOT NULL DEFAULT 'success' COMMENT '执行结果：success=成功 failure=失败',
  error_msg      VARCHAR(500)    DEFAULT NULL COMMENT '失败原因',
  create_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_ol_module (module, create_time),
  KEY idx_ol_operator (operator_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志表（只读留痕，不设删除与批量）';

-- ----------------------------
-- 45. AI 调用日志（结果含 成功/失败/超时/拒绝执行/mock）
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_call_log (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  function_code    VARCHAR(50)     NOT NULL COMMENT '功能点：grading/interview_chat/report_gen/recommendation 等',
  action           VARCHAR(50)     NOT NULL COMMENT '动作：判分/提问/追问/生成报告/推荐/抽题等',
  model_name       VARCHAR(50)     DEFAULT NULL COMMENT '实际调用模型名',
  prompt_version_id BIGINT UNSIGNED DEFAULT NULL COMMENT '提示词版本 ID（逻辑关联 ai_prompt_version.id）',
  duration_ms      INT             NOT NULL DEFAULT 0 COMMENT '耗时（毫秒）',
  result           VARCHAR(20)     NOT NULL COMMENT '结果：success=成功 failure=失败 timeout=超时 rejected=拒绝执行（注入防护） mock=Mock 降级',
  retry_count      TINYINT         NOT NULL DEFAULT 0 COMMENT '重试次数（失败自动重试 1 次口径）',
  operator_type    VARCHAR(20)     NOT NULL COMMENT '操作人类型：student/admin/system',
  operator_id      BIGINT UNSIGNED DEFAULT NULL COMMENT '操作人 ID',
  operator_name    VARCHAR(50)     DEFAULT NULL COMMENT '操作人名称快照',
  related_type     VARCHAR(30)     DEFAULT NULL COMMENT '关联业务对象类型：answer/interview_session/report 等',
  related_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '关联业务对象 ID',
  error_msg        VARCHAR(500)    DEFAULT NULL COMMENT '失败/拒绝原因',
  create_time       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_acl_function (function_code, create_time),
  KEY idx_acl_operator (operator_id, create_time),
  KEY idx_acl_related (related_type, related_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 调用日志表（BR-SYS-05 三入口查看，支撑看板 AI 质量指标）';

-- ----------------------------
-- 46. 行为埋点流水（时间戳+知识点标签，供个人记录/看板/趋势）
-- ----------------------------
CREATE TABLE IF NOT EXISTS user_behavior_log (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id          BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 student.id）',
  behavior_type       VARCHAR(30)     NOT NULL COMMENT '行为类型：learning=学习 practice=练习 exam=考试 wrongbook=错题复习 interview=面试 report=查看报告 appeal=申诉',
  ref_type            VARCHAR(30)     DEFAULT NULL COMMENT '关联对象类型：course/practice_session/interview_session 等',
  ref_id              BIGINT UNSIGNED DEFAULT NULL COMMENT '关联对象 ID',
  knowledge_point_ids JSON            DEFAULT NULL COMMENT '知识点标签 ID 数组 JSON（明确约定的结构化存储）',
  create_time          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '行为时间（UTC，活跃学员按日统计依据）',
  PRIMARY KEY (id),
  KEY idx_ubl_student (student_id, create_time),
  KEY idx_ubl_type (behavior_type, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='行为埋点流水表（D11 AOP 切面统一记录，禁止散点埋点）';

-- =====================================================================
-- 九、系统设置与实验分组（P1）
-- =====================================================================

-- ----------------------------
-- 47. 系统设置（P1，BR-P1-06）
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_setting (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  setting_key  VARCHAR(50)     NOT NULL COMMENT '配置键：platform_name/platform_description/logo_url/default_avatar_url',
  setting_value VARCHAR(500)   DEFAULT NULL COMMENT '配置值',
  description  VARCHAR(200)    DEFAULT NULL COMMENT '配置说明',
  update_user  BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ss_key (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统设置表（P1）';

-- ----------------------------
-- 48. 实验（P1，BR-P1-07 仅分组配置管理，不做分流）
-- ----------------------------
CREATE TABLE IF NOT EXISTS experiment (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  experiment_name VARCHAR(100)    NOT NULL COMMENT '实验名称',
  description     VARCHAR(500)    DEFAULT NULL COMMENT '实验说明',
  status          VARCHAR(20)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft=草稿 active=启用 closed=已关闭',
  deleted         BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，允许删除后重建）',
  update_user      BIGINT UNSIGNED DEFAULT NULL COMMENT '最近修改人（逻辑关联 sys_user.id）',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_exp_name (experiment_name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='实验表（P1，仅配置管理）';

-- ----------------------------
-- 49. 实验分组（P1）
-- ----------------------------
CREATE TABLE IF NOT EXISTS experiment_group (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  experiment_id  BIGINT UNSIGNED NOT NULL COMMENT '实验 ID（逻辑关联 experiment.id）',
  group_name     VARCHAR(50)     NOT NULL COMMENT '分组名称（如 A 组/B 组）',
  group_code     VARCHAR(50)     NOT NULL COMMENT '分组编码',
  description    VARCHAR(500)    DEFAULT NULL COMMENT '分组说明',
  sort_order     TINYINT         NOT NULL DEFAULT 0 COMMENT '展示顺序',
  create_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_eg_experiment_code (experiment_id, group_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='实验分组表（P1，不做分流无成员表）';

-- =====================================================================
-- 十、模型评测（P1，BR-P1-05）
-- =====================================================================

-- ----------------------------
-- 50. 评测集
-- ----------------------------
CREATE TABLE IF NOT EXISTS eval_set (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  set_name    VARCHAR(100)    NOT NULL COMMENT '评测集名称',
  eval_type   VARCHAR(30)     NOT NULL COMMENT '评测类型：grading_accuracy=简答判分准确性 score_consistency=面试评分一致性',
  description VARCHAR(500)    DEFAULT NULL COMMENT '评测集说明',
  status      VARCHAR(20)     NOT NULL DEFAULT 'active' COMMENT '状态：active=可用 disabled=停用',
  deleted     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模型评测集表（P1）';

-- ----------------------------
-- 51. 评测集条目
-- ----------------------------
CREATE TABLE IF NOT EXISTS eval_set_item (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  eval_set_id       BIGINT UNSIGNED NOT NULL COMMENT '评测集 ID（逻辑关联 eval_set.id）',
  question_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '关联简答题 ID（逻辑关联 question.id，可空=自定义样本）',
  question_version_id BIGINT UNSIGNED DEFAULT NULL COMMENT '关联题目版本 ID（逻辑关联 question_version.id）',
  input_content     TEXT            NOT NULL COMMENT '评测输入（学员答案/面试作答样本）',
  expected_result   JSON            NOT NULL COMMENT '期望结果 JSON：{expected_score, hit_points, ...}',
  sort_order        INT             NOT NULL DEFAULT 0 COMMENT '顺序',
  create_time        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_esi_set (eval_set_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模型评测集条目表（P1）';

-- ----------------------------
-- 52. 评测执行任务
-- ----------------------------
CREATE TABLE IF NOT EXISTS eval_task (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  eval_set_id BIGINT UNSIGNED NOT NULL COMMENT '评测集 ID（逻辑关联 eval_set.id）',
  executed_by BIGINT UNSIGNED NOT NULL COMMENT '执行人（逻辑关联 sys_user.id，内容运营）',
  status      VARCHAR(20)     NOT NULL DEFAULT 'running' COMMENT '状态：running=执行中 completed=已完成 failed=失败',
  metrics     JSON            DEFAULT NULL COMMENT '指标输出 JSON：{accuracy, consistency, ...}（基线值开发阶段定）',
  started_at  DATETIME(3)     DEFAULT NULL COMMENT '开始时间（UTC）',
  finished_at DATETIME(3)     DEFAULT NULL COMMENT '结束时间（UTC）',
  create_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_et_set (eval_set_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模型评测任务表（P1）';

-- ----------------------------
-- 53. 评测逐条结果
-- ----------------------------
CREATE TABLE IF NOT EXISTS eval_task_result (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  eval_task_id    BIGINT UNSIGNED NOT NULL COMMENT '评测任务 ID（逻辑关联 eval_task.id）',
  eval_set_item_id BIGINT UNSIGNED NOT NULL COMMENT '评测条目 ID（逻辑关联 eval_set_item.id）',
  actual_result   JSON            NOT NULL COMMENT '实际结果 JSON：{actual_score, hit_points, ...}',
  is_pass         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否达标：0=否 1=是',
  score_diff      DECIMAL(4,1)    DEFAULT NULL COMMENT '得分偏差（实际-期望）',
  create_time      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_etr_task_item (eval_task_id, eval_set_item_id),
  KEY idx_etr_task (eval_task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='模型评测结果表（P1）';

-- =====================================================================
-- 十一、AI 辅助（P1，BR-P1-02~04：AI 草稿须人工审核后发布）
-- =====================================================================

-- ----------------------------
-- 54. AI 辅助任务
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_assist_task (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  task_type     VARCHAR(30)     NOT NULL COMMENT '任务类型：question_draft=出题草稿 tag_suggest=标签建议 duplicate_check=重复题检测',
  input_params  JSON            DEFAULT NULL COMMENT '输入参数 JSON（如目标知识点/难度）',
  output_result JSON            NOT NULL COMMENT 'AI 输出 JSON（草稿/标签建议/疑似重复对），须人工确认',
  status        VARCHAR(20)     NOT NULL DEFAULT 'pending' COMMENT '处理状态：pending=待人工处理 confirmed=已确认（出题草稿转题目走审核） rejected=已驳回',
  handled_by    BIGINT UNSIGNED DEFAULT NULL COMMENT '处理人（逻辑关联 sys_user.id）',
  handled_at    DATETIME(3)     DEFAULT NULL COMMENT '处理时间（UTC）',
  create_user    BIGINT UNSIGNED DEFAULT NULL COMMENT '发起人（逻辑关联 sys_user.id）',
  create_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  update_time    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (id),
  KEY idx_aat_type_status (task_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 辅助任务表（P1，AI 草稿必须人工审核后发布）';

-- =====================================================================
-- 建表脚本完（共 54 张表）
-- 种子数据不在本脚本，走 scripts/seed/ 独立导入（验收 9.2）
-- =====================================================================
