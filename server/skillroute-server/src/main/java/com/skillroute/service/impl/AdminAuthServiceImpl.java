package com.skillroute.service.impl;

import com.skillroute.enums.EnableStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.result.R;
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
import com.skillroute.redis.AdminContextCacheManager;
import com.skillroute.redis.AuthRateLimiter;
import com.skillroute.redis.LoginLockManager;
import com.skillroute.redis.SessionManager;
import com.skillroute.context.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.utils.JwtUtil;
import com.skillroute.service.AdminAuthService;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.dto.LoginDto;
import lombok.RequiredArgsConstructor;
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
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.vo.AdminLoginVo;
import com.skillroute.domain.vo.AdminMeVo;
import com.skillroute.domain.vo.AdminMenuNodeVo;
import com.skillroute.domain.vo.AdminRoleItemVo;
import com.skillroute.domain.vo.AdminUserBriefVo;
import com.skillroute.constant.AuthMessageConstant;
import com.skillroute.exception.AccountDisabledException;
import com.skillroute.exception.CredentialsException;
import com.skillroute.exception.OldPasswordException;
import com.skillroute.exception.TokenInvalidException;

/**
 * B12 系统管理-认证（B-B12-01/02/03/04）。
 * X2 批 1：连错 5 次锁 5 分钟（423）、IP+账号双频控（429）、首登改密清除（B-B12-04）。
 */
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements AdminAuthService {

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysMenuMapper sysMenuMapper;
    private final JwtService jwtService;
    private final SessionManager sessionManager;
    private final PasswordEncoder passwordEncoder;
    private final LoginLockManager loginLockManager;
    private final AuthRateLimiter authRateLimiter;
    private final AdminContextCacheManager adminContextCache;


    /**
     * B-B12-01 后台登录（频控 → 锁定 → 凭据 → 签发）
     *
     * @param request 登录请求体
     * @param ip 客户端 IP（频控维度）
     * @return 登录态载荷（签发 token 并建立 Redis 会话）
     */
    @Transactional
    public AdminLoginVo login(LoginDto request, String ip) {
        authRateLimiter.check(JwtService.SIDE_ADMIN, ip, request.getUsername());
        loginLockManager.checkLocked(JwtService.SIDE_ADMIN, request.getUsername());

        SysUser user = sysUserMapper.selectOne(new QueryWrapper<SysUser>()
                .eq("username", request.getUsername())
                .eq("deleted", 0));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginLockManager.recordFailure(JwtService.SIDE_ADMIN, request.getUsername());
            throw new CredentialsException(AuthMessageConstant.CREDENTIALS_ERROR);
        }
        if (user.getStatus() == EnableStatus.DISABLED) {
            throw new AccountDisabledException(AuthMessageConstant.ACCOUNT_DISABLED);
        }

        loginLockManager.reset(JwtService.SIDE_ADMIN, request.getUsername());
        user.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        sysUserMapper.updateById(user);

        JwtUtil.IssuedToken issued = jwtService.issue(JwtService.SIDE_ADMIN,
                user.getId(), user.getUsername());
        sessionManager.create(JwtService.SIDE_ADMIN, issued.jti(), user.getId());

        return new AdminLoginVo(issued.token(), issued.expiresInSeconds(),
                user.getMustChangePassword(), brief(user, false));
    }

    /**
     * B-B12-02 后台登出
     *
     * @param user 当前登录用户（登出撤销其会话）
     */
    public void logout(AuthUser user) {
        sessionManager.invalidate(user.side(), user.jti(), user.userId());
    }

    /**
     * B-B12-04 修改本人密码：原密码错 400 10007（指向 old_password）；成功清除首登改密标记，会话保持
     *
     * @param authUser 当前登录用户
     * @param oldPassword 原密码（校验失败 400 code=10007 指向 old_password）
     * @param newPassword 新密码（6~20 位，BCrypt 加盐存储）
     */
    @Transactional
    public void changePassword(AuthUser authUser, String oldPassword, String newPassword) {
        SysUser user = sysUserMapper.selectById(authUser.userId());
        if (user == null || (user.getDeleted() != null && user.getDeleted() != 0)) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new OldPasswordException(AuthMessageConstant.OLD_PASSWORD_ERROR, List.of(new R.FieldErrorItem("old_password", AuthMessageConstant.FIELD_OLD_PASSWORD)));
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        sysUserMapper.updateById(user);
        adminContextCache.evict(user.getId());
    }

    /**
     * B-B12-03 当前用户与权限（roles + 菜单树 + 按钮权限码）
     *
     * @param authUser 当前登录用户
     * @return 当前用户权限聚合（roles + 菜单树 + 权限码）
     */
    public AdminMeVo me(AuthUser authUser) {
        SysUser user = sysUserMapper.selectById(authUser.userId());
        if (user == null || user.getDeleted() != null && user.getDeleted() != 0) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }

        // 角色
        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new QueryWrapper<SysUserRole>().eq("user_id", user.getId()))
                .stream().map(SysUserRole::getRoleId).toList();
        List<SysRole> roles = roleIds.isEmpty() ? List.of() : sysRoleMapper.selectList(
                new QueryWrapper<SysRole>().in("id", roleIds)
                        .eq("deleted", 0).eq("status", EnableStatus.ACTIVE));

        // 菜单（经角色-菜单关联）
        List<Long> menuIds = roles.isEmpty() ? List.of() : sysRoleMenuMapper.selectList(
                        new QueryWrapper<SysRoleMenu>().in("role_id",
                                roles.stream().map(SysRole::getId).toList()))
                .stream().map(SysRoleMenu::getMenuId).distinct().toList();
        List<SysMenu> menus = menuIds.isEmpty() ? List.of() : sysMenuMapper.selectList(
                new QueryWrapper<SysMenu>().in("id", menuIds)
                        .eq("deleted", 0).eq("status", EnableStatus.ACTIVE));

        List<String> permissionCodes = menus.stream()
                .map(SysMenu::getPermissionCode)
                .filter(code -> code != null && !code.isBlank())
                .sorted()
                .toList();

        return new AdminMeVo(brief(user, true),
                roles.stream().map(AdminRoleItemVo::of).toList(),
                buildTree(menus),
                permissionCodes);
    }

    /**
     * includeMustChange：me（B-B12-03）带首登改密标记；登录载荷按契约不带（走顶层字段）
     *
     * @param user 用户实体
     * @param includeMustChange 是否携带首登改密标记（登录载荷 false、me 响应 true，04 §4.11）
     * @return 用户安全字段（不含 password_hash）
     */
    private AdminUserBriefVo brief(SysUser user, boolean includeMustChange) {
        return new AdminUserBriefVo(
                user.getId(), user.getUsername(), user.getNickname(), user.getStatus(),
                includeMustChange ? user.getMustChangePassword() : null);
    }

    /**
     * 菜单列表 → 树（parentId=0 根，同级 sortOrder 升序）
     *
     * @param menus 待装配的菜单实体列表
     * @return 菜单树节点列表（parentId=0 起，同级 sortOrder 升序）
     */
    private List<AdminMenuNodeVo> buildTree(List<SysMenu> menus) {
        Map<Long, List<SysMenu>> byParent = menus.stream()
                .collect(Collectors.groupingBy(SysMenu::getParentId, LinkedHashMap::new, Collectors.toList()));
        return buildLevel(0L, byParent);
    }

    /**
     * 递归装配菜单树的单层节点（同级 sortOrder 升序，向下展开 children）
     * @param parentId 父级菜单 ID（0=根）
     * @param byParent 按父级分组的菜单映射
     * @return 该父级下的树节点列表（递归装配子级）
     */
    private List<AdminMenuNodeVo> buildLevel(Long parentId,
                                                         Map<Long, List<SysMenu>> byParent) {
        List<SysMenu> children = byParent.getOrDefault(parentId, List.of());
        return children.stream()
                .sorted(Comparator.comparing(SysMenu::getSortOrder))
                .map(m -> AdminMenuNodeVo.of(m, buildLevel(m.getId(), byParent)))
                .toList();
    }
}
