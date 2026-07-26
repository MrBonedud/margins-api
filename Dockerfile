# syntax=docker/dockerfile:1.7

FROM eclipse-temurin:21-jdk AS builder
WORKDIR /work

# copy wrapper and grant execute
COPY gradlew gradlew
COPY gradle gradle
RUN chmod +x gradlew || true

# copy project files and build
COPY settings.gradle.kts build.gradle.kts ./
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon help
COPY . .
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar -x test --no-daemon --no-parallel

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /work/build/libs/*.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
RUN apt-get update && apt-get install -y curl --no-install-recommends && rm -rf /var/lib/apt/lists/*

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
