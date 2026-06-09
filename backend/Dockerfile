# syntax=docker/dockerfile:1.7
# Multi-stage build for the Stratosphere backend.
# Stage 1: build the fat jar with Maven on JDK 21.
# Stage 2: copy the jar onto a minimal JRE image.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -e -ntp dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -e -ntp -DskipTests package && \
    cp target/stratosphere-backend.jar /tmp/app.jar

FROM eclipse-temurin:21-jre AS runtime
RUN groupadd --system stratosphere && useradd --system --gid stratosphere stratosphere
WORKDIR /app
COPY --from=build /tmp/app.jar /app/app.jar
USER stratosphere

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness | grep -q UP || exit 1

ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar /app/app.jar"]
