# syntax=docker/dockerfile:1

############################################
# Stage 1: build the jar and split it into layers
############################################
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Maven wrapper + pom first (better layer caching)
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Windows checkouts: strip CRLF and make sure the wrapper is executable
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY src src

# Tests need Docker (Testcontainers), so they run in CI, not in the image build.
# The Maven cache is kept between builds with a BuildKit cache mount.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -DskipTests -Djacoco.skip=true package

# Extract Spring Boot layers: dependencies change rarely, application code often
RUN cp target/*.jar application.jar \
 && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

############################################
# Stage 2: minimal runtime (JRE only, Alpine)
############################################
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app

# Least-changing layers first, application code last
COPY --from=build --chown=spring:spring /workspace/extracted/dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/application/ ./

USER spring
EXPOSE 8080

# Size the heap from the container memory limit, and crash cleanly on OOM
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["java", "-jar", "application.jar"]