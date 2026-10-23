"""Import authorized UI/content references without credentials or executable SDK code.

The caller supplies the decoded workspace. Each imported file has a SHA-256 receipt.
Resource names are prefixed so the working keyboard core remains independently buildable.
"""
from pathlib import Path
import argparse
import copy
import hashlib
import json
import re
import shutil
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--reference-root', type=Path, required=True)
parser.add_argument('--resources-only', action='store_true')
args = parser.parse_args()
REF = args.reference_root.resolve()
RES = ROOT/'reference/library/res'
ASSETS = ROOT/'reference/library/assets/reference'
ET.register_namespace('android', 'http://schemas.android.com/apk/res/android')
ET.register_namespace('app', 'http://schemas.android.com/apk/res-auto')
pattern = re.compile(r'@(?:\+)?([A-Za-z_]+)/([A-Za-z0-9_.$]+)')
library_styles = ('Widget.', 'TextAppearance.', 'ThemeOverlay.', 'Platform.', 'Base.Widget.',
                  'Base.TextAppearance.', 'Base.ThemeOverlay.', 'Theme.Material', 'Theme.AppCompat')
roots = ['activity_home','fragment_home','fragment_themes','item_theme_preview',
         'item_home_default_look','item_home_app_functions','item_home_app_function_horizontal',
         'item_home_app_function_horizontal_img','item_home_app_function_vertical',
         'item_home_app_function_vertical_img','item_home_banner','item_home_stickers',
         'item_home_sticker_horizontal','item_home_sticker_vertical','item_theme_store_sub_type',
         'item_theme_store_color']
extra_drawables = ['menu_home_selector','menu_theme_selector','menu_diy_selector',
 'menu_store_selector','menu_profile_selector','ic_search','ic_setting','ic_nav',
 'ic_home_premium','ic_back','ic_right_arrow']
index = {}
for base in [REF/'apktool/base/res', REF/'apktool/config.xhdpi/res']:
    for folder in sorted(base.iterdir()):
        if not folder.is_dir(): continue
        kind = folder.name.split('-')[0]
        if kind == 'values':
            for file in sorted(folder.glob('*.xml')):
                try: tree = ET.parse(file)
                except ET.ParseError: continue
                for element in tree.getroot():
                    name = element.get('name')
                    if not name or element.tag in ['public','declare-styleable','attr']: continue
                    typ = element.get('type') if element.tag == 'item' else element.tag
                    index.setdefault((typ,name),[]).append((folder.name,file,element))
        else:
            for file in sorted(folder.iterdir()):
                if not file.is_file(): continue
                name = file.name.split('.')[0]
                index.setdefault((kind,name),[]).append((folder.name,file,None))

selected = set()
queue = [('layout',name) for name in roots]
queue += [('drawable',name) for name in extra_drawables if ('drawable',name) in index]
missing = set()
def external(key):
    return key[0] == 'attr' or (key[0]=='style' and key[1].startswith(library_styles))
while queue:
    key = queue.pop()
    if key in selected or external(key): continue
    if key not in index:
        if key[0] == 'id': selected.add(key)
        else: missing.add(key)
        continue
    selected.add(key)
    for qualifier,file,element in index[key]:
        text = ET.tostring(element,encoding='unicode') if element is not None else (
            file.read_text(encoding='utf-8') if file.suffix=='.xml' else '')
        queue.extend(pattern.findall(text))

def rewrite(text):
    text = pattern.sub(lambda m:'@'+m.group(1)+'/ref_'+m.group(2)
                       if (m.group(1),m.group(2)) in selected else m.group(),text)
    return re.sub(r'constraint_referenced_ids="([^"]+)"',lambda m:
        'constraint_referenced_ids="'+','.join('ref_'+n.strip() for n in m.group(1).split(','))+'"',text)

receipts=[]
values={}
for typ,name in sorted(selected):
    variants=index.get((typ,name),[])
    if typ=='id' and not variants:
        values.setdefault('values',ET.Element('resources')).append(
            ET.Element('item',{'type':'id','name':'ref_'+name}))
    for qualifier,file,element in variants:
        if element is not None:
            clone=copy.deepcopy(element);clone.set('name','ref_'+name)
            text=rewrite(ET.tostring(clone,encoding='unicode'))
            values.setdefault(qualifier,ET.Element('resources')).append(ET.fromstring(text))
        else:
            target=RES/qualifier/('ref_'+file.name)
            target.parent.mkdir(parents=True,exist_ok=True)
            if file.suffix=='.xml':
                text=rewrite(file.read_text(encoding='utf-8'))
                text=text.replace('com.example.basemodule.utils.shimmer.ShimmerFrameLayout','FrameLayout')
                target.write_text(text,encoding='utf-8')
            else: shutil.copyfile(file,target)
        receipts.append({'source':file.relative_to(REF).as_posix(),
                         'sha256':hashlib.sha256(file.read_bytes()).hexdigest(),
                         'resource':typ+'/'+name})
for qualifier,tree in values.items():
    target=RES/qualifier/'reference_import.xml';target.parent.mkdir(parents=True,exist_ok=True)
    ET.indent(tree);ET.ElementTree(tree).write(target,encoding='utf-8',xml_declaration=True)

ASSETS.mkdir(parents=True,exist_ok=True)
allowed_catalogs=['themes_static.json','themes_color_category_static.json','home_screen_static.json',
 'diy_auto_static.json','diy_bg_collection_static.json','diy_effect_static.json','diy_fonts_static.json',
 'diy_keys_static.json','diy_lens_static.json','diy_sound_static.json','app_language_data.json',
 'sticker_static.json','ai_avatar_category_static.json','ai_avatar_packs_static.json',
 'ai_face_stickers_static.json','gif_static.json','emoji.db']
for name in ([] if args.resources_only else allowed_catalogs):
    src=REF/'raw/com.foto.ai.keyboard/assets'/name
    shutil.copyfile(src,ASSETS/name)
    receipts.append({'source':src.relative_to(REF).as_posix(),
                     'target':'assets/reference/'+name,'sha256':hashlib.sha256(src.read_bytes()).hexdigest()})
for folder in ([] if args.resources_only else ['Default','Dual Vibes','default_key','diy_default','diy_love','Google Emoji']):
    source=REF/'reference_assets'/folder
    for src in source.rglob('*'):
        if not src.is_file():continue
        dst=ASSETS/'packs'/src.relative_to(REF/'reference_assets')
        dst.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(src,dst)
        receipts.append({'source':src.relative_to(REF).as_posix(),
                         'target':dst.relative_to(ROOT).as_posix(),
                         'sha256':hashlib.sha256(src.read_bytes()).hexdigest()})
out=ROOT/'reference';out.mkdir(exist_ok=True)
if args.resources_only and (out/'import-receipt.json').exists():
    for entry in json.loads((out/'import-receipt.json').read_text())['files']:
        if 'target' not in entry:continue
        if entry['target'].startswith('assets/'):entry['target']='reference/library/'+entry['target']
        receipts.append(entry)
(out/'import-receipt.json').write_text(json.dumps({'resource_count':len(selected),
 'unresolved_resources':[list(x) for x in sorted(missing)],'files':receipts},indent=2),encoding='utf-8')
print(json.dumps({'resources':len(selected),'files':len(receipts),'unresolved':sorted(missing)},indent=2))
