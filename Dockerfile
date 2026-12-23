# --- Construction ---
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# --- Exécution ---
FROM eclipse-temurin:21-jre
ENV TZ=Europe/Paris
RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /data/media && chown -R app:app /data
WORKDIR /app
COPY --from=build /app/target/evaluations-*.jar app.jar
USER app
EXPOSE 8080
ENV APP_STOCKAGE=/data/media
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
