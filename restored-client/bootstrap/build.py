"""Compile the small owned bootstrap and add its DEX before APK alignment/signing."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser()
parser.add_argument('--apk', type=Path, required=True)
args = parser.parse_args()
apk = args.apk.resolve()
if not apk.is_relative_to((ROOT / '.tools').resolve()) or apk.suffix != '.apk':
    raise SystemExit('Only the isolated unsigned build APK may be modified')
sdk = Path(os.environ['ANDROID_HOME'])
java = Path(os.environ['JAVA_HOME']) / 'bin'
suffix = '.exe' if os.name == 'nt' else ''
tools = sdk / 'build-tools/35.0.0'
android = sdk / 'platforms/android-36/android.jar'
out = ROOT / '.tools/bootstrap-build'
classes = out / 'classes'
dex = out / 'dex'
classes.mkdir(parents=True, exist_ok=True)
dex.mkdir(exist_ok=True)


def run(*command):
    subprocess.run(list(map(str, command)), check=True, timeout=90)


run(java / ('javac' + suffix), '-source', '8', '-target', '8', '-cp', android,
    '-d', classes, *sorted((ROOT / 'restored-client/bootstrap').glob('*.java')))
run(java / ('jar' + suffix), '--create', '--file', out / 'classes.jar', '-C', classes, '.')
run(tools / ('d8.bat' if os.name == 'nt' else 'd8'), '--lib', android,
    '--min-api', '26', '--output', dex, out / 'classes.jar')
with zipfile.ZipFile(apk, 'a') as archive:
    names = archive.namelist()
    expected = {'classes.dex', 'classes2.dex', 'classes3.dex', 'classes4.dex'}
    actual = {entry for entry in names if entry.startswith('classes') and entry.endswith('.dex')}
    if actual != expected:
        raise ValueError('Expected four source DEX files; bootstrap may already be installed')
    name = 'classes5.dex'
    archive.write(dex / 'classes.dex', name, compress_type=zipfile.ZIP_STORED)
receipt = {'class': 'com.lumakeys.bootstrap.BootstrapProvider', 'dex': name,
           'sha256': hashlib.sha256((dex / 'classes.dex').read_bytes()).hexdigest(),
           'scope': 'Verify bundled DIY defaults; named bundled catalog/detail/recommendation operations; public asset DNS/images; original Composer UI and explicit owned HTTPS AI requests (unconfigured by default); licensed catalog pricing is free; no subscription spoofing or simulated AI results'}
(ROOT / 'artifacts/BOOTSTRAP_DEX.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
