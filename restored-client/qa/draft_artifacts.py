"""Keep QA files in an unpublished draft when Actions artifact storage is full.

Only this run's named QA draft is created/read. No release is published, updated
to public, or deleted, and existing evidence is never removed.
"""
from pathlib import Path
import argparse
import hashlib
import io
import json
import os
import re
import urllib.error
import urllib.parse
import urllib.request
import zipfile

NAMES = {'Luma-restored-build', 'Luma-source-faithful-offline-client',
         'Luma-play-native', 'Luma-play-apk', 'Luma-play-bundle', 'Luma-play-device'}
BUILD_FILES = {'LumaKeyboard-restored-offline-debug.apk', 'RESTORATION.json', 'TEMPLATE.json',
    'PREVIEW_CACHE.json', 'OFFLINE_CATALOGS.json', 'APK_STRUCTURE.json', 'BOOTSTRAP.json',
    'BOOTSTRAP_DEX.json', 'OFFLINE_TRANSPORT.json', 'NATIVE_SUPPORT.json', 'OFFLINE_DIY.json',
    'OFFLINE_STORE.json', 'OFFLINE_THEME_DETAILS.json', 'STICKER_CACHE.json', 'KEYBOARD_FEATURES.json',
    'CLIPBOARD_FEATURES.json', 'OFFLINE_SEARCH.json', 'BRANDING.json', 'FONT_SUPPORT.json',
    'EMOJI_FALLBACK.json', 'IME_LIFECYCLE.json', 'BOOTSTRAP_REBUILD.json', 'LICENSED_FREE_THEMES.json', 'OWNED_THEMES.json', 'SERVICES.json'}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


class DraftArtifacts:
    def __init__(self, repository, token):
        if not re.fullmatch(r'[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+', repository):
            raise ValueError('Expected a GitHub repository')
        self.repository = repository
        self.base = 'https://api.github.com/repos/' + repository
        self.headers = {'Authorization': 'Bearer ' + token, 'Accept': 'application/vnd.github+json',
                        'User-Agent': 'Luma-QA', 'X-GitHub-Api-Version': '2026-03-10'}

    def api(self, path, value=None):
        headers = dict(self.headers, **{'Content-Type': 'application/json'}) if value is not None else self.headers
        request = urllib.request.Request(self.base + path, headers=headers,
            data=json.dumps(value).encode() if value is not None else None)
        with urllib.request.urlopen(request, timeout=30) as response:
            return json.load(response)

    def find(self, run_id):
        if not str(run_id).isdigit() or int(run_id) < 1:
            raise ValueError('Expected a positive run ID')
        tag = 'luma-qa-' + str(run_id)
        for page in range(1, 4):
            releases = self.api('/releases?per_page=100&page=' + str(page))
            for release in releases:
                if release['tag_name'] == tag:
                    if not release['draft'] or release.get('published_at'):
                        raise ValueError('QA artifacts must remain unpublished')
                    return release
            if len(releases) < 100:
                break
        return None

    def save(self, run_id, commit, name, folder):
        if name not in NAMES or not re.fullmatch('[a-f0-9]{40}', commit):
            raise ValueError('Expected named QA files and an exact source commit')
        release = self.find(run_id)
        if release is None:
            release = self.api('/releases', {'tag_name': 'luma-qa-' + str(run_id),
                'target_commitish': commit, 'name': 'Unpublished QA artifacts — run ' + str(run_id),
                'draft': True, 'prerelease': True,
                'body': 'Private draft for candidate/evidence transfer after Actions storage quota was reached. '
                        'This is not a published app release or a Play upload. '
                        'Run: https://github.com/' + self.repository + '/actions/runs/' + str(run_id)})
        asset_name = name + '.zip'
        if any(asset['name'] == asset_name for asset in release.get('assets', [])):
            raise ValueError('Preserve the existing QA asset; choose a new run')
        buffer = io.BytesIO()
        folder = folder.resolve()
        files = sorted(folder.rglob('*')) if name != 'Luma-restored-build' else [folder / path for path in sorted(BUILD_FILES)]
        with zipfile.ZipFile(buffer, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=1) as archive:
            for path in files:
                if not path.is_file():
                    continue
                if path.is_symlink() or not path.resolve().is_relative_to(folder):
                    raise ValueError('QA files must stay in the artifacts directory')
                suffixes={'.apk', '.json', '.txt', '.xml', '.png', '.csv'}
                if name=='Luma-play-native':suffixes={'.so','.json','.txt'}
                if name=='Luma-play-bundle':suffixes={'.aab','.json','.txt'}
                if name != 'Luma-restored-build' and path.suffix.lower() not in suffixes:
                    continue
                archive.write(path, path.relative_to(folder).as_posix())
        data = buffer.getvalue()
        if not 0 < len(data) < 300 * 1024 * 1024:
            raise ValueError('Unexpected QA archive size')
        url = ('https://uploads.github.com/repos/' + self.repository + '/releases/' + str(release['id'])
               + '/assets?name=' + urllib.parse.quote(asset_name))
        request = urllib.request.Request(url, data=data,
            headers=dict(self.headers, **{'Content-Type': 'application/zip'}), method='POST')
        with urllib.request.urlopen(request, timeout=180) as response:
            asset = json.load(response)
        digest = 'sha256:' + hashlib.sha256(data).hexdigest()
        if asset['size'] != len(data) or (asset.get('digest') and asset['digest'] != digest):
            raise ValueError('Uploaded QA asset does not match the local ZIP')
        print(json.dumps({'draft': True, 'published': False, 'run_id': run_id,
            'asset_id': asset['id'], 'name': asset_name, 'bytes': len(data), 'digest': digest}, indent=2))

    def download(self, run_id, name):
        if name not in NAMES:
            raise ValueError('Expected a named QA artifact')
        release = self.find(run_id)
        if release is None:
            raise ValueError('No unpublished QA draft for this run')
        asset = next(asset for asset in release['assets'] if asset['name'] == name + '.zip')
        if asset['size'] > 300 * 1024 * 1024:
            raise ValueError('Unexpected QA asset size')
        request = urllib.request.Request(self.base + '/releases/assets/' + str(asset['id']),
            headers=dict(self.headers, Accept='application/octet-stream'))
        try:
            response = urllib.request.build_opener(NoRedirect).open(request, timeout=30)
        except urllib.error.HTTPError as error:
            if error.code != 302:
                raise
            # Repository credentials never follow the signed storage redirect.
            response = urllib.request.urlopen(error.headers['Location'], timeout=90)
        with response:
            data = response.read(300 * 1024 * 1024 + 1)
        if len(data) != asset['size'] or (asset.get('digest') and asset['digest'] != 'sha256:' + hashlib.sha256(data).hexdigest()):
            raise ValueError('Downloaded QA asset hash/size mismatch')
        return data


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--artifact-name', choices=sorted(NAMES), required=True)
    parser.add_argument('--folder', type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    folder=(args.folder or root/'artifacts').resolve()
    if not folder.is_relative_to((root/'artifacts').resolve()):
        raise ValueError('QA folder must stay under artifacts')
    DraftArtifacts(os.environ['GITHUB_REPOSITORY'], os.environ['GH_TOKEN']).save(
        os.environ['GITHUB_RUN_ID'], os.environ['GITHUB_SHA'], args.artifact_name, folder)
