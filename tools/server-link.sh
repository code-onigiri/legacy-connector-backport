#!/usr/bin/env bash
# server-link.sh OLD_JAR [NEW_JAR]: links the classes of two built jars (build/dist) with the files of the dedicated server in run-server and prints the
# ones that only fail in the new jar. Classes for the client and for mods that are not installed fail in both. Runs without mixins and access
# transformers, so a class that needs those (a subclass of a final class) is listed although it works in the game.
cd "$(dirname "$0")/.." || exit 1
NEW=${2:-$(ls -t build/dist/legacyconnector-forge-*.jar | head -1)}; OUT=build/server-link; JAVA=${JDK21:-/c/Program Files/Java/jdk-21}/bin/java
[ -f "$1" ] && [ -f "$NEW" ] || { sed -n 2,4p "$0"; exit 1; }
rm -rf $OUT; LIBS=$(find run-server/libraries -name '*.jar' | grep -v "server/1.20.1/\|-slim\|-unpacked\|installertools\|forge-.*-server.jar")
link() { # name jar
    mkdir -p $OUT/$1; unzip -qo "$2" -d $OUT/$1 || return 1
    (cd $OUT/$1/META-INF/legacyconnector/runtime && "$JDKBIN" --create --no-manifest --file ../runtime.jar .) || return 1
    "$JAVA" -Xmx2g tools/ServerLink.java $OUT/$1.txt $OUT/$1/META-INF/legacyconnector/runtime.jar $OUT/$1 $(find $OUT/$1 -name '*.jar' ! -name runtime.jar) $LIBS
}
JDKBIN="$(dirname "$JAVA")/jar"
link old "$1" & link new "$NEW" & wait
cut -f1 $OUT/old.txt | sort > $OUT/known.txt; grep -vFf <(sed 's/$/\t/' $OUT/known.txt) $OUT/new.txt
