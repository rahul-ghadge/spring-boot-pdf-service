# =============================================================
#  Dockerfile – Spring Boot PDF Service
#  Multi-stage build: Maven build → minimal JRE runtime image
# =============================================================

# ── Stage 1: Build ────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /workspace

# Cache dependency layer separately
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ── Stage 2: Runtime ──────────────────────────────────────────
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Non-root user for security
RUN groupadd --gid 1001 pdfapp && useradd  --uid 1001 --gid pdfapp --shell /bin/sh pdfapp

# PDF storage volume
RUN mkdir -p /app/pdf-storage && chown pdfapp:pdfapp /app/pdf-storage

COPY --from=build /workspace/target/spring-boot-pdf-service-*.jar app.jar
RUN chown pdfapp:pdfapp app.jar

USER pdfapp

EXPOSE 8080

VOLUME ["/app/pdf-storage"]

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-Dpdf.storage.path=/app/pdf-storage", \
  "-jar", "app.jar"]
