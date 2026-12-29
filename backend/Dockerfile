# --- Etapa 1: compilación ---
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src/main src/main
RUN ./mvnw clean package -Dmaven.test.skip=true -B

# --- Etapa 2: ejecución liviana ---
FROM eclipse-temurin:21-jre-alpine

# Requerido en Alpine por Apache POI (hoja.autoSizeColumn en ProductoExcelService)
RUN apk add --no-cache fontconfig ttf-dejavu && fc-cache -fv

RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app

COPY --from=build --chown=spring:spring /app/target/*.jar app.jar
USER spring:spring

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
