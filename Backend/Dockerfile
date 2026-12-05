# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd -r mymart && useradd -r -g mymart mymart
COPY --from=build /app/target/mymart-backend-*.jar app.jar
RUN mkdir -p /app/uploads && chown -R mymart:mymart /app
USER mymart
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
