"""Bound instrumentation duration and always collect partial diagnostic evidence."""
from pathlib import Path
import subprocess
import shutil

ROOT = Path(__file__).resolve().parents[2]
adb = shutil.which('adb')
if not adb:
    raise SystemExit('adb is required')
prefix = [adb, '-s', 'emulator-5554']
out = ROOT / 'artifacts'
timed_out = False
with (out / 'restored-instrumentation.txt').open('w', encoding='utf-8') as log:
    try:
        subprocess.run(prefix + ['shell', 'am', 'instrument', '-w', '-r',
            'com.lumakeys.android.restored.test/com.lumakeys.qa.ClientInstrumentation'],
            stdout=log, stderr=subprocess.STDOUT, timeout=360, check=True)
    except subprocess.TimeoutExpired:
        timed_out = True
        log.write('\nQA TIMEOUT: six-minute inspection deadline exceeded.\n')
    finally:
        subprocess.run(prefix + ['pull', '/sdcard/Android/data/com.lumakeys.android.restored/files/client-qa',
            str(out / 'restored-client-qa')], timeout=60, check=False)
        for name, command in [('restored-client-crashes.txt', ['logcat', '-b', 'crash', '-d']),
                              ('restored-activity-state.txt', ['shell', 'dumpsys', 'activity', 'activities']),
                              ('restored-client-logcat.txt', ['logcat', '-d', '-t', '1500'])]:
            with (out / name).open('w', encoding='utf-8') as diagnostic:
                subprocess.run(prefix + command, stdout=diagnostic, stderr=subprocess.STDOUT,
                    timeout=30, check=False)
if timed_out:
    raise SystemExit('Client inspection timed out. Partial evidence was preserved.')
