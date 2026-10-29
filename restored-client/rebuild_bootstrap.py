"""Rebuild owned Java adapters without changing the recovered client payload.

Only classes5.dex and signing metadata may differ. The caller must fetch an
existing source-built candidate first; this never patches original client DEX.
"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--base-run-id', required=True)
args = parser.parse_args()
if not args.base_run_id.isdigit():
    raise SystemExit('Expected a numeric source build run ID')
source = ROOT / 'artifacts/LumaKeyboard-restored-offline-debug.apk'
target = ROOT / '.tools/restored-bootstrap-unsigned.apk'
signature = re.compile(r'META-INF/[^/]+\.(?:SF|RSA|DSA|EC|MF)', re.I)
restoration = json.loads((ROOT / 'artifacts/RESTORATION.json').read_text(encoding='utf-8'))
fonts = json.loads((ROOT / 'artifacts/FONT_SUPPORT.json').read_text(encoding='utf-8'))
if restoration['application_id'] != 'com.lumakeys.android.restored' or len(fonts.get('changes', [])) < 3:
    raise SystemExit('This candidate does not have the current recovered-client/font hooks; run a full source rebuild')


def retained(name):
    return name != 'classes5.dex' and not signature.fullmatch(name)


def payload(path):
    with zipfile.ZipFile(path) as archive:
        return {item.filename: hashlib.sha256(archive.read(item)).hexdigest()
                for item in archive.infolist() if not item.is_dir() and retained(item.filename)}


licensed_receipt = ROOT / 'artifacts/LICENSED_FREE_THEMES.json'
if not licensed_receipt.is_file() or json.loads(licensed_receipt.read_text()).get('themes') != 20:
    raise SystemExit('Current adapters require the build-100 licensed-free catalogs; run a full source rebuild')
branding = json.loads((ROOT / 'artifacts/BRANDING.json').read_text())
if sum(item.get('scope', '').startswith('Neutral owned vector loading artwork') for item in branding['changes']) != 10:
    raise SystemExit('Use a build-105 or later base with all ten known reference loading/default designs replaced')
version = re.search(r'\((\d+)\)$', branding.get('version_display', ''))
if version is None or int(version.group(1)) < 107:
    raise SystemExit('Current adapters require build-107 owned theme assets and synchronous font hooks; run a full source rebuild')
with zipfile.ZipFile(source) as base:
    if 'assets/luma_free_themes.json' not in base.namelist() or 'assets/luma_services.json' not in base.namelist() or 'assets/luma_my_themes.json' not in base.namelist():
        raise SystemExit('Missing current owned catalog/service assets; run a full source rebuild')
before = payload(source)
if target.exists():
    raise SystemExit('Use a clean build workspace; bootstrap unsigned candidate already exists')
target.parent.mkdir(exist_ok=True)
with zipfile.ZipFile(source) as original, zipfile.ZipFile(target, 'w') as rebuilt:
    dex = {name for name in original.namelist() if re.fullmatch(r'classes\d*\.dex', name)}
    if dex != {'classes.dex', 'classes2.dex', 'classes3.dex', 'classes4.dex', 'classes5.dex'}:
        raise SystemExit('Expected four recovered DEX files and one owned bootstrap DEX')
    for item in original.infolist():
        if retained(item.filename):
            rebuilt.writestr(item, original.read(item))
subprocess.run([sys.executable, str(ROOT / 'restored-client/bootstrap/build.py'), '--apk', str(target)], check=True)
if before != payload(target):
    raise SystemExit('A recovered application payload changed during bootstrap rebuild')
receipt = {
    'base_source_build_run': 'https://github.com/utsavgarchar63/Clipboard-App/actions/runs/' + args.base_run_id,
    'base_apk_sha256': hashlib.sha256(source.read_bytes()).hexdigest(),
    'bootstrap_source_commit': os.environ.get('GITHUB_SHA'),
    'bootstrap_java_sha256': {p.name: hashlib.sha256(p.read_bytes()).hexdigest()
                              for p in sorted((ROOT / 'restored-client/bootstrap').glob('*.java'))},
    'bootstrap_dex': json.loads((ROOT / 'artifacts/BOOTSTRAP_DEX.json').read_text(encoding='utf-8')),
    'retained_payload_entries': len(before),
    'all_payload_entries_except_owned_classes5_and_signatures_unchanged': True,
    'release_ready': False,
    'scope': 'Byte-identical recovered client DEX/resources/assets/native libraries; rebuilt owned Java adapters only. Device acceptance is separate.'}
(ROOT / 'artifacts/BOOTSTRAP_REBUILD.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
