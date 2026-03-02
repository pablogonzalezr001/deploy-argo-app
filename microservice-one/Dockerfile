FROM eclipse-temurin:23-jdk-alpine AS builder
WORKDIR /app
COPY . .
RUN apk add --no-cache gradle
RUN gradle build -x test

FROM eclipse-temurin:23-jre-alpine
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
