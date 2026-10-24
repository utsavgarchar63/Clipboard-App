"""Sign a reviewed client APK with the persistent local key, without exposing passwords."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import subprocess
import re
import zipfile
import tempfile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--apk', type=Path, required=True)
parser.add_argument('--output', type=Path, default=ROOT / 'artifacts/LumaKeyboard-preview.apk')
parser.add_argument('--run-url', required=True)
args = parser.parse_args()
source = args.apk.resolve()
target = args.output.resolve()
if target.exists():
    raise SystemExit('Preview output exists; choose a versioned filename to retain prior builds')
delivery = (Path(tempfile.gettempdir()) / 'luma-delivery-artifacts').resolve()
if not any(target.is_relative_to(folder) for folder in [(ROOT / 'artifacts').resolve(), delivery]):
    raise SystemExit('Delivery APK must stay under artifacts or the isolated luma-delivery-artifacts temp directory')
target.parent.mkdir(parents=True, exist_ok=True)
credentials = json.loads((ROOT / '.signing/credentials.json').read_text(encoding='utf-8'))
sdk = Path(os.environ['ANDROID_HOME'])
signer = sdk / 'build-tools/35.0.0' / ('apksigner.bat' if os.name == 'nt' else 'apksigner')
environment = dict(os.environ, LUMA_STORE_PASSWORD=credentials['store_password'],
                   LUMA_KEY_PASSWORD=credentials['key_password'])


def run(command):
    result = subprocess.run(list(map(str, command)), env=environment,
                            capture_output=True, text=True, timeout=90)
    if result.returncode:
        print(result.stdout, result.stderr)
        result.check_returncode()


run([signer, 'sign', '--ks', credentials['store_file'], '--ks-key-alias', credentials['alias'],
     '--ks-pass', 'env:LUMA_STORE_PASSWORD', '--key-pass', 'env:LUMA_KEY_PASSWORD',
     '--out', target, source])
run([signer, 'verify', '--verbose', target])
def payload(path):
    with zipfile.ZipFile(path) as archive:
        return {item.filename: hashlib.sha256(archive.read(item)).hexdigest()
                for item in archive.infolist() if not item.is_dir()
                and not re.fullmatch(r'META-INF/[^/]+\.(?:SF|RSA|DSA|EC|MF)', item.filename, re.I)}
if payload(source) != payload(target):
    raise ValueError('Signing changed an application payload entry; delivery must be inspected')
receipt = {'file': target.name, 'bytes': target.stat().st_size,
           'sha256': hashlib.sha256(target.read_bytes()).hexdigest(),
           'ci_apk_sha256': hashlib.sha256(source.read_bytes()).hexdigest(),
           'evidence_run': args.run_url, 'change_after_ci': 'Signing certificate only',
           'signing': 'Persistent local upload key; passwords retained only in ignored local storage',
           'signature_verified': True, 'all_application_payload_hashes_unchanged': True,
           'release_ready': False,
           'scope': 'Bundled catalogs and public asset downloads; owned providers, physical ARM64/16 KB runtime and full parity remain unverified'}
(target.with_suffix('.json')).write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
