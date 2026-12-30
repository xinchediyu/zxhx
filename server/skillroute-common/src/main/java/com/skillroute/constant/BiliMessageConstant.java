package com.skillroute.constant;

/**
 * B 站课程库域业务消息（录入/导入/失效检测/元数据拉取，2026-12-28 重构收口）。
 * 动态消息为 %d 模板，调用处 String.format 填充。
 */
public interface BiliMessageConstant {

    // ---- 引用闸门（409 30004） ----
    String VIDEO_REF_PUBLISHED = "被 %d 个已发布课程引用，请先解除引用";
    String VIDEO_REF_DRAFT = "被 %d 个草稿课程引用，确认删除请输入 confirm=true";

    // ---- 录入/元数据（503 50004 / 409 30003） ----
    String META_FETCH_FAILED = "视频元数据获取失败，请检查 BV 号";
    String BV_EXISTS = "BV 号已存在";

    // ---- Excel 导入（400 20003 整份拒绝） ----
    String IMPORT_FILE_EMPTY = "导入文件不能为空";
    String IMPORT_FILE_TOO_LARGE = "文件超过 5MB 上限，请分批导入";
    String IMPORT_ROWS_EXCEEDED = "行数超过 %d 上限，请分批导入";
    String EXCEL_NO_HEADER_ROW = "表格缺少表头行";
    String EXCEL_NO_BV_COLUMN = "表头缺少 BV 号列（列名须含 BV）";
    String EXCEL_FORMAT_INVALID = "文件格式不正确，请使用导入模板";

    // ---- 模板/检测/批次 ----
    String TEMPLATE_GENERATE_FAILED = "模板生成失败";
    String RECHECK_FAILED = "检测失败，请稍后重试";
    String IMPORT_BATCH_EXPIRED = "预检批次不存在或已过期，请重新上传";
    String IMPORT_BATCH_CORRUPT = "预检批次数据异常";
    String IMPORT_BATCH_SERIALIZE_FAILED = "预检批次序列化失败";
}
