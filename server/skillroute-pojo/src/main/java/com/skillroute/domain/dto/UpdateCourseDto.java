package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 课程修改请求（B-B1-12，同新增全字段选填；knowledge_point_ids 传入=全量覆盖）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程修改请求")
public class UpdateCourseDto {

    /** 课程名称（选填，同阶段内唯一） */
    @Size(max = 100, message = "课程名称长度须不超过 100 字")
    @Schema(description = "课程名称（选填，同阶段内唯一）")
    private String courseName;
    /** 所属阶段 ID（选填，须存在未删） */
    @Schema(description = "所属阶段 ID（选填，须存在未删）")
    private Long stageId;
    /** 课程描述（选填） */
    @Schema(description = "课程描述（选填）")
    private String description;
    /** B 站视频 ID（选填，须存在未删） */
    @Schema(description = "B 站视频 ID（选填，须存在未删）")
    private Long videoId;
    /** 关联知识点 ID 列表（选填，传入=全量覆盖关联） */
    @Size(max = 20, message = "知识点关联数须不超过 20 个")
    @Schema(description = "关联知识点 ID 列表（选填，传入=全量覆盖关联）")
    private List<Long> knowledgePointIds;
}
