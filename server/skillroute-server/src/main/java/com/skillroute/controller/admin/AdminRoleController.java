package com.skillroute.controller.admin;

import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.annotation.RequirePermission;
import com.skillroute.service.AdminRoleService;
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

import java.util.List;
import java.util.Map;
import com.skillroute.domain.dto.AssignMenusDto;
import com.skillroute.domain.dto.CreateRoleDto;
import com.skillroute.domain.dto.UpdateRoleDto;
import com.skillroute.domain.vo.AdminRoleVo;
import com.skillroute.domain.vo.AssignMenusVo;

/**
 * B12 角色管理（B-B12-11~15，04 §4.11）。
 */
@RestController
@RequestMapping("/api/admin/roles")
@Slf4j
@Tag(name = "角色管理")
@RequiredArgsConstructor
public class AdminRoleController {

    private final AdminRoleService roleService;

    /**
     * B-B12-11 角色列表（不分页，含计算字段）
     *
     * @return 统一响应（角色全量列表，含 menu_count/user_count/menu_ids）
     */
    @GetMapping
    @Operation(summary = "角色列表查询")
    public R<List<AdminRoleVo>> list() {
        log.info("B-B12-11 角色列表查询");
        return R.ok(roleService.list());
    }

    /**
     * B-B12-12 角色新增（201）
     *
     * @param request 新增请求体（role_code 全局唯一、role_name、data_scope 必填）
     * @param user 当前操作人
     * @return 统一响应（新建角色，HTTP 201）
     */
    @PostMapping
    @RequirePermission("role:create")
    @Operation(summary = "新增角色")
    public ResponseEntity<R<AdminRoleVo>> create(
            @Valid @RequestBody CreateRoleDto request,
            @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-12 角色新增 role_code={} operator={}", request.getRoleCode(), user.username());
        return ResponseEntity.status(HttpStatus.CREATED).body(R.ok(roleService.create(request, user)));
    }

    /**
     * B-B12-13 角色修改
     *
     * @param id 待修改的角色 ID
     * @param request 修改请求体（字段选填，role_code 不可改）
     * @param user 当前操作人
     * @return 统一响应（修改后的角色）
     */
    @PutMapping("/{id}")
    @RequirePermission("role:update")
    @Operation(summary = "修改角色")
    public R<AdminRoleVo> update(@PathVariable Long id,
                                           @Valid @RequestBody UpdateRoleDto request,
                                           @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-13 角色修改 id={} operator={}", id, user.username());
        return R.ok(roleService.update(id, request, user));
    }

    /**
     * B-B12-14 角色删除（须 confirm=true）
     *
     * @param id 待删除的角色 ID
     * @param confirm 二次确认标记（须为 true，否则 400 code=20001）
     * @param user 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("role:delete")
    @Operation(summary = "删除角色")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam String confirm,
                                         @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-14 角色删除 id={} confirm={} operator={}", id, confirm, user.username());
        return R.ok(roleService.delete(id, confirm, user));
    }

    /**
     * B-B12-15 角色菜单分配（全量覆盖，幂等键）
     *
     * @param id 待分配菜单的角色 ID
     * @param request 分配请求体（menu_ids 全量覆盖 sys_role_menu）
     * @param idempotencyKey 幂等票据（Idempotency-Key 请求头，同 key 同载荷跳过重复执行）
     * @param user 当前操作人
     * @return 统一响应（role_id 与分配后的 menu_count）
     */
    @PutMapping("/{id}/menus")
    @RequirePermission("role:assign")
    @Operation(summary = "分配角色菜单")
    public R<AssignMenusVo> assignMenus(
            @PathVariable Long id,
            @Valid @RequestBody AssignMenusDto request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-15 角色菜单分配 id={} menuCount={} operator={}",
                id, request.getMenuIds().size(), user.username());
        return R.ok(roleService.assignMenus(id, request.getMenuIds(), idempotencyKey, user));
    }
}
