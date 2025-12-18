#!/bin/bash
#
# VeloxSync Stop Script
# Gracefully stops the VeloxSync server
#

# Get the directory where this script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_HOME="$(cd "$SCRIPT_DIR/.." && pwd)"

# Configuration
APP_NAME="veloxsync"
PID_FILE="$APP_HOME/logs/${APP_NAME}.pid"

# Check if PID file exists
if [ ! -f "$PID_FILE" ]; then
    echo "VeloxSync is not running (no PID file found)"
    exit 0
fi

PID=$(cat "$PID_FILE")

# Check if process is running
if ! ps -p "$PID" > /dev/null 2>&1; then
    echo "VeloxSync is not running (stale PID file)"
    rm -f "$PID_FILE"
    exit 0
fi

echo "Stopping VeloxSync (PID: $PID)..."

# Send SIGTERM for graceful shutdown
kill -15 "$PID"

# Wait for process to stop (max 30 seconds)
WAIT_COUNT=0
while ps -p "$PID" > /dev/null 2>&1; do
    if [ $WAIT_COUNT -ge 30 ]; then
        echo "Process did not stop gracefully, forcing shutdown..."
        kill -9 "$PID"
        break
    fi
    sleep 1
    ((WAIT_COUNT++))
done

rm -f "$PID_FILE"
echo "VeloxSync stopped"
