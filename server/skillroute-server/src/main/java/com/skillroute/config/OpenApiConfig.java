package com.skillroute.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档（02 第 8 项：Knife4j/OpenAPI），路径 /doc.html。
 * 按端别分组（方案 A 2026-12-19 拍板）：顶部下拉切换「学员端接口 / 管理端接口」，
 * 组内左侧按 @Tag 列出各 controller 访问入口。
 */
@Configuration
public class OpenApiConfig {

    /**
     * OpenAPI 元信息（knife4j/Swagger UI 展示用；接口契约基准以 04 文档为准）：作者 + 版本。
     *
     * @return OpenAPI 文档对象
     */
    @Bean
    public OpenAPI skillRouteOpenApi() {
        return new OpenAPI().info(new Info()
                .title("智学航线 API")
                .description("作者：星尘低语\n\nSkillRoute AI 主服务接口（契约基准：docs/design/04.API接口设计.md）")
                .version("1.0")
                .contact(new Contact().name("星尘低语")));
    }

    /**
     * 学员端接口分组（C 端 controller：/api/student/**）。
     *
     * @return 学员端分组
     */
    @Bean
    public GroupedOpenApi studentApi() {
        return GroupedOpenApi.builder()
                .group("学员端接口")
                .pathsToMatch("/api/student/**")
                .build();
    }

    /**
     * 管理端接口分组（B 端 controller：/api/admin/**）。
     *
     * @return 管理端分组
     */
    @Bean
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("管理端接口")
                .pathsToMatch("/api/admin/**")
                .build();
    }
}
