#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md)
"""ccNC / Pleos style switch on the signed 1.0.5 vehicle release.

Corner literals call UiStyle, AppSlotSheet, the media notice, the Bluetooth command bridge and the bar's destination
line (RouteFeed, RouteClock, RouteArrival) and the watch on the map's scene (NavScrollMonitor) are replaced (see StylePatch.java); ThemeSettings.apk
is rebuilt with the style / screen mode rows. Shortcuts, settings and every other DEX class are
copied as they are.
"""
import argparse, hashlib, json, os, shutil, subprocess, tempfile, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
UUID = '76d2e643-31bb-8b68-84f2-fe5dcf478a1b'
BASE_HASH = 'ad8cdacca56c133b36ce8c61845d9218e238ad71115ed4f2bd8f854ae9175aeb'  # ccnc-theme-for-5w-1.0.5.zip

def run(*a, **kw): subprocess.run([str(x) for x in a], check=True, **kw)

def build_settings(args, tools, jdk, android, tmp, target):
    """ccNC theme settings app 1.0.6 (drawer and voice style rows, preview drawn like the car), signed with the theme's app key."""
    root = args.workspace / 'ccnc-theme-for-5w'
    bt = tools / 'android-sdk/build-tools/36.0.0'
    work = tmp / 'settings-app'; classes, dex, gen = work / 'classes', work / 'dex', work / 'gen'
    for d in (classes, dex, gen): d.mkdir(parents=True)
    raw = work / 'unsigned.apk'
    run(bt / 'aapt', 'package', '-f', '-M', root / 'settings-app/AndroidManifest.xml', '-S', root / 'settings-app/res', '-J', gen, '-I', android, '-F', raw)
    sources = sorted((root / 'settings-app/src').rglob('*.java')) + sorted(gen.rglob('*.java')) + [root / 'src/dev/neev/ccnc_media/RouteButtonPalette.java', root / 'src/dev/neev/ccnc_media/RouteSymbol.java', root / 'src/dev/neev/ccnc_media/UiStyle.java']
    run(jdk / 'javac', '-nowarn', '-source', '8', '-target', '8', '-cp', android, '-d', classes, *sources)
    env = dict(os.environ, JAVA_HOME=str(jdk.parent))
    run(bt / 'd8', '--min-api', '19', '--lib', android, '--output', dex, *sorted(classes.rglob('*.class')), env=env)
    with zipfile.ZipFile(raw, 'a', zipfile.ZIP_DEFLATED) as z: z.write(dex / 'classes.dex', 'classes.dex')
    aligned = work / 'aligned.apk'
    run(bt / 'zipalign', '-f', '4', raw, aligned)
    key, password = root / 'local/shortcuts.keystore', root / 'local/shortcuts-password'
    env['CCNC_SHORTCUT_PASSWORD'] = password.read_text().strip()
    for stale in (target, Path(str(target) + '.idsig')):
        if stale.exists(): stale.unlink()
    run(bt / 'apksigner', 'sign', '--ks', key, '--ks-key-alias', 'ccnc', '--ks-pass', 'env:CCNC_SHORTCUT_PASSWORD', '--key-pass', 'env:CCNC_SHORTCUT_PASSWORD', '--out', target, aligned, env=env)
    run(bt / 'apksigner', 'verify', '--min-sdk-version', '19', target, env=env)
    if not Path(str(target) + '.idsig').exists(): raise SystemExit('ThemeSettings.apk.idsig was not produced')
    print('ThemeSettings.apk rebuilt (1.0.6)')

def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--base', type=Path, required=True, help='Signed ccnc-theme-for-5w-1.0.5.zip')
    ap.add_argument('--key', type=Path, required=True, help='Original HMG-API signing key')
    ap.add_argument('--version', default='1.0.7')
    ap.add_argument('--output', type=Path, required=True)
    ap.add_argument('--workspace', type=Path, default=HERE.parents[2])
    args = ap.parse_args()
    tools = args.workspace / '.tools'
    jdk = tools / 'java-build/jdk-17.0.21+9/Contents/Home/bin'
    ext = tools / 'android-sdk/cmdline-tools/latest/lib/external/com'
    cp = os.pathsep.join(map(str, (ext / 'android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar',
                                   ext / 'google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar')))
    signing = args.workspace / 'simulation_source/build/signclasses'
    if args.output.exists(): ap.error('output already exists')
    if hashlib.sha256(args.base.read_bytes()).hexdigest() != BASE_HASH:
        raise SystemExit('Unrecognized 1.0.5 base; refusing to patch')
    def verify(path):
        out = subprocess.check_output([str(jdk / 'java'), '-cp', str(signing), 'hmgapi.engine.Signing', 'verify', str(path)], text=True)
        if UUID not in out: raise SystemExit('Incorrect module signer')
        print(out.strip())
    with tempfile.TemporaryDirectory(prefix='ccnc-style-') as tmp:
        tmp = Path(tmp); mod = tmp / 'mod'
        with zipfile.ZipFile(args.base) as z: z.extractall(mod)
        verify(mod)
        meta = json.loads((mod / 'mod.json').read_text())
        if meta.get('id') != 'blackr-ccnc-theme-for-5w' or meta.get('version') != '1.0.5':
            raise SystemExit('Unexpected base identity or version')
        shutil.rmtree(mod / 'META-HMGAPI')
        with zipfile.ZipFile(mod / 'hooks.jar') as jar: (tmp / 'original.dex').write_bytes(jar.read('classes.dex'))
        (tmp / 'classes').mkdir(); (tmp / 'look').mkdir()
        android = tools / 'android-sdk/platforms/android-37.0/android.jar'
        d8 = tools / 'android-sdk/build-tools/36.0.0/d8'
        src = HERE.parents[1] / 'src/dev/neev/ccnc_media'
        theme = tmp / 'theme'; theme.mkdir(); (tmp / 'themedex').mkdir()
        run(jdk / 'javac', '-source', '8', '-target', '8', '-cp', android, '-d', theme, src / 'UiStyle.java', src / 'NavResume.java', src / 'NavScrollState.java', src / 'GuidanceProxy.java', src / 'AppSlotSheet.java', src / 'MediaHold.java', src / 'StockShape.java', src / 'StockNavi.java')
        # GlobalMediaNotice: compiled against the HMG-API runtime and stand-ins for base-only classes (stubs/, not shipped).
        hmg = args.workspace / 'analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java'
        runtime = tmp / 'hmgrt'; stubs = tmp / 'stubs'; runtime.mkdir(); stubs.mkdir()
        run(jdk / 'javac', '--release', '8', '-nowarn', '-cp', android, '-d', runtime, *[p for p in sorted(hmg.rglob('*.java')) if '/vehicle/' not in str(p)])
        run(jdk / 'javac', '-source', '8', '-target', '8', '-cp', os.pathsep.join(map(str, (theme, android, runtime))), '-d', stubs, *sorted((HERE / 'stubs').rglob('*.java')), src / 'NavScrollMonitor.java', src / 'Diagnostic.java', src / 'GuidanceProxy.java', src / 'RouteProgress.java')
        run(jdk / 'javac', '-source', '8', '-target', '8', '-nowarn', '-cp', os.pathsep.join(map(str, (theme, android, runtime, stubs))), '-d', theme, src / 'VolumeBand.java', src / 'GlobalMediaNotice.java', src / 'StockBtControlBridge.java', src / 'RouteFeed.java', src / 'RouteClock.java', src / 'RouteArrival.java', src / 'NavScrollMonitor.java', src / 'GlobalNoticePolicy.java', src / 'UsbCover.java', src / 'NaviLook.java')
        # The bar's destination line, played through with the navigation's broadcasts (route-android stands in for Android).
        route = tmp / 'route'; route.mkdir()
        run(jdk / 'javac', '-nowarn', '-d', route, *sorted((HERE / 'tests/route-android').rglob('*.java')), *[HERE / 'stubs/dev/neev/ccnc_media' / f for f in ('RouteBarView.java', 'AppSlot.java', 'ArrivalInfoReader.java')],
            *[src / f for f in ('GuidanceProxy.java', 'RouteProgress.java', 'RouteFeed.java', 'RouteClock.java', 'RouteArrival.java')],
            *[HERE.parents[1] / 'tests' / f for f in ('RouteClockTest.java', 'RouteArrivalTest.java', 'RouteProgressTest.java')], HERE / 'tests/RouteFeedTest.java')
        for test in ('RouteClockTest', 'RouteProgressTest', 'RouteArrivalTest', 'RouteFeedTest'): run(jdk / 'java', '-cp', route, 'dev.neev.ccnc_media.' + test)
        run(jdk / 'javac', '-cp', str(theme) + os.pathsep + str(android), '-d', theme, HERE / 'tests/UiStyleTest.java')
        run(jdk / 'java', '-cp', str(theme) + os.pathsep + str(android), 'dev.neev.ccnc_media.UiStyleTest')
        run(jdk / 'javac', '-cp', str(theme) + os.pathsep + str(android), '-d', theme, *[HERE.parents[1] / 'tests' / f for f in ('GlobalNoticePolicyTest.java', 'UsbCoverTest.java')])
        run(jdk / 'javac', '-nowarn', '-cp', os.pathsep.join(map(str, (theme, android, stubs))), '-d', tmp / 'look', *sorted((HERE / 'tests/look-android').rglob('*.java')), HERE.parents[1] / 'tests/NaviLookTest.java')
        run(jdk / 'java', '-cp', os.pathsep.join(map(str, (tmp / 'look', theme, stubs, android))), 'dev.neev.ccnc_media.NaviLookTest')
        # The volume window's band; volume-android stands in for Android.
        volume = tmp / 'volume'; volume.mkdir()
        run(jdk / 'javac', '-nowarn', '-d', volume, '-cp', os.pathsep.join(map(str, (theme, android))), *sorted((HERE / 'tests/volume-android').rglob('*.java')), HERE / 'stubs/dev/neev/ccnc_media/VolumePanelHook.java',
            HERE.parents[1] / 'tests/VolumeBandTest.java')
        run(jdk / 'java', '-cp', os.pathsep.join(map(str, (volume, theme, android))), 'dev.neev.ccnc_media.VolumeBandTest')
        for test in ('GlobalNoticePolicyTest', 'UsbCoverTest'): run(jdk / 'java', '-cp', str(theme) + os.pathsep + str(android), 'dev.neev.ccnc_media.' + test)
        # The stock short names on 260902, on 261103 and on builds where they moved (stock classes and Log stand-in from ccnc-custom-split/tests).
        split, shape, asm = args.workspace / 'ccnc-custom-split/tests', tmp / 'shape', 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED'
        lists = [HERE / 'tests/stock-shape' / f for f in ('260902.txt', '261103.txt')]
        shape.mkdir()
        run(jdk / 'javac', '-nowarn', '-XDignore.symbol.file', '--add-exports', asm, '-cp', os.pathsep.join(map(str, (theme, android, runtime))), '-d', shape,
            split / 'polling-stubs/android/util/Log.java', split / 'stock-shape/ShapeLoader.java', HERE / 'tests/StockShapeTest.java')
        run(jdk / 'java', '--add-exports', asm, '-cp', os.pathsep.join(map(str, (shape, theme, android, runtime, stubs))), 'dev.neev.ccnc_media.StockShapeTest', *lists)
        run(d8, '--min-api', '19', '--lib', android, '--output', tmp / 'themedex',
            *sorted(p for p in (theme / 'dev/neev/ccnc_media').glob('*.class') if p.stem.split('$')[0] in ('UiStyle', 'NavResume', 'AppSlotSheet', 'GlobalMediaNotice', 'MediaHold', 'StockShape', 'StockNavi', 'StockBtControlBridge', 'RouteFeed', 'RouteClock', 'RouteArrival', 'NavScrollMonitor', 'GlobalNoticePolicy', 'UsbCover', 'NaviLook', 'VolumeBand')),
            env=dict(os.environ, JAVA_HOME=str(jdk.parent)))
        run(jdk / 'javac', '-cp', cp, '-d', tmp / 'classes', HERE / 'StylePatch.java')
        run(jdk / 'java', '-cp', os.pathsep.join((str(tmp / 'classes'), cp)), 'StylePatch', tmp / 'original.dex', tmp / 'themedex/classes.dex', tmp / 'patched.dex')
        run(jdk / 'javac', '-cp', cp, '-d', tmp / 'classes', HERE / 'tests/PatchedDexTest.java')
        run(jdk / 'java', '-cp', os.pathsep.join((str(tmp / 'classes'), cp)), 'PatchedDexTest', tmp / 'patched.dex')
        # The same code run step by step on the stock classes of both firmwares.
        run(jdk / 'javac', '-nowarn', '-XDignore.symbol.file', '-cp', os.pathsep.join(map(str, (cp, shape, theme, android, runtime))), '-d', shape, HERE / 'tests/PatchedRunTest.java')
        run(jdk / 'java', '--add-exports', asm, '-cp', os.pathsep.join(map(str, (shape, theme, android, cp, runtime, stubs))), 'dev.neev.ccnc_media.PatchedRunTest', tmp / 'patched.dex', *lists)
        with zipfile.ZipFile(mod / 'hooks.jar', 'w', zipfile.ZIP_DEFLATED) as jar: jar.write(tmp / 'patched.dex', 'classes.dex')
        build_settings(args, tools, jdk, android, tmp, mod / 'app/ThemeSettings.apk')
        meta['version'] = args.version
        (mod / 'mod.json').write_text(json.dumps(meta, ensure_ascii=False, indent=2) + '\n', encoding='utf8')
        run(jdk / 'java', '-cp', signing, 'hmgapi.engine.Signing', 'sign', mod, args.key)
        verify(mod)
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(args.output, 'x', zipfile.ZIP_DEFLATED) as out:
            for item in sorted(mod.rglob('*')):
                if item.is_file(): out.write(item, item.relative_to(mod).as_posix())
    print('Signed module:', args.output)

if __name__ == '__main__': main()
