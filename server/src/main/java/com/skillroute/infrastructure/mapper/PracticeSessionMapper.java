package com.skillroute.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.skillroute.infrastructure.entity.PracticeSession;

/**
 * 练习会话表访问（practice_session）。
 */
@Mapper
public interface PracticeSessionMapper extends BaseMapper<PracticeSession> {

    /** C-A1-04 stats.practice_count：做题数=已交卷会话题数（completed+abandoned 均保留计入统计） */
    @Select("SELECT COUNT(*) FROM practice_session WHERE student_id = #{studentId} "
            + "AND status IN ('completed', 'abandoned') AND deleted = 0")
    long countSubmittedByStudent(@Param("studentId") Long studentId);
}
