package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 学员首页聚合（C-A2-01 响应，匿名可调 FR-HOME-01~06）。
 * 五个个性化区块：登录态返回数据，未登录统一 {login_required:true}（FR-AUTH-05）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学员首页聚合")
public class HomeVo {

    /** 当前是否登录态 */
    @Schema(description = "当前是否登录态")
    private boolean login;
    /** 继续学习（登录=数据/无记录 null，未登录=login_required） */
    @Schema(description = "继续学习（登录=数据/null，未登录=login_required）")
    private Object continueLearning;
    /** 轻推荐（登录=条目列表，未登录=login_required；批 2 规则兜底 source=rule） */
    @Schema(description = "轻推荐（登录=条目列表，未登录=login_required）")
    private Object recommendations;
    /** 待复习错题（登录=数据，未登录=login_required） */
    @Schema(description = "待复习错题（登录=数据，未登录=login_required）")
    private Object wrongReview;
    /** 近期面试（登录=数据，未登录=login_required） */
    @Schema(description = "近期面试（登录=数据，未登录=login_required）")
    private Object aiInterview;
    /** 学习进度统计（登录=数据，未登录=login_required） */
    @Schema(description = "学习进度统计（登录=数据，未登录=login_required）")
    private Object learningStats;
    /** 公开路线区块（published Top5，访客也返回） */
    @Schema(description = "公开路线区块（published Top5，访客也返回）")
    private List<StudentRouteVo> publicRoutes;
}
