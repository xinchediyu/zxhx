package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.vo.ContentStatusVo;

/**
 * B1 内容状态流转服务（B-B1-23，BR-CONT-04/05，04 §4.1，五类资源统一发布/下线）。
 * 实现见 service/impl/AdminContentStateServiceImpl。
 */
public interface AdminContentStateService {

    /**
     * B-B1-23 内容状态流转（状态机 draft→published / published→offline / offline→published，一步制发布）
     * @param type 内容类型：subject/stage/course/knowledge-point/route
     * @param id 内容 ID
     * @param targetStatus 目标状态：published/offline
     * @param operator 当前操作人
     * @return 流转结果（id/type/status/update_time）
     */
    ContentStatusVo changeStatus(String type, Long id, String targetStatus, AuthUser operator);
}
