# Сборка
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY app/pom.xml app/
COPY simulator/pom.xml simulator/
COPY simulator/src simulator/src
RUN mvn -B -pl simulator -am -DskipTests package

# Запуск
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home agrotrack
USER agrotrack
COPY --from=build /src/simulator/target/agrotrack-simulator.jar simulator.jar
ENTRYPOINT ["java", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-jar", "simulator.jar"]
