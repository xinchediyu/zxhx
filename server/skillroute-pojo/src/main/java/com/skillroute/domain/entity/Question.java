package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 逻辑题目（表 question，03 题库域版本载体稳定标识；批 2 仅错题摘要链路用）。
 */
@TableName("question")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "逻辑题目")
public class Question {

    /** 主键（题目 ID，Excel 回灌覆盖以此匹配） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键（题目 ID）")
    private Long id;
    /** 题池：practice=练习题库 interview=面试题库 */
    @Schema(description = "题池：practice/interview")
    private String bankType;
    /** 当前生效（已上架）版本 ID（无上架版本为 NULL） */
    @Schema(description = "当前生效（已上架）版本 ID")
    private Long currentVersionId;
    /** 创建人 */
    @Schema(description = "创建人")
    private Long createUser;
    /** 最近修改人 */
    @Schema(description = "最近修改人")
    private Long updateUser;
    /** 逻辑删除：0=未删除 1=已删除（B 类） */
    @Schema(description = "逻辑删除：0=未删除 1=已删除")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
