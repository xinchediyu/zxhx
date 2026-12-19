# 智学航线主服务镜像（02 D13：Maven 多阶段构建 jar + JRE 运行）
# 构建上下文 = server/（deploy/docker-compose.yml 中 context: ../server）
# .env 不入镜像（02 §5 规则 7）：密钥由 compose environment 注入
# 依赖锁定见 deploy/DEPENDENCIES.md §1（Spring Boot 3.3.5 / JDK 17）

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY . .
# 跳过测试（部署构建）；测试在开发态 mvn test 跑（阶段 1 已 10/10）
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre
ENV TZ=Asia/Shanghai
WORKDIR /app
# artifactId-version 命名（pom.xml 无 finalName 覆盖）
COPY --from=build /build/target/skillroute-server-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
# 健康探测由 compose healthcheck 用 bash /dev/tcp 探 8080（JRE 镜像无 curl）
ENTRYPOINT ["java", "-jar", "app.jar"]
