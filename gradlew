#!/bin/sh
set -eu
launcher=java
if [ -n "${JAVA_HOME:-}" ]; then
    launcher="$JAVA_HOME/bin/java"
fi
exec "$launcher" -jar "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" "$@"
