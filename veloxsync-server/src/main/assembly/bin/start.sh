#!/bin/bash
#
# VeloxSync Start Script
# Starts the VeloxSync server with proper configuration
#

# Get the directory where this script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_HOME="$(cd "$SCRIPT_DIR/.." && pwd)"

# Configuration
APP_NAME="veloxsync"
JAR_FILE="$APP_HOME/lib/veloxsync-server-0.5.0.jar"
PID_FILE="$APP_HOME/logs/${APP_NAME}.pid"
LOG_FILE="$APP_HOME/logs/${APP_NAME}.log"

# JVM Options (can be overridden via environment variable JAVA_OPTS)
DEFAULT_JAVA_OPTS="-Xms256m -Xmx1024m -XX:+UseG1GC -XX:+UseStringDeduplication"
JAVA_OPTS="${JAVA_OPTS:-$DEFAULT_JAVA_OPTS}"

# Create directories if not exist
mkdir -p "$APP_HOME/logs"
mkdir -p "$APP_HOME/data"
mkdir -p "$APP_HOME/config"

# Check if already running
if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
    if ps -p "$PID" > /dev/null 2>&1; then
        echo "VeloxSync is already running (PID: $PID)"
        exit 1
    else
        rm -f "$PID_FILE"
    fi
fi

# Check Java
if ! command -v java &> /dev/null; then
    echo "Error: Java is not installed or not in PATH"
    echo "VeloxSync requires Java 21 or higher"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 21 ]; then
    echo "Error: Java 21 or higher is required (found: $JAVA_VERSION)"
    exit 1
fi

# Check JAR file
if [ ! -f "$JAR_FILE" ]; then
    echo "Error: JAR file not found: $JAR_FILE"
    exit 1
fi

# Spring Boot external config
SPRING_CONFIG=""
if [ -f "$APP_HOME/config/application.yml" ]; then
    SPRING_CONFIG="--spring.config.additional-location=file:$APP_HOME/config/"
fi

# Start application
echo "=========================================="
echo "  VeloxSync Community Edition v0.5.0"
echo "=========================================="
echo "Java:    $(java -version 2>&1 | head -n 1)"
echo "Home:    $APP_HOME"
echo "Logs:    $LOG_FILE"
echo ""
echo "Starting VeloxSync..."

nohup java $JAVA_OPTS \
    -Djava.security.egd=file:/dev/./urandom \
    -Dlogging.file.path="$APP_HOME/logs" \
    -Dspring.datasource.url="jdbc:h2:file:$APP_HOME/data/veloxsync;AUTO_SERVER=TRUE;DB_CLOSE_ON_EXIT=FALSE" \
    -jar "$JAR_FILE" \
    $SPRING_CONFIG \
    > "$LOG_FILE" 2>&1 &

PID=$!
echo $PID > "$PID_FILE"

# Wait for startup
sleep 3
if ps -p "$PID" > /dev/null 2>&1; then
    echo "VeloxSync started successfully (PID: $PID)"
    echo ""
    echo "Access the UI at: http://localhost:8080"
    echo "View logs: tail -f $LOG_FILE"
else
    echo "Failed to start VeloxSync. Check logs: $LOG_FILE"
    exit 1
fi
