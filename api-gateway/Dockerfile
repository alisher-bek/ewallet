#FROM maven:3.9-eclipse-temurin-17 AS build
#WORKDIR /workspace
#
#COPY pom.xml .
#COPY src src
#RUN mvn -q -DskipTests package
#
#FROM eclipse-temurin:17-jre-alpine
#WORKDIR /app
#COPY --from=build /workspace/target/api-gateway.jar app.jar
#EXPOSE 8080
#ENTRYPOINT ["java", "-jar", "/app/app.jar"]
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY auth-service/pom.xml auth-service/pom.xml
COPY wallet-service/pom.xml wallet-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml

COPY api-gateway/src api-gateway/src

RUN mvn -q -pl api-gateway -am -DskipTests package
#RUN mvn -q -pl api-gateway spring-boot:repackage

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY --from=build /workspace/api-gateway/target/api-gateway.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]