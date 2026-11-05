from pathlib import Path
import json
ROOT=Path(__file__).resolve().parents[2]
folder=ROOT/'artifacts/restored-client-qa'
report=folder/'screens.json'
if not report.exists():raise SystemExit('Client inspection did not finish; inspect instrumentation output and crash records.')
screens=json.loads(report.read_text(encoding='utf-8'))
failed=[s['screen'] for s in screens if not s.get('opened')]
if len(screens)!=8:failed.append('incomplete screen inspection')
diy=next((s for s in screens if s['screen']=='diy'),{})
if not diy.get('diy_assets',{}).get('normal_key_bitmap_loaded'):failed.append('DIY key artwork did not load')
if not diy.get('diy_assets',{}).get('bundled_diy_complete'):failed.append('bundled DIY files are incomplete')
if not diy.get('diy_catalog',{}).get('passed'):failed.append('DIY background catalog or artwork did not load')
if not diy.get('diy_tabs') or any(not item.get('passed') for item in diy['diy_tabs']):failed.append('one or more DIY tabs have no loaded data')
keyboard=next((s for s in screens if s['screen']=='keyboard'),{})
if not keyboard.get('own_keyboard_visible'):failed.append('rebuilt input method not visible')
if not keyboard.get('template',{}).get('selected_model_found'):failed.append('Luma Classic template was not selected and extracted')
key_report=folder/'keyboard-acceptance.json'
key_checks=json.loads(key_report.read_text(encoding='utf-8')) if key_report.exists() else []
if len(key_checks)!=9:failed.append('incomplete source keyboard acceptance checks')
failed.extend(item['check'] for item in key_checks if not item.get('passed'))
catalog_report=folder/'catalog-acceptance.json'
catalogs=json.loads(catalog_report.read_text(encoding='utf-8')) if catalog_report.exists() else []
if len(catalogs)!=2:failed.append('incomplete offline catalog checks')
failed.extend(item['catalog']+' catalog empty' for item in catalogs if not item.get('passed'))
if not any(x.get('catalog')=='themes' and x.get('grid_resolution_previews',0)>=6 for x in catalogs):failed.append('theme grid still uses low-resolution thumbnails')
theme_report=folder/'theme-acceptance.json'
theme_checks=json.loads(theme_report.read_text(encoding='utf-8')) if theme_report.exists() else []
if len(theme_checks)!=4 or any(not item.get('passed') for item in theme_checks):failed.append('theme detail/download/apply/typing flow incomplete')
licensed_path=folder/'licensed-theme-acceptance.json'
licensed=json.loads(licensed_path.read_text(encoding='utf-8')) if licensed_path.exists() else []
if len(licensed)!=5 or any(not item.get('passed') for item in licensed):failed.append('licensed Premium theme free download/apply/typing failed')
diy_save_report=folder/'diy-save-acceptance.json'
diy_save=json.loads(diy_save_report.read_text(encoding='utf-8')) if diy_save_report.exists() else []
if len(diy_save)!=2 or any(not item.get('passed') for item in diy_save):failed.append('DIY Save/apply/typing flow incomplete')
navigation_report=folder/'navigation-acceptance.json'
navigation=json.loads(navigation_report.read_text(encoding='utf-8')) if navigation_report.exists() else []
if len(navigation)!=8 or any(not item.get('passed') for item in navigation):failed.append('actual online/offline thumbnail or Store navigation failed')
store_routes=[item for item in navigation if item.get('route')=='store-stickers']
if len(store_routes)!=2 or any(len(item.get('tabs',[]))!=4 or any(not tab.get('passed') for tab in item['tabs']) for item in store_routes):failed.append('one or more Store tabs remain empty')
ai_report=folder/'keyboard-ai-acceptance.json'
ai=json.loads(ai_report.read_text(encoding='utf-8')) if ai_report.exists() else {}
if not ai.get('passed') or not ai.get('localized_labels_keep_wire_options') or not ai.get('source_key_typing_and_delete_verified') or not ai.get('external_editor_unchanged_while_composing'):failed.append('keyboard Composer typing/error/privacy acceptance failed')
sticker_report=folder/'sticker-pack-acceptance.json'
stickers=json.loads(sticker_report.read_text(encoding='utf-8')) if sticker_report.exists() else {}
if not stickers.get('passed'):failed.append('Sticker detail/preview/Add flow failed')
panels_report=folder/'keyboard-panels-acceptance.json'
panels=json.loads(panels_report.read_text(encoding='utf-8')) if panels_report.exists() else []
if len(panels)!=2 or any(not item.get('passed') for item in panels):failed.append('Clipboard or Emoji touch/insertion flow failed')
emoji=next((item for item in panels if item.get('unicode_nonempty_verified')), {})
if not emoji.get('settled_inserted_text_verified') or not emoji.get('unicode_codepoints'):failed.append('nonempty settled Emoji text insertion is unverified')
if not emoji.get('missing_artwork_fallback_rendered') or not emoji.get('fallback_nonempty_pixels'):failed.append('missing Emoji artwork fallback did not render')
premium_report=folder/'premium-acceptance.json'
premium=json.loads(premium_report.read_text(encoding='utf-8')) if premium_report.exists() else []
if len(premium)!=2 or any(not item.get('passed') or item.get('source_premium_records')!=20 or item.get('collection_records')!=24 or item.get('grid_resolution_previews',0)<6 or not item.get('visible_previews_match_catalog_assets') or item.get('licensed_free_records')!=20 or not item.get('crown_opens_free_collection') for item in premium):failed.append('online/offline free Premium collection or crown route failed')
gif_report=folder/'gif-typing-acceptance.json'
gif=json.loads(gif_report.read_text(encoding='utf-8')) if gif_report.exists() else {}
if not gif.get('passed') or not gif.get('actual_search_key_typing_and_delete') or not gif.get('external_recipient_unchanged'):failed.append('GIF search internal typing failed')
search_report=folder/'search-acceptance.json'
search=json.loads(search_report.read_text(encoding='utf-8')) if search_report.exists() else []
if len(search)!=2 or any(not item.get('passed') or len(item.get('queries',[]))!=5
        or not item.get('latest_query_wins') or not item.get('clear_restores_catalog')
        or item.get('tag_touch_filtered_results')!=18 for item in search):
    failed.append('online/offline search, empty/recovery, latest query or tag-touch filtering failed')
expressive_report=folder/'expressive-keyboard-acceptance.json'
expressive=json.loads(expressive_report.read_text(encoding='utf-8')) if expressive_report.exists() else []
if len(expressive)!=2 or any(not item.get('passed') or not item.get('settled_insert_verified')
        or not item.get('actual_source_text') for item in expressive):
    failed.append('actual Kaomoji or Text Art insertion failed')
font_report=folder/'font-acceptance.json'
fonts=json.loads(font_report.read_text(encoding='utf-8')) if font_report.exists() else {}
if not fonts.get('passed') or not all(fonts.get(name) for name in [
        'source_circles_mapping_inserted','selection_survives_input_restart',
        'password_remains_plain','default_restores_plain_typing','font_back_preserves_selection']):
    failed.append('font selection, mapping, persistence, password or Default restoration failed')
owned_path=folder/'my-themes-acceptance.json'
owned=json.loads(owned_path.read_text(encoding='utf8')) if owned_path.exists() else {}
owned_count=len(owned.get('themes',[]))
if not owned.get('passed') or owned.get('tab_items')!=owned_count or owned.get('previews_match_pack_assets')!=owned_count or owned_count<2 or any(not x.get('offline_apply_and_typing') or x.get('installed_files')!=82 for x in owned.get('themes',[])):failed.append('My Themes offline previews, packs, Apply or typing failed')
brand_path=folder/'branding-acceptance.json'
branding=json.loads(brand_path.read_text(encoding='utf-8')) if brand_path.exists() else []
if len(branding)!=9 or any(not item.get('passed') for item in branding):failed.append('visible branding audit failed or incomplete')
about_path=folder/'about-identity-acceptance.json'
about=json.loads(about_path.read_text(encoding='utf-8')) if about_path.exists() else {}
if not about.get('passed') or not about.get('version_display_matches'):failed.append('About app/version identity failed')
crashes=(ROOT/'artifacts/restored-client-crashes.txt').read_text(encoding='utf-8')
if 'com.lumakeys.android.restored' in crashes:failed.append('client crash')
result={'screen_open_checks':len(screens),'keyboard_checks':len(key_checks),'catalog_checks':catalogs,'diy_tabs':diy.get('diy_tabs',[]),'theme_flow_checks':theme_checks,'licensed_theme_flow_checks':licensed,'diy_save_checks':diy_save,'navigation_checks':navigation,'keyboard_ai_ui':ai,'sticker_pack':stickers,'keyboard_panels':panels,'search':search,'expressive_keyboard':expressive,'fonts':fonts,'premium':premium,'my_themes':owned,'gif_typing':gif,'branding':branding,'about_identity':about,'failed':failed,'scope':'Core keyboard, catalogs, DIY, theme/Store routes, Sticker installation, Clipboard/Emoji, online/offline search, actual Kaomoji/Text Art insertion and source font selection/typing. Composer and GIF internal typing, Premium catalog and Emoji fallback. Live AI/GIF providers remain unconfigured. AI generation and full parity are not certified.'}
(ROOT/'artifacts/restored-screen-summary.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print(json.dumps(result,indent=2))
if failed:raise SystemExit(1)
