package com.skillroute.controller.admin;

import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.annotation.RequirePermission;
import com.skillroute.service.AdminUserService;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import com.skillroute.domain.dto.CreateUserDto;
import com.skillroute.domain.dto.UpdateUserDto;
import com.skillroute.result.PageResult;
import com.skillroute.domain.vo.AdminUserVo;

/**
 * B12 用户管理（B-B12-05~10，04 §4.11）。
 * 查询按菜单可见性放行；写操作按钮级 RBAC（@RequirePermission，04 §2.6）。
 */
@RestController
@RequestMapping("/api/admin/users")
@Slf4j
@Tag(name = "用户管理")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService userService;


    /**
     * B-B12-05 用户列表
     *
     * @param keyword 关键词（模糊匹配用户名/昵称，可空）
     * @param status 状态筛选（active/disabled，可空）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页用户列表，含已删标记与角色引用）
     */
    @GetMapping
    @Operation(summary = "用户列表查询")
    public R<PageResult<AdminUserVo>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("B-B12-05 用户列表 keyword={} status={} page={} pageSize={}",
                keyword, status, safePage, safeSize);
        return R.ok(userService.list(keyword, status, safePage, safeSize));
    }

    /**
     * B-B12-06 用户新增（201）
     *
     * @param request 新增请求体（username 唯一、nickname、role_ids 必填）
     * @param user 当前操作人（user:create 权限码校验后写操作日志）
     * @return 统一响应（新建用户，初始密码 123456，HTTP 201）
     */
    @PostMapping
    @RequirePermission("user:create")
    @Operation(summary = "新增用户")
    public ResponseEntity<R<AdminUserVo>> create(
            @Valid @RequestBody CreateUserDto request,
            @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-06 用户新增 username={} operator={}", request.getUsername(), user.username());
        AdminUserVo data = userService.create(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(R.ok(data));
    }

    /**
     * B-B12-07 用户修改
     *
     * @param id 待修改的用户 ID
     * @param request 修改请求体（nickname/status/role_ids 选填）
     * @param user 当前操作人
     * @return 统一响应（修改后的用户）
     */
    @PutMapping("/{id}")
    @RequirePermission("user:update")
    @Operation(summary = "修改用户")
    public R<AdminUserVo> update(@PathVariable Long id,
                                           @Valid @RequestBody UpdateUserDto request,
                                           @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-07 用户修改 id={} operator={}", id, user.username());
        return R.ok(userService.update(id, request, user));
    }

    /**
     * B-B12-08 用户删除（逻辑删除，须 confirm=true）
     *
     * @param id 待删除的用户 ID
     * @param confirm 二次确认标记（须为 true；禁删自己与超管）
     * @param user 当前操作人
     * @return 统一响应（逻辑删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("user:delete")
    @Operation(summary = "删除用户")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam String confirm,
                                         @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-08 用户删除 id={} confirm={} operator={}", id, confirm, user.username());
        return R.ok(userService.delete(id, confirm, user));
    }

    /**
     * B-B12-09 用户恢复（幂等键）
     *
     * @param id 待恢复的用户 ID
     * @param idempotencyKey 幂等票据（Idempotency-Key 请求头）
     * @param user 当前操作人
     * @return 统一响应（恢复结果 {id, deleted:0}）
     */
    @PostMapping("/{id}/restore")
    @RequirePermission("user:update")
    @Operation(summary = "恢复用户")
    public R<Map<String, Object>> restore(@PathVariable Long id,
                                          @RequestHeader(value = "Idempotency-Key", required = false)
                                          String idempotencyKey,
                                          @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-09 用户恢复 id={} operator={}", id, user.username());
        return R.ok(userService.restore(id, idempotencyKey, user));
    }

    /**
     * B-B12-10 重置密码（幂等键；写 sys_oper_log）
     *
     * @param id 待重置密码的用户 ID
     * @param idempotencyKey 幂等票据（Idempotency-Key 请求头）
     * @param user 当前操作人
     * @return 统一响应（重置结果，data 为空对象）
     */
    @PostMapping("/{id}/password/reset")
    @RequirePermission("user:reset")
    @Operation(summary = "重置密码")
    public R<Map<String, Object>> resetPassword(@PathVariable Long id,
                                                @RequestHeader(value = "Idempotency-Key", required = false)
                                                String idempotencyKey,
                                                @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-10 重置密码 id={} operator={}", id, user.username());
        return R.ok(userService.resetPassword(id, idempotencyKey, user));
    }
}
