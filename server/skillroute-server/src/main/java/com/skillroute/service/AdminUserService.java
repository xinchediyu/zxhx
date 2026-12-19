package com.skillroute.service;

import com.skillroute.context.AuthUser;

import java.util.Map;
import com.skillroute.domain.dto.CreateUserDto;
import com.skillroute.domain.dto.UpdateUserDto;
import com.skillroute.result.PageResult;
import com.skillroute.domain.vo.AdminUserVo;

/**
 * B12 用户管理服务（B-B12-05~10，BR-SYS-01，04 §4.11）。
 * 实现见 service/impl/AdminUserServiceImpl。
 */
public interface AdminUserService {

    /** B-B12-05 用户列表（keyword/status 筛选，含已删标记，分页） */
    PageResult<AdminUserVo> list(String keyword, String status,
                                                        long page, long pageSize);

    /** B-B12-06 用户新增（初始 123456 + 强制改密） */
    AdminUserVo create(CreateUserDto request, AuthUser operator);

    /** B-B12-07 用户修改（nickname/status/role_ids，禁改 username/password） */
    AdminUserVo update(Long id, UpdateUserDto request, AuthUser operator);

    /** B-B12-08 用户删除（逻辑删除，防自删与超管，须 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);

    /** B-B12-09 用户恢复（幂等键，仅 deleted=1） */
    Map<String, Object> restore(Long id, String idempotencyKey, AuthUser operator);

    /** B-B12-10 重置密码（幂等键，123456 + 强制改密，写操作日志） */
    Map<String, Object> resetPassword(Long id, String idempotencyKey, AuthUser operator);
}
