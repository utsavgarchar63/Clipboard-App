"""Build one complete theme using the recovered keyboard's actual archive schema.

Default.zip remains the bootstrap identifier expected by the source engine. The
template keeps the reference appearance and supplies all original key modes.
"""
from pathlib import Path, PurePosixPath
import argparse
import hashlib
import io
import json
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def build(source: Path, destination: Path) -> dict:
    patch = json.loads((ROOT / 'restored-client/templates/luma-classic.json').read_text())
    files = {}
    with zipfile.ZipFile(source) as archive:
        for item in archive.infolist():
            path = PurePosixPath(item.filename)
            if path.is_absolute() or '..' in path.parts or path.parts[0] != 'Default':
                raise ValueError('Unexpected reference template path')
            if not item.is_dir():
                files[path.as_posix()] = archive.read(item)
    model = json.loads(files['Default/data.json'])
    model['theme_name'] = patch['theme_name']
    for section in ['keyboard_key_data', 'keyboard_topbar_data']:
        model[section].update(patch[section])
    model['key_icon'] = [patch['key_icon_replacements'].get(x, x) for x in model['key_icon']]
    files['Default/data.json'] = (json.dumps(model, indent=2) + '\n').encode()

    # The engine resolves toolbar bitmaps from the portrait directory in landscape.
    # Landscape key backgrounds themselves must all be present, never placeholders.
    for section in ['keyboard_key_data', 'keyboar_background_data', 'keyboard_topbar_data']:
        for name, value in model[section].items():
            if not isinstance(value, str) or '.' not in value or value.startswith('#'):
                continue
            if name == 'keyboard_font_name':
                required = 'Default/' + value
            else:
                required = 'Default/key/drawable/' + value
            if required not in files:
                raise ValueError('Missing active template asset: ' + required)
    for section in ['key_icon', 'keyboard_top_icon']:
        values = model[section] if section == 'key_icon' else model[section].values()
        for value in values:
            for filename in value if isinstance(value, list) else [value]:
                if filename.strip() and not filename.startswith('#'):
                    if 'Default/key/drawable/' + filename not in files:
                        raise ValueError('Missing toolbar/key icon: ' + filename)
    for filename in ['normal_key.png', 'hover_key.png', 'space_key_normal.png',
                     'shift_key_normal.png', 'delete_key_normal.png', 'enter_key_normal.png',
                     'main_background.jpg']:
        if 'Default/key/drawable-land/' + filename not in files:
            raise ValueError('Missing landscape asset: ' + filename)
    for filename in ['Default/sound/default.ogg', 'Default/bigPreview.jpg', 'Default/smallPreview.jpg']:
        if filename not in files:
            raise ValueError('Missing template component: ' + filename)

    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for name, data in sorted(files.items()):
            item = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            item.compress_type = zipfile.ZIP_DEFLATED
            item.external_attr = 0o100644 << 16
            archive.writestr(item, data)
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_bytes(buffer.getvalue())
    receipt = {
        'name': model['theme_name'], 'bootstrap_identifier': 'Default',
        'source_sha256': hashlib.sha256(source.read_bytes()).hexdigest() if source != destination else None,
        'sha256': hashlib.sha256(buffer.getvalue()).hexdigest(), 'files': len(files),
        'portrait_and_landscape': True, 'appearance': 'Recovered default theme',
        'corrections': patch, 'runtime_verified': False,
    }
    return receipt


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(build(args.source, args.output), indent=2))
