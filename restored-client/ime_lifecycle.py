"""Repair source key-preview ownership across valid detach/reattach transitions."""
from pathlib import Path
import hashlib,json,re

def apply(project: Path) -> dict:
    path=project/'smali_classes3/com/grow/fotoaikeyboard/keyboardBase/keyboard/MainKeyboardView.smali'
    before=path.read_text(encoding='utf8')
    attach=r'(?ms)(^\.method public final onAttachedToWindow\(\)V\n)(.*?)(^\.end method)'
    detach=r'(?ms)(^\.method public final onDetachedFromWindow\(\)V\n)(.*?)(^\.end method)'
    def update_attach(match):
        old='invoke-virtual {v0, v1}, Landroid/view/ViewGroup;->addView(Landroid/view/View;)V'
        assert match[2].count(old)==1
        return match[1]+match[2].replace(old,'invoke-static {v0, v1}, Lcom/lumakeys/bootstrap/ImeViewLifecycle;->attachPreview(Landroid/view/ViewGroup;Landroid/view/View;)V')+match[3]
    def update_detach(match):
        old='invoke-virtual {v0}, Landroid/view/ViewGroup;->removeAllViews()V'
        assert match[2].count(old)==1
        return match[1]+match[2].replace(old,'invoke-static {v0}, Lcom/lumakeys/bootstrap/ImeViewLifecycle;->detachPreview(Landroid/view/View;)V')+match[3]
    after,n=re.subn(attach,update_attach,before);assert n==1
    after,n=re.subn(detach,update_detach,after);assert n==1
    path.write_text(after,encoding='utf8')
    report=dict(path=path.relative_to(project).as_posix(),before=hashlib.sha256(before.encode()).hexdigest(),after=hashlib.sha256(after.encode()).hexdigest(),
        scope='Detach transient preview content and its parent ownership; idempotent native reattachment. No exception suppression or input changes.',runtime_verified=False)
    (project/'IME_LIFECYCLE.json').write_text(json.dumps(report,indent=2),encoding='utf8')
    return report
