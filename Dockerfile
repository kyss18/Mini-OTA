# syntax=docker/dockerfile:1
# Image cho backend Mini-OTA (Spring Boot 4, Java 17, Gradle).
# Giải thích từng dòng: D:\docs\docker-lesson\buoi-2\03-ap-dung-mini-ota.md

# ---------- Stage 1: build jar ----------
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

# Chỉ copy file cấu hình Gradle trước -> layer tải dependency được cache
# tới khi build.gradle / settings.gradle / phiên bản Gradle đổi.
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

# Source thay đổi thường xuyên nhất -> copy sau cùng
COPY src ./src
# -x test: không chạy test khi build image (test chạy ở CI / máy dev)
RUN ./gradlew bootJar -x test --no-daemon

# ---------- Stage 2: chạy ----------
FROM eclipse-temurin:17-jre-alpine AS runner
WORKDIR /app

# User không phải root. Thư mục uploads phải thuộc user này vì HotelStorage
# gọi Files.createDirectories("uploads/hotels") ngay lúc khởi động.
RUN addgroup -S app && adduser -S app -G app \
    && mkdir -p /app/uploads && chown -R app:app /app

COPY --from=builder --chown=app:app /app/build/libs/*.jar app.jar

USER app
EXPOSE 8080
# MaxRAMPercentage: heap tối đa = 75% RAM được cấp cho container (không phải RAM của cả máy)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
