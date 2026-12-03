# Two-stage build: compile with the JDK + Maven wrapper, run on a small JRE image.
# Railway builds this automatically on every push (see railway.json).

# ---------- 1. Build ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Download dependencies first so this layer is cached when only source code changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline || true

COPY src/ src/
# Tests run in GitHub Actions (.github/workflows/ci.yml), not during the image build.
RUN ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

# ---------- 2. Run ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Fonts for java.awt (DemoDataSeeder draws demo photos with a text label).
RUN apt-get update \
    && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/app.jar app.jar

# Upload folder; on Railway a Volume is mounted at /data so photos survive redeploys.
# The container runs as root because Railway mounts volumes owned by root.
RUN mkdir -p /data/uploads

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.awt.headless=true"

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
