"""Check startup-critical Android resource references in the actual rebuilt APK."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import subprocess

ROOT = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser()
parser.add_argument('--apk', type=Path, required=True)
parser.add_argument('--aapt', type=Path, required=True)
args = parser.parse_args()
result = subprocess.run([str(args.aapt), 'dump', 'xmltree', str(args.apk), 'AndroidManifest.xml'],
                        check=True, capture_output=True, text=True, timeout=30)
lines = result.stdout.splitlines()
start = next(index for index, line in enumerate(lines) if re.match(r'\s+E: application\b', line))
indent = len(lines[start]) - len(lines[start].lstrip())
attributes = []
for line in lines[start + 1:]:
    if line.strip() and (len(line) - len(line.lstrip()) <= indent or line.lstrip().startswith('E:')):
        break
    attributes.append(line)
attributes = '\n'.join(attributes)
references = {}
for name in ['label', 'icon', 'networkSecurityConfig']:
    match = re.search(r'A: android:' + name + r'\([^)]*\)=@(0x[0-9a-fA-F]+)', attributes)
    if not match or int(match[1], 16) == 0:
        raise SystemExit(f'Application {name} must be a nonzero resource reference; the keyboard relies on labelRes')
    references[name] = match[1]
if 'android.permission.INTERNET' not in result.stdout:
    raise SystemExit('Public theme/DIY package downloads need Internet permission')
receipt = {'apk_sha256': hashlib.sha256(args.apk.read_bytes()).hexdigest(),
           'application_resource_references': references, 'network_permission': True,
           'network_policy': 'Public S3 assets allowed; other OkHttp hosts rejected; platform TLS trust scoped by networkSecurityConfig',
           'checks': 'Nonzero label/icon resource references in compiled manifest; not runtime acceptance'}
out = ROOT / 'artifacts/APK_STRUCTURE.json'
out.parent.mkdir(exist_ok=True)
out.write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
