package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * C 端课程详情（C-A3-03 响应；失效课程本接口 404 FR-ROUTE-06）。
 * progress：登录态=StudentProgressVo/null，未登录=LoginRequiredVo。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端课程详情")
public class StudentCourseDetailVo {

    /** 课程 ID */
    @Schema(description = "课程 ID")
    private Long id;
    /** 课程名称 */
    @Schema(description = "课程名称")
    private String courseName;
    /** 课程描述 */
    @Schema(description = "课程描述")
    private String description;
    /** 状态（仅 published 可见） */
    @Schema(description = "状态（仅 published 可见）")
    private ContentStatus status;
    /** 所属阶段 ID */
    @Schema(description = "所属阶段 ID")
    private Long stageId;
    /** 视频信息（前端按 bv_code 外链跳转） */
    @Schema(description = "视频信息（前端按 bv_code 外链跳转）")
    private StudentVideoVo video;
    /** 知识点标签 */
    @Schema(description = "知识点标签")
    private List<StudentKnowledgePointVo> knowledgePoints;
    /** 本人进度（登录态=进度/null，未登录={login_required:true}） */
    @Schema(description = "本人进度（登录态=进度/null，未登录=login_required）")
    private Object progress;
}
