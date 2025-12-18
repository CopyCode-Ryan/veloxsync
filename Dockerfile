# VeloxSync Community Edition
# High-performance data synchronization engine

FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="VeloxSync Team <team@coffers.tech>"
LABEL version="0.5.0"
LABEL description="VeloxSync - High-performance Data Sync Engine with Virtual Threads"

# Create app user
RUN addgroup -S veloxsync && adduser -S veloxsync -G veloxsync

# Create directories
WORKDIR /app
RUN mkdir -p /app/config /app/data /app/logs && \
    chown -R veloxsync:veloxsync /app

# Copy application
COPY --chown=veloxsync:veloxsync veloxsync-server/target/veloxsync-server-*.jar /app/app.jar
COPY --chown=veloxsync:veloxsync docker-entrypoint.sh /

# Make entrypoint executable
RUN chmod +x /docker-entrypoint.sh

# Switch to non-root user
USER veloxsync

# Expose ports
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
    CMD wget -q --spider http://localhost:8080/api/health || exit 1

# Volumes for persistence
VOLUME ["/app/data", "/app/logs", "/app/config"]

# Entry point
ENTRYPOINT ["/docker-entrypoint.sh"]
