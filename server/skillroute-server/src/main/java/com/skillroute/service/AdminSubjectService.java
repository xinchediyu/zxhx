package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateSubjectDto;
import com.skillroute.domain.dto.UpdateSubjectDto;
import com.skillroute.domain.query.SubjectQuery;
import com.skillroute.domain.vo.SubjectVo;
import com.skillroute.result.PageResult;

import java.util.Map;

/**
 * B1 学科管理服务（B-B1-01~04，BR-CONT-01/02/07，04 §4.1）。
 * 实现见 service/impl/AdminSubjectServiceImpl。
 */
public interface AdminSubjectService {

    /** B-B1-01 学科列表（page 为空=全量字典，否则分页） */
    PageResult<SubjectVo> list(SubjectQuery query);

    /** B-B1-02 学科新增（subject_name 唯一） */
    SubjectVo create(CreateSubjectDto request, AuthUser operator);

    /** B-B1-03 学科修改（改名走唯一校验；状态变更另走 B-B1-23） */
    SubjectVo update(Long id, UpdateSubjectDto request, AuthUser operator);

    /** B-B1-04 学科删除（关键引用禁删；非关键需 confirm；逻辑删除置本行 id） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
