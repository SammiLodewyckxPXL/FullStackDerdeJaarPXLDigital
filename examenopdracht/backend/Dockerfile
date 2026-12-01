FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY config-service/pom.xml config-service/pom.xml
COPY delivery-service/pom.xml delivery-service/pom.xml
COPY discovery-service/pom.xml discovery-service/pom.xml
COPY inventory-service/pom.xml inventory-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
COPY order-service/pom.xml order-service/pom.xml
COPY recipe-service/pom.xml recipe-service/pom.xml

RUN mvn -B -ntp -DskipTests dependency:go-offline

ARG SERVICE
COPY . .
RUN mvn -B -ntp -DskipTests -pl "${SERVICE}" -am package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

ARG SERVICE
ENV SERVER_PORT=8080
COPY --from=build /workspace/${SERVICE}/target/*.jar /app/app.jar

HEALTHCHECK --interval=10s --timeout=3s --start-period=45s --retries=12 \
    CMD wget -q -O /dev/null "http://127.0.0.1:${SERVER_PORT}/actuator/health" || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
