#!/usr/bin/env bash
# Converts the upstream sources and compiles them outside Gradle, for a quick look at the remaining errors.
# Needs one earlier `./gradlew writeCompileClasspath`. Usage: tools/try-compile.sh [runtime|loader]...
# UPSTREAM=<dir> measures another checkout of upstream; with TRY_OUT=<dir> it keeps its files there and can run beside another.
# AT_CLASSES=<dir> is an earlier output of tools/Widen.java to compile with, in place of build/at-classes.
set -u
cd "$(dirname "$0")/.."
# JDK 21 の javac は不明なクラスを含む switch 式で異常終了し、エラー数が途中で止まる
JDK="${TRY_JDK:-/c/Program Files/Java/jdk-27}"
OUT="${TRY_OUT:+$TRY_OUT/}"; T="${OUT}build/try"
mkdir -p "$T"
# 変換器は 1.21.1 側を解析するので、本家と同じ JDK 21 で動かす
JDK21="${JDK21:-/c/Program Files/Java/jdk-21}"
"$JDK21/bin/javac" -encoding UTF-8 -cp "$(cat loader/build/classpath.txt)" -d "$T/tool" converter/src/main/java/lcsub/*.java || exit 1
# 互換クラスと変換後のソースが使う 1.20.1 側の非公開メンバーを広げた写し。クラスパスの先頭に置く
if [ -z "${AT_CLASSES:-}" ] && { [ ! -f build/at-classes/.done ] || [ port/at/extra.txt -nt build/at-classes/.done ] || [ tools/Widen.java -nt build/at-classes/.done ]; }; then
    FORGE="$(tr ';' '\n' < build/classpath.txt | grep '[\\/]forge-1\.20\.1.*_mapped_official_1\.20\.1\.jar' | head -1)"
    [ -n "$FORGE" ] || { echo "no Forge jar in build/classpath.txt"; exit 1; }
    "$JDK/bin/java" tools/Widen.java "$FORGE" port/at/extra.txt build/at-classes && touch build/at-classes/.done || exit 1
fi
compile() { # name upstream-src converted-dir patched-dir classpath extra-source-dir
    # TRY_SKIP_CONVERT=1: keep the converted and patched sources as they are (compat classes, class path or patched files edited by hand)
    if [ -z "${TRY_SKIP_CONVERT:-}" ]; then
        "$JDK21/bin/java" -Xmx3g -cp "$T/tool" lcsub.SourceConverter "$2" port/rules "$3" "port/overrides/$1" "$T/$1-report" "build/upstream/classpath-$1.txt" || return 1
        "$JDK21/bin/java" -cp "$T/tool" lcsub.Patches apply "$3" "$4" "port/patches/$1" "$T/$1-report"
        # 3: some hunks were rejected, see the report
        case $? in 0|3) ;; *) return 1 ;; esac
    fi
    find "$4" $6 -name '*.java' | sed 's/.*/"&"/' > "$T/$1.sources"
    { echo '-cp'; echo "\"$(pwd -W)/${AT_CLASSES:-build/at-classes};$(sed 's|\\|/|g' "$5")\""; } > "$T/$1.cp"
    rm -rf "$T/$1-classes"; mkdir -p "$T/$1-classes"
    "$JDK/bin/javac" -J-Xmx4g -J-Duser.language=en -J-Dstderr.encoding=UTF-8 -encoding UTF-8 --release 21 -proc:none -nowarn \
        -Xmaxerrs 100000 -Xmaxwarns 1 -XDshould-stop.ifError=FLOW -d "$T/$1-classes" "@$T/$1.cp" "@$T/$1.sources" 2> "$T/$1.log"
    grep -q "exception has occurred\|printing javac parameters" "$T/$1.log" && echo "== $1: javac crashed, the count below is partial"
    "$JDK/bin/java" tools/ErrorReport.java "$T/$1.log" "$4" 60 > "$T/$1.report"
    echo "== $1: $(head -1 "$T/$1.report"), $(wc -l < "$T/$1.sources") files compiled"
}
what="${*:-runtime loader}"
for w in $what; do
    case $w in
        loader) compile loader "${UPSTREAM:-upstream}/loader/src/main/java" "${OUT}loader/build/converted/java" "${OUT}loader/build/patched/java" loader/build/classpath.txt port/compat-loader/src & ;;
        runtime) compile runtime "${UPSTREAM:-upstream}/src/main/java" "${OUT}build/converted/java" "${OUT}build/patched/java" build/classpath.txt port/compat/src & ;;
    esac
done
wait
