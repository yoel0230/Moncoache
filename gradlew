#!/bin/sh
#
# Gradle start-up script for POSIX (generates from the official wrapper template).
# Downloads and runs the Gradle distribution declared in
# gradle/wrapper/gradle-wrapper.properties on first use.
#
APP_NAME="Gradle"
APP_BASE_NAME=$(basename "$0")

# Resolve APP_HOME (directory containing this script, following symlinks).
PRG="$0"
while [ -h "$PRG" ]; do
    ls=$(ls -ld "$PRG")
    link=$(expr "$ls" : '.*-> \(.*\)$')
    case $link in
        /*) PRG="$link" ;;
        *) PRG=$(dirname "$PRG")"/$link" ;;
    esac
done
APP_HOME=$(cd "$(dirname "$PRG")" >/dev/null && pwd -P)

# Pick a JVM.
if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi
if [ ! -x "$JAVACMD" ]; then
    echo "ERROR: JAVA_HOME is not defined correctly or 'java' is not on PATH." >&2
    exit 1
fi

# Wrapper jar lives next to this script.
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$WRAPPER_JAR" ]; then
    echo "ERROR: $WRAPPER_JAR not found." >&2
    exit 1
fi

exec "$JAVACMD" -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
