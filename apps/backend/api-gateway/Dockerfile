# --- Build stage ---
FROM gradle:8.14-jdk21-alpine AS build
WORKDIR /workspace

COPY settings.gradle.kts build.gradle.kts gradle.properties /workspace/
COPY libs/common-kernel /workspace/libs/common-kernel
COPY apps/backend/api-gateway /workspace/apps/backend/api-gateway

RUN gradle :apps:backend:api-gateway:bootJar --no-daemon -x test

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S atvp && adduser -S atvp -G atvp
WORKDIR /app
COPY --from=build /workspace/apps/backend/api-gateway/build/libs/api-gateway.jar /app/app.jar
USER atvp
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
