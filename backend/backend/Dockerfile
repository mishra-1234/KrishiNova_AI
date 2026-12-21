# syntax=docker/dockerfile:1

# Stage 1: Build executable Spring Boot JAR with Maven Wrapper on Java 21
FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /app

# Copy only wrapper scripts, Maven descriptor, and source code (never .env, uploads, or secrets)
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && sed -i 's/\r$//' mvnw

COPY src src
RUN ./mvnw clean package -DskipTests

# Stage 2: Lightweight Java 21 JRE runtime image
FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

# Run as non-root user and prepare runtime upload directories
RUN groupadd --system spring && useradd --system --gid spring spring \
    && mkdir -p /app/uploads/disease /app/uploads/profile-photos \
    && chown -R spring:spring /app

COPY --from=build --chown=spring:spring /app/target/backend-0.0.1-SNAPSHOT.jar app.jar

USER spring:spring

ENV PORT=10000
EXPOSE 10000

ENTRYPOINT ["java", "-jar", "app.jar"]
