package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateCourseDto;
import com.skillroute.domain.dto.UpdateCourseDto;
import com.skillroute.domain.query.CourseQuery;
import com.skillroute.domain.vo.CourseDetailVo;
import com.skillroute.domain.vo.CourseVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminCourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * B1 课程管理（B-B1-09~13，04 §4.1）。
 */
@RestController
@RequestMapping("/api/admin/courses")
@Slf4j
@Tag(name = "内容管理-课程")
@RequiredArgsConstructor
public class AdminCourseController {

    private final AdminCourseService courseService;

    /**
     * B-B1-09 课程列表（B 端失效标红：video_status=invalid）
     *
     * @param stageId 所属阶段筛选（可空）
     * @param subjectId 所属学科筛选（可空，经 stage 关联）
     * @param status 状态筛选（可空）
     * @param keyword 关键词（可空，匹配 course_name）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页课程列表，含 stage_name 与 video 摘要）
     */
    @GetMapping
    @Operation(summary = "课程列表查询")
    public R<PageResult<CourseVo>> list(
            @RequestParam(value = "stage_id", required = false) Long stageId,
            @RequestParam(value = "subject_id", required = false) Long subjectId,
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("B-B1-09 课程列表 stageId={} subjectId={} status={} keyword={} page={} pageSize={}",
                stageId, subjectId, status, keyword, safePage, safeSize);
        return R.ok(courseService.list(new CourseQuery(
                stageId, subjectId, status, keyword, safePage, safeSize)));
    }

    /**
     * B-B1-10 课程详情（发布前预览 BR-CONT-06）
     *
     * @param id 课程 ID
     * @return 统一响应（课程详情：video 全字段 + knowledge_points）
     */
    @GetMapping("/{id}")
    @Operation(summary = "课程详情查询")
    public R<CourseDetailVo> detail(@PathVariable Long id) {
        log.info("B-B1-10 课程详情 id={}", id);
        return R.ok(courseService.detail(id));
    }

    /**
     * B-B1-11 课程新增（201）
     *
     * @param request 新增请求体（stage_id/video_id 必填，知识点须子级同学科）
     * @param operator 当前操作人
     * @return 统一响应（新建课程详情，HTTP 201）
     */
    @PostMapping
    @RequirePermission("content:create")
    @Operation(summary = "新增课程")
    public ResponseEntity<R<CourseDetailVo>> create(
            @Valid @RequestBody CreateCourseDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-11 课程新增 course_name={} operator={}",
                request.getCourseName(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(courseService.create(request, operator)));
    }

    /**
     * B-B1-12 课程修改（knowledge_point_ids 传入=全量覆盖）
     *
     * @param id 待修改的课程 ID
     * @param request 修改请求体（字段选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的课程详情）
     */
    @PutMapping("/{id}")
    @RequirePermission("content:update")
    @Operation(summary = "修改课程")
    public R<CourseDetailVo> update(@PathVariable Long id,
                                    @Valid @RequestBody UpdateCourseDto request,
                                    @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-12 课程修改 id={} operator={}", id, operator.username());
        return R.ok(courseService.update(id, request, operator));
    }

    /**
     * B-B1-13 课程删除（已发布路线禁删；进度引用需 confirm=true）
     *
     * @param id 待删除的课程 ID
     * @param confirm 二次确认标记（有进度引用时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("content:delete")
    @Operation(summary = "删除课程")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-13 课程删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(courseService.delete(id, confirm, operator));
    }
}
