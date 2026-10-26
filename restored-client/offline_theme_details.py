"""Complete original detail rendering from actual bundled theme/catalog data."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    changes = []

    def locate(package, name):
        matches = [p for p in project.glob('smali*/com/grow/fotoaikeyboard/*/' + name + '.smali')
                   if 'Lcom/grow/fotoaikeyboard/' + package + '/' + name + ';' in p.read_text(encoding='utf-8').splitlines()[0]]
        if len(matches) != 1:
            raise ValueError('Expected one recovered class: ' + package + '/' + name)
        return matches[0]

    file = locate('o0ooooOo', 'oO0OOo0o')
    original = file.read_text(encoding='utf-8')
    call = ('    invoke-interface {p1, v2, p0}, Lcom/grow/fotoaikeyboard/o00ooO0o/o00O0OO0;'
            '->OooOO0(Ljava/util/Map;Lcom/grow/fotoaikeyboard/oO0O0O0o/DxDJysLV5r;)Ljava/lang/Object;')
    if original.count(call) != 1:
        raise ValueError('Unexpected theme recommendation request')
    offset = original.index(call)
    gate = ('    invoke-static {v4}, Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;'
            '->OooOO0O(Landroid/content/Context;)Z')
    start = original.rfind(gate, 0, offset)
    if start < 0 or offset - start > 1300:
        raise ValueError('Recommendation connectivity gate missing')
    before, count = re.subn(re.escape(gate) + r'\n(?:\s*\.line \d+\n|\s*\n)*    move-result p1',
                            '    const/4 p1, 0x1', original[start:offset])
    if count != 1:
        raise ValueError('Unexpected recommendation gate result')
    updated = original[:start] + before + original[offset:]
    updated = updated.replace(call, '    invoke-static {v4, v2}, Lcom/lumakeys/bootstrap/BootstrapProvider;'
                              '->themeRecommendations(Landroid/content/Context;Ljava/util/Map;)Ljava/lang/Object;')
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(), 'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Source recommendation observer receives actual catalog items and completes its loading state'})

    file = locate('o0ooooo0', 'o0O000')
    original = file.read_text(encoding='utf-8')
    # This exact guard only precedes the Bitmap preview; download/purchase gates remain intact.
    gate = ('    :cond_59\n    invoke-static {v1}, Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;'
            '->OooOO0O(Landroid/content/Context;)Z\n\n    move-result v0')
    if original.count(gate) != 1:
        raise ValueError('Expected one theme detail Bitmap rendering guard')
    updated = original.replace(gate, '    :cond_59\n    const/4 v0, 0x1')
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(), 'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Allow original Glide pipeline to render bundled full-size preview while offline'})
    file = project / 'smali_classes3/com/grow/fotoaikeyboard/presentation/theme_details/views/ThemeDetailsActivity.smali'
    original = file.read_text(encoding='utf-8')
    entry = '.method public final OooOo(ZLjava/lang/Throwable;)V\n    .locals 3\n'
    if original.count(entry) != 1:
        raise ValueError('Expected one original theme no-data state method')
    guard = '''
    # A comments/recommendation failure must not erase valid primary theme data.
    if-eqz p1, :luma_original_no_data
    iget-object v0, p0, Lcom/grow/fotoaikeyboard/presentation/theme_details/views/ThemeDetailsActivity;->Oooo00o:Lcom/example/basemodule/di/apiModels/ThemeDetailsDataResponse;
    if-eqz v0, :luma_original_no_data
    invoke-virtual {p0}, Lcom/grow/fotoaikeyboard/presentation/theme_details/views/ThemeDetailsActivity;->Oooo0o0()V
    const/4 p1, 0x0
    :luma_original_no_data
'''
    updated = original.replace(entry, entry + guard)
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(), 'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'Retain valid primary theme UI when a secondary private request fails; missing primary IDs still show no-data'})
    receipt = {'changes': changes, 'runtime_verified': False,
               'scope': 'Theme detail loading and real catalog recommendations; no generated user/server state'}
    (project / 'OFFLINE_THEME_DETAILS.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
