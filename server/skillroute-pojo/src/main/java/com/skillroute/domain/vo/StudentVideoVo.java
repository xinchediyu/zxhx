package com.skillroute.domain.vo;

import com.skillroute.enums.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * C 端视频信息（C-A3-02/03 video 字段；前端按 bv_code 外链跳转，FR-AUTH-05）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端视频信息")
public class StudentVideoVo {

    /** BV 号（前端外链跳转用） */
    @Schema(description = "BV 号（前端外链跳转用）")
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
    /** 视频状态（C 端仅 normal 可见，失效课程已隐藏） */
    @Schema(description = "视频状态（C 端仅 normal 可见）")
    private VideoStatus videoStatus;
}
