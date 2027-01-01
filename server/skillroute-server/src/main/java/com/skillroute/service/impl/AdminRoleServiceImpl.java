package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.result.R;
import com.skillroute.enums.EnableStatus;
import com.skillroute.domain.entity.SysMenu;
import com.skillroute.domain.entity.SysRole;
import com.skillroute.domain.entity.SysRoleMenu;
import com.skillroute.domain.entity.SysUserRole;
import com.skillroute.mapper.SysMenuMapper;
import com.skillroute.mapper.SysRoleMapper;
import com.skillroute.mapper.SysRoleMenuMapper;
import com.skillroute.mapper.SysUserRoleMapper;
import com.skillroute.redis.AdminContextCacheManager;
import com.skillroute.redis.IdempotencyManager;
import com.skillroute.context.AuthUser;
import com.skillroute.service.AdminRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.domain.dto.CreateRoleDto;
import com.skillroute.domain.dto.UpdateRoleDto;
import com.skillroute.domain.vo.AdminRoleVo;
import com.skillroute.domain.vo.AssignMenusVo;
import com.skillroute.constant.AuthMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.ValidationException;

/**
 * B12 角色管理（B-B12-11~15，BR-SYS-02）：
 * 列表（+menu_count/user_count 计算字段）/增改删/菜单分配（全量覆盖）。
 */
@Service
@RequiredArgsConstructor
public class AdminRoleServiceImpl implements AdminRoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final AdminContextCacheManager adminContextCache;
    private final IdempotencyManager idempotencyManager;
    private final OperLogServiceImpl operLogService;


    /**
     * B-B12-11 角色列表（不分页，含 data_scope、计算字段与 menu_ids 回显）
     * @return 角色全量列表（含计数与 menu_ids）
     */
    public List<AdminRoleVo> list() {
        List<SysRole> roles = sysRoleMapper.selectList(new QueryWrapper<SysRole>()
                .eq("deleted", 0).orderByAsc("id"));
        if (roles.isEmpty()) {
            return List.of();
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).toList();

        Map<Long, Long> userCounts = sysUserRoleMapper.selectMaps(
                        new QueryWrapper<SysUserRole>().select("user_id", "role_id")
                                .in("role_id", roleIds))
                .stream().map(m -> ((Number) m.get("role_id")).longValue())
                .collect(Collectors.groupingBy(Long::longValue, Collectors.counting()));

        // menu_ids：一次查出全部角色-菜单关联再按角色分组（B-B12-15 回显依据）
        Map<Long, List<Long>> menuIdsByRole = sysRoleMenuMapper.selectList(
                        new QueryWrapper<SysRoleMenu>().in("role_id", roleIds))
                .stream().collect(Collectors.groupingBy(SysRoleMenu::getRoleId,
                        Collectors.mapping(SysRoleMenu::getMenuId, Collectors.toList())));

        // menu_count 叶子口径（2027-01-01 拍板：与用户实际勾选的最小单元一致，
        // 级联自动带入的父级目录/菜单不计数，避免「勾 9 显示 14」）
        Set<Long> parentIds = parentMenuIds();
        Map<Long, Long> menuCounts = new java.util.HashMap<>();
        menuIdsByRole.forEach((rid, ids) -> menuCounts.put(rid,
                ids.stream().filter(id -> !parentIds.contains(id)).count()));

        return roles.stream().map(r -> new AdminRoleVo(
                r.getId(), r.getRoleCode(), r.getRoleName(), r.getDataScope(),
                r.getDescription(), r.getStatus(), r.getDeleted(),
                r.getCreateTime(), r.getUpdateTime(),
                menuCounts.getOrDefault(r.getId(), 0L),
                userCounts.getOrDefault(r.getId(), 0L),
                menuIdsByRole.getOrDefault(r.getId(), List.of())
        )).toList();
    }

    /**
     *  B-B12-12 角色新增（role:create）：role_code 全局唯一
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建角色（HTTP 201 由控制器包装）
     */
    @Transactional
    public AdminRoleVo create(CreateRoleDto request, AuthUser operator) {
        long taken = sysRoleMapper.selectCount(new QueryWrapper<SysRole>()
                .eq("role_code", request.getRoleCode()));
        if (taken > 0) {
            throw new DuplicateException(AuthMessageConstant.ROLE_CODE_EXISTS);
        }
        SysRole role = new SysRole();
        role.setRoleCode(request.getRoleCode().trim());
        role.setRoleName(request.getRoleName().trim());
        role.setDataScope(request.getDataScope());
        role.setDescription(request.getDescription());
        role.setStatus(EnableStatus.ACTIVE);
        sysRoleMapper.insert(role);
        operLogService.success("system", "role_create",
                "{\"role_code\":\"" + role.getRoleCode() + "\"}", operator);
        return toView(role, 0L, 0L, List.of());
    }

    /**
     * B-B12-13 角色修改（role:update）：role_code 不可改
     * @param id 角色 ID
     * @param request 修改请求体（选填字段）
     * @param operator 当前操作人
     * @return 修改后的角色
     */
    @Transactional
    public AdminRoleVo update(Long id, UpdateRoleDto request,
                                        AuthUser operator) {
        SysRole role = requireRole(id);
        if (request.getRoleName() != null && !request.getRoleName().isBlank()) {
            role.setRoleName(request.getRoleName().trim());
        }
        if (request.getDataScope() != null) {
            role.setDataScope(request.getDataScope());
        }
        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            // 系统内置超管禁停（2027-01-01：停用会导致全部后台接口无权限）
            if (request.getStatus() == EnableStatus.DISABLED
                    && "super_admin".equals(role.getRoleCode())) {
                throw new ValidationException(MessageConstant.SUPER_ROLE_CANNOT_DISABLE,
                        List.of(new R.FieldErrorItem("status", MessageConstant.SUPER_ROLE_CANNOT_DISABLE)));
            }
            role.setStatus(request.getStatus());
        }
        sysRoleMapper.updateById(role);
        adminContextCache.evictUsersByRole(role.getId());
        operLogService.success("system", "role_update", "{\"id\":" + id + "}", operator);
        return toView(role, menuCount(role.getId()), userCount(role.getId()), menuIdsOf(role.getId()));
    }

    /**
     *  B-B12-14 角色删除（role:delete）：逻辑删除（B 类占用），绑定引用经 confirm 解绑语义
     * @param id 角色 ID
     * @param confirm 二次确认标记（须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        if (!"true".equalsIgnoreCase(confirm)) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("confirm", MessageConstant.CONFIRM_REQUIRED)));
        }
        SysRole role = requireRole(id);
        role.setDeleted(1);
        sysRoleMapper.updateById(role);
        adminContextCache.evictUsersByRole(role.getId());
        operLogService.success("system", "role_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    /**
     *  B-B12-15 角色菜单分配（role:assign + 幂等键）：menu_ids 全量覆盖 sys_role_menu
     * @param id 角色 ID
     * @param menuIds 菜单 ID 列表（全量覆盖旧绑定）
     * @param idempotencyKey 幂等票据（可空，空则按普通请求执行）
     * @param operator 当前操作人
     * @return 分配结果（role_id 与 menu_count）
     */
    @Transactional
    public AssignMenusVo assignMenus(Long id, List<Long> menuIds,
                                                        String idempotencyKey, AuthUser operator) {
        String payload = "menus:" + id + ":" + menuIds.stream().sorted().map(String::valueOf)
                .collect(Collectors.joining(","));
        if (!idempotencyManager.tryAcquire("roles/" + id + "/menus", idempotencyKey, payload)) {
            return new AssignMenusVo(id, menuCount(id));
        }
        SysRole role = requireRole(id);
        if (menuIds == null) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("menu_ids", AuthMessageConstant.FIELD_MENU_IDS_EMPTY)));
        }
        List<Long> distinctIds = menuIds.stream().distinct().toList();
        long existCount = distinctIds.isEmpty() ? 0 : sysMenuMapper.selectCount(
                new QueryWrapper<SysMenu>().in("id", distinctIds).eq("deleted", 0));
        if (existCount != distinctIds.size()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("menu_ids", AuthMessageConstant.FIELD_MENU_NOT_FOUND)));
        }

        sysRoleMenuMapper.delete(new QueryWrapper<SysRoleMenu>().eq("role_id", role.getId()));
        for (Long menuId : distinctIds) {
            SysRoleMenu link = new SysRoleMenu();
            link.setRoleId(role.getId());
            link.setMenuId(menuId);
            sysRoleMenuMapper.insert(link);
        }
        adminContextCache.evictUsersByRole(role.getId());
        operLogService.success("system", "role_assign_menus",
                "{\"role_id\":" + id + ",\"menu_count\":" + distinctIds.size() + "}", operator);
        long leafCount = distinctIds.stream().filter(mid -> !parentMenuIds().contains(mid)).count();
        return new AssignMenusVo(role.getId(), leafCount);
    }

    /**
     *  角色当前分配的菜单 ID（create/update 响应回显用，与 list 的 menu_ids 同源）
     * @param roleId 角色 ID
     * @return 该角色绑定的菜单数
     */
    public List<Long> menuIdsOf(Long roleId) {
        return sysRoleMenuMapper.selectList(new QueryWrapper<SysRoleMenu>().eq("role_id", roleId))
                .stream().map(SysRoleMenu::getMenuId).toList();
    }

    // ---- 内部工具 ----

    /**
     * 按 ID 取角色（不存在或已删抛 404 code=30001）
     * @param id 角色 ID
     * @return 角色实体（不存在或已删抛 404 code=30001）
     */
    private SysRole requireRole(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null || (role.getDeleted() != null && role.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return role;
    }

    /**
     * 统计角色绑定的菜单数（叶子口径：级联自动带入的父级目录/菜单不计，
     * 与用户实际勾选的最小单元一致，2027-01-01 拍板）
     * @param roleId 角色 ID
     * @return 绑定菜单数（仅叶子节点）
     */
    private long menuCount(Long roleId) {
        List<Long> ids = menuIdsOf(roleId);
        if (ids.isEmpty()) {
            return 0;
        }
        Set<Long> parentIds = parentMenuIds();
        return ids.stream().filter(id -> !parentIds.contains(id)).count();
    }

    /**
     * 全部非叶子菜单 ID（在 sys_menu 中作为父级出现过的，deleted=0 口径）
     * @return 父级菜单 ID 集合
     */
    private Set<Long> parentMenuIds() {
        return sysMenuMapper.selectMaps(new QueryWrapper<SysMenu>()
                        .select("parent_id").gt("parent_id", 0).eq("deleted", 0))
                .stream().map(m -> ((Number) m.get("parent_id")).longValue())
                .collect(Collectors.toSet());
    }

    /**
     * 统计角色绑定的用户数（角色列表 user_count 计算字段的数据来源）
     * @param roleId 角色 ID
     * @return 绑定用户数（sys_user_role 计数）
     */
    private long userCount(Long roleId) {
        return sysUserRoleMapper.selectCount(new QueryWrapper<SysUserRole>().eq("role_id", roleId));
    }

    private AdminRoleVo toView(SysRole role, long menuCount, long userCount,
                                         List<Long> menuIds) {
        return new AdminRoleVo(role.getId(), role.getRoleCode(), role.getRoleName(),
                role.getDataScope(), role.getDescription(), role.getStatus(), role.getDeleted(),
                role.getCreateTime(), role.getUpdateTime(), menuCount, userCount, menuIds);
    }
}
