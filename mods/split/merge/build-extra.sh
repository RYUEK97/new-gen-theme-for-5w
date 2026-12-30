#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md)
# The two CarPlay parts of the all-in-one mod, from their sources in merge/extra/src.
#   build-extra.sh        writes merge/extra/mutepause.jar and merge/extra/warmer.jar
#   build-extra.sh check  only says whether those two are what the sources give
# The WARMER part draws the ccNC look with the split's own symbols: one source, compiled into both.
# The tools and flags are the ones the first jars were made with, so unchanged classes stay byte for byte the same.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
ANDROID="$WORKSPACE/.tools/android34/android.jar"
HMG="$WORKSPACE/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-extra.XXXXXX"); trap 'rm -rf "$OUT"' EXIT HUP INT TERM
mkdir -p "$OUT/rt"
"$JDK/javac" --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID" -d "$OUT/rt" $(find "$HMG" -name '*.java' ! -path '*/vehicle/*') >/dev/null 2>&1
for PART in mutepause warmer; do
  SHARED=; [ "$PART" != warmer ] || SHARED="$PROJECT/app/src/kr/blackr/split/climate/ClimateGlyphs.java $PROJECT/src/kr/blackr/split/core/ProviderUp.java $PROJECT/src/kr/blackr/split/core/Fonts.java $PROJECT/src/kr/blackr/split/core/SeatCycle.java $PROJECT/src/kr/blackr/split/core/ClimateWishes.java"
  mkdir -p "$OUT/$PART/classes" "$OUT/$PART/dex"
  "$JDK/javac" --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "$ANDROID:$OUT/rt" -d "$OUT/$PART/classes" $SHARED $(find "$PROJECT/merge/extra/src/$PART" -name '*.java')
  "$JDK/java" -cp "$WORKSPACE/.tools/java-build/r8.jar" com.android.tools.r8.D8 --release --min-api 19 --lib "$ANDROID" --classpath "$OUT/rt" \
    --output "$OUT/$PART/dex" $(find "$OUT/$PART/classes" -name '*.class')
  JAR="$PROJECT/merge/extra/$PART.jar"
  if [ "${1:-}" = check ]; then
    unzip -p "$JAR" classes.dex | cmp -s - "$OUT/$PART/dex/classes.dex" || { echo "$PART.jar is not what merge/extra/src/$PART gives" >&2; exit 1; }
    echo "$PART.jar: as its sources"
  else
    python3 - "$OUT/$PART/dex/classes.dex" "$JAR" <<'PY'
import sys,zipfile
z=zipfile.ZipFile(sys.argv[2],'w',zipfile.ZIP_DEFLATED,compresslevel=9);i=zipfile.ZipInfo('classes.dex');i.compress_type=zipfile.ZIP_DEFLATED;z.writestr(i,open(sys.argv[1],'rb').read());z.close()
PY
    echo "$JAR"
  fi
done
