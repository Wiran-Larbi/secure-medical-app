FROM maven:3.9-eclipse-temurin-21-alpine AS dependencies
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -q

FROM dependencies AS build
COPY src ./src
RUN mvn clean package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]