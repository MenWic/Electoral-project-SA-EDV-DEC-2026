# El JAR no depende de la arquitectura: se compila una vez en la nativa y solo la etapa final se arma por plataforma
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2,sharing=locked ./mvnw -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S -G app app
COPY --from=build /build/target/electoral-api-*.jar /app/app.jar
USER app
EXPOSE 8081
# Java guarda por hilo un buffer del tamaño del archivo que envió y no lo devuelve: aquí solo conserva los de hasta 256 KB
ENV SPRING_PROFILES_ACTIVE=docker JAVA_OPTS="-XX:MaxRAMPercentage=50.0 -Djdk.nio.maxCachedBufferSize=262144"
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=4 CMD wget -q -O /dev/null http://127.0.0.1:8081/actuator/health || exit 1
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar /app/app.jar"]
