"""Attach the original Composer toolbar slot and retain its supplied layout."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    files = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/*/oO00O0o.smali')
             if 'Lcom/grow/fotoaikeyboard/o0oo0Ooo/oO00O0o;' in p.read_text(encoding='utf-8').splitlines()[0]]
    if len(files) != 1:
        raise ValueError('Expected one source keyboard view controller')
    file = files[0]
    original = file.read_text(encoding='utf-8')
    pattern = (r'(^\.method [^\n]* Oooo0O0\(I\)Lcom/grow/fotoaikeyboard/keyboardBase/latin/InputView;\n)'
               r'(.*?)(^\.end method)')
    def hook(match):
        def attach(ret):
            register = ret[1]
            return ('    invoke-static/range {' + register + ' .. ' + register +
                    '}, Lcom/lumakeys/bootstrap/ReferenceAiPanel;->attach(Landroid/view/View;)V\n\n' + ret[0])
        body, returns = re.subn(r'^    return-object ([vp]\d+)$', attach, match[2], flags=re.M)
        if returns != 1:
            raise ValueError('Expected one completed keyboard input-view return')
        return match[1] + body + match[3]
    updated, methods = re.subn(pattern, hook, original, flags=re.M | re.S)
    if methods != 1:
        raise ValueError('Source keyboard inflation method changed')
    file.write_text(updated, encoding='utf-8')
    receipt = {'path': file.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'scope': 'Expose original Composer slot/layout; no AI results or provider access are simulated',
               'generation_provider_configured': False, 'runtime_verified': False}
    (project / 'KEYBOARD_FEATURES.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
