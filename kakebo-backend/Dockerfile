# syntax=docker/dockerfile:1

# ---- Build: compila el JAR con Maven (sin tests: ya corren en CI) ----
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests \
	&& cp target/kakebo-*.jar /app/app.jar

# ---- Runtime: solo el JRE, usuario sin privilegios ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S kakebo && adduser -S -G kakebo kakebo
COPY --from=build /app/app.jar app.jar
USER kakebo

# Perfil prod: PostgreSQL + Flyway. La conexion llega por SPRING_DATASOURCE_URL,
# SPRING_DATASOURCE_USERNAME y SPRING_DATASOURCE_PASSWORD.
ENV SPRING_PROFILES_ACTIVE=prod \
	JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 9090
# wget viene en alpine (busybox)
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
	CMD wget -qO- http://127.0.0.1:9090/actuator/health | grep -q UP || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
