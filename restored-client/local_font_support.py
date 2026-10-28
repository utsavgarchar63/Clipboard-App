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
    changes = [{'path': path.relative_to(project).as_posix(),
                'before': hashlib.sha256(original.encode()).hexdigest(),
                'after': hashlib.sha256(updated.encode()).hexdigest()}]
    for descriptor, filename, method, locals_count, hook, result in [
        ('Lcom/grow/fotoaikeyboard/o0oo0o00/o00000O0;', 'o00000O0',
         'Wja3o2vx62(Lcom/grow/fotoaikeyboard/oO0O0oO0/BsUTWEAMAI;)V', 10,
         'prime(Ljava/lang/Object;Ljava/lang/Object;)V', ''),
        ('Lcom/grow/fotoaikeyboard/o0oo0Ooo/oO0Ooooo;', 'oO0Ooooo',
         'invoke(Ljava/lang/Object;)Ljava/lang/Object;', 32,
         'observe(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;', '    move-result-object p1\n'),
    ]:
        files = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/**/' + filename + '.smali')
                 if p.read_text(encoding='utf-8').splitlines()[0].endswith(' ' + descriptor)]
        if len(files) != 1:
            raise ValueError('Expected one source font manager/observer')
        file = files[0]; before = file.read_text(encoding='utf-8')
        entry = '.method public final ' + method + '\n    .locals ' + str(locals_count) + '\n'
        if before.count(entry) != 1:
            raise ValueError('Source font method/register layout changed')
        after = before.replace(entry, entry + '\n    invoke-static/range {p0 .. p1}, '
                               'Lcom/lumakeys/bootstrap/BundledFonts;->' + hook + '\n' + result)
        file.write_text(after, encoding='utf-8')
        changes.append({'path': file.relative_to(project).as_posix(),
                        'before': hashlib.sha256(before.encode()).hexdigest(),
                        'after': hashlib.sha256(after.encode()).hexdigest()})
    descriptor = 'Lcom/grow/fotoaikeyboard/o0oo0Ooo/oO00O0o;'
    files = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/**/oO00O0o.smali')
             if p.read_text(encoding='utf-8').splitlines()[0].endswith(' ' + descriptor)]
    if len(files) != 1:
        raise ValueError('Expected one original font controller')
    file = files[0]; before = file.read_text(encoding='utf-8')
    pattern = r'(?ms)^\.method public final OooOoO\(Lcom/example/basemodule/room/db_entities/ItemInstaFont;\)V\n.*?^\.end method'
    replacement = '''.method public final OooOoO(Lcom/example/basemodule/room/db_entities/ItemInstaFont;)V
    .locals 0
    invoke-static/range {p0 .. p1}, Lcom/lumakeys/bootstrap/BundledFonts;->applyMapping(Ljava/lang/Object;Ljava/lang/Object;)V
    return-void
.end method'''
    after, count = re.subn(pattern, replacement, before)
    if count != 1:
        raise ValueError('Expected one source asynchronous font mapper')
    entry = '.method public final Oooo0o0(Lcom/example/basemodule/room/db_entities/ItemInstaFont;ZJ)V\n    .locals 3\n'
    if after.count(entry) != 1:
        raise ValueError('Expected one source font selection entry')
    after = after.replace(entry, entry + '''
    invoke-static/range {p0 .. p4}, Lcom/lumakeys/bootstrap/BundledFonts;->selectPredefined(Ljava/lang/Object;Ljava/lang/Object;ZJ)Z
    move-result v0
    if-eqz v0, :luma_original_font_selection
    return-void
    :luma_original_font_selection
''')
    file.write_text(after, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(before.encode()).hexdigest(),
                    'after': hashlib.sha256(after.encode()).hexdigest()})
    receipt = {'path': path.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'changes': changes,
               'scope': 'Enable safe playground text; bind source built-in fonts without waiting for catalog/lifecycle callbacks',
               'unchanged': ['External editor policy', 'Passwords, email, URLs and numeric fields', 'Font premium flags'],
               'runtime_verified': False}
    (project / 'FONT_SUPPORT.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
