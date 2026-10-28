"""Reuse byte-verified artwork from an earlier owned CI APK without changing catalogs."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import zipfile

parser = argparse.ArgumentParser()
parser.add_argument('--project', type=Path, required=True)
parser.add_argument('--apk', type=Path, required=True)
parser.add_argument('--receipt', type=Path, required=True)
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
project = args.project.resolve()
assert project.is_relative_to((root / '.restored-work').resolve())
items = json.loads(args.receipt.read_text())['assets']
out = project / 'assets/offline_previews'
out.mkdir(exist_ok=True)
count = 0
with zipfile.ZipFile(args.apk) as archive:
    for item in items:
        if not item['cached']:
            continue
        name = item['file']
        assert re.fullmatch(r'[a-f0-9]{64}\.(png|jpg|jpeg|webp|gif)', name)
        data = archive.read('assets/offline_previews/' + name)
        assert len(data) == item['bytes'] and hashlib.sha256(data).hexdigest() == item['sha256']
        (out / name).write_bytes(data)
        count += 1
print('Reused', count, 'verified catalog images; generated catalog metadata is untouched.')
