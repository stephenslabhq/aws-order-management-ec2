FROM eclipse-temurin:21-jre-alpine

# Apply available Alpine security updates
RUN apk upgrade --no-cache

RUN addgroup -S -g 10001 chamtech \
    && adduser -S -u 10001 -G chamtech chamtech

WORKDIR /app

COPY --chown=10001:10001 target/cham-orders-api-*.jar app.jar

USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
