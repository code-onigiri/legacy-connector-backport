#!/usr/bin/env bash
# Converts the upstream sources and compiles them outside Gradle, for a quick look at the remaining errors.
# Needs one earlier `./gradlew writeCompileClasspath`. Usage: tools/try-compile.sh [runtime|loader]...
set -u
cd "$(dirname "$0")/.."
# JDK 21 の javac は不明なクラスを含む switch 式で異常終了し、エラー数が途中で止まる
JDK="${TRY_JDK:-/c/Program Files/Java/jdk-27}"
mkdir -p build/try
# 変換器は 1.21.1 側を解析するので、本家と同じ JDK 21 で動かす
JDK21="${JDK21:-/c/Program Files/Java/jdk-21}"
"$JDK21/bin/javac" -encoding UTF-8 -d build/try/tool converter/src/main/java/lcsub/*.java || exit 1
compile() { # name upstream-src converted-dir overrides classpath extra-source-dir
    "$JDK21/bin/java" -Xmx3g -cp build/try/tool lcsub.SourceConverter "$2" port/rules "$3" "$4" "build/try/$1-report" "build/upstream/classpath-$1.txt" || return 1
    find "$3" $6 -name '*.java' | sed 's/.*/"&"/' > "build/try/$1.sources"
    { echo '-cp'; echo "\"$(sed 's|\\|/|g' "$5")\""; } > "build/try/$1.cp"
    rm -rf "build/try/$1-classes"; mkdir -p "build/try/$1-classes"
    "$JDK/bin/javac" -J-Xmx4g -J-Duser.language=en -J-Dstderr.encoding=UTF-8 -encoding UTF-8 --release 21 -proc:none -nowarn \
        -Xmaxerrs 100000 -Xmaxwarns 1 -XDshould-stop.ifError=FLOW -d "build/try/$1-classes" "@build/try/$1.cp" "@build/try/$1.sources" 2> "build/try/$1.log"
    grep -q "exception has occurred\|printing javac parameters" "build/try/$1.log" && echo "== $1: javac crashed, the count below is partial"
    echo "== $1: $(grep -c "\.java:[0-9]*: error:" "build/try/$1.log") errors"
    "$JDK/bin/java" tools/ErrorReport.java "build/try/$1.log" "$3" 60 > "build/try/$1.report"
}
what="${*:-runtime loader}"
for w in $what; do
    case $w in
        loader) compile loader upstream/loader/src/main/java loader/build/converted/java port/overrides/loader loader/build/classpath.txt "" & ;;
        runtime) compile runtime upstream/src/main/java build/converted/java port/overrides/src build/classpath.txt port/compat/src & ;;
    esac
done
wait
