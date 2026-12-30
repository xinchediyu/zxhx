package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量导入预检结果（B-B2-05 响应，错误阻断/警告放行）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "批量导入预检结果")
public class ImportPreviewVo {

    /** 总行数 */
    @Schema(description = "总行数")
    private Integer totalRows;
    /** 校验通过行数 */
    @Schema(description = "校验通过行数")
    private Integer okRows;
    /** 错误行（阻断，整份拒绝） */
    @Schema(description = "错误行（阻断，整份拒绝）")
    private List<ImportErrorRow> errorRows;
    /** 警告行（放行，确认后导入） */
    @Schema(description = "警告行（放行，确认后导入）")
    private List<ImportWarningRow> warningRows;
    /** 逐行明细（action：new=新增 duplicate=库内重复） */
    @Schema(description = "逐行明细（action：new/duplicate）")
    private List<ImportItem> items;
    /** 预检批次 ID（commit 用，Redis 暂存 30 分钟） */
    @Schema(description = "预检批次 ID（commit 用，Redis 暂存 30 分钟）")
    private String batchId;

    /**
     * 错误行
     *
     * @param rowNo Excel 行号
     * @param field 出错字段
     * @param message 错误原因
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "错误行")
    public static class ImportErrorRow {
        @Schema(description = "Excel 行号")
        private Integer rowNo;
        @Schema(description = "出错字段")
        private String field;
        @Schema(description = "错误原因")
        private String message;
    }

    /**
     * 警告行
     *
     * @param rowNo Excel 行号
     * @param message 警告原因
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "警告行")
    public static class ImportWarningRow {
        @Schema(description = "Excel 行号")
        private Integer rowNo;
        @Schema(description = "警告原因")
        private String message;
    }

    /**
     * 行明细
     *
     * @param rowNo Excel 行号
     * @param bvCode BV 号
     * @param title 视频名称
     * @param action 动作：new=新增 duplicate=库内重复
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "行明细")
    public static class ImportItem {
        @Schema(description = "Excel 行号")
        private Integer rowNo;
        @Schema(description = "BV 号")
        private String bvCode;
        @Schema(description = "视频名称")
        private String title;
        @Schema(description = "动作：new/duplicate")
        private String action;
    }
}
