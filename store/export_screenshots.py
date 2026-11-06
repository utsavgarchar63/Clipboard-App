"""Normalize real replacement-app captures for a draft Play listing.

No generated UI, reference-app captures, cropping, or visual retouching. Each
export retains a provenance link to the exact APK and successful core QA run.
"""
from pathlib import Path
import argparse
import hashlib
import json
from PIL import Image, ImageCms
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--evidence', type=Path, required=True)
parser.add_argument('--apk', type=Path, required=True)
parser.add_argument('--run-url', required=True)
parser.add_argument('--theme-capture', type=Path,
                    help='Optional fully loaded Themes capture from the same run\'s restored-runtime folder')
args = parser.parse_args()
folder = args.evidence.resolve()
summary = json.loads((folder.parent / 'restored-screen-summary.json').read_text(encoding='utf-8'))
if summary.get('failed') != []:
    raise SystemExit('Resolve the current device-suite failures before exporting listing screenshots')
theme_capture = args.theme_capture.resolve() if args.theme_capture else None
if theme_capture:
    if not theme_capture.is_relative_to((folder.parent / 'restored-runtime').resolve()):
        raise SystemExit('Alternate Themes capture must belong to this same client evidence run')
    tree = ET.fromstring(theme_capture.with_suffix('.xml').read_bytes())
    if not any(node.get('resource-id') == 'com.lumakeys.android.restored:id/navigation_themes'
               and node.get('selected') == 'true' for node in tree.iter('node')):
        raise SystemExit('Alternate capture must show the replacement client Themes tab selected')
if not args.run_url.startswith('https://github.com/utsavgarchar63/Clipboard-App/actions/runs/'):
    raise SystemExit('Expected a repository Actions evidence URL')
screens = json.loads((folder / 'screens.json').read_text(encoding='utf-8'))
if len(screens) != 8 or any(not screen.get('opened') for screen in screens):
    raise SystemExit('Eight client screen openings must pass before listing export')
keyboard = next(screen for screen in screens if screen['screen'] == 'keyboard')
diy = next(screen for screen in screens if screen['screen'] == 'diy')
if not diy.get('diy_assets', {}).get('normal_key_bitmap_loaded') or not diy.get('diy_assets', {}).get('bundled_diy_complete'):
    raise SystemExit('DIY key artwork must be loaded before its listing screenshot is exported')
if not diy.get('diy_catalog', {}).get('passed'):
    raise SystemExit('DIY background catalog and real previews must load before listing export')
if not diy.get('diy_tabs') or any(not tab.get('passed') for tab in diy['diy_tabs']):
    raise SystemExit('All recovered DIY tabs must have loaded content before listing export')
if not keyboard.get('own_keyboard_visible') or not keyboard.get('template', {}).get('selected_model_found'):
    raise SystemExit('Applied template and actual input-method window must be verified')
keys = json.loads((folder / 'keyboard-acceptance.json').read_text(encoding='utf-8'))
catalogs = json.loads((folder / 'catalog-acceptance.json').read_text(encoding='utf-8'))
if len(keys) != 9 or len(catalogs) != 2 or any(not item.get('passed') for item in keys + catalogs):
    raise SystemExit('Keyboard and catalog acceptance checks must pass before listing export')
if not any(item['catalog'] == 'themes' and item.get('loaded_preview_images', 0) >= 6 for item in catalogs):
    raise SystemExit('At least six actual theme thumbnails must be loaded before listing export')
themes = json.loads((folder / 'theme-acceptance.json').read_text(encoding='utf-8'))
diy_save = json.loads((folder / 'diy-save-acceptance.json').read_text(encoding='utf-8'))
if len(themes) != 4 or len(diy_save) != 2 or any(not item.get('passed') for item in themes + diy_save):
    raise SystemExit('Actual theme download/apply/typing and DIY Save/typing must pass before listing export')
out = ROOT / 'store/screenshots/phone'
owned = summary.get('my_themes', {})
if not owned.get('passed') or len(owned.get('themes', [])) < 2 or any(not item.get('offline_apply_and_typing') for item in owned['themes']):
    raise SystemExit('Owned theme Apply/typing must pass before exporting their screenshots')
out.mkdir(parents=True, exist_ok=True)
profile = ImageCms.ImageCmsProfile(ImageCms.createProfile('sRGB')).tobytes()
exports = []
# Show one of the additional light designs when the accepted collection has it.
light_theme_verified = any(item.get('id') == 'luma_sakura_silk_v1'
                           and item.get('offline_apply_and_typing') for item in owned['themes'])
second_theme_capture = ('owned-sakura_silk_v1-applied-theme-keyboard.png' if light_theme_verified
                        else 'owned-web_weaver_v1-applied-theme-keyboard.png')
web_theme_verified=any(item.get('id')=='luma_web_circuit_v1' and item.get('offline_apply_and_typing') for item in owned['themes'])
first_theme_capture=('owned-web_circuit_v1-applied-theme-keyboard.png' if web_theme_verified
                     else 'owned-golden_claw_v1-applied-theme-keyboard.png')
for source_name, target_name in [
    (first_theme_capture, '01-keyboard.png'),
    ('catalog-themes.png', '02-themes.png'),
    ('diy.png', '03-customization.png'),
    ('typing.png', '04-typing-settings.png'),
    ('languages.png', '05-languages.png'),
    ('my-themes-tab.png', '06-home.png'),
    (second_theme_capture, '07-luma-classic.png'),
    ('saved-diy-keyboard.png', '08-saved-customization.png'),
]:
    source = folder / source_name
    if source_name == 'catalog-themes.png' and theme_capture:
        source = theme_capture
    target = out / target_name
    with Image.open(source) as screenshot:
        if screenshot.size != (1080, 1920):
            raise ValueError('Unexpected device capture dimensions: ' + source_name)
        if 'A' in screenshot.getbands() and screenshot.getchannel('A').getextrema() != (255, 255):
            raise ValueError('Transparent screenshot must be inspected: ' + source_name)
        screenshot.convert('RGB').save(target, icc_profile=profile, optimize=True)
    exports.append({'file': target.relative_to(ROOT).as_posix(),
                    'sha256': hashlib.sha256(target.read_bytes()).hexdigest(),
                    'source_capture': source.relative_to(folder.parent).as_posix(),
                    'source_sha256': hashlib.sha256(source.read_bytes()).hexdigest(),
                    'processing': 'RGB/sRGB PNG normalization only; UI pixels preserved'})
receipt = {'application_id': 'com.lumakeys.android.restored', 'evidence_run': args.run_url,
           'apk_sha256': hashlib.sha256(args.apk.read_bytes()).hexdigest(),
           'exports': exports, 'release_ready': False,
           'scope': 'Real client captures after core QA; not complete feature/parity or Play acceptance'}
(ROOT / 'store/screenshots/provenance.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
print(json.dumps(receipt, indent=2))
