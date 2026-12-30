package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateRouteDto;
import com.skillroute.domain.dto.UpdateRouteDto;
import com.skillroute.domain.query.RouteQuery;
import com.skillroute.domain.vo.RouteDetailVo;
import com.skillroute.domain.vo.RouteVo;
import com.skillroute.result.PageResult;

import java.util.Map;

/**
 * B1 路线管理服务（B-B1-18~22，BR-CONT-01/02/07，04 §4.1）。
 * 实现见 service/impl/AdminRouteServiceImpl。
 */
public interface AdminRouteService {

    /** B-B1-18 路线列表（含 stage_count/student_count 计算字段） */
    PageResult<RouteVo> list(RouteQuery query);

    /** B-B1-19 路线详情（stages 编排按 sort_order，含课程摘要） */
    RouteDetailVo detail(Long id);

    /** B-B1-20 路线新增（stages 编排必填，同事务维护 route_stage） */
    RouteDetailVo create(CreateRouteDto request, AuthUser operator);

    /** B-B1-21 路线修改（stages 传入=全量覆盖编排） */
    RouteDetailVo update(Long id, UpdateRouteDto request, AuthUser operator);

    /** B-B1-22 路线删除（顶层编排无关键禁删；在学学员引用需 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
