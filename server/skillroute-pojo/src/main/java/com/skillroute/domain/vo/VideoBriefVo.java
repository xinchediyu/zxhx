package com.skillroute.domain.vo;

import com.skillroute.enums.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * B 站视频摘要（课程列表/详情内嵌 video 结构，B-B1-09/10）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频摘要")
public class VideoBriefVo {

    /** 视频 ID */
    @Schema(description = "视频 ID")
    private Long id;
    /** BV 号 */
    @Schema(description = "BV 号")
    private String bvCode;
    /** 视频标题 */
    @Schema(description = "视频标题")
    private String title;
    /** 封面 URL */
    @Schema(description = "封面 URL")
    private String coverUrl;
    /** 时长（秒） */
    @Schema(description = "时长（秒）")
    private Integer durationSec;
    /** UP 主名称 */
    @Schema(description = "UP 主名称")
    private String upName;
    /** 视频状态：1=正常 2=已失效（B 端标红提示） */
    @Schema(description = "视频状态：1=正常 2=已失效（B 端标红提示）")
    private VideoStatus videoStatus;
}
