"""Recover free bundled DIY defaults with the app's own bundled archive password."""
from pathlib import Path, PurePosixPath
import hashlib
import json
import xml.etree.ElementTree as ET
import zipfile


def prepare(project: Path) -> dict:
    strings = ET.parse(project / 'res/values/strings.xml').getroot()
    encoded = next(item.text for item in strings if item.get('name') == 'zip_data')
    if not encoded.startswith('gVaa3oPu') or (len(encoded) - 8) % 7:
        raise ValueError('Unexpected bundled ZIP string encoding')
    password = ''.join(chr(int(encoded[index:index + 7], 2)) for index in range(8, len(encoded), 7)).encode()
    out = project / 'assets/luma_bootstrap'
    out.mkdir(exist_ok=True)
    files = []
    archives = []
    for pack in ['default_key', 'diy_default', 'diy_love']:
        source = project / 'assets/DefaultDIY' / (pack + '.zip')
        with zipfile.ZipFile(source) as archive:
            count = 0
            for item in archive.infolist():
                name = PurePosixPath(item.filename)
                if name.is_absolute() or '..' in name.parts or not name.parts or name.parts[0] != pack:
                    raise ValueError('Unsafe DIY archive entry')
                if item.is_dir():
                    continue
                if item.file_size > 4 * 1024 * 1024:
                    raise ValueError('Unexpected bundled DIY file size')
                data = archive.read(item, pwd=password)
                target = out / name.as_posix()
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(data)
                files.append({'path': name.as_posix(), 'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest()})
                count += 1
        archives.append({'pack': pack, 'source_sha256': hashlib.sha256(source.read_bytes()).hexdigest(), 'files': count})
    manifest = {'files': files}
    (out / 'manifest.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
    receipt = {'source': 'Three free default DIY packs bundled in the supplied app', 'archives': archives,
               'files': len(files), 'bytes': sum(item['bytes'] for item in files),
               'destination': 'Private files/DIY/DefaultData; immutable bundled defaults only',
               'user_saved_themes_modified': False, 'paid_entitlements_modified': False}
    (project / 'BOOTSTRAP.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
