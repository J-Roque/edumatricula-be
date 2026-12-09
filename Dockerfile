FROM eclipse-temurin:25-jdk AS construccion
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests && cp target/*.jar app.jar

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 edumatricula && mkdir logs && chown edumatricula logs
COPY --from=construccion /app/app.jar app.jar
USER edumatricula
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
