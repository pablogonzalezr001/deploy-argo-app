FROM eclipse-temurin:23-jdk-alpine AS builder
WORKDIR /app
COPY . .
# Using standard gradle since we might not have gradlew generated locally
RUN apk add --no-cache gradle
RUN gradle build -x test

FROM eclipse-temurin:23-jre-alpine
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
