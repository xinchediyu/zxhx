package com.skillroute.service;

import com.skillroute.context.AuthUser;

import java.util.List;
import java.util.Map;
import com.skillroute.domain.dto.CreateRoleDto;
import com.skillroute.domain.dto.UpdateRoleDto;
import com.skillroute.domain.vo.AdminRoleVo;
import com.skillroute.domain.vo.AssignMenusVo;

/**
 * B12 角色管理服务（B-B12-11~15，BR-SYS-02，04 §4.11）。
 * 实现见 service/impl/AdminRoleServiceImpl。
 */
public interface AdminRoleService {

    /** B-B12-11 角色列表（不分页，含计算字段与 menu_ids 回显） */
    List<AdminRoleVo> list();

    /** B-B12-12 角色新增（role_code 全局唯一） */
    AdminRoleVo create(CreateRoleDto request, AuthUser operator);

    /** B-B12-13 角色修改（role_code 不可改） */
    AdminRoleVo update(Long id, UpdateRoleDto request, AuthUser operator);

    /** B-B12-14 角色删除（逻辑删除，须 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);

    /** B-B12-15 角色菜单分配（menu_ids 全量覆盖 + 幂等键） */
    AssignMenusVo assignMenus(Long id, List<Long> menuIds,
                                                 String idempotencyKey, AuthUser operator);

    /** 角色当前分配的菜单 ID（create/update 响应回显） */
    List<Long> menuIdsOf(Long roleId);
}
