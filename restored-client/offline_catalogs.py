"""Route Home/Themes through their existing bundled-data loaders in offline builds.

Patches are confined to two client fragments and their render callbacks. Network availability, entitlements,
and provider results are never falsified globally. Remote-only screens keep their
normal unavailable/error behavior until owned services are implemented.
"""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    changes = []

    def find(descriptor, filename):
        matches = []
        for folder in project.glob('smali*'):
            for file in (folder / 'com/grow/fotoaikeyboard').glob('*/' + filename):
                content = file.read_text(encoding='utf-8')
                if re.search(r'^\.class .* ' + re.escape(descriptor) + r'$', content, re.M):
                    matches.append((file, content))
        if len(matches) != 1:
            raise ValueError('Expected one recovered class: ' + descriptor)
        return matches[0]

    def method(text, signature, transform):
        pattern = r'(^\.method [^\n]* ' + re.escape(signature) + r'\n)(.*?)(^\.end method)'
        updated, count = re.subn(pattern, lambda m: m[1] + transform(m[2]) + m[3], text,
                                 flags=re.M | re.S)
        if count != 1:
            raise ValueError('Expected one source method: ' + signature)
        return updated

    def allow_bundled_data(body, expected=1):
        pattern = (r'    invoke-static \{[vp]\d+\}, Lcom/facebook/appevents/OyIbF7L6XB;'
                   r'->OooOOo\(Landroid/content/Context;\)Z\n'
                   r'(?:\s*\.line \d+\n|\s*\n)*    move-result ([vp]\d+)')
        updated, count = re.subn(pattern, r'    const/4 \1, 0x1', body)
        if count != expected:
            raise ValueError(f'Expected {expected} catalog connectivity gates, found {count}')
        return updated

    def suppress_remote_call(body, expected):
        pattern = (r'^    invoke-virtual \{[^}]+\}, '
                   r'Lcom/grow/fotoaikeyboard/o00ooO00/oo000o;'
                   r'->HISPj7KHQ7\(Landroid/content/Context;'
                   r'Lcom/grow/fotoaikeyboard/oO0O0oO0/BsUTWEAMAI;\)V$')
        updated, count = re.subn(pattern, '    nop', body, flags=re.M)
        if count != expected:
            raise ValueError(f'Expected {expected} catalog-only remote calls, found {count}')
        return updated

    home, original = find('Lcom/grow/fotoaikeyboard/o0ooOO0O/o00OO000;', 'o00OO000.smali')
    updated = method(original, 'R7N8DF4OVS()V',
                     lambda body: suppress_remote_call(allow_bundled_data(body), 1))
    # This method fetches only a remote functionality state; it must not overwrite
    # successfully loaded bundled Home content with a network error.
    updated = method(updated, 'OooO0OO()V', lambda _: '    .locals 0\n\n    return-void\n')
    home.write_text(updated, encoding='utf-8')
    changes.append({'path': home.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'behavior': 'Existing bundled Home loader; no remote catalog refresh'})

    themes, original = find('Lcom/grow/fotoaikeyboard/o0ooooo/oOo000o0;', 'oOo000o0.smali')
    updated = method(original, 'onViewCreated(Landroid/view/View;Landroid/os/Bundle;)V', allow_bundled_data)
    updated = method(updated, 'onResume()V', allow_bundled_data)
    updated = suppress_remote_call(updated, 2)
    themes.write_text(updated, encoding='utf-8')
    changes.append({'path': themes.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'behavior': 'Existing bundled category/filter/search/theme loaders; no remote refresh'})
    # Both original observers also reject a successful bundled response when
    # offline. Allow those catalog-only rendering paths to consume real data.
    for descriptor, filename, count in [
        ('Lcom/grow/fotoaikeyboard/o0ooOO0O/o00O0OOO;', 'o00O0OOO.smali', 1),
        ('Lcom/grow/fotoaikeyboard/o0ooooo/oO0OO00o;', 'oO0OO00o.smali', 3),
    ]:
        file, original = find(descriptor, filename)
        updated = allow_bundled_data(original, count)
        file.write_text(updated, encoding='utf-8')
        changes.append({'path': file.relative_to(project).as_posix(),
                        'before': hashlib.sha256(original.encode()).hexdigest(),
                        'after': hashlib.sha256(updated.encode()).hexdigest(),
                        'behavior': 'Render successful bundled catalog results without requiring network'})
    # Local results arrive before Fragment.isVisible() becomes true. Retain the
    # original isAdded/activity/lifecycle guards, but bind the already inflated
    # Home view while it is attaching instead of losing the only cached result.
    file, original = find('Lcom/grow/fotoaikeyboard/o0ooOO0O/o00O0OOO;', 'o00O0OOO.smali')
    pattern = (r'    invoke-virtual \{v0\}, Landroidx/fragment/app/Fragment;->isVisible\(\)Z\n'
               r'(?:\s*\.line \d+\n|\s*\n)*    move-result ([vp]\d+)')
    updated, count = re.subn(pattern, r'    const/4 \1, 0x1', original)
    if count != 1:
        raise ValueError('Expected one Home attachment visibility gate')
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'behavior': 'Bind fast cached Home results while the view attaches; retain lifecycle guards'})

    file, original = find('Lcom/grow/fotoaikeyboard/o00oooo0/o00O;', 'o00O.smali')
    def allow_local_preview(body):
        entry = '    .locals 2\n'
        if body.count(entry) != 1:
            raise ValueError('Expected source image-loader register layout')
        body = body.replace(entry, entry + '''
    invoke-static/range {p0 .. p2}, Lcom/lumakeys/bootstrap/CatalogArtwork;->show(Landroid/widget/ImageView;Ljava/lang/String;I)Z
    move-result v0
    if-eqz v0, :luma_original_artwork
    return-void
    :luma_original_artwork
''')
        pattern = (r'    invoke-static \{[vp]\d+\}, '
                   r'Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;'
                   r'->OooOO0O\(Landroid/content/Context;\)Z')
        updated, count = re.subn(pattern,
            '    invoke-static {p1}, Lcom/lumakeys/bootstrap/BootstrapProvider;'
            '->isBundledPreview(Ljava/lang/String;)Z', body)
        if count != 1:
            raise ValueError('Expected one image-loader connectivity gate')
        return updated
    updated = method(original,
        'eyd3OXAZgV(Landroidx/appcompat/widget/AppCompatImageView;Ljava/lang/String;I)V',
        allow_local_preview)
    file.write_text(updated, encoding='utf-8')
    changes.append({'path': file.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'behavior': 'Load only hashed bundled preview images through the original image pipeline'})
    receipt = {'scope': 'Home and Themes bundled catalog browsing only', 'changes': changes,
               'does_not_implement': ['Remote theme downloads', 'AI', 'Accounts', 'GIF provider', 'Billing'],
               'runtime_verified': False}
    (project / 'OFFLINE_CATALOGS.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
