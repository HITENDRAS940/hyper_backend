############################
# Build Stage
############################
FROM --platform=linux/amd64 maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /app

# Copy only pom.xml first (better caching)
COPY pom.xml .

# Download dependencies (makes rebuilds MUCH faster)
RUN mvn -B dependency:go-offline

# Copy source code
COPY src ./src

# Build project
RUN mvn -B clean package -DskipTests


############################
# Runtime Stage
############################
FROM --platform=linux/amd64 eclipse-temurin:17-jre-jammy

WORKDIR /app

# Copy only the final jar
COPY --from=build /app/target/*.jar app.jar

# Set Timezone to IST
ENV TZ=Asia/Kolkata

EXPOSE 5000

# JVM Memory Settings for Render (512MB RAM limit on free tier)
# -Xmx: Maximum heap size (leave room for non-heap memory)
# -Xms: Initial heap size (start small, grow as needed)
# -XX:+UseSerialGC: Most memory-efficient GC for small heaps
# -XX:MaxMetaspaceSize: Limit metaspace to prevent OOM
# -Djava.security.egd: Faster startup for random number generation
ENTRYPOINT ["java", \
    "-Xms128m", \
    "-Xmx384m", \
    "-XX:+UseSerialGC", \
    "-XX:MaxMetaspaceSize=64m", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dserver.port=5000", \
    "-jar", "app.jar"]
