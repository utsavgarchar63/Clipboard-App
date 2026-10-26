"""Use the recovered Sticker catalog without a failing remote refresh race."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    changes = []
    pattern = (r'    invoke-static \{[vp]\d+\}, Lcom/facebook/appevents/OyIbF7L6XB;'
               r'->OooOOo\(Landroid/content/Context;\)Z\n'
               r'(?:\s*\.line \d+\n|\s*\n)*    move-result ([vp]\d+)')
    candidates = []
    for folder in project.glob('smali*'):
        for file in (folder / 'com/grow/fotoaikeyboard').glob('*/' + '*.smali'):
            # Only this small package participates in the source Sticker tab.
            if not file.parent.name.lower().startswith('o0ooooo0'):
                continue
            header = file.read_text(encoding='utf-8').splitlines()[0]
            if 'Lcom/grow/fotoaikeyboard/o0oooOo0/' in header:
                candidates.append(file)
    if not candidates:
        raise ValueError('Could not locate the recovered Sticker UI package')
    fragment_found = False
    for file in candidates:
        original = file.read_text(encoding='utf-8')
        updated, count = re.subn(pattern, r'    const/4 \1, 0x1', original)
        if 'Lcom/grow/fotoaikeyboard/o0oooOo0/o0oOOo;' in original.splitlines()[0]:
            fragment_found = True
            method_pattern = r'(^\.method [^\n]* DxDJysLV5r\(\)V\n)(.*?)(^\.end method)'
            def local_only(match):
                body = match[2]
                request = (r'^    invoke-virtual \{[^}]+\}, Lcom/grow/fotoaikeyboard/o00ooO00/oo000o;'
                           r'->HISPj7KHQ7\(Landroid/content/Context;Lcom/grow/fotoaikeyboard/oO0O0oO0/BsUTWEAMAI;\)V$')
                body, removed = re.subn(request, '    nop', body, flags=re.M)
                if removed != 1:
                    raise ValueError('Expected exactly one Sticker remote refresh after its bundled reader')
                return match[1] + body + match[3]
            updated, methods = re.subn(method_pattern, local_only, updated, flags=re.M | re.S)
            if methods != 1 or count != 3:
                raise ValueError(f'Unexpected Sticker fragment: {methods} loader methods / {count} gates')
        if updated != original:
            file.write_text(updated, encoding='utf-8')
            changes.append({'path': file.relative_to(project).as_posix(),
                            'before': hashlib.sha256(original.encode()).hexdigest(),
                            'after': hashlib.sha256(updated.encode()).hexdigest(),
                            'bundled_render_gates': count})
    if not fragment_found:
        raise ValueError('Recovered Sticker fragment was not patched')
    detail_files = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/*/oO00o00.smali')
                    if 'Lcom/grow/fotoaikeyboard/o0oooOo/oO00o00;' in p.read_text(encoding='utf-8').splitlines()[0]]
    if len(detail_files) != 1:
        raise ValueError('Expected one original Sticker detail operation')
    file = detail_files[0]
    original = file.read_text(encoding='utf-8')
    call = ('    invoke-interface {p1, v1, p0}, Lcom/grow/fotoaikeyboard/o00ooO0o/o00O0OO0;'
            '->OooOo0o(Ljava/util/HashMap;Lcom/grow/fotoaikeyboard/oO0O0O0o/DxDJysLV5r;)Ljava/lang/Object;')
    if original.count(call) != 1:
        raise ValueError('Expected one original Sticker detail API invocation')
    updated = original.replace(call, '    invoke-static {v4, v1}, Lcom/lumakeys/bootstrap/BootstrapProvider;'
                               '->stickerDetails(Landroid/content/Context;Ljava/util/Map;)Ljava/lang/Object;')
    recommendation = ('    invoke-virtual {v3, v4, v2}, Lcom/grow/fotoaikeyboard/o00ooO00/oo000o;'
                      '->HISPj7KHQ7(Landroid/content/Context;Lcom/grow/fotoaikeyboard/oO0O0oO0/BsUTWEAMAI;)V')
    if updated.count(recommendation) != 1:
        raise ValueError('Expected one private Sticker recommendation refresh')
    updated = updated.replace(recommendation, '    nop')
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Exact bundled pack metadata/images; no failed private recommendation overwrite'})
    receipt = {'scope': 'Original Sticker snapshot reader and render callbacks; no remote refresh overwrite',
               'changes': changes, 'runtime_verified': False,
               'unchanged': ['Premium flags', 'Saved/downloaded packs', 'Sticker package download code']}
    (project / 'OFFLINE_STORE.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
