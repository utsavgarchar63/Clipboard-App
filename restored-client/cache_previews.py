"""Cache authorized public catalog artwork for reproducible offline UI review.

Only images on the recovered public asset host are fetched. API endpoints, provider
credentials, executable files, user data, theme entitlements and purchases are untouched.
"""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
import argparse
import hashlib
import json
import re
import urllib.request
import urllib.parse

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser();parser.add_argument('--project',type=Path,required=True)
parser.add_argument('--verified-cache',type=Path)
args=parser.parse_args();project=args.project.resolve()
if not project.is_relative_to((ROOT/'.restored-work').resolve()):raise SystemExit('Only a generated client project may be modified.')
assets=project/'assets';folder=assets/'offline_previews';folder.mkdir(exist_ok=True)
fields={'smallimg','bigimg','smallpreview','functionalityicon','sectionicon','sectionbannerpreview','thumbnail','icon','preview','previewimg','bigpreviewimg','previewsound'}
documents={};addresses=[]
def collect(value):
    if isinstance(value,dict):
        for key,item in value.items():
            if key.lower() in fields and isinstance(item,str):
                uri=urllib.parse.urlsplit(item)
                if uri.scheme=='https' and uri.hostname=='s3.growsolutions.tech' and uri.path.lower().endswith(('.jpg','.jpeg','.png','.webp','.gif')) and not uri.query:
                    addresses.append(item)
            collect(item)
    elif isinstance(value,list):
        for item in value:collect(item)
files=sorted(assets.glob('*.json'),key=lambda p:(p.name!='home_screen_static.json',p.name))
for file in files:
    try:documents[file]=json.loads(file.read_text(encoding='utf-8'))
    except (ValueError,UnicodeError):continue
    collect(documents[file])
addresses=list(dict.fromkeys(addresses))
verified = {item['url']: item for item in json.loads(args.verified_cache.read_text())['assets'] if item['cached']} if args.verified_cache else {}
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs):return None
def fetch(address):
    try:
        known=verified.get(address)
        if known and re.fullmatch(r'[a-f0-9]{64}\.(png|jpg|jpeg|webp|gif)', known['file']) and (folder/known['file']).is_file():
            data=(folder/known['file']).read_bytes()
            if len(data)==known['bytes'] and hashlib.sha256(data).hexdigest()==known['sha256']:
                return address,data,None
        request=urllib.request.Request(urllib.parse.quote(address,safe=':/%'),headers={'User-Agent':'Luma-Authorized-Asset-Review'})
        with urllib.request.build_opener(NoRedirect).open(request,timeout=20) as response:
            if response.status!=200 or not response.headers.get('Content-Type','').startswith('image/'):return address,None,'not an image'
            data=response.read(8*1024*1024+1)
        if len(data)>8*1024*1024:return address,None,'image exceeds bound'
        if not (data.startswith(b'\x89PNG') or data.startswith(b'\xff\xd8\xff') or data.startswith(b'GIF8') or (data.startswith(b'RIFF') and data[8:12]==b'WEBP')):return address,None,'invalid image signature'
        return address,data,None
    except Exception as error:return address,None,type(error).__name__
replacements={};receipts=[];total=0
with ThreadPoolExecutor(max_workers=4) as workers:
    futures=[workers.submit(fetch,address) for address in addresses]
    for future in as_completed(futures):
        address,data,error=future.result()
        if error:receipts.append({'url':address,'cached':False,'reason':error});continue
        if total+len(data)>160*1024*1024:
            receipts.append({'url':address,'cached':False,'reason':'total cache limit'});continue
        extension=Path(urllib.parse.urlsplit(address).path).suffix.lower()
        name=hashlib.sha256(address.encode()).hexdigest()+extension
        (folder/name).write_bytes(data);total+=len(data)
        replacements[address]='file:///android_asset/offline_previews/'+name
        receipts.append({'url':address,'cached':True,'file':name,'sha256':hashlib.sha256(data).hexdigest(),'bytes':len(data)})
def rewrite(value):
    if isinstance(value,str):return replacements.get(value,value)
    if isinstance(value,list):return [rewrite(item) for item in value]
    if isinstance(value,dict):return {key:rewrite(item) for key,item in value.items()}
    return value
for file,document in documents.items():file.write_text(json.dumps(rewrite(document),ensure_ascii=False,indent=2),encoding='utf-8')
(project/'PREVIEW_CACHE.json').write_text(json.dumps({'bytes':total,'cached':len(replacements),'attempted':len(addresses),'assets':receipts},indent=2),encoding='utf-8')
print(f'Cached {len(replacements)}/{len(addresses)} public catalog images ({total} bytes). Unavailable images remain recorded.')
