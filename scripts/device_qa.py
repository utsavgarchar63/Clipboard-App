"""Small, explicit Android emulator QA helper; never targets an unspecified device."""
from pathlib import Path
import argparse
import os
import re
import shutil
import struct
import subprocess
import xml.etree.ElementTree as ET
import zlib

ROOT = Path(__file__).resolve().parents[1]
sdk = Path(os.environ.get('ANDROID_HOME', Path.home() / 'AppData/Local/Android/Sdk'))
ADB = shutil.which('adb') or str(sdk / 'platform-tools/adb.exe')
parser = argparse.ArgumentParser()
parser.add_argument('--serial', required=True)
parser.add_argument('action', choices=['dump', 'tap', 'screenshot', 'fixture'])
parser.add_argument('value', nargs='?')
args = parser.parse_args()
if not args.serial.startswith('emulator-'):
    raise SystemExit('This QA helper is restricted to an explicitly named emulator.')

def adb(*command):
    return subprocess.run([ADB, '-s', args.serial, *command], check=True, capture_output=True)

if args.action in ['dump', 'tap']:
    adb('shell', 'uiautomator', 'dump', '/sdcard/luma-window.xml')
    tree = ET.fromstring(adb('shell', 'cat', '/sdcard/luma-window.xml').stdout)
    nodes = list(tree.iter('node'))
    if args.action == 'dump':
        for node in nodes:
            a = node.attrib
            if a.get('text') or a.get('content-desc'):
                print(a.get('text'), '|', a.get('content-desc'), '|', a.get('bounds'))
    else:
        matches = [n for n in nodes if args.value in [n.attrib.get('text'), n.attrib.get('content-desc')]]
        if not matches:
            raise SystemExit('No visible exact match: ' + str(args.value))
        a = matches[0].attrib
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', a['bounds']))
        adb('shell', 'input', 'tap', str((x1+x2)//2), str((y1+y2)//2))
        print('Tapped:', args.value)
elif args.action == 'screenshot':
    target = (ROOT / 'artifacts/screenshots' / (args.value or 'screen.png')).resolve()
    if not target.is_relative_to((ROOT / 'artifacts/screenshots').resolve()):
        raise SystemExit('Screenshot target must stay inside artifacts/screenshots.')
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(adb('exec-out', 'screencap', '-p').stdout)
    print(target)
else:
    # Synthetic, original fixture for testing photo import. Not shipped in the app.
    width, height = 1000, 700
    data = bytearray()
    for y in range(height):
        data.append(0)
        for x in range(width):
            t=x/width; v=y/height
            data.extend((int(38+130*t), int(54+100*v), int(118+70*(1-t))))
    def chunk(kind, value):
        return struct.pack('!I', len(value)) + kind + value + struct.pack('!I', zlib.crc32(kind+value)&0xffffffff)
    png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR', struct.pack('!2I5B',width,height,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(data))+chunk(b'IEND',b'')
    target=ROOT/'artifacts/photo-import-fixture.png'; target.write_bytes(png)
    adb('push', str(target), '/sdcard/Download/luma-photo-test.png')
    adb('shell', 'am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE', '-d', 'file:///sdcard/Download/luma-photo-test.png')
    print('Synthetic fixture pushed to the explicitly selected emulator.')
