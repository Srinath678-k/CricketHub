# Multi-stage build for CricketHub Spring Boot Backend
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml settings.xml ./
RUN chmod +x mvnw && ./mvnw -s settings.xml dependency:go-offline -B

COPY src/ src/
RUN ./mvnw -s settings.xml package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN mkdir -p /var/crickethub/uploads
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+UseSerialGC", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]