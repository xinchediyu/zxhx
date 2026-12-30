package com.skillroute.constant;

/**
 * 内容管理域业务消息（学科/阶段/课程/知识点/路线/状态级联，2026-12-28 重构收口）。
 * 动态消息为 %d 模板，调用处 String.format 填充。
 */
public interface ContentMessageConstant {

    // ---- 状态机与发布守卫（B-B1-23，测试断言文案，逐字保留） ----
    String STATE_TRANSITION_INVALID = "当前状态不允许该流转";
    String GUARD_SUBJECT_FOR_STAGE = "所属学科未发布，请先发布学科后再发布阶段";
    String GUARD_STAGE_FOR_COURSE = "所属阶段未发布，请先发布阶段后再发布课程";
    String GUARD_SUBJECT_FOR_COURSE = "所属学科未发布，请先发布学科后再发布课程";
    String GUARD_STAGE_FOR_DOMAIN = "所属阶段未发布，请先发布阶段后再发布知识域";
    String GUARD_SUBJECT_FOR_DOMAIN = "所属学科未发布，请先发布学科后再发布知识域";
    String GUARD_DOMAIN_FOR_TAG = "所属知识域未发布，请先发布知识域";
    String GUARD_STAGE_FOR_TAG = "所属阶段未发布，请先发布阶段后再发布最小标签";
    String GUARD_SUBJECT_FOR_TAG = "所属学科未发布，请先发布学科后再发布最小标签";
    String ROUTE_UNPUBLISHED_STAGES = "存在 %d 个未发布阶段，请先发布阶段后再发布路线";
    String ROUTE_UNPUBLISHED_SUBJECT = "存在未发布学科，请先发布学科后再发布路线";

    // ---- 名称唯一（409 30003） ----
    String SUBJECT_NAME_EXISTS = "学科名称已存在";
    String DOMAIN_NAME_EXISTS = "该学科下知识域名称已存在";
    String STAGE_NAME_EXISTS = "该学科下阶段名称已存在";
    String COURSE_NAME_EXISTS = "该阶段下课程名称已存在";
    String ROUTE_NAME_EXISTS = "路线名称已存在";
    String KP_SIBLING_NAME_EXISTS = "同级下知识点名称已存在";

    // ---- 归属不存在（404 30001） ----
    String SUBJECT_NOT_FOUND = "所属学科不存在或不可见";
    String STAGE_NOT_FOUND = "所属阶段不存在或不可见";
    String VIDEO_NOT_FOUND = "关联视频不存在或不可见";
    String NOT_IN_ROUTE = "未加入该路线";

    // ---- 删除/引用闸门（409 30004，%d 模板） ----
    String SUBJECT_HAS_STAGES = "其下仍有 %d 个阶段未删除，请先从下往上删除（阶段 → 学科）";
    String STAGE_REF_BY_ROUTES = "仍被 %d 条路线引用，请先调整路线编排后再删除";
    String STAGE_DELETE_GATE = "其下仍有 %s未删除，请先从下往上删除";
    String STAGE_DELETE_GATE_COURSES = "%d 门课程";
    String STAGE_DELETE_GATE_DOMAINS = "%d 个知识域";
    String KP_CHILDREN_EXIST = "存在 %d 个子级知识点，请先删除子级";
    String KP_REF_BY_QUESTIONS = "仍被 %d 道题目引用（含草稿/已下架），请先删除题目后再删除知识点";

    // ---- 参数校验 fieldErrors（400 20001） ----
    String CONTENT_TYPE_INVALID = "内容类型仅允许 subject/stage/course/knowledge-point/route";
    String KP_NOT_EXISTS = "知识点不存在";
    String KP_ONLY_CHILD = "仅可关联子级知识点";
    String KP_SUBJECT_MISMATCH = "知识点须与课程同学科";
    String STAGES_EMPTY = "阶段编排不能为空";
    String STAGE_INVALID = "存在无效阶段";
    String SORT_DUPLICATE = "排序号不可重复";
    String SUBJECT_ID_REQUIRED = "所属学科 ID 不能为空";
    String KP_NAME_STAGE_MATCH = "知识域名须与所属学科下的阶段同名";
    String KP_PARENT_REQUIRED = "二级知识点须指定父级一级点";
    String KP_PARENT_LEVEL1 = "父级须为一级知识点";
    String KP_PARENT_SUBJECT = "父级须与知识点同学科";
}
