# syntax=docker/dockerfile:1

# ---- Build: compile and test-free package with the Maven Wrapper
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Dependencies in their own layer: they only download again when pom.xml changes.
RUN --mount=type=cache,target=/root/.m2 ./mvnw --batch-mode --no-transfer-progress dependency:go-offline
COPY src src
# Tests run in CI (they need Docker for Testcontainers).
RUN --mount=type=cache,target=/root/.m2 ./mvnw --batch-mode --no-transfer-progress package -DskipTests \
	&& java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination target/extracted

# ---- Runtime: small JRE, non-root, layered for faster pulls
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S ftask && adduser -S ftask -G ftask
WORKDIR /app
COPY --from=build --chown=ftask:ftask /workspace/target/extracted/dependencies/ ./
COPY --from=build --chown=ftask:ftask /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build --chown=ftask:ftask /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=ftask:ftask /workspace/target/extracted/application/ ./
USER ftask
ENV SPRING_PROFILES_ACTIVE=prod \
	JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
	CMD wget -qO- "http://127.0.0.1:${PORT:-8080}/actuator/health" | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
