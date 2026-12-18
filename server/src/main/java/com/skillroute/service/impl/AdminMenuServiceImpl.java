package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.exception.BizException;
import com.skillroute.constant.ErrorCode;
import com.skillroute.domain.entity.R;
import com.skillroute.domain.entity.SysMenu;
import com.skillroute.domain.entity.SysRoleMenu;
import com.skillroute.mapper.SysMenuMapper;
import com.skillroute.mapper.SysRoleMenuMapper;
import com.skillroute.redis.AdminContextCacheService;
import com.skillroute.security.AuthUser;
import com.skillroute.domain.dto.AdminMenuDto;
import com.skillroute.service.AdminMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * B12 菜单管理（B-B12-16~19，BR-SYS-02）：
 * 树形查询（不分页，T-40 豁免）/增改删；有子禁删、permission_code 唯一、逐行维护无批量。
 */
@Service
@RequiredArgsConstructor
public class AdminMenuServiceImpl implements AdminMenuService {

    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final AdminContextCacheService adminContextCache;
    private final OperLogServiceImpl operLogService;


    /**
     * B-B12-16 菜单树（全量树形，不分页；parentId=0 根，同级 sortOrder 升序）
     *
     * @return 全量菜单树（parentId=0 起的根节点列表）
     */
    public List<AdminMenuDto.MenuView> tree() {
        List<SysMenu> menus = sysMenuMapper.selectList(new QueryWrapper<SysMenu>()
                .eq("deleted", 0).orderByAsc("sort_order").orderByAsc("id"));
        Map<Long, List<SysMenu>> byParent = menus.stream().collect(Collectors.groupingBy(
                SysMenu::getParentId, LinkedHashMap::new, Collectors.toList()));
        return buildLevel(0L, byParent);
    }

    /**
     * B-B12-17 菜单新增（menu:create）：父级须存在，permission_code 全局唯一（含已删占用）
     *
     * @param request 新增请求体
     * @param operator 当前操作人（写操作日志）
     * @return 新建的菜单节点
     */
    @Transactional
    public AdminMenuDto.MenuView create(AdminMenuDto.CreateMenuRequest request, AuthUser operator) {
        requireParent(request.parentId());
        requirePermissionFree(request.permissionCode(), null);

        SysMenu menu = new SysMenu();
        menu.setParentId(request.parentId());
        menu.setMenuName(request.menuName().trim());
        menu.setMenuType(request.menuType());
        menu.setPermissionCode(blankToNull(request.permissionCode()));
        menu.setPath(blankToNull(request.path()));
        menu.setIcon(blankToNull(request.icon()));
        menu.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        menu.setVisible(request.visible() == null || request.visible());
        menu.setStatus(request.status() == null ? "active" : request.status());
        sysMenuMapper.insert(menu);
        operLogService.success("system", "menu_create",
                "{\"menu_name\":\"" + menu.getMenuName() + "\"}", operator);
        return toView(menu, List.of());
    }

    /**
     * B-B12-18 菜单修改（menu:update）：防父级指向自身或子孙（防环）
     *
     * @param id 菜单节点 ID
     * @param request 修改请求体（选填字段，仅更新传入字段）
     * @param operator 当前操作人
     * @return 修改后的菜单节点
     */
    @Transactional
    public AdminMenuDto.MenuView update(Long id, AdminMenuDto.UpdateMenuRequest request,
                                        AuthUser operator) {
        SysMenu menu = requireMenu(id);
        if (request.parentId() != null) {
            if (request.parentId().equals(id)) {
                throw parentError();
            }
            requireParent(request.parentId());
            if (isDescendant(request.parentId(), id)) {
                throw parentError();
            }
            menu.setParentId(request.parentId());
        }
        if (request.menuName() != null && !request.menuName().isBlank()) {
            menu.setMenuName(request.menuName().trim());
        }
        if (request.menuType() != null) {
            menu.setMenuType(request.menuType());
        }
        if (request.permissionCode() != null) {
            requirePermissionFree(request.permissionCode(), id);
            menu.setPermissionCode(blankToNull(request.permissionCode()));
        }
        if (request.path() != null) {
            menu.setPath(blankToNull(request.path()));
        }
        if (request.icon() != null) {
            menu.setIcon(blankToNull(request.icon()));
        }
        if (request.sortOrder() != null) {
            menu.setSortOrder(request.sortOrder());
        }
        if (request.visible() != null) {
            menu.setVisible(request.visible());
        }
        if (request.status() != null) {
            menu.setStatus(request.status());
        }
        sysMenuMapper.updateById(menu);
        adminContextCache.evictUsersByMenu(menu.getId());
        operLogService.success("system", "menu_update", "{\"id\":" + id + "}", operator);
        return toView(menu, List.of());
    }

    /**
     * B-B12-19 菜单删除（menu:delete）：有子级禁删 409 30004；逻辑删除；被角色引用经 confirm
     *
     * @param id 菜单节点 ID
     * @param confirm 二次确认标记（须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        if (!"true".equalsIgnoreCase(confirm)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败",
                    List.of(new R.FieldErrorItem("confirm", "须二次确认后执行")));
        }
        SysMenu menu = requireMenu(id);
        long childCount = sysMenuMapper.selectCount(new QueryWrapper<SysMenu>()
                .eq("parent_id", id).eq("deleted", 0));
        if (childCount > 0) {
            throw new BizException(ErrorCode.REFERENCE_CONSTRAINT, HttpStatus.CONFLICT,
                    "存在子级菜单，无法删除");
        }
        menu.setDeleted(1);
        sysMenuMapper.updateById(menu);
        adminContextCache.evictUsersByMenu(menu.getId());
        operLogService.success("system", "menu_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 按 ID 取菜单（不存在或已删抛 404 code=30001）
     * @param id 菜单节点 ID
     * @return 菜单实体（不存在或已删抛 404 code=30001）
     */
    private SysMenu requireMenu(Long id) {
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null || (menu.getDeleted() != null && menu.getDeleted() != 0)) {
            throw new BizException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "资源不存在或不可见");
        }
        return menu;
    }

    /**
     * 父级存在性校验（0=根直接放行，非 0 须存在且未删除）
     * @param parentId 父级菜单 ID（0=根，非 0 须存在且未删除）
     */
    private void requireParent(Long parentId) {
        if (parentId == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败",
                    List.of(new R.FieldErrorItem("parent_id", "父级 ID 不能为空")));
        }
        if (parentId == 0L) {
            return;
        }
        SysMenu parent = sysMenuMapper.selectById(parentId);
        if (parent == null || (parent.getDeleted() != null && parent.getDeleted() != 0)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败",
                    List.of(new R.FieldErrorItem("parent_id", "父级菜单不存在")));
        }
    }

    /**
     * permission_code 唯一（DB uk_sysm_permission 全局占用，预检给出 409 30003）
     *
     * @param permissionCode 待校验的权限码（空则跳过校验）
     * @param selfId 自身 ID（唯一校验时排除自身；新增传 null）
     */
    private void requirePermissionFree(String permissionCode, Long selfId) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return;
        }
        QueryWrapper<SysMenu> wrapper = new QueryWrapper<SysMenu>()
                .eq("permission_code", permissionCode.trim());
        if (selfId != null) {
            wrapper.ne("id", selfId);
        }
        if (sysMenuMapper.selectCount(wrapper) > 0) {
            throw new BizException(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, "权限码已被占用");
        }
    }

    /**
     * target 是否为 id 的子孙（防父级成环）
     *
     * @param target 待溯源的节点 ID（沿父链向根查找）
     * @param id 被修改节点 ID（判定 target 是否落入其子树）
     * @return true=存在环（父级指向自身或子孙），false=安全
     */
    private boolean isDescendant(Long target, Long id) {
        Long cursor = target;
        for (int depth = 0; cursor != null && cursor != 0 && depth < 100; depth++) {
            if (cursor.equals(id)) {
                return true;
            }
            SysMenu node = sysMenuMapper.selectById(cursor);
            cursor = node == null ? null : node.getParentId();
        }
        return false;
    }

    private BizException parentError() {
        return new BizException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败",
                List.of(new R.FieldErrorItem("parent_id", "父级菜单不能指向自身或其子孙")));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private List<AdminMenuDto.MenuView> buildLevel(Long parentId,
                                                   Map<Long, List<SysMenu>> byParent) {
        List<SysMenu> children = byParent.getOrDefault(parentId, List.of());
        List<AdminMenuDto.MenuView> result = new ArrayList<>();
        for (SysMenu menu : children.stream()
                .sorted(Comparator.comparing(SysMenu::getSortOrder)).toList()) {
            result.add(toView(menu, buildLevel(menu.getId(), byParent)));
        }
        return result;
    }

    private AdminMenuDto.MenuView toView(SysMenu menu, List<AdminMenuDto.MenuView> children) {
        return new AdminMenuDto.MenuView(menu.getId(), menu.getParentId(), menu.getMenuName(),
                menu.getMenuType(), menu.getPermissionCode(), menu.getPath(), menu.getIcon(),
                menu.getSortOrder(), menu.getVisible(), menu.getStatus(), menu.getDeleted(),
                menu.getCreateTime(), menu.getUpdateTime(), children);
    }
}
