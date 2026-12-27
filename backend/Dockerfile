FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/pom.xml .
COPY backend/src src
RUN mvn -B -ntp package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/backend-1.0.0.jar app.jar
USER 10001
ENTRYPOINT ["java","-Xmx512m","-jar","app.jar"]
