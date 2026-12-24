#!/usr/bin/env bash
# Writes the Minecraft 1.21.1 class paths of the upstream build to build/upstream. Needed once, and again when upstream changes its
# dependencies. The first run decompiles Minecraft and takes some minutes. Further arguments go to Gradle (-Pneo_version=...).
set -eu
cd "$(dirname "$0")/.."
root=$(pwd -W 2>/dev/null || pwd)
cd upstream
JAVA_HOME="${JDK21:-/c/Program Files/Java/jdk-21}" ./gradlew -I ../tools/upstream-classpath.init.gradle :lcffClasspath :loader:lcffClasspath \
    -PlcffOut="$root/build/upstream" --console=plain "$@"
