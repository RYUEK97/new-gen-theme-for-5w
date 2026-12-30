#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md)
# The navigation's hooks.jar and its small native libraries, from the sources here.
# JDK: a JDK 17; ANDROID: android.jar; D8: the SDK's d8; CC: the NDK's armv7a-linux-androideabi19-clang; OUT: where they go
set -eu
cd "$(dirname "$0")"; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; mkdir -p "$OUT" "$T/s" "$T/c" "$T/d"
J="-nowarn -Xlint:-options -encoding UTF-8 --release 8"
"$JDK/bin/javac" $J -cp "$ANDROID" -d "$T/s" $(find mod/stubs -name '*.java' | sort)
"$JDK/bin/javac" $J -cp "$ANDROID:$T/s" -d "$T/c" $(find mod/src -name '*.java' | sort)
JAVA_HOME="$JDK" "$D8" --release --min-api 19 --lib "$ANDROID" --classpath "$T/s" --output "$T/d" $(find "$T/c" -name '*.class' | sort)
(cd "$T/d" && zip -q -X "$T/hooks.jar" classes.dex); mv "$T/hooks.jar" "$OUT/hooks.jar"
for n in seek centre home-map word goal; do
  "$CC" -Wall -Werror -march=armv7-a -O2 -s -Wl,--hash-style=sysv -Wl,--build-id=none -shared -fPIC -o "$OUT/lib$n.so" "native/$n.c" -llog
done
