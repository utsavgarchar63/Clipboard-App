"""Prepare a source-faithful client from the user's authorized decoded app.

Generated smali, original SDK configuration and binaries stay outside Git. The recipe,
input hashes and modifications are reviewable. Bundled catalogs and the public
asset host are available; backend implementation and native source are not recovered.
"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from build_template import build as build_template
from offline_catalogs import apply as apply_offline_catalogs
from bootstrap.prepare_assets import prepare as prepare_bootstrap_assets
from offline_transport import apply as apply_offline_transport
from native_support import prepare as prepare_native_support
from offline_diy import apply as apply_offline_diy
from offline_store import apply as apply_offline_store
from offline_theme_details import apply as apply_offline_theme_details
from keyboard_features import apply as apply_keyboard_features
from clipboard_features import apply as apply_clipboard_features
from offline_search import apply as apply_offline_search
from branding import rebrand_text, finish as finish_branding
from local_font_support import apply as apply_local_font_support
from emoji_fallback import apply as apply_emoji_fallback
from licensed_free_themes import apply as apply_licensed_free_themes
from services_config import prepare as prepare_services
from owned_themes import apply as apply_owned_themes
from ime_lifecycle import apply as apply_ime_lifecycle

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('--reference-root',type=Path,required=True)
parser.add_argument('--application-id',default='com.lumakeys.android.restored')
parser.add_argument('--output',type=Path,default=ROOT/'.restored-work/client')
args=parser.parse_args()
reference=args.reference_root.resolve();out=args.output.resolve()
if not re.fullmatch(r'[a-z][a-z0-9_]*(?:\.[a-z][a-z0-9_]*){2,}',args.application_id):raise ValueError('Invalid application ID')
if out.exists():raise SystemExit('Output already exists; choose a new output path to preserve previous builds.')
if not out.is_relative_to((ROOT/'.restored-work').resolve()):raise SystemExit('Generated source must stay in the ignored .restored-work directory.')
source=reference/'apktool/base'
print('Copying recovered source into an isolated build directory...',flush=True)
out.mkdir(parents=True)
if os.name=='nt':
    # Use bounded parallel native copying for the 35,000 recovered files. This
    # copies into the new output; it neither mirrors/deletes nor links originals.
    copied=subprocess.run(['robocopy',str(source),str(out),'/E','/MT:16','/R:1','/W:0',
        '/XJ','/NFL','/NDL','/NJH','/NJS','/XD',*[str(source/name) for name in ['build','dist','original']]],
        capture_output=True,text=True,errors='replace')
    if copied.returncode>=8:raise RuntimeError('Recovered source copy failed: '+copied.stdout[-3000:])
else:
    for entry in source.iterdir():
        if entry.name in ['build','dist','original']:continue
        target=out/entry.name
        if entry.is_dir():shutil.copytree(entry,target)
        else:shutil.copyfile(entry,target)
settings=out/'apktool.yml'
settings_text=settings.read_text(encoding='utf-8')
if '\n- so\n' not in settings_text:
    settings_text=settings_text.replace('doNotCompress:\n','doNotCompress:\n- so\n')
    settings.write_text(settings_text,encoding='utf-8')
settings_text=settings.read_text(encoding='utf-8')
settings_text, version_count=re.subn(r'(?m)^(\s*versionCode:)\s*.*$',r'\g<1> 110',settings_text)
settings_text, name_count=re.subn(r'(?m)^(\s*versionName:)\s*.*$',r'\g<1> 2.5.5-luma.14',settings_text)
if version_count!=1 or name_count!=1:raise ValueError('Expected source version metadata')
settings.write_text(settings_text,encoding='utf-8')
# Density/ABI splits supply assets omitted from the base APK. Public IDs remain stable.
for split in ['config.xhdpi','config.armeabi_v7a']:
    folder=reference/'apktool'/split
    for kind in ['res','lib']:
        source_folder=folder/kind
        if not source_folder.exists():continue
        for file in source_folder.rglob('*'):
            if not file.is_file() or (kind=='res' and file.parent.name.startswith('values')):continue
            target=out/kind/file.relative_to(source_folder)
            target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(file,target)
prepare_native_support(out)
template_path=out/'assets/DefaultTheme/Default.zip'
template_source_hash=hashlib.sha256(template_path.read_bytes()).hexdigest()
template_receipt=build_template(template_path,template_path)
template_receipt['source_sha256']=template_source_hash
(out/'TEMPLATE.json').write_text(json.dumps(template_receipt,indent=2),encoding='utf-8')
prepare_bootstrap_assets(out)
changes=['assets/DefaultTheme/Default.zip']
for folder in [out/'res',*out.glob('smali*')]:
    for file in folder.rglob('*'):
        if file.suffix not in ['.xml','.smali']:continue
        text=file.read_text(encoding='utf-8')
        updated=text.replace('com.foto.ai.keyboard',args.application_id)
        if file.name=='strings.xml':
            updated=updated.replace('#FotoAI Keyboard','Luma Keyboard').replace('FotoAI Keyboard','Luma Keyboard').replace('FotoAI','Luma')
            updated=updated.replace('Enable to&lt;b&gt;','Enable &lt;b&gt;').replace('Enable to&lt;b>','Enable &lt;b>')
        updated=rebrand_text(file, updated)
        if text!=updated:
            file.write_text(updated,encoding='utf-8')
            changes.append(file.relative_to(out).as_posix())
brand_receipt=finish_branding(out, ROOT/'store/assets/icon-512.png', '2.5.5-luma.14 (110)')
changes.extend(item['path'] for item in brand_receipt['changes'] if item['path'] not in changes)
licensed_receipt=apply_licensed_free_themes(out)
changes.extend(item['path'] for item in licensed_receipt['changes'] if item['path'] not in changes)
owned_receipt=apply_owned_themes(out)
for owned_path in ['assets/themes_static.json','assets/themes_color_category_static.json','assets/luma_my_themes.json']:
    if owned_path not in changes:changes.append(owned_path)
catalog_receipt=apply_offline_catalogs(out)
changes.extend(item['path'] for item in catalog_receipt['changes'] if item['path'] not in changes)
diy_receipt=apply_offline_diy(out)
changes.extend(item['path'] for item in diy_receipt['changes'] if item['path'] not in changes)
theme_receipt=apply_offline_theme_details(out)
changes.extend(item['path'] for item in theme_receipt['changes'] if item['path'] not in changes)
store_receipt=apply_offline_store(out)
changes.extend(item['path'] for item in store_receipt['changes'] if item['path'] not in changes)
keyboard_receipt=apply_keyboard_features(out)
changes.append(keyboard_receipt['path'])
clipboard_receipt=apply_clipboard_features(out)
changes.extend(item['path'] for item in clipboard_receipt['changes'] if item['path'] not in changes)
search_receipt=apply_offline_search(out)
changes.extend(item['path'] for item in search_receipt['changes'] if item['path'] not in changes)
font_receipt=apply_local_font_support(out)
changes.extend(item['path'] for item in font_receipt['changes'] if item['path'] not in changes)
emoji_receipt=apply_emoji_fallback(out)
changes.append(emoji_receipt['path'])
lifecycle_receipt=apply_ime_lifecycle(out)
if lifecycle_receipt['path'] not in changes:changes.append(lifecycle_receipt['path'])
transport_receipt=apply_offline_transport(out)
changes.append(transport_receipt['path'])
ET.register_namespace('android','http://schemas.android.com/apk/res/android')
android='{http://schemas.android.com/apk/res/android}'
manifest=out/'AndroidManifest.xml'
text=manifest.read_text(encoding='utf-8').replace('com.foto.ai.keyboard',args.application_id)
tree=ET.ElementTree(ET.fromstring(text));root=tree.getroot()
root.set('package',args.application_id)
for attribute in ['requiredSplitTypes','splitTypes']:root.attrib.pop(android+attribute,None)
for child in list(root):
    if child.tag=='uses-split':root.remove(child)
    if child.tag=='uses-permission' and child.get(android+'name') in [
        'android.permission.CHANGE_NETWORK_STATE',
        'android.permission.CHANGE_WIFI_STATE']:
        root.remove(child)
application=root.find('application')
if not any(child.get(android+'name')=='android.permission.INTERNET' for child in root.findall('uses-permission')):
    ET.SubElement(root,'uses-permission',{android+'name':'android.permission.INTERNET'})
application.set(android+'networkSecurityConfig','@xml/luma_network_security')
application.set(android+'usesCleartextTraffic','false')
network=out/'res/xml/luma_network_security.xml';network.parent.mkdir(exist_ok=True)
ai_host=prepare_services(out, ROOT/'.signing/services.json')
network.write_text('''<network-security-config>
<base-config cleartextTrafficPermitted="false"><trust-anchors><certificates src="@raw/luma_deny_anchor" /></trust-anchors></base-config>
<domain-config cleartextTrafficPermitted="false"><domain includeSubdomains="false">s3.growsolutions.tech</domain><trust-anchors><certificates src="system" /></trust-anchors></domain-config>
</network-security-config>''',encoding='utf-8')
if ai_host and ai_host!='s3.growsolutions.tech':
    network_tree=ET.parse(network)
    domain_config=ET.SubElement(network_tree.getroot(),'domain-config',{'cleartextTrafficPermitted':'false'})
    ET.SubElement(domain_config,'domain',{'includeSubdomains':'false'}).text=ai_host
    ET.SubElement(ET.SubElement(domain_config,'trust-anchors'),'certificates',{'src':'system'})
    ET.indent(network_tree);network_tree.write(network,encoding='utf-8')
anchor=out/'res/raw/luma_deny_anchor.pem';anchor.parent.mkdir(exist_ok=True)
shutil.copyfile(ROOT/'restored-client/network/deny-anchor.pem',anchor)
for name in ['firebase_analytics_collection_enabled','firebase_crashlytics_collection_enabled','firebase_messaging_auto_init_enabled','google_analytics_adid_collection_enabled','com.facebook.sdk.AutoInitEnabled','com.facebook.sdk.AutoLogAppEventsEnabled','com.facebook.sdk.AdvertiserIDCollectionEnabled']:
    previous=next((m for m in application.findall('meta-data') if m.get(android+'name')==name),None)
    if previous is None:previous=ET.SubElement(application,'meta-data',{android+'name':name})
    previous.set(android+'value','false');previous.attrib.pop(android+'resource',None)
ET.SubElement(application,'provider',{
    android+'name':'com.lumakeys.bootstrap.BootstrapProvider',
    android+'authorities':args.application_id+'.bundled_defaults',
    android+'exported':'false',android+'initOrder':'100'})
for child in list(application):
    if child.tag=='meta-data' and child.get(android+'name') in ['com.android.vending.splits.required','com.android.vending.splits','com.android.stamp.source','com.android.stamp.type']:
        application.remove(child)
# The recovered keyboard resolves its resource package from ApplicationInfo.labelRes.
# A literal label sets labelRes=0 and crashes the real IME when its layout loads.
application.set(android+'label','@string/app_name')
application.set(android+'allowBackup','false')
notification=out/'res/drawable/luma_notification.xml'
notification.parent.mkdir(exist_ok=True)
notification.write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
<path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.8" android:pathData="M4,5 L20,5 Q22,5 22,7 L22,17 Q22,19 20,19 L4,19 Q2,19 2,17 L2,7 Q2,5 4,5 Z" />
<path android:fillColor="#FFFFFFFF" android:pathData="M5,8h2v2h-2z M9,8h2v2h-2z M13,8h2v2h-2z M17,8h2v2h-2z M5,12h2v2h-2z M9,12h2v2h-2z M13,12h2v2h-2z M17,12h2v2h-2z M7,16h10v1h-10z" />
</vector>''',encoding='utf-8')
for metadata in application.findall('meta-data'):
    if metadata.get(android+'name')=='com.google.firebase.messaging.default_notification_icon':
        metadata.set(android+'resource','@drawable/luma_notification')
        metadata.attrib.pop(android+'value',None)
ET.indent(tree);tree.write(manifest,encoding='utf-8',xml_declaration=True)
icon=ROOT/'store/assets/icon-512.png'
if icon.exists():
    target=out/'res/drawable-nodpi/luma_brand_icon.png';target.parent.mkdir(exist_ok=True)
    shutil.copyfile(icon,target)
    application.set(android+'icon','@drawable/luma_brand_icon')
    application.set(android+'roundIcon','@drawable/luma_brand_icon')
    tree.write(manifest,encoding='utf-8',xml_declaration=True)
receipt={'application_id':args.application_id,'network_permission':True,
 'allowed_public_asset_host':'s3.growsolutions.tech','cleartext_traffic':False,
 'client_source':'Recovered smali and resources; not a re-created approximate UI',
 'source_package':'com.foto.ai.keyboard','source_version':'2.5.5',
 'native_abis':['armeabi-v7a','arm64-v8a'],'changed_files':changes,
 'manifest_sha256':hashlib.sha256(manifest.read_bytes()).hexdigest(),
 'release_ready':False,'missing':['Owned backend and provider configuration','ARM64 / 16 KB runtime acceptance','Play Console account and release verification']}
(out/'RESTORATION.json').write_text(json.dumps(receipt,indent=2),encoding='utf-8')
print('Prepared:',out,flush=True)
print('Build with the pinned Apktool 3.0.3. Public asset downloads enabled; not a Play release.',flush=True)
