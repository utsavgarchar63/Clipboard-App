"""Reuse a repository build artifact for device-only QA without decoding again."""
from pathlib import Path
import argparse
import hashlib
import io
import json
import os
import urllib.error
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser()
parser.add_argument('--run-id', type=int, required=True)
parser.add_argument('--artifact-name', choices=['Luma-source-faithful-offline-client', 'Luma-restored-build'],
                    default='Luma-source-faithful-offline-client')
parser.add_argument('--transport', choices=['actions', 'draft'], default='actions')
args = parser.parse_args()
if args.run_id <= 0:
    raise SystemExit('A positive Actions build run ID is required')
repository = os.environ['GITHUB_REPOSITORY']
headers = {'Authorization': 'Bearer ' + os.environ['GH_TOKEN'],
           'Accept': 'application/vnd.github+json', 'User-Agent': 'Luma-Client-QA'}
base = 'https://api.github.com/repos/' + repository + '/'


def get(path):
    request = urllib.request.Request(base + path, headers=headers)
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *arguments, **keywords):
        return None


run = get('actions/runs/' + str(args.run_id))
if args.transport == 'draft':
    from draft_artifacts import DraftArtifacts
    data = DraftArtifacts(repository, os.environ['GH_TOKEN']).download(args.run_id, args.artifact_name)
else:
    artifacts = get('actions/runs/' + str(args.run_id) + '/artifacts')['artifacts']
    artifact = next((item for item in artifacts if item['name'] == args.artifact_name
                     and not item['expired']), None)
    if artifact is None:
        raise SystemExit('The requested run has no retained restored client artifact')
    request = urllib.request.Request(base + 'actions/artifacts/' + str(artifact['id']) + '/zip', headers=headers)
    try:
        response = urllib.request.build_opener(NoRedirect).open(request, timeout=30)
    except urllib.error.HTTPError as error:
        if error.code != 302:
            raise
        # Never forward the repository token to the signed artifact-storage URL.
        response = urllib.request.urlopen(error.headers['Location'], timeout=90)
    with response:
        data = response.read(220 * 1024 * 1024 + 1)
if len(data) > 220 * 1024 * 1024:
    raise ValueError('Candidate artifact exceeds the expected bound')
out = ROOT / 'artifacts'
out.mkdir(exist_ok=True)
allowed = {'LumaKeyboard-restored-offline-debug.apk', 'RESTORATION.json', 'TEMPLATE.json',
           'PREVIEW_CACHE.json', 'OFFLINE_CATALOGS.json', 'APK_STRUCTURE.json', 'BOOTSTRAP.json', 'BOOTSTRAP_DEX.json', 'OFFLINE_TRANSPORT.json', 'NATIVE_SUPPORT.json', 'OFFLINE_DIY.json', 'IME_LIFECYCLE.json',
           'OFFLINE_STORE.json', 'OFFLINE_THEME_DETAILS.json', 'STICKER_CACHE.json', 'KEYBOARD_FEATURES.json', 'CLIPBOARD_FEATURES.json', 'OFFLINE_SEARCH.json', 'BRANDING.json', 'FONT_SUPPORT.json', 'EMOJI_FALLBACK.json', 'BOOTSTRAP_REBUILD.json', 'LICENSED_FREE_THEMES.json', 'OWNED_THEMES.json', 'SERVICES.json'}
with zipfile.ZipFile(io.BytesIO(data)) as archive:
    selected_bytes = 0
    for item in archive.infolist():
        if item.filename not in allowed:
            continue
        # Bundled offline artwork can make the APK larger than 180 MiB.
        # Keep metadata small and bound the complete selected payload as well.
        limit = (220 if item.filename.endswith('.apk') else 8) * 1024 * 1024
        selected_bytes += item.file_size
        if item.file_size > limit or selected_bytes > 260 * 1024 * 1024:
            raise ValueError('Candidate file exceeds the expected bound')
        (out / item.filename).write_bytes(archive.read(item))
apk = out / 'LumaKeyboard-restored-offline-debug.apk'
if not apk.exists():
    raise SystemExit('Build artifact did not contain the expected APK')
receipt = {'source_run': run['html_url'], 'source_commit': run['head_sha'],
           'source_apk_sha256': hashlib.sha256(apk.read_bytes()).hexdigest(),
           'artifact_transport': args.transport,
           'reuse_scope': 'Device-only QA; no claim that the source run passed runtime tests'}
(out / 'TEST_SOURCE.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
