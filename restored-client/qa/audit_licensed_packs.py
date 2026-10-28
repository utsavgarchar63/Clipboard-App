"""Read-only integrity audit of the owner's 20 licensed public theme packages."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path, PurePosixPath
import argparse
import datetime
import hashlib
import io
import json
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from PIL import Image

parser = argparse.ArgumentParser()
parser.add_argument('--reference-root', type=Path, required=True)
args = parser.parse_args()
root = Path(__file__).resolve().parents[2]
source = args.reference_root / 'apktool/base'
themes = json.loads((source / 'assets/themes_static.json').read_text(encoding='utf-8'))['data']
licensed = [item for item in themes if item.get('isPremium')]
assert len(licensed) == 20
strings = ET.parse(source / 'res/values/strings.xml').getroot()
encoded = next(item.text for item in strings if item.get('name') == 'zip_data')
assert encoded.startswith('gVaa3oPu') and (len(encoded) - 8) % 7 == 0
password = ''.join(chr(int(encoded[i:i + 7], 2)) for i in range(8, len(encoded), 7)).encode()


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def audit(item):
    result = {'id': item['_id'], 'name': item['name'], 'url': item['themeZip']}
    try:
        url = urllib.parse.urlsplit(item['themeZip'])
        if url.scheme != 'https' or url.hostname != 's3.growsolutions.tech' or url.query:
            raise ValueError('Unexpected package host')
        with urllib.request.build_opener(NoRedirect).open(item['themeZip'], timeout=30) as response:
            data = response.read(12 * 1024 * 1024 + 1)
        if len(data) > 12 * 1024 * 1024:
            raise ValueError('Unexpected package size')
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            files = [entry for entry in archive.infolist() if not entry.is_dir()]
            if sum(entry.file_size for entry in files) > 48 * 1024 * 1024:
                raise ValueError('Unexpected expanded package size')
            archive.setpassword(password)
            contents = {}
            for entry in files:
                path = PurePosixPath(entry.filename)
                if path.is_absolute() or '..' in path.parts or '\\' in entry.filename:
                    raise ValueError('Unsafe archive path')
                contents[entry.filename] = archive.read(entry)  # validates every entry's CRC
            model_path = min((name for name in contents if name.endswith('/data.json')), key=lambda name: len(PurePosixPath(name).parts))
            prefix = model_path.removesuffix('data.json')
            model = json.loads(contents[model_path])
            for section in ['theme_name', 'keyboard_key_data', 'keyboar_background_data', 'keyboard_topbar_data']:
                if not model.get(section):
                    raise ValueError('Missing theme model section')
            dimensions = {}
            for mode in ['drawable', 'drawable-land']:
                with Image.open(io.BytesIO(contents[prefix + 'key/' + mode + '/normal_key.png'])) as image:
                    image.load()
                    if image.width < 1 or image.height < 1:
                        raise ValueError('Empty key bitmap')
                    dimensions[mode] = [image.width, image.height]
        result.update(passed=True, bytes=len(data), sha256=hashlib.sha256(data).hexdigest(),
                      files=len(files), all_entry_crcs_verified=True, theme_name=model['theme_name'],
                      normal_key_dimensions=dimensions)
    except Exception as error:
        result.update(passed=False, error=type(error).__name__)
    return result


with ThreadPoolExecutor(max_workers=4) as pool:
    results = list(pool.map(audit, licensed))
report = {'checked_utc': datetime.datetime.now(datetime.timezone.utc).isoformat(),
          'scope': 'Authorized public package integrity, theme model and portrait/landscape key decoding. '
                   'Not a runtime Apply test, content licence audit or full visual parity certification.',
          'checked': len(results), 'passed': sum(item['passed'] for item in results), 'results': results}
output = root / 'reference/LICENSED_PACK_AUDIT.json'
output.write_text(json.dumps(report, indent=2), encoding='utf-8')
print(json.dumps({key: value for key, value in report.items() if key != 'results'}, indent=2))
if report['passed'] != report['checked']:
    raise SystemExit(1)
