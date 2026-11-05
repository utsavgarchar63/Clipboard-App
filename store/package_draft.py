"""Package reviewed listing files; never include app configuration or private keys."""
from pathlib import Path
import argparse
import hashlib
import json
import zipfile

ROOT = Path(__file__).resolve().parents[1]
store = ROOT / 'store'
parser = argparse.ArgumentParser()
parser.add_argument('--output', type=Path, default=ROOT / 'artifacts/LumaKeyboard-store-DRAFT.zip')
args = parser.parse_args()
target = args.output.resolve()
if not target.is_relative_to((ROOT / 'artifacts').resolve()) or target.suffix != '.zip':
    raise SystemExit('The draft ZIP must stay inside artifacts')
if target.exists():
    raise SystemExit('Choose a new versioned draft ZIP to preserve previous deliveries')
validation = json.loads((store / 'validation.json').read_text(encoding='utf-8'))
provenance = json.loads((store / 'screenshots/provenance.json').read_text(encoding='utf-8'))
if not validation['asset_checks_passed'] or validation['phone_screenshots'] != 8:
    raise SystemExit('Validate all eight reviewed screenshots and artwork before packaging')
files = [store / name for name in ['STORE_KIT.md', 'ASO_RESEARCH.md', 'RELEASE_STATUS.json',
                                  'validation.json', 'screenshots/provenance.json']]
files += [store / 'listing/en-US' / (name + '.txt')
          for name in ['title', 'short-description', 'full-description']]
for item in validation['assets'] + provenance['exports']:
    path = (ROOT / item['file']).resolve()
    if not path.is_relative_to(store.resolve()) or hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
        raise ValueError('Reviewed asset changed: ' + item['file'])
    files.append(path)
with zipfile.ZipFile(target, 'w', compression=zipfile.ZIP_DEFLATED) as archive:
    for path in files:
        archive.write(path, path.relative_to(store).as_posix())
    for name in ['DATA_AND_PLAY_READINESS.md', 'DATA_SETUP_HI.md', 'DATA_INVENTORY.json', 'MANIFEST_REVIEW.json', 'ASSET_AVAILABILITY.json', 'LICENSED_THEME_AVAILABILITY.json', 'LICENSED_PACK_AUDIT.json', 'AI_GENERATE_STATUS.md', 'AI_BACKEND_TESTS.json']:
        archive.write(ROOT / 'reference' / name, 'readiness/' + name)
    ai_guide=(ROOT/'services/ai/README.md').read_text(encoding='utf8')
    archive.writestr('services/ai/README.md', ai_guide.replace('../../reference/AI_GENERATE_STATUS.md',
        '../../readiness/AI_GENERATE_STATUS.md'))
report = {'file': target.name, 'bytes': target.stat().st_size,
          'sha256': hashlib.sha256(target.read_bytes()).hexdigest(),
          'files': len(files) + 10, 'screenshots': 8, 'release_ready': False,
          'scope': 'Listing draft only; APK, AAB, credentials and private keys excluded'}
(ROOT / 'artifacts/store-kit-summary.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
print(json.dumps(report, indent=2))
