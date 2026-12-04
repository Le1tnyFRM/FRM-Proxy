FROM eclipse-temurin:25-jre-alpine
WORKDIR /app/run
COPY /build/libs/FRMProxy-*.jar /app/FRMProxy.jar
ENTRYPOINT ["java", "-jar", "/app/FRMProxy.jar", "config", "frmproxy.yml"]
