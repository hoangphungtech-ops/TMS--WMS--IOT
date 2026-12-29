# Multi-stage Dockerfile for Spring Boot Backend (Java 25 LTS)
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN apk upgrade --no-cache
RUN addgroup -S tmswms && adduser -S tmswms -G tmswms
COPY --from=build /app/target/*.jar app.jar
USER tmswms
EXPOSE 8080
ENV JAVA_OPTS="-Xmx512m -XX:+UseContainerSupport"
HEALTHCHECK --interval=15s --timeout=5s --retries=5 --start-period=30s \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
