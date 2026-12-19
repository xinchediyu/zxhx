package com.skillroute.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档（02 第 8 项：Knife4j/OpenAPI），路径 /doc.html。
 */
@Configuration
public class OpenApiConfig {

    /**
     * OpenAPI 元信息（knife4j/Swagger UI 展示用；接口契约基准以 04 文档为准）。
     *
     * @return OpenAPI 文档对象
     */
    @Bean
    public OpenAPI skillRouteOpenApi() {
        return new OpenAPI().info(new Info()
                .title("智学航线 API")
                .description("SkillRoute AI 主服务接口（契约基准：docs/design/04.API接口设计.md）")
                .version("1.0"));
    }
}
