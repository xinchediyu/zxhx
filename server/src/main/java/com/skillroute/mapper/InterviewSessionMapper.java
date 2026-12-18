package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.InterviewSession;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 面试会话表访问（interview_session）。
 */
@Mapper
public interface InterviewSessionMapper extends BaseMapper<InterviewSession> {

    /**
     * C-A1-04 stats.interview_count：面试数=completed 会话数
     *
     * @param studentId 学员 ID
     * @return 该学员已完成（completed）的面试会话数
     */
    @Select("SELECT COUNT(*) FROM interview_session WHERE student_id = #{studentId} "
            + "AND status = 'completed' AND deleted = 0")
    long countCompletedByStudent(@Param("studentId") Long studentId);
}
