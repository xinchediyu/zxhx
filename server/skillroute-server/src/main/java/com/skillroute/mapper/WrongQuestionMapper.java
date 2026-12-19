package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.WrongQuestion;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 错题本表访问（wrong_question）。
 */
@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {

    /**
     * C-A1-04 stats.wrong_count：错题数=weak 条数
     *
     * @param studentId 学员 ID
     * @return 该学员错题本中薄弱（weak）状态的条数
     */
    @Select("SELECT COUNT(*) FROM wrong_question WHERE student_id = #{studentId} "
            + "AND mastery_status = 'weak' AND deleted = 0")
    long countWeakByStudent(@Param("studentId") Long studentId);
}
