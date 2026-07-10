# --- Build stage ---
FROM gradle:8.14-jdk21-alpine AS build
WORKDIR /workspace

COPY settings.gradle.kts build.gradle.kts gradle.properties /workspace/
COPY libs/common-kernel /workspace/libs/common-kernel
COPY apps/backend/verification-service /workspace/apps/backend/verification-service

RUN gradle :apps:backend:verification-service:bootJar --no-daemon -x test

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S atvp && adduser -S atvp -G atvp
WORKDIR /app
COPY --from=build /workspace/apps/backend/verification-service/build/libs/verification-service.jar /app/app.jar
USER atvp
EXPOSE 8083
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
