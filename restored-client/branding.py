"""Replace visible reference branding while retaining protocol/class identifiers."""
from pathlib import Path
import hashlib
import json
import re
import shutil

BRAND = re.compile(r'(?i)(?<![a-z0-9_.-])(?:foto|photo)[ _-]*ai(?:[ _-]*keyboard)?(?![a-z0-9_.-])')


def label(value):
    value = re.sub(r'(?i)#(?:foto|photo)ai[a-z0-9_]*', '#LumaKeyboard', value)
    return BRAND.sub(lambda match: 'Luma Keyboard' if 'keyboard' in match[0].lower() else 'Luma', value)


def catalog_labels(project: Path) -> list:
    """Change reference display names, preserving IDs, URLs and user data."""
    changes = []
    visible = {'name', 'title', 'description', 'sectionTitle', 'sectionDescription', 'text', 'label'}
    def rewrite(value):
        if isinstance(value, dict):
            for key, item in list(value.items()):
                if key in visible and isinstance(item, str) and not item.startswith(('http:', 'https:', 'file:')):
                    value[key] = label(item)
                else:
                    rewrite(item)
        elif isinstance(value, list):
            for item in value:
                rewrite(item)
    for path in sorted((project / 'assets').glob('*_static.json')):
        before = path.read_bytes()
        value = json.loads(before)
        original = json.dumps(value, ensure_ascii=False)
        rewrite(value)
        if json.dumps(value, ensure_ascii=False) == original:
            continue
        after = (json.dumps(value, ensure_ascii=False, separators=(',', ':')) + '\n').encode('utf-8')
        path.write_bytes(after)
        changes.append({'path': path.relative_to(project).as_posix(),
                        'before': hashlib.sha256(before).hexdigest(), 'after': hashlib.sha256(after).hexdigest(),
                        'scope': 'Reference brand removed from bundled catalog display labels; IDs and URLs retained'})
    return changes


def rebrand_text(path: Path, text: str) -> str:
    if path.suffix == '.smali':
        def quoted(match):
            value = match[2]
            if re.search(r'(?:https?://|\bcom[./]|fotoai\.app|foto-ai-keyboard-)', value, re.I):
                return match[0]
            return match[1] + label(value) + match[3]
        return re.sub(r'(?m)(^\s*const-string(?:/jumbo)? [vp]\d+, ")([^"\n]*)("\s*$)', quoted, text)
    if path.suffix == '.xml':
        # Resource names and @string identifiers remain stable for original code.
        text = re.sub(r'(?s)(>)([^<]*)(<)', lambda match: match[0] if match[2].strip().startswith(('@', '?'))
                      else match[1] + label(match[2]) + match[3], text)
        text = re.sub(r'(android:(?:text|contentDescription)=")([^"@]*)(")',
                      lambda match: match[1] + label(match[2]) + match[3], text)
    return text


def finish(project: Path, icon: Path, version: str) -> dict:
    changes = catalog_labels(project)
    # Loading states must not expose the reference app's bitmap wordmark.
    placeholder = '''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="128dp" android:height="128dp" android:viewportWidth="128" android:viewportHeight="128">
<path android:fillColor="#00000000" android:strokeColor="#CED4E1" android:strokeWidth="4" android:pathData="M28,44 L100,44 Q106,44 106,50 L106,80 Q106,86 100,86 L28,86 Q22,86 22,80 L22,50 Q22,44 28,44 Z" />
<path android:fillColor="#CED4E1" android:pathData="M34,54h8v6h-8z M50,54h8v6h-8z M66,54h8v6h-8z M82,54h8v6h-8z M34,66h8v6h-8z M50,66h8v6h-8z M66,66h8v6h-8z M82,66h8v6h-8z M46,77h36v3h-36z" />
</vector>'''
    for name in ['ic_place_holder.png', 'ic_placeholder_1_1.webp', 'theme_detail_place_holder.webp', 'ic_place_holder_ai_creation.webp',
                 'homescreen_features_banner_loading.webp', 'shimmer_keyboard_loading.png', 'ic_default.jpg',
                 'data_placeholder.xml', 'loading_data.xml', 'shimmer_banner_loading.xml']:
        path = project / 'res/drawable' / name
        if not path.is_file():
            raise ValueError('Expected source loading artwork: ' + name)
        before = hashlib.sha256(path.read_bytes()).hexdigest()
        if path.suffix != '.xml':
            path.unlink()  # One exact generated bitmap; never source/user data.
        target = path.with_suffix('.xml')
        target.write_text(placeholder, encoding='utf-8')
        changes.append({'path': target.relative_to(project).as_posix(),
                        'removed_generated_resource': path.relative_to(project).as_posix(),
                        'before': before, 'after': hashlib.sha256(target.read_bytes()).hexdigest(),
                        'scope': 'Neutral owned vector loading artwork; source drawable ID retained'})
    caller = project / 'res/drawable/ic_app_icon_caller.webp'
    if not caller.is_file():
        raise ValueError('Expected original caller app identity artwork')
    caller_hash = hashlib.sha256(caller.read_bytes()).hexdigest()
    # Retain the original resource ID while using our already-owned artwork.
    # This only removes one exact generated file, never any source input.
    caller.unlink()
    caller_alias = caller.with_suffix('.xml')
    caller_alias.write_text('<bitmap xmlns:android="http://schemas.android.com/apk/res/android" '
                            'android:src="@drawable/luma_brand_icon" android:gravity="fill" />', encoding='utf-8')
    changes.append({'path': caller_alias.relative_to(project).as_posix(),
                    'removed_generated_resource': caller.relative_to(project).as_posix(),
                    'before': caller_hash, 'after': hashlib.sha256(caller_alias.read_bytes()).hexdigest(),
                    'scope': 'Caller shortcut uses own app identity through the original resource ID'})
    layout = project / 'res/layout/activity_setting_about_us.xml'
    original_layout = layout.read_text(encoding='utf-8')
    updated_layout, count = re.subn(
        r'(<androidx\.appcompat\.widget\.AppCompatImageView android:id="@id/imgPremiumBanner" )'
        r'android:layout_width="wrap_content" android:layout_height="wrap_content"',
        r'\1android:layout_width="@dimen/_72sdp" android:layout_height="@dimen/_72sdp"', original_layout)
    if count != 1:
        raise ValueError('Expected one About app identity image')
    layout.write_text(updated_layout, encoding='utf-8')
    changes.append({'path': layout.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original_layout.encode()).hexdigest(),
                    'after': hashlib.sha256(updated_layout.encode()).hexdigest(),
                    'scope': 'Size own square app icon consistently in About'})
    for name in ['fotoai.png', 'app_icon_details.png']:
        for path in project.glob('res/*/' + name):
            before = hashlib.sha256(path.read_bytes()).hexdigest()
            shutil.copyfile(icon, path)
            changes.append({'path': path.relative_to(project).as_posix(), 'before': before,
                            'after': hashlib.sha256(path.read_bytes()).hexdigest(),
                            'scope': 'Existing own Luma artwork; no reference logo displayed'})
    about = project / 'smali_classes3/com/grow/fotoaikeyboard/presentation/setting/SettingAboutUsActivity.smali'
    original = about.read_text(encoding='utf-8')
    updated, count = re.subn(r'(?m)^(\s*const-string(?:/jumbo)? [vp]\d+, )"2\.5\.5"$',
                            lambda match: match[1] + json.dumps(version), original)
    if count != 1:
        raise ValueError('Expected one hardcoded reference About version')
    about.write_text(updated, encoding='utf-8')
    changes.append({'path': about.relative_to(project).as_posix(),
                    'before': hashlib.sha256(original.encode()).hexdigest(),
                    'after': hashlib.sha256(updated.encode()).hexdigest(),
                    'scope': 'About screen identifies the actual new app version'})
    receipt = {'brand': 'Luma Keyboard', 'version_display': version, 'changes': changes,
               'scope': 'Visible resource/constant text and own app artwork; namespaces and required third-party attribution retained',
               'copyright_clearance': False, 'runtime_screen_audit_complete': False,
               'note': 'Rebranding does not establish rights to bundled third-party content or Play approval.'}
    (project / 'BRANDING.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
