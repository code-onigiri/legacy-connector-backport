#!/usr/bin/env bash
# Lists the 1.21.1 API the converted sources use that Forge 1.20.1 lacks: build/gaps/<name>.txt. Needs the report of a conversion.
# Usage: tools/api-gaps.sh <name> [upstream-directory] [report-directory]
set -eu
cd "$(dirname "$0")/.."
JDK21="${JDK21:-/c/Program Files/Java/jdk-21}"
mkdir -p build/gaps/compat
# the compat classes stand in for some of the API
"$JDK21/bin/javac" -encoding UTF-8 -proc:none -nowarn -XDshould-stop.ifError=GENERATE -d build/gaps/compat -cp "$(cat build/classpath.txt)" $(find port/compat/src/dev/modding/legacyconnector/host -name '*.java') 2>&1 | grep -A2 'error:' || true
printf '%s;%s' build/gaps/compat "$(cat build/classpath.txt)" > build/gaps/classpath.txt
"$JDK21/bin/java" -Xmx3g -cp build/try/tool lcsub.ApiGaps "${2:-upstream}/src/main/java" "${3:-build/try/runtime-report}/targets.txt" port/rules \
    build/upstream/classpath-runtime.txt build/gaps/classpath.txt "build/gaps/$1.txt"
