# ================================
# Stage 1: Build
# ================================
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy dependency descriptor first
# This allows Docker to cache dependency resolution
COPY pom.xml .

RUN for attempt in 1 2 3 4 5; do \
      mvn --batch-mode -U \
        -Dmaven.wagon.http.retryHandler.count=5 \
        -Dmaven.wagon.http.retryHandler.requestSentEnabled=true \
        dependency:go-offline && break; \
      status=$?; \
      if [ "$attempt" -eq 5 ]; then exit "$status"; fi; \
      sleep $((attempt * 10)); \
    done

# Copy application source
COPY src ./src

# Build the application
RUN mvn --batch-mode -U \
      -Dmaven.wagon.http.retryHandler.count=5 \
      -Dmaven.wagon.http.retryHandler.requestSentEnabled=true \
      package -DskipTests


# ================================
# Stage 2: Runtime
# ================================
FROM eclipse-temurin:21-jre

RUN rm -f /usr/bin/pebble \
    && apt-get update \
    && apt-get upgrade -y --no-install-recommends \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Create non-root runtime user
RUN groupadd --system spring && \
    useradd --system --gid spring spring

# Copy application with correct ownership
# This avoids an additional chown layer
COPY --from=builder --chown=spring:spring /app/target/*.jar app.jar

# Run as non-root user
USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]