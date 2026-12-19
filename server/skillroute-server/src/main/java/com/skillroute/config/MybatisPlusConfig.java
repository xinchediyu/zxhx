package com.skillroute.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置（02 第 8 项）：分页插件（04 §2.3 统一分页约定，批2 列表接口用）。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * MyBatis-Plus 分页插件（04 §2.3 统一分页约定，列表接口 page/pageSize 依赖）。
     *
     * @return 含 MySQL 分页拦截器的配置对象
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
