# Ushbu Dockerfile monorepo ILDIZIDAN build qilinadi (docker-compose.yml'dagi
# context: . , dockerfile: auth-service/Dockerfile), chunki Maven reactor
# parent pom.xml'ni ko'rishi kerak.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# Avval faqat pom.xml'larni ko'chiramiz — Docker layer cache'dan foydalanish uchun
COPY pom.xml .
COPY auth-service/pom.xml auth-service/pom.xml
COPY wallet-service/pom.xml wallet-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml

COPY auth-service/src auth-service/src
RUN mvn -q -pl auth-service -am -DskipTests package
# auth-service/Dockerfile ichida
#RUN mvn clean package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/auth-service/target/auth-service.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
