FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml ./
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:21-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

RUN groupadd --system flowpay \
    && useradd --system --gid flowpay --home-dir /app flowpay

COPY --from=build /app/target/*.jar app.jar

USER flowpay

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
