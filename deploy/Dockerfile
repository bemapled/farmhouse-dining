# ============================================================
# Dockerfile — 农家乐后端镜像构建（Docker 部署方式使用）
# ============================================================
# 构建命令（在 backend 目录执行）：
#   docker build -f ../deploy/Dockerfile -t farmhouse-backend .
# ============================================================

# ---- 构建阶段：用 Maven 打包 ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# 先拷贝 pom 与源码（利用层缓存）
COPY pom.xml .
RUN mvn -q dependency:go-offline || true
COPY src ./src
RUN mvn -q clean package -DskipTests

# ---- 运行阶段：精简 JRE ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/farmhouse-dining-1.0.0.jar app.jar
EXPOSE 8080
# 环境变量由 docker-compose 注入
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
