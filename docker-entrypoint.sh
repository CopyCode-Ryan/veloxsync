#!/bin/sh
# VeloxSync Docker Entrypoint
# Supports JAVA_OPTS environment variable for JVM tuning

set -e

# Default JVM options for containers
DEFAULT_JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"

# Combine default and user-provided options
JAVA_OPTS="${DEFAULT_JAVA_OPTS} ${JAVA_OPTS}"

# Configure external config if exists
if [ -f /app/config/application.yml ]; then
    SPRING_CONFIG="--spring.config.additional-location=file:/app/config/"
fi

# Configure external H2 data path
H2_PATH="${H2_DATA_PATH:-/app/data/veloxsync}"
DATA_SOURCE="--spring.datasource.url=jdbc:h2:file:${H2_PATH};AUTO_SERVER=TRUE;DB_CLOSE_ON_EXIT=FALSE"

echo "=========================================="
echo "  VeloxSync Community Edition v0.5.0"
echo "=========================================="
echo "JAVA_OPTS: ${JAVA_OPTS}"
echo "Data Path: ${H2_PATH}"
echo ""

exec java ${JAVA_OPTS} \
    -Djava.security.egd=file:/dev/./urandom \
    -jar /app/app.jar \
    ${SPRING_CONFIG} \
    ${DATA_SOURCE} \
    "$@"
