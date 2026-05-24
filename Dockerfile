FROM gradle:8.5-jdk21 AS builder
WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
RUN gradle dependencies --no-daemon
COPY src ./src
RUN gradle clean bootJar --no-daemon
RUN keytool -genkeypair -alias nv-api -keyalg RSA -keysize 2048 -validity 3650 \
    -dname "CN=nv-api-1" -keypass changeit -keystore /keystore.p12 \
    -storepass changeit -storetype PKCS12 -ext SAN=dns:nv-api-1
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN adduser -D -g 'appuser' appuser
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar
COPY --from=builder /keystore.p12 keystore.p12
USER appuser
EXPOSE 8443
ENTRYPOINT ["java", "-jar", "app.jar"]
