FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw --batch-mode dependency:go-offline

COPY src/ src/
RUN ./mvnw --batch-mode clean package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S chamtech && adduser -S chamtech -G chamtech
WORKDIR /app
COPY --from=build /workspace/target/cham-orders-api-*.jar app.jar
USER chamtech
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

