"""Bound instrumentation duration and always collect partial diagnostic evidence."""
from pathlib import Path
import subprocess
import shutil
import argparse

parser=argparse.ArgumentParser()
parser.add_argument('--scope',choices=['full','typing-stability','view-lifecycle'],default='full')
args=parser.parse_args()

ROOT = Path(__file__).resolve().parents[2]
adb = shutil.which('adb')
if not adb:
    raise SystemExit('adb is required')
prefix = [adb, '-s', 'emulator-5554']
out = ROOT / 'artifacts'
# The disposable API 30 Google APIs image can leave its Pixel Launcher ANR
# dialog above the foreground client after the probe. It blocked focus in run
# 40860229281. Close that observed emulator package before tests; retain all
# client focus/crash assertions and do not dismiss application error dialogs.
subprocess.run(prefix + ['shell', 'am', 'force-stop',
    'com.google.android.apps.nexuslauncher'], capture_output=True, timeout=20, check=True)
# The observation probe may not reach Android's keyboard setup within its
# bounded onboarding steps. Prepare the explicitly targeted test IME instead
# of accidentally testing Gboard (observed in run 41965204481).
component='com.lumakeys.android.restored/com.grow.fotoaikeyboard.keyboardBase.latin.LatinIME'
with (out/'restored-ime-setup.txt').open('w',encoding='utf8') as setup:
    for action in ['enable','set']:
        result=subprocess.run(prefix+['shell','ime',action,component],capture_output=True,text=True,timeout=20,check=True)
        setup.write(result.stdout+result.stderr)
    selected=subprocess.run(prefix+['shell','settings','get','secure','default_input_method'],
        capture_output=True,text=True,timeout=20,check=True).stdout.strip()
    setup.write('Selected test IME: '+selected+'\n')
    if selected!=component:raise SystemExit('The intended Luma test IME was not selected.')
# Content downloads are exercised against the specifically allowed public asset
# host. Initial onboarding observation still runs with radio/network disabled.
for command in [['shell', 'cmd', 'connectivity', 'airplane-mode', 'disable'],
                ['shell', 'settings', 'put', 'global', 'airplane_mode_on', '0'],
                ['shell', 'svc', 'wifi', 'enable'], ['shell', 'svc', 'data', 'enable']]:
    subprocess.run(prefix + command, capture_output=True, timeout=20, check=False)
timed_out = False
# 1,280 synchronous touch injections take slightly longer than twelve minutes
# on a hosted, ARM-translating emulator (run 42163415487 reached 1,246 taps).
# Keep the full assertions; give only this longer scope a bounded 18 minutes.
inspection_seconds = 1080 if args.scope == 'typing-stability' else 720
with (out / 'restored-instrumentation.txt').open('w', encoding='utf-8') as log:
    try:
        subprocess.run(prefix + ['shell', 'am', 'instrument', '-w', '-r','-e','scope',args.scope,
            'com.lumakeys.android.restored.test/com.lumakeys.qa.ClientInstrumentation'],
            stdout=log, stderr=subprocess.STDOUT, timeout=inspection_seconds, check=True)
    except subprocess.TimeoutExpired:
        timed_out = True
        log.write(f'\nQA TIMEOUT: {inspection_seconds}-second inspection deadline exceeded.\n')
    finally:
        # API 30 scoped storage prevents the shell user from reading another
        # UID's Android/data directory. Only this disposable google_apis emulator
        # is rooted, after tests, to retrieve the test APK's own evidence.
        root = subprocess.run(prefix + ['root'], capture_output=True, text=True, timeout=30)
        print(root.stdout.strip(), flush=True)
        subprocess.run(prefix + ['wait-for-device'], timeout=30, check=True)
        subprocess.run(prefix + ['pull', '/sdcard/Android/data/com.lumakeys.android.restored/files/client-qa',
            str(out / 'restored-client-qa')], timeout=60, check=False)
        # Keep bounded, synthetic input-test results in the run log as well as
        # artifacts, so an input regression can be diagnosed without a full APK
        # transfer. No personal editor content or provider credentials are used.
        for name in ['view-lifecycle-acceptance.json','typing-stability-acceptance.json','ai-transport-acceptance.json', 'font-acceptance.json', 'gif-typing-acceptance.json', 'keyboard-ai-acceptance.json', 'premium-acceptance.json', 'my-themes-acceptance.json']:
            report = out / 'restored-client-qa' / name
            if report.is_file() and report.stat().st_size <= 65536:
                print(name + ':\n' + report.read_text(encoding='utf8'), flush=True)
        for name, command in [('restored-client-crashes.txt', ['logcat', '-b', 'crash', '-d']),
                              ('restored-activity-state.txt', ['shell', 'dumpsys', 'activity', 'activities']),
                              ('restored-template-files.txt', ['shell', 'find', '/data/user/0/com.lumakeys.android.restored/files', '-maxdepth', '6', '-type', 'f']),
                              ('restored-client-logcat.txt', ['logcat', '-d', '-t', '1500']),
                              ('restored-feature-logcat.txt', ['logcat', '-d', '-v', 'threadtime', '-s',
                                  'LumaAi:I', 'LumaCatalog:I', 'LumaOwnedThemes:I', 'ClientQA:D', 'AndroidRuntime:E'])]:
            with (out / name).open('w', encoding='utf-8') as diagnostic:
                subprocess.run(prefix + command, stdout=diagnostic, stderr=subprocess.STDOUT,
                    timeout=30, check=False)
        crash_report = out / 'restored-client-crashes.txt'
        if crash_report.is_file() and crash_report.stat().st_size <= 65536:
            print('Crash-buffer evidence:\n' + crash_report.read_text(encoding='utf8'), flush=True)
owned_report = out / 'restored-client-qa/my-themes-acceptance.json'
if owned_report.is_file():
    import json
    if not json.loads(owned_report.read_text(encoding='utf8')).get('passed'):
        features = out / 'restored-feature-logcat.txt'
        if features.is_file(): print('Owned-theme diagnostic tail:\n' + features.read_text(encoding='utf8')[-16000:], flush=True)
if timed_out:
    raise SystemExit('Client inspection timed out. Partial evidence was preserved.')
import json
if args.scope=='view-lifecycle':
    path=out/'restored-client-qa/view-lifecycle-acceptance.json'
    report=json.loads(path.read_text(encoding='utf8')) if path.is_file() else {}
    if not report.get('passed') or len(report.get('cycles',[]))!=8:
        raise SystemExit('Native view reattachment regression failed.')
    raise SystemExit(0)
if args.scope=='typing-stability':
    lifecycle_path=out/'restored-client-qa/view-lifecycle-acceptance.json'
    lifecycle=json.loads(lifecycle_path.read_text(encoding='utf8')) if lifecycle_path.is_file() else {}
    if not lifecycle.get('passed') or len(lifecycle.get('cycles',[]))!=8:
        raise SystemExit('Typing stress requires eight successful native reattachments.')
    path=out/'restored-client-qa/typing-stability-acceptance.json'
    report=json.loads(path.read_text(encoding='utf8')) if path.is_file() else {}
    if not report.get('passed') or len(report.get('cycles',[]))!=32 or report.get('key_events')!=1280:
        raise SystemExit('Typing stress did not pass all 32 cycles / 1280 physical key taps.')
    if 'com.lumakeys.android.restored' in (out/'restored-client-crashes.txt').read_text(encoding='utf8'):
        raise SystemExit('Client crashed during typing stress.')
    raise SystemExit(0)
transport_path=out/'restored-client-qa/ai-transport-acceptance.json'
transport=json.loads(transport_path.read_text(encoding='utf8')) if transport_path.is_file() else {}
if not transport.get('passed') or transport.get('cases',0)<16 or transport.get('live_generation_verified') is not False:
    raise SystemExit('AI transport/error/cancellation contract checks failed; no live provider was used.')
composer_path=out/'restored-client-qa/keyboard-ai-acceptance.json'
composer=json.loads(composer_path.read_text(encoding='utf8')) if composer_path.is_file() else {}
if not composer.get('error_returns_to_saved_draft') or not composer.get('explicit_insert_with_transport_fixture'):
    raise SystemExit('Composer error recovery or explicit result insertion failed.')
