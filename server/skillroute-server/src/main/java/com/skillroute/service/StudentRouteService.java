package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.query.MyRouteQuery;
import com.skillroute.domain.query.StudentRouteQuery;
import com.skillroute.domain.vo.CourseProgressMarkVo;
import com.skillroute.domain.vo.MyRouteVo;
import com.skillroute.domain.vo.RouteJoinVo;
import com.skillroute.domain.vo.StudentCourseDetailVo;
import com.skillroute.domain.vo.StudentRouteDetailVo;
import com.skillroute.domain.vo.StudentRouteVo;
import com.skillroute.result.PageResult;

/**
 * C 端学习路线与课程服务（C-A3-01~08，FR-ROUTE-01~08，04 §3.3）。
 * 实现见 service/impl/StudentRouteServiceImpl。
 */
public interface StudentRouteService {

    /** C-A3-01 路线列表（匿名可调，仅 published） */
    PageResult<StudentRouteVo> listRoutes(StudentRouteQuery query);

    /** C-A3-02 路线详情（匿名可调；登录态带本人进度与加入状态；失效课程隐藏） */
    StudentRouteDetailVo routeDetail(Long id, AuthUser user);

    /** C-A3-03 课程详情（匿名可调；失效课程 404 code=30001） */
    StudentCourseDetailVo courseDetail(Long id, AuthUser user);

    /** C-A3-04 加入路线（仅 published；已加入/exited 再加入幂等翻转） */
    RouteJoinVo join(Long id, AuthUser user);

    /** C-A3-05 退出路线（进度保留；未加入过 404；重复退出幂等） */
    RouteJoinVo exit(Long id, AuthUser user);

    /** C-A3-06 我的在学路线（仅本人；退出记录一并返回） */
    PageResult<MyRouteVo> myRoutes(MyRouteQuery query, AuthUser user);

    /** C-A3-07 标记课程已开始（幂等不覆盖 start_time） */
    CourseProgressMarkVo markStart(Long courseId, AuthUser user);

    /** C-A3-08 标记课程已学完（未开始直接标记=补建；已学完幂等） */
    CourseProgressMarkVo markComplete(Long courseId, AuthUser user);
}
