FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
# OpenTelemetry Java agent (auto-instruments Spring MVC, RestClient, JDBC and RabbitMQ)
RUN mvn -B -q dependency:copy -Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:2.10.0 \
        -DoutputDirectory=/otel -Dmdep.stripVersion=true
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /otel/opentelemetry-javaagent.jar otel.jar
COPY --from=build /app/target/*.jar app.jar
USER app
ENTRYPOINT ["java", "-javaagent:/app/otel.jar", "-jar", "app.jar"]
