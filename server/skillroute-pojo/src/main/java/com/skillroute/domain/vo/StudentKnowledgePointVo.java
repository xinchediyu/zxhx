package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * C 端知识点标签（C-A3-02/03 knowledge_points 元素）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端知识点标签")
public class StudentKnowledgePointVo {

    /** 知识点 ID */
    @Schema(description = "知识点 ID")
    private Long id;
    /** 知识点名称 */
    @Schema(description = "知识点名称")
    private String kpName;
}
