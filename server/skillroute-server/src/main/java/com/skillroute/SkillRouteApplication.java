package com.skillroute;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智学航线主服务入口（02 D1：Spring Boot 3 单体四层）。
 * Mapper 注册方式 = 接口级 @Mapper 注解（不用 @MapperScan：其挂在主类会被
 * @WebMvcTest 切片一并执行，而切片无 SqlSessionFactory 会启动失败）。
 */
@SpringBootApplication
@EnableScheduling
public class SkillRouteApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkillRouteApplication.class, args);
    }
}
