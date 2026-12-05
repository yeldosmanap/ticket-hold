# syntax=docker/dockerfile:1

# ---------- 1. Сборка ----------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace

# Сначала только wrapper и pom: слой с зависимостями кешируется, пока не меняется pom.xml.
# Внутри контейнера нет ~/.m2/settings.xml, поэтому зависимости берутся из Maven Central.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

COPY src/ src/
# Тесты пропускаются: Testcontainers внутри docker build не запустить. Их гоняют отдельно (./mvnw verify).
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

# ---------- 2. Рантайм ----------
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app
USER app

# Слои от редко меняющихся к часто меняющимся, чтобы пересборка после правки кода была быстрой
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
