# ==========================
# Build stage
# ==========================
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests


# ==========================
# Runtime stage
# ==========================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN mkdir -p /var/log/application && chmod 755 /var/log/application

ENV JAVA_OPTS="-Dlogging.file.path=/var/log/application"

COPY --from=build /app/target/demo-0.0.1-SNAPSHOT.jar app.jar

ADD https://github.com/microsoft/ApplicationInsights-Java/releases/download/3.5.3/applicationinsights-agent-3.5.3.jar /app/applicationinsights-agent.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -javaagent:/app/applicationinsights-agent.jar $JAVA_OPTS -jar app.jar"]