package com.skillroute.domain.vo;

import com.skillroute.enums.CourseProgressStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 继续学习区块（C-A2-01 continue_learning，登录态；无记录时为 null）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "继续学习区块")
public class ContinueLearningVo {

    /** 路线 ID */
    @Schema(description = "路线 ID")
    private Long routeId;
    /** 路线名称 */
    @Schema(description = "路线名称")
    private String routeName;
    /** 阶段 ID */
    @Schema(description = "阶段 ID")
    private Long stageId;
    /** 阶段名称 */
    @Schema(description = "阶段名称")
    private String stageName;
    /** 课程 ID */
    @Schema(description = "课程 ID")
    private Long courseId;
    /** 课程名称 */
    @Schema(description = "课程名称")
    private String courseName;
    /** 进度状态：1=已开始/2=已学完 */
    @Schema(description = "进度状态：1=已开始/2=已学完")
    private CourseProgressStatus progressStatus;
}
