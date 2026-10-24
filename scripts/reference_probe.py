"""Offline-only reference-app probe on a dedicated, disposable emulator."""
from pathlib import Path
import argparse
import base64
import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import time
import xml.etree.ElementTree as ET
import zipfile

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('mode',choices=['prepare','probe'])
parser.add_argument('--serial',default='emulator-5554')
parser.add_argument('--package',default='com.foto.ai.keyboard')
parser.add_argument('--apk',type=Path)
parser.add_argument('--output',default='reference-runtime')
parser.add_argument('--steps',type=int,default=36)
args=parser.parse_args()
TARGET=ROOT/'.tools/reference-source'
if args.mode=='prepare':
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    encrypted=(ROOT/'.github/fixtures/fotoai-2.5.5.xapk.aes').read_bytes()
    header=b'FOTOAIREF1'
    offset=len(header)
    if encrypted[:offset]!=header:raise ValueError('Unexpected encrypted fixture')
    key=base64.b64decode(os.environ['FOTOAI_REFERENCE_FIXTURE_KEY'],validate=True)
    data=AESGCM(key).decrypt(encrypted[offset:offset+12],encrypted[offset+12:],b'FotoAI-reference-v1')
    receipt=json.loads((ROOT/'reference/encrypted-fixture.json').read_text())
    if hashlib.sha256(data).hexdigest()!=receipt['source_sha256']:raise ValueError('Reference hash mismatch')
    TARGET.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        apks=[item for item in archive.infolist() if item.filename.endswith('.apk')]
        if len(apks)!=3:raise ValueError('Expected exactly three supplied split APKs')
        for item in apks:
            if Path(item.filename).name!=item.filename or item.file_size>80*1024*1024:raise ValueError('Unsafe reference entry')
            (TARGET/item.filename).write_bytes(archive.read(item))
    print('Reference fixture authenticated and three split APKs prepared.')
    raise SystemExit(0)

if not args.serial.startswith('emulator-'):raise SystemExit('Probe requires an explicitly isolated emulator.')
ADB=shutil.which('adb')
if not ADB:raise SystemExit('adb is required')
OUT=(ROOT/'artifacts'/args.output).resolve()
if not OUT.is_relative_to((ROOT/'artifacts').resolve()):raise SystemExit('Evidence output must stay under artifacts.')
OUT.mkdir(parents=True,exist_ok=True)
def adb(*command,check=True):
    result=subprocess.run([ADB,'-s',args.serial,*map(str,command)],capture_output=True,timeout=180)
    if check and result.returncode:
        print(result.stdout.decode(errors='replace'),result.stderr.decode(errors='replace'),flush=True)
        result.check_returncode()
    return result

def capture(step):
    adb('shell','uiautomator','dump','/sdcard/reference-window.xml',check=False)
    content=adb('shell','cat','/sdcard/reference-window.xml',check=False).stdout
    (OUT/f'{step:02d}.xml').write_bytes(content)
    (OUT/f'{step:02d}.png').write_bytes(adb('exec-out','screencap','-p').stdout)
    try:tree=ET.fromstring(content)
    except ET.ParseError:return []
    nodes=[dict(node.attrib) for node in tree.iter('node')]
    return nodes

# Keep the supplied application and all embedded SDKs offline during observation.
adb('shell','svc','wifi','disable');adb('shell','svc','data','disable')
adb('shell','settings','put','global','airplane_mode_on','1')
adb('shell','input','keyevent','82')
if args.apk:adb('install','-r',args.apk.resolve())
else:adb('install-multiple','-r',*sorted(TARGET.glob('*.apk')))
abi=adb('shell','getprop','ro.product.cpu.abilist').stdout.decode().strip()
adb('logcat','-c')
launch=adb('shell','am','start','-W','-n',args.package+'/com.grow.fotoaikeyboard.activity.SplashActivity',check=False)
events=[{'action':'launch','result':launch.stdout.decode(errors='replace'),'emulator_abis':abi,'network':'offline'}]
time.sleep(35)
visited=set()
ime_setup_done=False
if not 1 <= args.steps <= 60:raise SystemExit('Observation steps must be between 1 and 60.')
for step in range(args.steps):
    nodes=capture(step)
    labels=[n.get('text') or n.get('content-desc') for n in nodes if n.get('text') or n.get('content-desc')]
    events.append({'step':step,'visible_labels':labels})
    choices=['leave','continue','next','get started','start','skip','done','english (english)','not now']
    candidate=None
    for name in ['conNext','ivNext']:
        candidate=next((n for n in nodes if n.get('resource-id')==args.package+':id/'+name and n.get('enabled')=='true'),None)
        if candidate:break
    if any(n.get('resource-id')==args.package+':id/tvActionButton' for n in nodes) and not ime_setup_done:
        for action in ['enable','set']:
            result=adb('shell','ime',action,args.package+'/com.grow.fotoaikeyboard.keyboardBase.latin.LatinIME',check=False)
            events.append({'action':'ime '+action,'result':(result.stdout+result.stderr).decode(errors='replace')})
        ime_setup_done=True
        # The source updates setup state in onWindowFocusChanged. Return from Recents
        # after the explicit emulator setup so this callback observes the new IME.
        activity_dump=adb('shell','dumpsys','activity','activities').stdout.decode(errors='replace')
        task=re.search(re.escape(args.package)+r'/\S+\s+t(\d+)',activity_dump)
        adb('shell','input','keyevent','187');time.sleep(1)
        if task:
            focused=adb('shell','am','task','focus',task.group(1),check=False)
            events.append({'action':'restore app task focus','result':(focused.stdout+focused.stderr).decode(errors='replace')})
        else:
            adb('shell','monkey','-p',args.package,'-c','android.intent.category.LAUNCHER','1',check=False)
        time.sleep(2)
        continue
    if any(n.get('resource-id')==args.package+':id/tvActionButton' for n in nodes):
        candidate=next(n for n in nodes if n.get('resource-id')==args.package+':id/tvActionButton')
    for label in choices:
        if candidate:break
        candidate=next((n for n in nodes if (n.get('text','').strip().lower()==label or n.get('content-desc','').strip().lower()==label) and n.get('enabled')=='true' and n.get('bounds')),None)
        if candidate:break
    if not candidate:
        for name in ['navigation_home','navigation_themes','navigation_diy','navigation_store','navigation_profile']:
            candidate=next((n for n in nodes if n.get('resource-id')==args.package+':id/'+name and name not in visited),None)
            if candidate:visited.add(name);break
    if candidate:
        bounds=list(map(int,re.findall(r'\d+',candidate['bounds'])))
        if len(bounds)==4:
            x1,y1,x2,y2=bounds;adb('shell','input','tap',(x1+x2)//2,(y1+y2)//2)
            events.append({'step':step,'action':'tap','label':candidate.get('text') or candidate.get('content-desc'),'resource_id':candidate.get('resource-id')})
    else:
        if visited:adb('shell','input','keyevent','4')
        time.sleep(5)
    time.sleep(2)
(OUT/'events.json').write_text(json.dumps(events,indent=2,ensure_ascii=False),encoding='utf-8')
crashes=adb('logcat','-b','crash','-d').stdout
(OUT/'crashes.txt').write_bytes(crashes)
if args.package.encode() in crashes:raise SystemExit('The observed client crashed; see crashes.txt.')
print('Reference observation saved. These captures do not establish online feature parity.')
