"""Persist the user's explicit Turn On Clipboard action in the original handler."""
from pathlib import Path
import hashlib
import json


ROOT = Path(__file__).resolve().parents[1]


def apply(project: Path) -> dict:
    project = project.resolve()
    if not project.is_relative_to((ROOT / '.restored-work').resolve()):
        raise ValueError('Only a generated client project may be modified')
    descriptor = 'Lcom/grow/fotoaikeyboard/o00oo0o0/OooOo;'
    files = [file for file in project.glob('smali*/com/grow/fotoaikeyboard/*/OooOo.smali')
             if descriptor in file.read_text(encoding='utf-8').splitlines()[0]]
    if len(files) != 1:
        raise ValueError('Expected one recovered explicit Clipboard Turn On handler')
    file = files[0]
    original = file.read_text(encoding='utf-8')
    preference = '    const-string v0, "isChecked"'
    call = ('    invoke-virtual {v14}, Lcom/grow/fotoaikeyboard/o0o00oOo/o0000;'
            '->OyIbF7L6XB()V')
    binding = ('    iget-object v0, v13, Lcom/grow/fotoaikeyboard/o0o00oOO/o00oO0o;'
               '->OooOOO0:Landroidx/appcompat/widget/SwitchCompat;')
    if original.count(preference) != 1 or original.count(call) != 1:
        raise ValueError('Unexpected explicit Clipboard Turn On branch')
    start = original.index(preference)
    offset = original.index(call)
    branch = original[start:offset]
    if not 0 < offset - start < 1800 or (
            'sget-object v1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;' not in branch
            or '->Wja3o2vx62(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;' not in branch
            or 'if-nez v0, :cond_24' not in branch):
        raise ValueError('Expected the disabled-history preference guard and Boolean.TRUE register')
    tail = original[offset + len(call):offset + len(call) + 500]
    if binding not in tail or '->setChecked(Z)V' not in tail:
        raise ValueError('Expected the original programmatic Clipboard switch update')
    # The normal switch listener persists only for isPressed(). The Turn On
    # button calls setChecked programmatically, so it must store this explicit
    # choice itself. No default preference or automatic opt-in is changed.
    write = ('\n\n    const-string v0, "isChecked"\n'
             '    invoke-static {v1, v0}, Lcom/grow/fotoaikeyboard/o00ooo0o/o0O00O0o;'
             '->R7N8DF4OVS(Ljava/lang/Object;Ljava/lang/String;)V')
    updated = original.replace(call, call + write)
    file.write_text(updated, encoding='utf-8')
    receipt = {
        'scope': 'Persist only the original explicit Turn On Clipboard button action',
        'changes': [{
            'path': file.relative_to(project).as_posix(),
            'before': hashlib.sha256(original.encode()).hexdigest(),
            'after': hashlib.sha256(updated.encode()).hexdigest(),
            'scope': 'Save isChecked=true before the existing programmatic switch update',
        }],
        'hash_scope': 'UTF-8 source text with LF newlines',
        'runtime_verified': False,
        'unchanged': ['Default opt-in state', 'Explicit switch-off behavior',
                      'Clipboard contents, retention and deletion', 'Password/editor restrictions'],
    }
    (project / 'CLIPBOARD_FEATURES.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
