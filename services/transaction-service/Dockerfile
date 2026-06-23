FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*
COPY pom.xml .
COPY services/api-gateway/pom.xml services/api-gateway/
COPY services/account-service/pom.xml services/account-service/
COPY services/transaction-service/pom.xml services/transaction-service/
COPY services/fraud-service/pom.xml services/fraud-service/
COPY services/reporting-service/pom.xml services/reporting-service/
COPY services/notification-service/pom.xml services/notification-service/
RUN mvn dependency:go-offline -pl services/transaction-service -am
COPY . .
RUN mvn clean package -pl services/transaction-service -am -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/services/transaction-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
