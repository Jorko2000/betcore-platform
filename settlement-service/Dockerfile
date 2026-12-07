FROM gradle:8.14-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle :settlement-service:bootJar --no-daemon --max-workers=1 --no-parallel
RUN mkdir -p /workspace/healthcheck \
    && javac -d /workspace/healthcheck /workspace/infra/healthcheck/HttpHealthCheck.java

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/settlement-service/build/libs/settlement-service-1.0.0.jar app.jar
COPY --from=build /workspace/healthcheck/ /app/healthcheck/
EXPOSE 8084
HEALTHCHECK --interval=15s --timeout=5s --start-period=100s --retries=10 \
    CMD ["java", "-cp", "/app/healthcheck", "HttpHealthCheck", "http://127.0.0.1:8084/actuator/health"]
ENTRYPOINT ["java", "-XX:+UseG1GC", "-XX:InitialRAMPercentage=10", "-XX:MaxRAMPercentage=60", "-jar", "/app/app.jar"]
