# 语法声明：用新版 BuildKit 的 Dockerfile 语法
# syntax=docker/dockerfile:1

# 运行时镜像：只需要 JRE（不用装 JDK），Java 8 和项目一致
# （eclipse-temurin 是官方推荐的 OpenJDK 发行版，arm64/amd64 都有）
FROM eclipse-temurin:8-jre

WORKDIR /app

# 建一个非 root 用户来跑应用：行业惯例，容器被攻破时权限更小
RUN groupadd --system app && useradd --system --gid app --home-dir /app app

# 把 Maven 打出来的可执行 jar 复制进来
# （构建镜像前要先执行 mvn package 生成 sky-server/target/sky-server-*.jar）
COPY sky-server/target/sky-server-*.jar app.jar

USER app
EXPOSE 8080

# MaxRAMPercentage：JVM 最大堆 = 容器内存上限的 75%（K8s 里 limits 512Mi，JVM 会自动按它算）
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
