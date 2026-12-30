package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * C 端课程条目（C-A3-02 路线详情 stages[].courses[] 元素）。
 * progress：登录态=StudentProgressVo/null，未登录=LoginRequiredVo。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端课程条目")
public class StudentCourseVo {

    /** 课程 ID */
    @Schema(description = "课程 ID")
    private Long id;
    /** 课程名称 */
    @Schema(description = "课程名称")
    private String courseName;
    /** 课程描述 */
    @Schema(description = "课程描述")
    private String description;
    /** 视频信息 */
    @Schema(description = "视频信息")
    private StudentVideoVo video;
    /** 知识点标签 */
    @Schema(description = "知识点标签")
    private List<StudentKnowledgePointVo> knowledgePoints;
    /** 本人进度（登录态=进度/null，未登录={login_required:true}） */
    @Schema(description = "本人进度（登录态=进度/null，未登录=login_required）")
    private Object progress;
}
