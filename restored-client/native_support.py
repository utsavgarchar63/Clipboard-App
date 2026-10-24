"""Verify and install the signed reference version's unmodified ARM64 libraries."""
from pathlib import Path
import hashlib
import json
import shutil
import struct

ROOT = Path(__file__).resolve().parent


def prepare(project: Path) -> dict:
    folder = ROOT / 'native'
    receipt = json.loads((folder / 'provenance.json').read_text(encoding='utf-8'))
    expected = {Path(item['path']).name for item in receipt['native_libraries']}
    supplied = {file.name for file in (project / 'lib/armeabi-v7a').glob('*.so')}
    if expected != supplied:
        raise ValueError('ARM64 counterparts must cover exactly the supplied ARMv7 native libraries')
    for item in receipt['native_libraries']:
        name = Path(item['path']).name
        source = folder / 'arm64-v8a' / name
        data = source.read_bytes()
        if len(data) != item['bytes'] or hashlib.sha256(data).hexdigest() != item['sha256']:
            raise ValueError('Native counterpart checksum mismatch: ' + name)
        if data[:6] != b'\x7fELF\x02\x01' or struct.unpack_from('<H', data, 18)[0] != 183:
            raise ValueError('Expected little-endian AArch64 ELF64: ' + name)
        offset = struct.unpack_from('<Q', data, 32)[0]
        size, count = struct.unpack_from('<HH', data, 54)
        loads = 0
        for index in range(count):
            header = offset + index * size
            if struct.unpack_from('<I', data, header)[0] != 1:
                continue
            loads += 1
            file_offset, address = struct.unpack_from('<QQ', data, header + 8)
            alignment = struct.unpack_from('<Q', data, header + 48)[0]
            if alignment < 16384 or file_offset % 16384 != address % 16384:
                raise ValueError('ELF load segment is not statically 16 KB compatible: ' + name)
        if not loads:
            raise ValueError('Native ELF has no loadable segments: ' + name)
        target = project / 'lib/arm64-v8a' / name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
    (project / 'NATIVE_SUPPORT.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
