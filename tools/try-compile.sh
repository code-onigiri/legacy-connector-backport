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
compile() { # name upstream-src converted-dir patched-dir classpath extra-source-dir
    # TRY_SKIP_CONVERT=1: keep the converted and patched sources as they are (compat classes, class path or patched files edited by hand)
    if [ -z "${TRY_SKIP_CONVERT:-}" ]; then
        "$JDK21/bin/java" -Xmx3g -cp build/try/tool lcsub.SourceConverter "$2" port/rules "$3" "port/overrides/$1" "build/try/$1-report" "build/upstream/classpath-$1.txt" || return 1
        "$JDK21/bin/java" -cp build/try/tool lcsub.Patches apply "$3" "$4" "port/patches/$1" "build/try/$1-report"
        # 3: some hunks were rejected, see the report
        case $? in 0|3) ;; *) return 1 ;; esac
    fi
    find "$4" $6 -name '*.java' | sed 's/.*/"&"/' > "build/try/$1.sources"
    { echo '-cp'; echo "\"$(sed 's|\\|/|g' "$5")\""; } > "build/try/$1.cp"
    rm -rf "build/try/$1-classes"; mkdir -p "build/try/$1-classes"
    "$JDK/bin/javac" -J-Xmx4g -J-Duser.language=en -J-Dstderr.encoding=UTF-8 -encoding UTF-8 --release 21 -proc:none -nowarn \
        -Xmaxerrs 100000 -Xmaxwarns 1 -XDshould-stop.ifError=FLOW -d "build/try/$1-classes" "@build/try/$1.cp" "@build/try/$1.sources" 2> "build/try/$1.log"
    grep -q "exception has occurred\|printing javac parameters" "build/try/$1.log" && echo "== $1: javac crashed, the count below is partial"
    "$JDK/bin/java" tools/ErrorReport.java "build/try/$1.log" "$4" 60 > "build/try/$1.report"
    echo "== $1: $(head -1 "build/try/$1.report"), $(wc -l < "build/try/$1.sources") files compiled"
}
what="${*:-runtime loader}"
for w in $what; do
    case $w in
        loader) compile loader "${UPSTREAM:-upstream}/loader/src/main/java" loader/build/converted/java loader/build/patched/java loader/build/classpath.txt "" & ;;
        runtime) compile runtime "${UPSTREAM:-upstream}/src/main/java" build/converted/java build/patched/java build/classpath.txt port/compat/src & ;;
    esac
done
wait
