"""Export passing device evidence only when delivery has the identical app payload."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import shutil
import zipfile

parser = argparse.ArgumentParser()
parser.add_argument('--source-dir', type=Path, required=True)
parser.add_argument('--delivered-apk', type=Path, required=True)
parser.add_argument('--output', type=Path, required=True)
parser.add_argument('--run-url', required=True)
parser.add_argument('--version-code', type=int, default=110)
parser.add_argument('--version-name', default='2.5.5-luma.14')
args = parser.parse_args()
source = args.source_dir.resolve()
delivery = args.delivered_apk.resolve()
output = args.output.resolve()


def payload(path):
    with zipfile.ZipFile(path) as archive:
        return {item.filename: hashlib.sha256(archive.read(item)).hexdigest()
                for item in archive.infolist() if not item.is_dir()
                and not re.fullmatch(r'META-INF/[^/]+\.(?:SF|RSA|DSA|EC|MF)', item.filename, re.I)}


tested = source / 'LumaKeyboard-restored-offline-debug.apk'
if payload(tested) != payload(delivery):
    raise SystemExit('Device-tested and delivered application payloads differ')
summary = json.loads((source / 'restored-screen-summary.json').read_text(encoding='utf-8'))
if summary['failed']:
    raise SystemExit('Cannot export a passing delivery from failed device checks')
emoji = next((item for item in summary.get('keyboard_panels', [])
              if item.get('unicode_nonempty_verified')), {})
if not emoji.get('unicode_codepoints') or not emoji.get('settled_inserted_text_verified'):
    raise SystemExit('Nonempty, settled Emoji insertion must be verified before delivery export')
if not emoji.get('missing_artwork_fallback_rendered'):
    raise SystemExit('Missing Emoji artwork fallback must render before delivery export')
if not summary.get('keyboard_ai_ui', {}).get('source_key_typing_and_delete_verified') or not summary.get('keyboard_ai_ui', {}).get('localized_labels_keep_wire_options'):
    raise SystemExit('Actual Composer typing must pass before delivery export')
if not summary['keyboard_ai_ui'].get('error_returns_to_saved_draft') or not summary['keyboard_ai_ui'].get('explicit_insert_with_transport_fixture'):
    raise SystemExit('Composer draft recovery and explicit fixture-result insertion must pass')
transport=json.loads((source/'restored-client-qa/ai-transport-acceptance.json').read_text(encoding='utf8'))
if not transport.get('passed') or transport.get('cases',0)<16 or transport.get('live_generation_verified') is not False:
    raise SystemExit('Injected AI transport acceptance must pass without claiming live generation')
if not summary.get('gif_typing', {}).get('actual_search_key_typing_and_delete'):
    raise SystemExit('Actual GIF search typing must pass before delivery export')
if len(summary.get('premium', [])) != 2 or any(item.get('source_premium_records') != 20 or item.get('grid_resolution_previews', 0) < 6 or not item.get('visible_previews_match_catalog_assets') for item in summary['premium']):
    raise SystemExit('Both Premium catalog checks must load source records')
if len(summary.get('licensed_theme_flow_checks', [])) != 5 or any(not item.get('passed') for item in summary['licensed_theme_flow_checks']):
    raise SystemExit('Licensed free theme download/apply/typing must pass')
owned = summary.get('my_themes', {})
if not owned.get('passed') or len(owned.get('themes', [])) < 2 or owned.get('tab_items') != len(owned['themes']) or owned.get('previews_match_pack_assets') != len(owned['themes']) or any(not item.get('offline_apply_and_typing') or item.get('installed_files') != 82 for item in owned['themes']):
    raise SystemExit('All owned themes must pass actual offline previews, Apply and typing')
if (source / 'restored-client-crashes.txt').read_text(encoding='utf-8').strip():
    raise SystemExit('Inspect the nonempty crash record before exporting delivery')
device = json.loads((source / 'restored-client-qa/device-context.json').read_text(encoding='utf-8'))
if device.get('version_code') != args.version_code or device.get('version_name') != args.version_name:
    raise SystemExit('Device evidence does not match the requested delivery version')
if output.exists():
    raise SystemExit('Choose a new evidence folder to preserve previous deliveries')
output.mkdir(parents=True)
for name in ['screens.json', 'catalog-acceptance.json', 'keyboard-acceptance.json',
             'theme-acceptance.json', 'licensed-theme-acceptance.json', 'diy-tabs.json', 'diy-save-acceptance.json',
             'device-context.json', 'navigation-acceptance.json', 'keyboard-ai-acceptance.json',
             'ai-transport-acceptance.json',
             'sticker-pack-acceptance.json', 'keyboard-panels-acceptance.json',
             'search-acceptance.json', 'expressive-keyboard-acceptance.json', 'font-acceptance.json',
             'premium-acceptance.json', 'my-themes-acceptance.json', 'gif-typing-acceptance.json',
             'branding-acceptance.json', 'about-identity-acceptance.json']:
    shutil.copyfile(source / 'restored-client-qa' / name, output / name)
for item in owned['themes']:
    name='owned-'+item['id'].removeprefix('luma_')+'-acceptance.json'
    shutil.copyfile(source/'restored-client-qa'/name,output/name)
    contrast_name=name.replace('acceptance.json','toolbar-contrast.json')
    contrast=json.loads((source/'restored-client-qa'/contrast_name).read_text(encoding='utf8'))
    if len(contrast)!=6 or any(not x.get('passed') for x in contrast):
        raise SystemExit('Every owned toolbar icon must pass actual rendered contrast')
    shutil.copyfile(source/'restored-client-qa'/contrast_name,output/contrast_name)
for name in ['TEMPLATE.json', 'NATIVE_SUPPORT.json', 'OFFLINE_DIY.json', 'OFFLINE_STORE.json',
             'OFFLINE_THEME_DETAILS.json', 'STICKER_CACHE.json', 'KEYBOARD_FEATURES.json', 'CLIPBOARD_FEATURES.json',
             'BOOTSTRAP_DEX.json', 'RESTORATION.json', 'PREVIEW_CACHE.json', 'OFFLINE_SEARCH.json',
             'BRANDING.json', 'FONT_SUPPORT.json', 'EMOJI_FALLBACK.json', 'IME_LIFECYCLE.json', 'LICENSED_FREE_THEMES.json', 'OWNED_THEMES.json', 'SERVICES.json']:
    shutil.copyfile(source / name, output / name)
shutil.copyfile(source / 'restored-screen-summary.json', output / 'summary.json')
bootstrap_rebuild = source / 'BOOTSTRAP_REBUILD.json'
if bootstrap_rebuild.is_file():
    shutil.copyfile(bootstrap_rebuild, output / bootstrap_rebuild.name)
for name in ['DRAFT_TRANSFER_BUILD.json', 'DRAFT_TRANSFER_DEVICE.json']:
    receipt = source / name
    if receipt.is_file():
        transfer = json.loads(receipt.read_text(encoding='utf-8'))
        if transfer.get('draft') is not True or transfer.get('published') is not False:
            raise SystemExit('Expected unpublished QA transfer evidence')
        shutil.copyfile(receipt, output / name)
test_source = source / 'TEST_SOURCE.json'
if test_source.is_file():
    shutil.copyfile(test_source, output / test_source.name)
report = {
    'application_id': 'com.lumakeys.android.restored',
    'version_code': device['version_code'], 'version_name': device['version_name'],
    'evidence_run': args.run_url, 'device_checks_passed': True, 'client_crashes_observed': 0,
    'tested_apk_sha256': hashlib.sha256(tested.read_bytes()).hexdigest(),
    'delivered_apk': delivery.name, 'delivered_apk_sha256': hashlib.sha256(delivery.read_bytes()).hexdigest(),
    'tested_and_delivered_application_payload_hashes_identical': True,
    'test_details': str(output / 'summary.json'),
    'owned_adapter_rebuild_receipt': 'BOOTSTRAP_REBUILD.json' if bootstrap_rebuild.is_file() else None,
    'composer_key_typing_verified': True, 'gif_search_key_typing_verified': True,
    'ai_transport_fixture_cases': transport['cases'], 'composer_draft_recovery_verified': True,
    'composer_explicit_insert_transport_fixture_verified': True,
    'my_themes_offline_apply_typing_verified': True, 'owned_ready_themes': len(owned['themes']),
    'premium_catalog_online_offline_verified': True, 'licensed_premium_free_apply_verified': True, 'emoji_missing_artwork_fallback_verified': True,
    'live_gif_provider_results_verified': False,
    'branding_checked_screens': [item['screen'] for item in summary.get('branding', []) if item.get('passed')],
    'ai_generation_verified': False, 'full_feature_parity_verified': False,
    'release_ready': False, 'zero_bug_guarantee': False,
    'remaining': ['Owned AI/translation/GIF/auth/billing services and accounts',
                  'Physical ARM64 and 16 KB runtime checks',
                  'Complete editor/language/lifecycle/UI acceptance', 'Play Console release setup']}
(output / 'delivery-validation.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
print(json.dumps(report, indent=2))
