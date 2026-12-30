package com.skillroute.domain.vo;

import com.skillroute.enums.RouteJoinStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 我的在学路线（C-A3-06 列表项，退出记录一并返回进度保留）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "我的在学路线")
public class MyRouteVo {

    /** 在学关系 ID */
    @Schema(description = "在学关系 ID")
    private Long id;
    /** 状态：1=在学 2=已退出 */
    @Schema(description = "状态：1=在学 2=已退出")
    private RouteJoinStatus status;
    /** 加入时间（UTC） */
    @Schema(description = "加入时间（UTC）")
    private LocalDateTime joinTime;
    /** 退出时间（UTC，未退出为 NULL） */
    @Schema(description = "退出时间（UTC，未退出为 NULL）")
    private LocalDateTime exitTime;
    /** 路线信息 */
    @Schema(description = "路线信息")
    private RouteBrief route;
    /** 学习进度（失效隐藏课程不计分母，03 §5.8） */
    @Schema(description = "学习进度（失效隐藏课程不计分母）")
    private Progress progress;

    /**
     * 路线摘要
     *
     * @param id 路线 ID
     * @param routeName 路线名称
     * @param coverUrl 路线封面
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "路线摘要")
    public static class RouteBrief {
        @Schema(description = "路线 ID")
        private Long id;
        @Schema(description = "路线名称")
        private String routeName;
        @Schema(description = "路线封面")
        private String coverUrl;
    }

    /**
     * 进度统计
     *
     * @param completedCount 已学完课程数
     * @param totalCount 可见课程总数（失效隐藏不计）
     * @param rate 完成率（0~1，保留两位小数）
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "进度统计")
    public static class Progress {
        @Schema(description = "已学完课程数")
        private Long completedCount;
        @Schema(description = "可见课程总数（失效隐藏不计）")
        private Long totalCount;
        @Schema(description = "完成率（0~1）")
        private Double rate;
    }
}
