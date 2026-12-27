
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN chmod +x mvnw

RUN ./mvnw dependency:go-offline

COPY src ./src

RUN ./mvnw clean package -DskipTests


FROM eclipse-temurin:21-jre

WORKDIR /app

# Create a dedicated non-root application user
RUN groupadd --system spring \
    && useradd --system \
       --gid spring \
       --home-dir /app \
       --shell /usr/sbin/nologin \
       spring

# Copy the application JAR with correct ownership
COPY --from=build --chown=spring:spring /app/target/*.jar app.jar

EXPOSE 8081

# Run Spring Boot without root privileges
USER spring:spring

ENTRYPOINT ["java", "-jar", "app.jar"]
