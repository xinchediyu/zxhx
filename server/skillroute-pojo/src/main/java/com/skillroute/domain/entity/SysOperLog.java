package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.ExecStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 操作日志（表 sys_oper_log，03 系统域；只读留痕，不设删除与批量）。
 */
@TableName("sys_oper_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "操作日志")
public class SysOperLog {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 操作模块：content/question/interview/student/appeal/system 等 */
    @Schema(description = "操作模块：content/question/interview/student/appeal/system 等")
    private String module;
    /** 操作动作：create/update/delete/audit/publish/import/export/reset 等 */
    @Schema(description = "操作动作：create/update/delete/audit/publish/import/export/reset 等")
    private String action;
    /** HTTP 方法（GET/POST/PUT/DELETE） */
    @Schema(description = "HTTP 方法（GET/POST/PUT/DELETE）")
    private String method;
    /** 请求 URL 路径 */
    @Schema(description = "请求 URL 路径")
    private String url;
    /** 请求参数摘要（敏感字段如密码在应用层脱敏后写入） */
    @Schema(description = "请求参数摘要（敏感字段如密码在应用层脱敏后写入）")
    private String requestParams;
    /** 操作人类型：student=学员 admin=后台用户 system=系统任务 */
    @Schema(description = "操作人类型：student=学员 admin=后台用户 system=系统任务")
    private String operatorType;
    /** 操作人 ID（逻辑关联 student.id / sys_user.id） */
    @Schema(description = "操作人 ID（逻辑关联 student.id / sys_user.id）")
    private Long operatorId;
    /** 操作人名称快照（用户名，防改名后日志失真） */
    @Schema(description = "操作人名称快照（用户名，防改名后日志失真）")
    private String operatorName;
    /** 请求 IP（经 X-Forwarded-For 取首个地址） */
    @Schema(description = "请求 IP（经 X-Forwarded-For 取首个地址）")
    private String ip;
    /** 处理耗时（毫秒） */
    @Schema(description = "处理耗时（毫秒）")
    private Integer durationMs;
    /** 执行结果：1=成功 2=失败（ExecStatus） */
    @Schema(description = "执行结果：1=成功 2=失败")
    private ExecStatus execStatus;
    /** 失败原因（成功为空） */
    @Schema(description = "失败原因（成功为空）")
    private String errorMsg;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
