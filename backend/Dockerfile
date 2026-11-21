# ═══════════════════════════════════════════════════════════════
#  Smart Task Manager — Backend Dockerfile
#  Stack : Spring Boot 3 · Java 17 · Maven
# ═══════════════════════════════════════════════════════════════
# ── Stage 1 : Build ────────────────────────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app
# Install Maven (project does not ship the Maven wrapper)
RUN apk add --no-cache maven
# Copy pom.xml first to leverage Docker cache
COPY pom.xml ./
# Download dependencies (offline cache)
RUN mvn dependency:go-offline -B
# Copy source code and package the application
COPY src ./src
RUN mvn clean package -Dmaven.test.skip=true
# ── Stage 2 : Runtime ──────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Create a non-root user for security
RUN addgroup -S smarttask && adduser -S smarttask -G smarttask
# Copy the generated JAR from the build stage
COPY --from=builder /app/target/*.jar app.jar
# Switch to non-root user
USER smarttask
# Expose the application port (must match application.properties)
EXPOSE 8087
# Launch the Spring Boot application
ENTRYPOINT ["java", "-jar", "app.jar"]
