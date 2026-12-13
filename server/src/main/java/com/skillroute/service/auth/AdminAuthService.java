package com.skillroute.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.common.BizException;
import com.skillroute.common.ErrorCode;
import com.skillroute.infrastructure.entity.SysMenu;
import com.skillroute.infrastructure.entity.SysRole;
import com.skillroute.infrastructure.entity.SysRoleMenu;
import com.skillroute.infrastructure.entity.SysUser;
import com.skillroute.infrastructure.entity.SysUserRole;
import com.skillroute.infrastructure.mapper.SysMenuMapper;
import com.skillroute.infrastructure.mapper.SysRoleMapper;
import com.skillroute.infrastructure.mapper.SysRoleMenuMapper;
import com.skillroute.infrastructure.mapper.SysUserMapper;
import com.skillroute.infrastructure.mapper.SysUserRoleMapper;
import com.skillroute.infrastructure.redis.SessionService;
import com.skillroute.security.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.service.auth.dto.AdminLoginResponse;
import com.skillroute.service.auth.dto.LoginRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * B12 系统管理-认证骨架（B-B12-01/02/03）。
 * 锁定/频控/按钮级 RBAC/must_change_password 改密引导属阶段 2 批 1（X2）。
 */
@Service
public class AdminAuthService {

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysMenuMapper sysMenuMapper;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final PasswordEncoder passwordEncoder;

    public AdminAuthService(SysUserMapper sysUserMapper,
                            SysUserRoleMapper sysUserRoleMapper,
                            SysRoleMapper sysRoleMapper,
                            SysRoleMenuMapper sysRoleMenuMapper,
                            SysMenuMapper sysMenuMapper,
                            JwtService jwtService,
                            SessionService sessionService,
                            PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.jwtService = jwtService;
        this.sessionService = sessionService;
        this.passwordEncoder = passwordEncoder;
    }

    /** B-B12-01 后台登录 */
    @Transactional
    public AdminLoginResponse login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(new QueryWrapper<SysUser>()
                .eq("username", request.username())
                .eq("deleted", 0));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }
        if ("disabled".equals(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, "账号已禁用");
        }

        user.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        sysUserMapper.updateById(user);

        JwtService.IssuedToken issued = jwtService.issue(JwtService.SIDE_ADMIN,
                user.getId(), user.getUsername());
        sessionService.create(JwtService.SIDE_ADMIN, issued.jti(), user.getId());

        return new AdminLoginResponse(issued.token(), issued.expiresInSeconds(),
                user.getMustChangePassword(), brief(user));
    }

    /** B-B12-02 后台登出 */
    public void logout(AuthUser user) {
        sessionService.invalidate(user.side(), user.jti());
    }

    /** B-B12-03 当前用户与权限（roles + 菜单树 + 按钮权限码） */
    public AdminLoginResponse.Me me(AuthUser authUser) {
        SysUser user = sysUserMapper.selectById(authUser.userId());
        if (user == null || user.getDeleted() != null && user.getDeleted() != 0) {
            throw new BizException(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, "token 无效或已过期");
        }

        // 角色
        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new QueryWrapper<SysUserRole>().eq("user_id", user.getId()))
                .stream().map(SysUserRole::getRoleId).toList();
        List<SysRole> roles = roleIds.isEmpty() ? List.of() : sysRoleMapper.selectList(
                new QueryWrapper<SysRole>().in("id", roleIds)
                        .eq("deleted", 0).eq("status", "active"));

        // 菜单（经角色-菜单关联）
        List<Long> menuIds = roles.isEmpty() ? List.of() : sysRoleMenuMapper.selectList(
                        new QueryWrapper<SysRoleMenu>().in("role_id",
                                roles.stream().map(SysRole::getId).toList()))
                .stream().map(SysRoleMenu::getMenuId).distinct().toList();
        List<SysMenu> menus = menuIds.isEmpty() ? List.of() : sysMenuMapper.selectList(
                new QueryWrapper<SysMenu>().in("id", menuIds)
                        .eq("deleted", 0).eq("status", "active"));

        List<String> permissionCodes = menus.stream()
                .map(SysMenu::getPermissionCode)
                .filter(code -> code != null && !code.isBlank())
                .sorted()
                .toList();

        return new AdminLoginResponse.Me(brief(user),
                roles.stream().map(AdminLoginResponse.RoleItem::of).toList(),
                buildTree(menus),
                permissionCodes);
    }

    private AdminLoginResponse.AdminUserBrief brief(SysUser user) {
        return new AdminLoginResponse.AdminUserBrief(
                user.getId(), user.getUsername(), user.getNickname(), user.getStatus());
    }

    /** 菜单列表 → 树（parentId=0 根，同级 sortOrder 升序） */
    private List<AdminLoginResponse.MenuNode> buildTree(List<SysMenu> menus) {
        Map<Long, List<SysMenu>> byParent = menus.stream()
                .collect(Collectors.groupingBy(SysMenu::getParentId, LinkedHashMap::new, Collectors.toList()));
        return buildLevel(0L, byParent);
    }

    private List<AdminLoginResponse.MenuNode> buildLevel(Long parentId,
                                                         Map<Long, List<SysMenu>> byParent) {
        List<SysMenu> children = byParent.getOrDefault(parentId, List.of());
        return children.stream()
                .sorted(Comparator.comparing(SysMenu::getSortOrder))
                .map(m -> AdminLoginResponse.MenuNode.of(m, buildLevel(m.getId(), byParent)))
                .toList();
    }
}
