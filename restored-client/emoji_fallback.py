"""Keep source Unicode cells visible when their optional image resource is missing."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    files = list(project.glob('smali*/com/grow/emoji/emojiview/view/AXEmojiImageView.smali'))
    if len(files) != 1:
        raise ValueError('Expected one original emoji cell view')
    path = files[0]
    original = path.read_text(encoding='utf-8')
    if '.method public setImageDrawable(' in original:
        raise ValueError('Source emoji drawable setter changed')
    override = '''
.method public setImageDrawable(Landroid/graphics/drawable/Drawable;)V
    .locals 1
    if-nez p1, :luma_emoji_draw
    iget-object v0, p0, Lcom/grow/emoji/emojiview/view/AXEmojiImageView;->OooOOo0:Lcom/grow/fotoaikeyboard/o0oOoOO/o0OOOO00;
    invoke-static {p0, v0}, Lcom/lumakeys/bootstrap/EmojiGlyph;->fallback(Landroid/widget/ImageView;Ljava/lang/Object;)Landroid/graphics/drawable/Drawable;
    move-result-object p1
    :luma_emoji_draw
    invoke-super {p0, p1}, Landroidx/appcompat/widget/AppCompatImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V
    return-void
.end method
'''
    # Verify the actual recovered model descriptor rather than a decompiler alias.
    field = re.search(r'(?m)^\.field public OooOOo0:(L[^;]+;)$', original)
    if field is None:
        raise ValueError('Source emoji model field missing')
    override = override.replace('Lcom/grow/fotoaikeyboard/o0oOoOO/o0OOOO00;', field[1])
    updated = original + override
    for method in ['setEmoji', 'setEmojiAsync']:
        pattern = r'(^\.method public ' + method + r'\(' + re.escape(field[1]) + r'\)V\n)(.*?)(^\.end method)'
        def update(match):
            body, count = re.subn(r'(?m)^(    return-void)$',
                '    invoke-static/range {p0 .. p1}, Lcom/lumakeys/bootstrap/EmojiGlyph;'
                '->ensure(Landroid/widget/ImageView;Ljava/lang/Object;)V\n\\1', match[2])
            if not 1 <= count <= 3:
                raise ValueError('Unexpected emoji binding returns')
            return match[1] + body + match[3]
        updated, count = re.subn(pattern, update, updated, flags=re.M | re.S)
        if count != 1:
            raise ValueError('Expected one source emoji binding: ' + method)
    path.write_text(updated, encoding='utf-8')
    receipt = {'path': path.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'scope': 'Render original Unicode through Android system fonts when an emoji drawable is null',
               'unchanged': ['Source emoji data', 'Unicode insertion', 'Available licensed image styles', 'Recents and variants'],
               'runtime_verified': False}
    (project / 'EMOJI_FALLBACK.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
