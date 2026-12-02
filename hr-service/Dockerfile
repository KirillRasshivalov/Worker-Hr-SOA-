FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

COPY hr-service/target/hr-service.jar /app/hr-service.jar
COPY deploy/payara/certs/keystore.p12 /app/keystore.p12

EXPOSE 8443

ENTRYPOINT ["java", "-jar", "/app/hr-service.jar"]
