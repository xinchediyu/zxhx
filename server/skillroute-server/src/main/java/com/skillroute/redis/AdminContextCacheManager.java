package com.skillroute.redis;

import com.skillroute.enums.EnableStatus;
import com.skillroute.constant.RedisConstant;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.domain.entity.SysMenu;
import com.skillroute.domain.entity.SysRole;
import com.skillroute.domain.entity.SysRoleMenu;
import com.skillroute.domain.entity.SysUser;
import com.skillroute.domain.entity.SysUserRole;
import com.skillroute.mapper.SysMenuMapper;
import com.skillroute.mapper.SysRoleMapper;
import com.skillroute.mapper.SysRoleMenuMapper;
import com.skillroute.mapper.SysUserMapper;
import com.skillroute.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 后台用户上下文缓存（X2，Q2 拍板）：permission_codes + must_change_password。
 * key = zxhx:adminctx:{userId}，TTL 1 小时；miss 回源查库（口径与 me() 一致：active 角色 + active 菜单）。
 * 失效点：用户角色/状态/删除恢复/重置改密、角色状态与菜单分配、菜单增删改、本人改密。
 */
@Service
@RequiredArgsConstructor
public class AdminContextCacheManager {

    private static final Duration TTL = Duration.ofHours(1);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysMenuMapper sysMenuMapper;


    /**
     * 用户上下文（权限码 + 首登改密标记）
     */
    public record AdminContext(boolean mustChangePassword, Set<String> permissionCodes) {
    }

    /**
     * 读取：Redis miss 回源查库并回填
     *
     * @param userId 用户 ID
     * @return 用户上下文（首登改密标记 + 权限码集合），miss 回源查库并回填
     */
    public AdminContext get(long userId) {
        String key = key(userId);
        String json = redis.opsForValue().get(key);
        if (json != null) {
            try {
                return objectMapper.readValue(json, new TypeReference<AdminContext>() {
                });
            } catch (Exception e) {
                redis.delete(key); // 损坏数据按 miss 处理
            }
        }
        AdminContext ctx = loadFromDb(userId);
        redis.opsForValue().set(key, toJson(ctx), TTL);
        return ctx;
    }

    /**
     * 单用户失效（改密/角色变更/状态变更/删除恢复）
     *
     * @param userId 待失效缓存的用户 ID
     */
    public void evict(long userId) {
        redis.delete(key(userId));
    }

    /**
     * 角色相关变更 → 失效绑定该角色的全部用户
     *
     * @param roleId 角色 ID（失效绑定该角色的全部用户上下文）
     */
    public void evictUsersByRole(long roleId) {
        userIdsByRole(roleId).forEach(this::evict);
    }

    /**
     * 菜单相关变更 → 失效绑定了引用该菜单之角色的全部用户
     *
     * @param menuId 菜单 ID（失效引用该菜单之角色的全部用户上下文）
     */
    public void evictUsersByMenu(long menuId) {
        List<Long> roleIds = sysRoleMenuMapper.selectList(
                        new QueryWrapper<SysRoleMenu>().eq("menu_id", menuId))
                .stream().map(SysRoleMenu::getRoleId).distinct().toList();
        if (roleIds.isEmpty()) {
            return;
        }
        sysUserRoleMapper.selectList(new QueryWrapper<SysUserRole>().in("role_id", roleIds))
                .stream().map(SysUserRole::getUserId).distinct()
                .forEach(this::evict);
    }

    private List<Long> userIdsByRole(long roleId) {
        return sysUserRoleMapper.selectList(new QueryWrapper<SysUserRole>().eq("role_id", roleId))
                .stream().map(SysUserRole::getUserId).distinct().toList();
    }

    /**
     * 回源：用户 → 活跃角色 → 活跃菜单 → 权限码（与 me() 聚合口径一致）
     *
     * @param userId 用户 ID
     * @return 用户上下文（must_change_password + permission_codes，与 me() 聚合口径一致）
     */
    private AdminContext loadFromDb(long userId) {
        boolean mustChange = false;
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || (user.getDeleted() != null && user.getDeleted() != 0)) {
            return new AdminContext(false, Set.of());
        }
        mustChange = Boolean.TRUE.equals(user.getMustChangePassword());

        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new QueryWrapper<SysUserRole>().eq("user_id", userId))
                .stream().map(SysUserRole::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return new AdminContext(mustChange, Set.of());
        }
        Set<Long> activeRoleIds = sysRoleMapper.selectList(
                        new QueryWrapper<SysRole>().in("id", roleIds)
                                .eq("deleted", 0).eq("status", EnableStatus.ACTIVE))
                .stream().map(SysRole::getId).collect(Collectors.toSet());
        if (activeRoleIds.isEmpty()) {
            return new AdminContext(mustChange, Set.of());
        }
        Set<Long> menuIds = sysRoleMenuMapper.selectList(
                        new QueryWrapper<SysRoleMenu>().in("role_id", activeRoleIds))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        if (menuIds.isEmpty()) {
            return new AdminContext(mustChange, Set.of());
        }
        Set<String> codes = sysMenuMapper.selectList(
                        new QueryWrapper<SysMenu>().in("id", menuIds)
                                .eq("deleted", 0).eq("status", EnableStatus.ACTIVE)
                                .isNotNull("permission_code"))
                .stream().map(SysMenu::getPermissionCode)
                .filter(c -> c != null && !c.isBlank())
                .collect(Collectors.toSet());
        return new AdminContext(mustChange, codes);
    }

    private String key(long userId) {
        return RedisConstant.ADMIN_CONTEXT_PREFIX + userId;
    }

    private String toJson(AdminContext ctx) {
        try {
            return objectMapper.writeValueAsString(ctx);
        } catch (Exception e) {
            throw new IllegalStateException("管理员上下文序列化失败", e);
        }
    }
}
