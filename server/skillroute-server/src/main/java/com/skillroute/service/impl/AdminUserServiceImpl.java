package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.result.R;
import com.skillroute.enums.EnableStatus;
import com.skillroute.domain.entity.SysRole;
import com.skillroute.domain.entity.SysUser;
import com.skillroute.domain.entity.SysUserRole;
import com.skillroute.mapper.SysRoleMapper;
import com.skillroute.mapper.SysUserMapper;
import com.skillroute.mapper.SysUserRoleMapper;
import com.skillroute.redis.AdminContextCacheManager;
import com.skillroute.redis.IdempotencyManager;
import com.skillroute.redis.SessionManager;
import com.skillroute.context.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.skillroute.domain.dto.CreateUserDto;
import com.skillroute.domain.dto.UpdateUserDto;
import com.skillroute.result.PageResult;
import com.skillroute.domain.vo.AdminUserVo;
import com.skillroute.domain.vo.RoleRefVo;
import com.skillroute.constant.AuthMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.StateNotAllowedException;
import com.skillroute.exception.ValidationException;

/**
 * B12 用户管理（B-B12-05~10，BR-SYS-01）：
 * 列表（含已删标记）/新增（初始密码 123456+强制改密）/修改/逻辑删除（防自删与超管）/恢复/重置密码。
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    /**
     * 设计口径：新增与重置的初始密码统一 123456 + must_change_password=1
     */
    static final String DEFAULT_PASSWORD = "123456";
    private static final String SUPER_ROLE_CODE = "super_admin";

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final SessionManager sessionManager;
    private final AdminContextCacheManager adminContextCache;
    private final IdempotencyManager idempotencyManager;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B12-05 用户列表（keyword/status 筛选，含已删标记，按 create_time 倒序）
     *
     * @param keyword 关键词（用户名/昵称模糊，可空）
     * @param status 状态筛选（1=正常/2=禁用，可空）
     * @param page 页码（从 1 起）
     * @param pageSize 页大小（1~100，控制器已夹取）
     * @return 分页用户列表（含已删标记与角色引用）
     */
    public PageResult<AdminUserVo> list(String keyword, String status,
                                                               long page, long pageSize) {
        QueryWrapper<SysUser> wrapper = new QueryWrapper<SysUser>()
                // 用户列表展示「最后登录」列，按其倒序（未登录过的 NULL 排末尾）
                .orderByDesc("last_login_at");
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like("username", keyword).or().like("nickname", keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq("status", status);
        }
        Page<SysUser> result = sysUserMapper.selectPage(new Page<>(page, pageSize), wrapper);
        Map<Long, List<RoleRefVo>> rolesByUser = roleRefsOf(
                result.getRecords().stream().map(SysUser::getId).toList());
        List<AdminUserVo> list = result.getRecords().stream()
                .map(u -> toView(u, rolesByUser.getOrDefault(u.getId(), List.of())))
                .toList();
        return new PageResult<>(list, result.getTotal(),
                result.getCurrent(), result.getSize());
    }

    /**
     * B-B12-06 用户新增（user:create）：username 全局唯一（含已删占用），初始 123456 + 强制改密
     *
     * @param request 新增请求体
     * @param operator 当前操作人（写操作日志）
     * @return 新建用户视图（初始密码 123456 + 强制改密）
     */
    @Transactional
    public AdminUserVo create(CreateUserDto request, AuthUser operator) {
        long taken = sysUserMapper.selectCount(new QueryWrapper<SysUser>()
                .eq("username", request.getUsername()));
        if (taken > 0) {
            throw new DuplicateException(AuthMessageConstant.USERNAME_TAKEN);
        }
        List<SysRole> roles = requireRoles(request.getRoleIds());

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setNickname(request.getNickname().trim());
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setStatus(EnableStatus.ACTIVE);
        user.setMustChangePassword(true);
        sysUserMapper.insert(user);

        replaceRoles(user.getId(), roles);
        adminContextCache.evict(user.getId());
        operLogService.success("system", "user_create",
                "{\"username\":\"" + user.getUsername() + "\"}", operator);
        return toView(user, roleRefsOf(List.of(user.getId())).get(user.getId()));
    }

    /**
     * B-B12-07 用户修改（user:update）：nickname/status/role_ids 选填，禁改 username/password
     *
     * @param id 用户 ID
     * @param request 修改请求体（选填字段）
     * @param operator 当前操作人
     * @return 修改后的用户视图
     */
    @Transactional
    public AdminUserVo update(Long id, UpdateUserDto request,
                                        AuthUser operator) {
        SysUser user = requireUser(id);
        if (request.getNickname() != null && !request.getNickname().isBlank()) {
            user.setNickname(request.getNickname().trim());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        sysUserMapper.updateById(user);

        List<RoleRefVo> roleRefs;
        if (request.getRoleIds() != null) {
            List<SysRole> roles = requireRoles(request.getRoleIds());
            replaceRoles(user.getId(), roles);
            roleRefs = roles.stream()
                    .map(r -> new RoleRefVo(r.getRoleCode(), r.getRoleName())).toList();
        } else {
            roleRefs = roleRefsOf(List.of(user.getId())).getOrDefault(user.getId(), List.of());
        }

        // 禁用即失效：撤销全部后台会话并刷新上下文缓存（04 §2.6）
        if (request.getStatus() == EnableStatus.DISABLED) {
            sessionManager.invalidateByUser(JwtService.SIDE_ADMIN, user.getId());
        }
        adminContextCache.evict(user.getId());
        operLogService.success("system", "user_update",
                "{\"id\":" + id + ",\"status\":\"" + user.getStatus() + "\"}", operator);
        return toView(user, roleRefs);
    }

    /**
     * B-B12-08 用户删除（user:delete）：逻辑删除可恢复；禁自删、禁删超管（防自锁）
     *
     * @param id 用户 ID
     * @param confirm 二次确认标记（须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        requireConfirm(confirm);
        SysUser user = requireUser(id);
        if (user.getId().equals(operator.userId())) {
            throw new StateNotAllowedException(AuthMessageConstant.DELETE_SELF_FORBIDDEN);
        }
        if (hasSuperAdminRole(user.getId())) {
            throw new StateNotAllowedException(AuthMessageConstant.DELETE_SUPER_ADMIN_FORBIDDEN);
        }
        user.setDeleted(1);
        sysUserMapper.updateById(user);
        sessionManager.invalidateByUser(JwtService.SIDE_ADMIN, user.getId());
        adminContextCache.evict(user.getId());
        operLogService.success("system", "user_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    /**
     * B-B12-09 用户恢复（user:update + 幂等键）：仅 deleted=1 可恢复
     *
     * @param id 用户 ID
     * @param idempotencyKey 幂等票据（可空）
     * @param operator 当前操作人
     * @return 恢复结果（id 与 deleted:0）
     */
    @Transactional
    public Map<String, Object> restore(Long id, String idempotencyKey, AuthUser operator) {
        if (!idempotencyManager.tryAcquire("users/" + id + "/restore", idempotencyKey,
                "restore:" + id)) {
            return Map.of("id", id, "deleted", 0);
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        if (user.getDeleted() == null || user.getDeleted() == 0) {
            throw new StateNotAllowedException(AuthMessageConstant.USER_NOT_DELETED_STATE);
        }
        user.setDeleted(0);
        sysUserMapper.updateById(user);
        adminContextCache.evict(user.getId());
        operLogService.success("system", "user_restore", "{\"id\":" + id + "}", operator);
        return Map.of("id", id, "deleted", 0);
    }

    /**
     * B-B12-10 重置密码（user:reset + 幂等键）：123456 + 强制改密，写 sys_oper_log
     *
     * @param id 用户 ID
     * @param idempotencyKey 幂等票据（可空）
     * @param operator 当前操作人
     * @return 重置结果（data 为空对象）
     */
    @Transactional
    public Map<String, Object> resetPassword(Long id, String idempotencyKey, AuthUser operator) {
        if (!idempotencyManager.tryAcquire("users/" + id + "/password/reset", idempotencyKey,
                "reset:" + id)) {
            return Map.of();
        }
        SysUser user = requireUser(id);
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setMustChangePassword(true);
        sysUserMapper.updateById(user);
        adminContextCache.evict(user.getId());
        operLogService.success("system", "user_reset_password", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 按 ID 取用户（不存在或已删抛 404 code=30001）
     * @param id 用户 ID
     * @return 用户实体（不存在或已删抛 404 code=30001）
     */
    private SysUser requireUser(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null || (user.getDeleted() != null && user.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return user;
    }

    /**
     * 二次确认校验（删除类接口前置）：confirm 须为 true
     * @param confirm 二次确认标记（须为 true，否则 400 code=20001 指向 confirm）
     */
    private void requireConfirm(String confirm) {
        if (!"true".equalsIgnoreCase(confirm)) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("confirm", MessageConstant.CONFIRM_REQUIRED)));
        }
    }

    /**
     * 角色须存在（deleted=0），否则 400 20001 指向 role_ids
     *
     * @param roleIds 角色 ID 列表（须存在且未删除）
     * @return 角色实体列表（数量不匹配抛 400 指向 role_ids）
     */
    private List<SysRole> requireRoles(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("role_ids", AuthMessageConstant.FIELD_ROLE_IDS_REQUIRED)));
        }
        List<SysRole> roles = sysRoleMapper.selectList(new QueryWrapper<SysRole>()
                .in("id", roleIds).eq("deleted", 0));
        if (roles.size() != roleIds.stream().distinct().count()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("role_ids", AuthMessageConstant.FIELD_ROLE_NOT_FOUND)));
        }
        return roles;
    }

    /**
     * 全量覆盖用户-角色绑定（先删后插，事务内执行）
     * @param userId 用户 ID
     * @param roles 替换后的角色绑定（全量覆盖 sys_user_role）
     */
    private void replaceRoles(Long userId, List<SysRole> roles) {
        sysUserRoleMapper.delete(new QueryWrapper<SysUserRole>().eq("user_id", userId));
        for (SysRole role : roles) {
            SysUserRole link = new SysUserRole();
            link.setUserId(userId);
            link.setRoleId(role.getId());
            sysUserRoleMapper.insert(link);
        }
    }

    /**
     * 判定用户是否绑定超管角色（删除防自锁）
     * @param userId 待判定的用户 ID
     * @return 是否绑定 super_admin 角色（删除防自锁判定）
     */
    private boolean hasSuperAdminRole(Long userId) {
        List<Long> roleIds = sysUserRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                .eq("user_id", userId)).stream().map(SysUserRole::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return false;
        }
        return sysRoleMapper.selectCount(new QueryWrapper<SysRole>()
                .in("id", roleIds).eq("role_code", SUPER_ROLE_CODE)) > 0;
    }

    /**
     * 批量取用户角色引用（一次查询，避免 N+1）
     *
     * @param userIds 用户 ID 集合（一次查询避免 N+1）
     * @return 用户 ID 到角色引用列表的映射
     */
    private Map<Long, List<RoleRefVo>> roleRefsOf(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        List<SysUserRole> links = sysUserRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                .in("user_id", userIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        List<Long> roleIds = links.stream().map(SysUserRole::getRoleId).distinct().toList();
        Map<Long, SysRole> roleById = sysRoleMapper.selectList(new QueryWrapper<SysRole>()
                        .in("id", roleIds)).stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));
        return links.stream().collect(Collectors.groupingBy(SysUserRole::getUserId,
                Collectors.mapping(link -> {
                    SysRole role = roleById.get(link.getRoleId());
                    return new RoleRefVo(role.getRoleCode(), role.getRoleName());
                }, Collectors.toList())));
    }

    private AdminUserVo toView(SysUser user, List<RoleRefVo> roles) {
        return new AdminUserVo(user.getId(), user.getUsername(), user.getNickname(),
                user.getStatus(), user.getMustChangePassword(), user.getLastLoginAt(),
                user.getDeleted(), user.getCreateTime(), roles);
    }
}
