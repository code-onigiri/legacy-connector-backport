#!/usr/bin/env bash
# Runs tools/probe/src on Minecraft 1.21.1 as it is and on 1.20.1 after the conversion, and shows where the answers differ.
# Needs an earlier tools/try-compile.sh (the tool) and tools/upstream-classpath.sh. Output: build/probe/{1.21.1,1.20.1}.txt
set -eu
cd "$(dirname "$0")/.."
PWD_W="$(pwd -W 2>/dev/null || pwd)"
JDK21="${JDK21:-/c/Program Files/Java/jdk-21}"
# the answers of an earlier run must not stand in for a side that fails now
rm -rf build/probe/classes build/probe/1.21.1.txt build/probe/1.20.1.txt; mkdir -p build/probe/classes/{1.21.1,1.20.1} build/probe/report
run() { # version sources classpath [source path]
    # the resources of the game are in a jar of their own on 1.21.1
    printf -- '-cp "%s"' "$PWD_W/build/probe/classes/$1;${4:+$PWD_W/build/at-classes;}$(sed 's|\\|/|g' "$3");$(ls "$PWD_W"/upstream/build/moddev/artifacts/*resources.jar | head -1)" > "build/probe/$1.cp"
    "$JDK21/bin/javac" -encoding UTF-8 -proc:none -nowarn -Xlint:-removal -J-Duser.language=en -d "build/probe/classes/$1" "@build/probe/$1.cp" -sourcepath "${4:-build/probe/none}" $2 2>&1 | grep -A3 'error:' && return 1
    # in a directory of its own, as the game writes logs there
    mkdir -p "build/probe/run-$1"
    (cd "build/probe/run-$1" && "$JDK21/bin/java" -Xmx1g -Dstdout.encoding=UTF-8 "@../$1.cp" Env 2> "../$1.err") | grep ' = ' > "build/probe/$1.txt"
    echo "$1: $(wc -l < "build/probe/$1.txt") answers"
}
run 1.21.1 "tools/probe/src/ComponentProbe.java tools/probe/1.21.1/Env.java" build/upstream/classpath-runtime.txt &
{ "$JDK21/bin/java" -cp build/try/tool lcsub.SourceConverter tools/probe/src port/rules build/probe/converted port/overrides/none build/probe/report build/upstream/classpath-runtime.txt > build/probe/convert.txt
  run 1.20.1 "build/probe/converted/ComponentProbe.java tools/probe/1.20.1/Env.java" build/classpath.txt "port/compat/src;build/patched/java"; } &
wait
for v in 1.21.1 1.20.1; do [ -s "build/probe/$v.txt" ] || { echo "$v: no answers"; exit 1; }; done
# items and components that 1.20.1 does not have at all are no difference
"$JDK21/bin/java" tools/ProbeDiff.java build/probe/1.21.1.txt build/probe/1.20.1.txt
