FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /work
COPY pom.xml LICENSE ./
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn --batch-mode -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY LICENSE /app/LICENSE
COPY --from=build /work/target/mcphere-oss-0.4.0.jar /app/mcphere.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=70","-jar","/app/mcphere.jar"]
