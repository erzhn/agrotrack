# Сборка
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY app/pom.xml app/
COPY simulator/pom.xml simulator/
COPY app/src app/src
RUN mvn -B -pl app -am -DskipTests package

# Запуск
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home agrotrack
USER agrotrack
COPY --from=build /src/app/target/agrotrack-app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
