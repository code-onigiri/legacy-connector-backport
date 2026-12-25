#!/usr/bin/env bash
# check-mixins.sh: looks up the mixins of the built runtime jar in the game with SRG names (tools/MixinCheck.java), as the game has them outside the
# development environment. Run after the jar task. Leaves out the mixins for mods that are not on the class path.
cd "$(dirname "$0")/.." || exit 1
JAR=$(ls -t build/libs/legacyconnector-*-runtime-only.jar | head -1); OUT=build/check-mixins; JAVA=${JAVA27:-/c/Program Files/Java/jdk-27}/bin/java
FORGE=$(ls "$HOME"/.gradle/caches/forge_gradle/minecraft_user_repo/net/minecraftforge/forge/1.20.1-47.4.10/forge-1.20.1-47.4.10-srg.jar)
rm -rf $OUT; mkdir -p $OUT/classes; unzip -q "$JAR" -d $OUT/classes || exit 1
[ -f build/classpath.txt ] || { echo "build/classpath.txt is missing: ./gradlew writeCompileClasspath"; exit 1; }
# the game with SRG names in front of the one with Mojang names; the latter only answers for libraries and mods
tr ';' '\n' < build/classpath.txt | grep -v 'net.minecraftforge.forge.*mapped_official' | tr '\n' ';' > $OUT/cp.txt; cygpath -m "$FORGE" > $OUT/game.txt
"$JAVA" tools/MixinCheck.java --refmap $OUT/classes/legacyconnector.refmap.json --members $OUT/classes/META-INF/legacyconnector/srg-members.tsv \
  $OUT/classes $OUT/game.txt $OUT/cp.txt $OUT/classes > $OUT/report.txt 2>&1
grep -vE "^   no class " $OUT/report.txt | awk '/^## /{h=$0; next} /^   /{if(h){print h; h=""} print; next} {print}'
