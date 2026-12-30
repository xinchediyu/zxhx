package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * C 端路线详情（C-A3-02 响应）。
 * join_status：登录态=1=在学/2=已退出/null，未登录=LoginRequiredVo。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端路线详情")
public class StudentRouteDetailVo {

    /** 路线 ID */
    @Schema(description = "路线 ID")
    private Long id;
    /** 路线名称 */
    @Schema(description = "路线名称")
    private String routeName;
    /** 路线说明 */
    @Schema(description = "路线说明")
    private String description;
    /** 路线封面 URL */
    @Schema(description = "路线封面 URL")
    private String coverUrl;
    /** 状态（C 端仅 published 可见） */
    @Schema(description = "状态（C 端仅 published 可见）")
    private ContentStatus status;
    /** 阶段编排（按 sort_order 升序） */
    @Schema(description = "阶段编排（按 sort_order 升序）")
    private List<StudentStageVo> stages;
    /** 本人加入状态（登录态=1=在学/2=已退出/null，未登录=login_required） */
    @Schema(description = "本人加入状态（登录态=状态值，未登录=login_required）")
    private Object joinStatus;
}
