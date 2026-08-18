# Build with the Maven image rather than ./mvnw — the wrapper script is checked
# out with Windows line endings here, which a Linux container cannot execute.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Dependencies resolve in their own layer so source edits do not re-download them.
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Tuned for a 512 MB instance. The JVM otherwise sizes its heap from the host's
# total RAM and gets OOM-killed. 65% leaves room for metaspace, thread stacks and
# code cache, which live outside the heap; SerialGC costs far less overhead than
# G1 at this size. Raise MaxRAMPercentage if you move to a larger instance.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
