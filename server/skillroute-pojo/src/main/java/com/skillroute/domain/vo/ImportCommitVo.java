package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量导入确认结果（B-B2-06 响应，整批事务回滚口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "批量导入确认结果")
public class ImportCommitVo {

    /** 成功写入行数 */
    @Schema(description = "成功写入行数")
    private Integer importedCount;
    /** 失败行（预检已拦截错误；commit 阶段再校验失败则整批回滚） */
    @Schema(description = "失败行（整批回滚口径）")
    private List<Object> failedRows;
}
