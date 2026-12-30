package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 课程新增请求（B-B1-11）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程新增请求")
public class CreateCourseDto {

    /** 课程名称（必填，≤100，同阶段内唯一） */
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 100, message = "课程名称长度须不超过 100 字")
    @Schema(description = "课程名称（必填，≤100，同阶段内唯一）")
    private String courseName;
    /** 所属阶段 ID（必填，须存在未删） */
    @NotNull(message = "所属阶段 ID 不能为空")
    @Schema(description = "所属阶段 ID（必填，须存在未删）")
    private Long stageId;
    /** 课程描述（选填） */
    @Schema(description = "课程描述（选填）")
    private String description;
    /** B 站视频 ID（必填，须存在未删） */
    @NotNull(message = "视频 ID 不能为空")
    @Schema(description = "B 站视频 ID（必填，须存在未删）")
    private Long videoId;
    /** 关联知识点 ID 列表（选填，≤20，须为子级且同学科） */
    @Size(max = 20, message = "知识点关联数须不超过 20 个")
    @Schema(description = "关联知识点 ID 列表（选填，≤20，须为子级且同学科）")
    private List<Long> knowledgePointIds;
}
