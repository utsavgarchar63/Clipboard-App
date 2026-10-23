"""Install and exercise Luma Keys only on a dedicated Android emulator."""
from pathlib import Path
import argparse
import os
import shutil
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
sdk = Path(os.environ.get('ANDROID_HOME', Path.home() / 'AppData/Local/Android/Sdk'))
ADB = shutil.which('adb') or str(sdk/'platform-tools/adb.exe')
parser = argparse.ArgumentParser()
parser.add_argument('--serial')
args = parser.parse_args()
if args.serial:
    serial = args.serial
else:
    output = subprocess.check_output([ADB, 'devices'], text=True)
    devices = [line.split()[0] for line in output.splitlines() if line.startswith('emulator-') and line.split()[-1]=='device']
    if len(devices) != 1:
        raise SystemExit('Specify exactly one dedicated emulator with --serial.')
    serial = devices[0]
if not serial.startswith('emulator-'):
    raise SystemExit('Physical devices are deliberately excluded from this test helper.')

def adb(*command):
    return subprocess.run([ADB, '-s', serial, *map(str,command)], capture_output=True, text=True, check=True, timeout=180)

def ui(action, value):
    subprocess.run([sys.executable,str(ROOT/'scripts/device_qa.py'),'--serial',serial,action,value],check=True)

for setting in ['window_animation_scale','transition_animation_scale','animator_duration_scale']:
    adb('shell','settings','put','global',setting,'0')
adb('shell','input','keyevent','82')
adb('shell','settings','put','secure','show_ime_with_hard_keyboard','1')
adb('install','-r',ROOT/'app/build/outputs/apk/debug/app-debug.apk')
adb('install','-r',ROOT/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk')
adb('shell','ime','enable','com.lumakeys.android/.LumaInputMethodService')
adb('shell','ime','set','com.lumakeys.android/.LumaInputMethodService')
result=adb('shell','am','instrument','-w','-r','com.lumakeys.android.test/com.lumakeys.android.SmokeInstrumentation')
(ROOT/'artifacts').mkdir(exist_ok=True)
(ROOT/'artifacts/device-smoke.txt').write_text(result.stdout+result.stderr,encoding='utf-8')
print(result.stdout)
if 'PASS:' not in result.stdout or 'passed=10' not in result.stdout:
    ui('screenshot','failure.png')
    diagnostics = adb('shell','dumpsys','input_method').stdout
    (ROOT/'artifacts/device-smoke.txt').write_text(result.stdout+result.stderr+'\n'+diagnostics,encoding='utf-8')
    raise SystemExit('Installed keyboard smoke tests failed; see artifacts/device-smoke.txt.')

adb('shell','am','start','-n','com.lumakeys.android/.MainActivity')
time.sleep(2)
ui('screenshot','themes.png')
ui('tap','Studio');time.sleep(1);ui('screenshot','studio.png')
ui('tap','Styles');time.sleep(1);ui('screenshot','styles.png')
ui('tap','Settings');time.sleep(1);ui('screenshot','settings.png')
ui('tap','Themes');time.sleep(1);ui('tap','Try your keyboard');time.sleep(2)
adb('shell','input','text','Hello%sfrom%sLuma')
ui('screenshot','keyboard.png')
print('PASS: device checks and five screenshots captured.')
