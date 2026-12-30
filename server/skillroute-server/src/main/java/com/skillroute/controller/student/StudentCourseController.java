package com.skillroute.controller.student;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.vo.CourseProgressMarkVo;
import com.skillroute.domain.vo.StudentCourseDetailVo;
import com.skillroute.result.R;
import com.skillroute.service.StudentRouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端课程与学习进度（C-A3-03/07/08，04 §3.3；03 匿名可调）。
 */
@RestController
@RequestMapping("/api/student/courses")
@Slf4j
@Tag(name = "学员-课程进度")
@RequiredArgsConstructor
public class StudentCourseController {

    private final StudentRouteService routeService;

    /**
     * C-A3-03 课程详情（匿名可调；失效课程 404 code=30001）
     *
     * @param id 课程 ID
     * @param user 当前登录学员（访客为 null）
     * @return 统一响应（课程详情）
     */
    @GetMapping("/{id}")
    @Operation(summary = "课程详情（匿名可调）")
    public R<StudentCourseDetailVo> detail(@PathVariable Long id,
                                           @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-03 课程详情 id={} anonymous={}", id, user == null);
        return R.ok(routeService.courseDetail(id, user));
    }

    /**
     * C-A3-07 标记课程已开始（学员；幂等不覆盖 start_time）
     *
     * @param id 课程 ID
     * @param user 当前登录学员
     * @return 统一响应（进度主体）
     */
    @PostMapping("/{id}/progress/start")
    @Operation(summary = "标记课程已开始")
    public R<CourseProgressMarkVo> markStart(@PathVariable Long id,
                                             @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-07 标记已开始 course={} student={}", id, user.userId());
        return R.ok(routeService.markStart(id, user));
    }

    /**
     * C-A3-08 标记课程已学完（学员；未开始补建记录，已学完幂等）
     *
     * @param id 课程 ID
     * @param user 当前登录学员
     * @return 统一响应（进度主体）
     */
    @PostMapping("/{id}/progress/complete")
    @Operation(summary = "标记课程已学完")
    public R<CourseProgressMarkVo> markComplete(@PathVariable Long id,
                                                @AuthenticationPrincipal AuthUser user) {
        log.info("C-A3-08 标记已学完 course={} student={}", id, user.userId());
        return R.ok(routeService.markComplete(id, user));
    }
}
