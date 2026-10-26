"""Recover real free-pack preview images for the original Sticker details UI."""
from pathlib import Path, PurePosixPath
from concurrent.futures import ThreadPoolExecutor
import argparse
import copy
import hashlib
import io
import json
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--project', type=Path, required=True)
args = parser.parse_args()
project = args.project.resolve()
if not project.is_relative_to((ROOT / '.restored-work').resolve()):
    raise SystemExit('Only a generated client project may be changed')
assets = project / 'assets'
catalog = json.loads((assets / 'sticker_static.json').read_text(encoding='utf-8'))
encoded = next(x.text for x in ET.parse(project / 'res/values/strings.xml').getroot()
               if x.get('name') == 'zip_data')
if not encoded.startswith('gVaa3oPu') or (len(encoded) - 8) % 7:
    raise ValueError('Unexpected reference archive encoding')
password = ''.join(chr(int(encoded[i:i + 7], 2)) for i in range(8, len(encoded), 7)).encode()

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def recover(item):
    model = copy.deepcopy(item)
    model['tags'] = [{'_id': tag, 'name': ''} for tag in item.get('tags', [])]
    model['userDownload'] = int(item.get('userDownload', '0'))
    model['previews'] = []
    if item.get('isPremium'):
        return model, {'id': item['_id'], 'paid_archive_not_fetched': True}, []
    url = item['stickerZip']
    uri = urllib.parse.urlsplit(url)
    if uri.scheme != 'https' or uri.hostname != 's3.growsolutions.tech' or uri.query:
        raise ValueError('Unexpected public Sticker asset host')
    request = urllib.request.Request(urllib.parse.quote(url, safe=':/%'),
                                    headers={'User-Agent': 'Luma-Authorized-Asset-Review'})
    with urllib.request.build_opener(NoRedirect).open(request, timeout=30) as response:
        data = response.read(12 * 1024 * 1024 + 1)
    if len(data) > 12 * 1024 * 1024:
        raise ValueError('Sticker archive exceeds bounded preview recovery')
    recovered = []
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        entries = [x for x in archive.infolist() if not x.is_dir()]
        if len(entries) > 100 or sum(x.file_size for x in entries) > 16 * 1024 * 1024:
            raise ValueError('Unexpected Sticker archive dimensions')
        for entry in sorted(entries, key=lambda x: (not PurePosixPath(x.filename).stem.isdigit(),
                             int(PurePosixPath(x.filename).stem) if PurePosixPath(x.filename).stem.isdigit() else x.filename)):
            path = PurePosixPath(entry.filename)
            if path.is_absolute() or '..' in path.parts or entry.file_size > 2 * 1024 * 1024:
                raise ValueError('Unsafe Sticker entry')
            if path.suffix.lower() not in ['.png', '.jpg', '.jpeg', '.webp']:
                continue
            image = archive.read(entry, pwd=password)
            if not (image.startswith(b'\x89PNG') or image.startswith(b'\xff\xd8\xff')
                    or (image.startswith(b'RIFF') and image[8:12] == b'WEBP')):
                raise ValueError('Invalid recovered Sticker image')
            name = hashlib.sha256((url + '#' + entry.filename).encode()).hexdigest() + path.suffix.lower()
            model['previews'].append({'_id': entry.filename, 'name': path.stem,
                                      'url': 'file:///android_asset/offline_previews/' + name, 'tags': ''})
            recovered.append((name, image))
    if not model['previews']:
        raise ValueError('Sticker archive has no usable preview images')
    # The public ZIP can contain a newer pack than the bundled count. Record
    # both; the details UI must use the real number of recovered image files.
    model['stickerCount'] = len(model['previews'])
    return model, {'id': item['_id'], 'archive_sha256': hashlib.sha256(data).hexdigest(),
                   'source': url, 'catalog_sticker_count': item['stickerCount'],
                   'actual_preview_files': len(recovered)}, recovered

details = {}; receipts = []; total = 0
folder = assets / 'offline_previews'; folder.mkdir(exist_ok=True)
with ThreadPoolExecutor(max_workers=3) as pool:
    for model, receipt, files in pool.map(recover, catalog['data']):
        for name, data in files:
            total += len(data)
            if total > 48 * 1024 * 1024:
                raise ValueError('Sticker preview cache exceeds its total bound')
            (folder / name).write_bytes(data)
        details[model['_id']] = model
        receipts.append(receipt)
(assets / 'luma_sticker_details.json').write_text(json.dumps(details, ensure_ascii=False), encoding='utf-8')
receipt = {'packs': len(details), 'preview_files': sum(x.get('actual_preview_files', 0) for x in receipts),
           'preview_bytes': total, 'sources': receipts,
           'scope': 'Actual free-pack image files; source premium flags and original Add/download pipeline retained'}
(project / 'STICKER_CACHE.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps({key: value for key, value in receipt.items() if key != 'sources'}, indent=2))
