#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md)
# Input: a built theme zip (tools/style-release/build.py) and this project's split candidate.
# Local only: installs nothing.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
THEME_ZIP=$1; VERSION=$2
SDK="$WORKSPACE/.tools/android-sdk"; JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
HMG="$WORKSPACE/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java"
SIGN="$WORKSPACE/simulation_source/build/signclasses"; KEY="$WORKSPACE/simulation_source/build/blackr-signing.key"
ANDROID="$SDK/platforms/android-37.0/android.jar"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/ccnc-merged.XXXXXX"); trap 'rm -rf "$OUT"' EXIT HUP INT TERM
SPLIT_VERSION=$(sed -n 's/.*"version": "\([^"]*\)".*/\1/p' "$PROJECT/mod.json")
printf 'package kr.blackr.split;\n/** Written by merge/build-merged.sh: the version of the installed all-in-one mod, shown on the settings screen. */\nfinal class BuildInfo { static final String MOD_VERSION = "%s"; private BuildInfo() {} }\n' "${SHOWN_VERSION:-$VERSION}" > "$PROJECT/app/src/kr/blackr/split/BuildInfo.java"
sh "$PROJECT/tools/build-candidate.sh" >/dev/null
SPLIT_ZIP="$PROJECT/dist/candidate/custom-split-main-$SPLIT_VERSION.zip"
mkdir -p "$OUT/theme" "$OUT/split" "$OUT/mod/app" "$OUT/runtime" "$OUT/entry" "$OUT/entrydex" "$OUT/dex"
unzip -q "$THEME_ZIP" -d "$OUT/theme"; unzip -q "$SPLIT_ZIP" -d "$OUT/split"
"$JDK/bin/javac" --release 8 -nowarn -cp "$ANDROID" -d "$OUT/runtime" $(find "$HMG/hmgapi/hook" -name '*.java') >/dev/null 2>&1 \
  || "$JDK/bin/javac" --release 8 -nowarn -cp "$ANDROID" -d "$OUT/runtime" $(find "$HMG" -name '*.java' ! -path '*/vehicle/*') >/dev/null
"$JDK/bin/javac" --release 8 -cp "$ANDROID:$OUT/runtime" -d "$OUT/entry" "$PROJECT/merge/src/kr/blackr/merged/MergedEntry.java" "$PROJECT/merge/src/kr/blackr/merged/NavVoice.java" "$PROJECT/app/src/kr/blackr/split/media/StockDipo.java"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$ANDROID" --classpath "$OUT/runtime" --output "$OUT/entrydex" $(find "$OUT/entry" -name '*.class')
(cd "$OUT/theme" && unzip -q -o hooks.jar classes.dex -d "$OUT/themedex")
# The theme's NAV key swap matches its input binding by mod id: carry the new id into the theme DEX.
L="$SDK/cmdline-tools/latest/lib/external/com/android/tools/smali"
PCP=$(ls "$L"/*/3.0.9/*.jar | tr '\n' ':')$(find "$SDK/cmdline-tools/latest/lib" -name 'guava*.jar' | tr '\n' ':')
mkdir -p "$OUT/idpatch" && "$JDK/bin/javac" -nowarn -cp "$PCP" -d "$OUT/idpatch" "$PROJECT/merge/IdPatch.java" 2>/dev/null
"$JDK/bin/java" -cp "$PCP$OUT/idpatch" IdPatch "$OUT/themedex/classes.dex" "$OUT/themedex/patched.dex" blackr-ccnc-theme-for-5w new-gen-theme-for-5w | grep -q 'replaced 1$' \
  || { echo "theme id patch did not replace exactly one constant" >&2; exit 1; }
mv "$OUT/themedex/patched.dex" "$OUT/themedex/classes.dex"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$ANDROID" --output "$OUT/dex" "$OUT/themedex/classes.dex" "$OUT/entrydex/classes.dex"
[ ! -f "$OUT/dex/classes2.dex" ] || { echo "merged theme dex split in two" >&2; exit 1; }
(cd "$OUT/dex" && zip -q "$OUT/mod/hooks.jar" classes.dex)
cp "$OUT/split/hooks.jar" "$OUT/mod/split.jar"
# built from merge/extra/src by merge/build-extra.sh.
cp "$PROJECT/merge/extra/mutepause.jar" "$OUT/mod/mutepause.jar"; cp "$PROJECT/merge/extra/warmer.jar" "$OUT/mod/warmer.jar"
cp "$OUT/theme/app/"* "$OUT/split/app/"* "$OUT/mod/app/"
[ ! -f "$OUT/theme/settings.json" ] || cp "$OUT/theme/settings.json" "$OUT/mod/settings.json"
python3 - "$OUT/theme/mod.json" "$OUT/split/mod.json" "$OUT/mod/mod.json" "$VERSION" "$PROJECT/merge/extra" "$OUT/mod/settings.json" <<'PY'
import json,sys,os
theme=json.load(open(sys.argv[1],encoding='utf-8'));split=json.load(open(sys.argv[2],encoding='utf-8'))
theme['version']=sys.argv[4]
theme['id']='new-gen-theme-for-5w'
theme['name']='New Generation Theme'
theme['description']='5W 내비게이션의 미디어 정보, 음량 표시, 하단바와 오른쪽 분할 화면 위젯을 구성하는 테마입니다.'
theme['hooks']['entry']='kr.blackr.merged.MergedEntry'
names={a['package'] for a in theme['apps']}
theme['apps']+= [a for a in split['apps'] if a['package'] not in names]
if 'hmgapi' in split and 'hmgapi' not in theme: theme['hmgapi']=split['hmgapi']
extra=sys.argv[5]
# hook points of the mute-pause part (the WARMER part declares none)
points=theme['hooks'].setdefault('points',{})
for k,v in json.load(open(os.path.join(extra,'mutepause.json'),encoding='utf-8'))['hooks'].get('points',{}).items():
    points.setdefault(k,v)
    # A car whose map lacks one of these keeps the rest of the theme: MergedEntry then leaves the mute-pause part off.
    optional=theme['hooks'].setdefault('optional',[])
    if k not in optional: optional.append(k)
theme['description']='5W 내비게이션의 하단바, 분할 화면 위젯, 알림, 음성인식 화면과 CarPlay 음소거 시 일시정지, CarPlay 열선/통풍 팝업을 하나로 묶은 테마입니다.'
json.dump(theme,open(sys.argv[3],'w',encoding='utf-8'),ensure_ascii=False,indent=2)
# settings: the theme's own, then the mute-pause part's switch and the WARMER part's own setting
sp=sys.argv[6]
settings=json.load(open(sp,encoding='utf-8')) if os.path.isfile(sp) else {'version':1,'settings':[]}
have={x['key'] for x in settings['settings']}
add=[{'key':'mute_pause_enabled','type':'toggle','default':True,'title':'CarPlay 음소거 시 일시정지','description':'음소거하면 CarPlay 음악을 멈추고, 음소거를 풀면 다시 재생합니다.','apply':'restart'}]
# the start screens (StartScreens; off: everything is the stock's). The settings app shows both on its 스타일 page.
add+=[{'key':'start_ccnc','type':'toggle','default':True,'title':'시작 화면 스타일','description':'시동을 켤 때 나오는 동의 화면을 ccNC 모양으로 바꿉니다. 문구와 버튼은 순정 그대로입니다. 끄면 순정 화면입니다.','apply':'restart'},
      {'key':'start_greeting','type':'toggle','default':True,'title':'인사말','description':'동의한 뒤 2초쯤 인사말을 보여 줍니다. 시작 화면 스타일이 ccNC일 때만 나옵니다.','apply':'restart'},
      {'key':'start_entrance','type':'toggle','default':True,'title':'프로필 나타나기','description':'시동을 켜면 마지막에 쓴 프로필이 가운데에서 커진 뒤 동의 화면으로 바뀝니다. 시작 화면 스타일이 ccNC일 때만 나옵니다.','apply':'restart'}]
# NAV opens the search (the theme's own navi_swap_enabled): whether the microphone button is pressed then (NavVoice). On: as it always was.
add+=[{'key':'navi_voice_start','type':'toggle','default':True,'title':'NAV 버튼으로 검색을 열 때 음성인식 바로 시작','description':'NAV 버튼으로 통합검색을 열면 음성인식을 바로 시작합니다. 끄면 검색 화면만 열립니다. 화면의 검색 버튼, 마이크 버튼, 핸들의 음성 버튼은 그대로입니다.','apply':'live'}]
add+=[dict(x,default=True) if x['key']=='experimentalOverlay' else x for x in json.load(open(os.path.join(extra,'warmer-settings.json'),encoding='utf-8'))['settings']]
settings['settings']+=[x for x in add if x['key'] not in have]
json.dump(settings,open(sp,'w',encoding='utf-8'),ensure_ascii=False,indent=2)
PY
"$JDK/bin/java" -cp "$SIGN" hmgapi.engine.Signing sign "$OUT/mod" "$KEY" >/dev/null
"$JDK/bin/java" -cp "$SIGN" hmgapi.engine.Signing verify "$OUT/mod"
mkdir -p "$PROJECT/dist/merged"; ZIP="$PROJECT/dist/merged/new-gen-theme-for-5w-$VERSION.zip"; rm -f "$ZIP"
(cd "$OUT/mod" && zip -q -r "$ZIP" .)
printf 'Merged (not installed): %s\n' "$ZIP"
