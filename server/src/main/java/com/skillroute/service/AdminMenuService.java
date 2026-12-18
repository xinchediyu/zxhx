package com.skillroute.service;

import com.skillroute.domain.dto.AdminMenuDto;
import com.skillroute.security.AuthUser;

import java.util.List;
import java.util.Map;

/**
 * B12 菜单管理服务（B-B12-16~19，BR-SYS-02，04 §4.11：树形免分页，逐行维护 T-40）。
 * 实现见 service/impl/AdminMenuServiceImpl。
 */
public interface AdminMenuService {

    /** B-B12-16 菜单树（全量树形，parentId=0 根，同级 sortOrder 升序） */
    List<AdminMenuDto.MenuView> tree();

    /** B-B12-17 菜单新增（父级须存在，permission_code 全局唯一） */
    AdminMenuDto.MenuView create(AdminMenuDto.CreateMenuRequest request, AuthUser operator);

    /** B-B12-18 菜单修改（防父级指向自身或子孙） */
    AdminMenuDto.MenuView update(Long id, AdminMenuDto.UpdateMenuRequest request, AuthUser operator);

    /** B-B12-19 菜单删除（有子禁删 30004，须 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
