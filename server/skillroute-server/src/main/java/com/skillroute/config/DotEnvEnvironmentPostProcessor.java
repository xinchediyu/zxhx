package com.skillroute.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertiesPropertySource;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 加载 deploy/.env（KEY=VALUE）为属性源（02 §5 要点 7：密钥走 .env 不入仓）。
 * 不能用 spring.config.import——Spring 只认 .properties/.yml 扩展名，.env 会被静默跳过。
 * 候选路径按启动工作目录解析：server/skillroute-server/ 模块目录下用 ../../deploy/.env，
 * server/ 父目录下用 ../deploy/.env，仓库根下用 deploy/.env。
 * 优先级 addLast：OS 环境变量与 JVM 系统属性仍高于 .env 文件。
 */
public class DotEnvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "deployDotEnv";

    private static final String[] CANDIDATES = {"../../deploy/.env", "../deploy/.env", "deploy/.env"};

    /**
     * 启动早期加载 deploy/.env 为属性源（spring.config.import 不认 .env 扩展名，改由本处理器注册）。
     * 候选路径按进程工作目录探测（skillroute-server 模块目录 / server/ 父目录 / 仓库根），文件不存在则静默跳过。
     *
     * @param environment 目标环境（幂等：已含本属性源则直接返回）
     * @param application 当前应用（未使用）
     */
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.getPropertySources().contains(PROPERTY_SOURCE_NAME)) {
            return;
        }
        for (String candidate : CANDIDATES) {
            Path path = Path.of(candidate);
            if (!Files.isRegularFile(path)) {
                continue;
            }
            Properties props = new Properties();
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (IOException e) {
                continue;
            }
            environment.getPropertySources()
                    .addLast(new PropertiesPropertySource(PROPERTY_SOURCE_NAME, props));
            return;
        }
    }
}
