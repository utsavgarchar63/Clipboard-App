"""Generate a complete declared-screen and layout inventory from decoded evidence."""
from pathlib import Path
import argparse
import hashlib
import json
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser();parser.add_argument('--reference-root',type=Path,required=True)
args=parser.parse_args();ref=args.reference_root.resolve();android='{http://schemas.android.com/apk/res/android}'
out=ROOT/'reference';out.mkdir(exist_ok=True)
manifest=ET.parse(ref/'apktool/base/AndroidManifest.xml').getroot()
screens=[]
for element in manifest.find('application'):
    if element.tag not in ['activity','activity-alias','service','receiver','provider']:continue
    name=element.get(android+'name','')
    file=ref/'jadx/sources'/Path(name.replace('.','/')+'.java')
    screens.append({'kind':element.tag,'class':name,'exported':element.get(android+'exported'),
                    'permission':element.get(android+'permission'),
                    'source':file.relative_to(ref).as_posix() if file.exists() else None,
                    'runtime_status':'not comprehensively tested'})
layouts=[]
for file in sorted((ref/'apktool/base/res').glob('layout*/*.xml')):
    root=ET.parse(file).getroot()
    layouts.append({'source':file.relative_to(ref).as_posix(),
     'sha256':hashlib.sha256(file.read_bytes()).hexdigest(),
     'view_count':sum(1 for _ in root.iter()),
     'views_with_ids':sum(1 for x in root.iter() if x.get(android+'id')),
     'text_resources':sorted(set(x.get(android+'text') for x in root.iter() if x.get(android+'text'))),
     'custom_views':sorted(set(x.tag for x in root.iter() if x.tag.startswith('com.')))})
report={'reference_package':'com.foto.ai.keyboard','reference_version':'2.5.5',
        'components':screens,'layouts':layouts,
        'coverage_note':'All declared components and decoded layout files inventoried. Inventory does not establish runtime correctness or full source recovery.'}
(out/'screen-inventory.json').write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
summary=['# Declared component review','',
 'Generated from the supplied decoded manifest. Every row is an inventory entry, not a passing test.','',
 '| Kind | Component | Decompiled Java available | Runtime status |','|---|---|---|---|']
for item in screens:summary.append(f"| {item['kind']} | `{item['class']}` | {'Yes' if item['source'] else 'No'} | Not comprehensively tested |")
(out/'COMPONENTS.md').write_text('\n'.join(summary)+'\n',encoding='utf-8')
print(f'Inventoried {len(screens)} declared components and {len(layouts)} layout variants.')
