FROM eclipse-temurin:17-jre-noble

WORKDIR /app

# Update OS packages and preserve curl for health checks
RUN apt-get update \
    && DEBIAN_FRONTEND=noninteractive apt-get upgrade -y \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Create an unprivileged user with a fixed UID and GID
RUN groupadd --gid 10001 appgroup \
    && useradd --uid 10001 \
        --gid appgroup \
        --no-create-home \
        --shell /usr/sbin/nologin \
        appuser

# Copy the compiled application
COPY target/spring-petclinic-*.jar app.jar

USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
