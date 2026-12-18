# ---- Stage 1: build the web page (TypeScript -> plain JavaScript) ----
FROM node:24-alpine AS client
WORKDIR /src/client
COPY client/package.json client/package-lock.json ./
RUN npm ci
COPY client/ ./
RUN npm run build

# ---- Stage 2: build the Java server, with the web page packed inside ----
FROM eclipse-temurin:25-jdk AS server
WORKDIR /src/server
COPY server/.mvn .mvn
COPY server/mvnw server/pom.xml ./
RUN ./mvnw -q dependency:go-offline
COPY server/src src
COPY --from=client /src/client/dist src/main/resources/static
RUN ./mvnw -q package -DskipTests

# ---- Stage 3: the small image that actually runs ----
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 cheeseboard
WORKDIR /app
COPY --from=server /src/server/target/server-0.0.1-SNAPSHOT.jar app.jar
USER cheeseboard
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
