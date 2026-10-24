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
        if name == 'DxDJysLV5r':
            detail_call = ('    invoke-interface {p1, v8, p0}, Lcom/grow/fotoaikeyboard/o00ooO0o/o00O0OO0;'
                '->OooOOO0(Ljava/util/Map;Lcom/grow/fotoaikeyboard/oO0O0O0o/DxDJysLV5r;)Ljava/lang/Object;')
            if updated.count(detail_call) != 1:
                raise ValueError('Expected one original theme details request')
            updated = updated.replace(detail_call,
                '    invoke-static {v4, v8}, Lcom/lumakeys/bootstrap/BootstrapProvider;'
                '->themeDetails(Landroid/content/Context;Ljava/util/Map;)Ljava/lang/Object;')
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
    wrappers = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/*/o0000oo.smali')
                if 'Lcom/grow/fotoaikeyboard/OooOoOO/o0000oo;' in p.read_text(encoding='utf-8').splitlines()[0]]
    if len(wrappers) != 1:
        raise ValueError('Expected one recovered view-model request scheduler')
    file = wrappers[0]
    original = file.read_text(encoding='utf-8')
    gate = '    invoke-static {v0}, Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;->OooOO0O(Landroid/content/Context;)Z'
    if original.count(gate) != 1 or ':cond_4e\n' not in original:
        raise ValueError('Unexpected request scheduler shape')
    routing = '''    iget-object v4, v6, Lcom/grow/fotoaikeyboard/OooOoOO/o0000oo;->OooOo0:Ljava/lang/Object;
    iget-object v5, v6, Lcom/grow/fotoaikeyboard/OooOoOO/o0000oo;->OooOo0O:Ljava/lang/Object;
    invoke-static {v4, v5}, Lcom/lumakeys/bootstrap/BootstrapProvider;->useBundledOperation(Ljava/lang/Object;Ljava/lang/Object;)Z
    move-result v4
    if-eqz v4, :luma_original_request
    const-string v0, ""
    goto :cond_4e
    :luma_original_request
'''
    updated = original.replace(gate, routing + gate)
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Schedule only seven bundled DIY readers and the local theme-detail lookup without a remote token'})
    receipt = {'scope': 'Bundled DIY catalogs and real source theme metadata; public content downloads use their source pipeline',
               'changes': changes, 'hash_scope': 'UTF-8 source text with LF newlines',
               'unchanged': ['Saved user themes', 'Premium flags', 'Purchases', 'Remote download requirements'],
               'runtime_verified': False}
    (project / 'OFFLINE_DIY.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
