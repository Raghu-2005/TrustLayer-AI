# --- Build stage ---
FROM gradle:8.14-jdk21-alpine AS build
WORKDIR /workspace

COPY settings.gradle.kts build.gradle.kts gradle.properties /workspace/
COPY libs/common-kernel /workspace/libs/common-kernel
COPY apps/backend/ai-service /workspace/apps/backend/ai-service

RUN gradle :apps:backend:ai-service:bootJar --no-daemon -x test

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S atvp && adduser -S atvp -G atvp
WORKDIR /app
COPY --from=build /workspace/apps/backend/ai-service/build/libs/ai-service.jar /app/app.jar
USER atvp
EXPOSE 8084
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
