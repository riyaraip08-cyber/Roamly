# One image: Spring Boot serves the API and the built React app.
# Uses no BuildKit-only syntax, so it also builds where buildx is not installed.

FROM node:24-bookworm-slim AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-fund --no-audit
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS api
WORKDIR /app
COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
RUN ./mvnw -B -q dependency:go-offline
COPY backend/src src
COPY --from=web /web/dist src/main/resources/static
# Tests, formatting and coverage run in CI before the image is built.
RUN ./mvnw -B -q -DskipTests package \
    && java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home app
WORKDIR /app
COPY --from=api /app/extracted/dependencies/ ./
COPY --from=api /app/extracted/spring-boot-loader/ ./
COPY --from=api /app/extracted/snapshot-dependencies/ ./
COPY --from=api /app/extracted/application/ ./
USER app
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60"
EXPOSE 8081
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
    CMD curl --fail --silent "http://127.0.0.1:${SERVER_PORT:-${PORT:-8081}}/actuator/health/readiness" || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
