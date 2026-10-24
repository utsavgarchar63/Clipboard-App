"""Keep real bundled DIY results from being overwritten by offline refresh errors."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    changes = []
    for name, expected in [('SJowARcXwM', 1), ('DxDJysLV5r', 3), ('R7N8DF4OVS', 3)]:
        file = project / 'smali_classes3/com/grow/fotoaikeyboard/o' / (name + '.smali')
        original = file.read_text(encoding='utf-8')
        marker = '    invoke-static {}, Ljava/lang/System;->nanoTime()J'
        offsets = []
        for match in re.finditer(re.escape(marker), original):
            before = original[:match.start()]
            constructor = before.rfind('Lcom/grow/fotoaikeyboard/o/cWbN6pumKk;-><init>')
            if constructor < 0 or match.start() - constructor > 1200:
                continue
            setup = before[max(0, constructor - 500):constructor]
            if not re.search(r'const/16 [vp]\d+, 0x1[0-57]\b', setup):
                continue
            if '->OooOOOO(' not in before[constructor:]:
                continue
            offsets.append(match.start())
        if len(offsets) != expected:
            raise ValueError(f'Expected {expected} DIY cached dispatches in {name}, found {len(offsets)}')
        updated = original
        for offset in reversed(offsets):
            updated = updated[:offset] + (
                '    sget-object p1, Lcom/grow/fotoaikeyboard/oO0O0/oo000o;->HISPj7KHQ7:'
                'Lcom/grow/fotoaikeyboard/oO0O0/oo000o;\n\n'
                '    return-object p1\n\n') + updated[offset:]
        file.write_text(updated, encoding='utf-8')
        changes.append({'path': file.relative_to(project).as_posix(),
                        'before': hashlib.sha256(original.encode()).hexdigest(),
                        'after': hashlib.sha256(updated.encode()).hexdigest(),
                        'cached_loaders_retained': expected})
    # The original background adapter independently rejects local preview images
    # while offline. Only its rendering gate changes; download and pricing paths
    # keep their original behavior.
    matches = list(project.glob('smali*/com/grow/fotoaikeyboard/*/o0OOO0.smali'))
    file = next(p for p in matches if 'Lcom/grow/fotoaikeyboard/o0oOOoo/o0OOO0;' in p.read_text(encoding='utf-8').splitlines()[0])
    original = file.read_text(encoding='utf-8')
    pattern = (r'    invoke-static \{[vp]\d+\}, Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;'
               r'->OooOO0O\(Landroid/content/Context;\)Z\n'
               r'(?:\s*\.line \d+\n|\s*\n)*    move-result ([vp]\d+)')
    updated, count = re.subn(pattern, r'    const/4 \1, 0x1', original)
    if count != 1:
        raise ValueError('Expected one background adapter preview gate')
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Render bundled background previews through the guarded local image loader'})
    receipt = {'scope': 'Seven existing bundled DIY catalog readers; suppress their remote refresh only',
               'changes': changes, 'hash_scope': 'UTF-8 source text with LF newlines',
               'unchanged': ['Saved user themes', 'Premium flags', 'Purchases', 'Remote download requirements'],
               'runtime_verified': False}
    (project / 'OFFLINE_DIY.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
