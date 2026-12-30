package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.ContentStatusDto;
import com.skillroute.domain.vo.ContentStatusVo;
import com.skillroute.result.R;
import com.skillroute.service.AdminContentStateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * B1 内容状态流转（B-B1-23，04 §4.1，五类资源统一发布/下线）。
 */
@RestController
@RequestMapping("/api/admin/content")
@Slf4j
@Tag(name = "内容管理-状态流转")
@RequiredArgsConstructor
public class AdminContentStateController {

    private final AdminContentStateService contentStateService;

    /**
     * B-B1-23 内容状态流转（状态机 draft→published→offline，一步制发布；幂等）
     *
     * @param type 内容类型：subject/stage/course/knowledge-point/route
     * @param id 内容 ID
     * @param request 目标状态（published/offline）
     * @param operator 当前操作人
     * @return 统一响应（id/type/status/update_time）
     */
    @PutMapping("/{type}/{id}/status")
    @RequirePermission("content:publish")
    @Operation(summary = "内容状态流转")
    public R<ContentStatusVo> changeStatus(@PathVariable String type,
                                           @PathVariable Long id,
                                           @Valid @RequestBody ContentStatusDto request,
                                           @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B1-23 内容状态流转 type={} id={} target={} operator={}",
                type, id, request.getTargetStatus(), operator.username());
        return R.ok(contentStateService.changeStatus(
                type, id, request.getTargetStatus(), operator));
    }
}
