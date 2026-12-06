# syntax=docker/dockerfile:1
# Development image of kanban_project: builds the executable JAR with Maven, then runs it on a JRE.
# Used by docker-compose.yml, which also starts MySQL; see "Running with Docker" in README.md.

# ---- build ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
# the Maven repository is kept in a build cache, so rebuilds after a code change don't download it again;
# the tests are left to `mvn test` and CI
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests

# ---- run ----
FROM eclipse-temurin:17-jre
RUN groupadd --system app \
 && useradd --system --gid app --home-dir /data app \
 && mkdir -p /data \
 && chown app:app /data
COPY --from=build /src/target/kanban_project.jar /opt/app/kanban_project.jar

# The working directory is /data (a volume in docker-compose.yml): uploads of 20 MB or more are
# written to the relative path c:/mywebdb/upload there (UploadController.BASE_DIR on Linux).
WORKDIR /data
USER app

# pictures are resized with java.awt, without a display
ENV JAVA_TOOL_OPTIONS="-Djava.awt.headless=true"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/opt/app/kanban_project.jar"]
