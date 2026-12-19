package com.skillroute.controller.admin;

import com.skillroute.result.R;
import com.skillroute.context.AuthUser;
import com.skillroute.annotation.RequirePermission;
import com.skillroute.service.AdminMenuService;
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

import java.util.List;
import java.util.Map;
import com.skillroute.domain.dto.CreateMenuDto;
import com.skillroute.domain.dto.UpdateMenuDto;
import com.skillroute.domain.vo.AdminMenuVo;

/**
 * B12 菜单管理（B-B12-16~19，04 §4.11：树形免分页，逐行维护无批量 T-40）。
 */
@RestController
@RequestMapping("/api/admin/menus")
@Slf4j
@Tag(name = "菜单管理")
@RequiredArgsConstructor
public class AdminMenuController {

    private final AdminMenuService menuService;

    /**
     * B-B12-16 菜单树（全量树形）
     *
     * @return 统一响应（全量菜单树，树形不分页，T-40）
     */
    @GetMapping
    @Operation(summary = "查询菜单树")
    public R<List<AdminMenuVo>> tree() {
        log.info("B-B12-16 菜单树查询");
        return R.ok(menuService.tree());
    }

    /**
     * B-B12-17 菜单新增（201）
     *
     * @param request 新增请求体（parent_id 根=0、menu_name、menu_type 等，04 B-B12-17）
     * @param user 当前操作人（@RequirePermission 校验后写操作日志）
     * @return 统一响应（新建菜单节点，HTTP 201）
     */
    @PostMapping
    @RequirePermission("menu:create")
    @Operation(summary = "新增菜单")
    public ResponseEntity<R<AdminMenuVo>> create(
            @Valid @RequestBody CreateMenuDto request,
            @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-17 菜单新增 name={} type={} operator={}",
                request.getMenuName(), request.getMenuType(), user.username());
        return ResponseEntity.status(HttpStatus.CREATED).body(R.ok(menuService.create(request, user)));
    }

    /**
     * B-B12-18 菜单修改
     *
     * @param id 待修改的菜单节点 ID
     * @param request 修改请求体（字段选填，仅更新传入字段）
     * @param user 当前操作人
     * @return 统一响应（修改后的菜单节点）
     */
    @PutMapping("/{id}")
    @RequirePermission("menu:update")
    @Operation(summary = "修改菜单")
    public R<AdminMenuVo> update(@PathVariable Long id,
                                           @Valid @RequestBody UpdateMenuDto request,
                                           @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-18 菜单修改 id={} operator={}", id, user.username());
        return R.ok(menuService.update(id, request, user));
    }

    /**
     * B-B12-19 菜单删除（须 confirm=true；有子禁删）
     *
     * @param id 待删除的菜单节点 ID
     * @param confirm 二次确认标记（须为 true，否则 400 code=20001）
     * @param user 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("menu:delete")
    @Operation(summary = "删除菜单")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam String confirm,
                                         @AuthenticationPrincipal AuthUser user) {
        log.info("B-B12-19 菜单删除 id={} confirm={} operator={}", id, confirm, user.username());
        return R.ok(menuService.delete(id, confirm, user));
    }
}
