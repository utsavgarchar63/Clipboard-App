"""Allow the original font picker in this app's ordinary typing playground."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    path = project / 'smali_classes3/com/grow/fotoaikeyboard/keyboardBase/latin/LatinIME.smali'
    original = path.read_text(encoding='utf-8')
    pattern = r'(^\.method public final onStartInputView\(Landroid/view/inputmethod/EditorInfo;Z\)V\n)(.*?)(^\.end method)'
    def update(match):
        body, count = re.subn(r'(?m)^(    return-void)$',
            '    invoke-static/range {p0 .. p1}, Lcom/lumakeys/bootstrap/BootstrapProvider;'
            '->enableOwnFontPlayground(Landroid/content/Context;Landroid/view/inputmethod/EditorInfo;)V\n\\1', match[2])
        if not 1 <= count <= 5:
            raise ValueError('Unexpected source input-start exits')
        return match[1] + body + match[3]
    updated, count = re.subn(pattern, update, original, flags=re.M | re.S)
    if count != 1:
        raise ValueError('Expected one source input-start method')
    path.write_text(updated, encoding='utf-8')
    receipt = {'path': path.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'scope': 'Original source disables fonts in its own package; enable only ordinary text in our playground',
               'unchanged': ['External editor policy', 'Passwords, email, URLs and numeric fields', 'Font premium flags'],
               'runtime_verified': False}
    (project / 'FONT_SUPPORT.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
