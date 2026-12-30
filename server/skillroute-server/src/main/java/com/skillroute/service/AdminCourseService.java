package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateCourseDto;
import com.skillroute.domain.dto.UpdateCourseDto;
import com.skillroute.domain.query.CourseQuery;
import com.skillroute.domain.vo.CourseDetailVo;
import com.skillroute.domain.vo.CourseVo;
import com.skillroute.result.PageResult;

import java.util.Map;

/**
 * B1 课程管理服务（B-B1-09~13，BR-CONT-01/02/07，04 §4.1）。
 * 实现见 service/impl/AdminCourseServiceImpl。
 */
public interface AdminCourseService {

    /** B-B1-09 课程列表（B 端不失效隐藏，video_status=invalid 供前端标红） */
    PageResult<CourseVo> list(CourseQuery query);

    /** B-B1-10 课程详情（发布前预览 BR-CONT-06；video 全字段 + knowledge_points） */
    CourseDetailVo detail(Long id);

    /** B-B1-11 课程新增（stage/video 引用校验 + 知识点须子级同学科） */
    CourseDetailVo create(CreateCourseDto request, AuthUser operator);

    /** B-B1-12 课程修改（knowledge_point_ids 传入=全量覆盖） */
    CourseDetailVo update(Long id, UpdateCourseDto request, AuthUser operator);

    /** B-B1-13 课程删除（已发布路线禁删；course_progress 引用需 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
