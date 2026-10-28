"""Validate listing export specifications separately from release readiness."""
from pathlib import Path
import argparse
import hashlib
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser();parser.add_argument('--release',action='store_true');args=parser.parse_args()
errors=[];counts={};assets=[]
for name,limit in [('title',30),('short-description',80),('full-description',4000)]:
    text=(ROOT/f'store/listing/en-US/{name}.txt').read_text(encoding='utf-8').strip()
    counts[name]={'characters':len(text),'limit':limit}
    if not text or len(text)>limit:errors.append(name+' length')
for filename,size,mode in [('icon-512.png',(512,512),'RGBA'),('feature-graphic-1024x500.png',(1024,500),'RGB')]:
    path=ROOT/'store/assets'/filename
    with Image.open(path) as image:
        if image.size!=size or image.mode!=mode:errors.append(filename+' dimensions/color mode')
        if not image.info.get('icc_profile'):errors.append(filename+' missing color profile')
        if mode=='RGBA' and image.getchannel('A').getextrema()!=(255,255):errors.append(filename+' should remain opaque')
    if filename.startswith('icon') and path.stat().st_size>1024*1024:errors.append('icon file size')
    assets.append({'file':path.relative_to(ROOT).as_posix(),'bytes':path.stat().st_size,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
screenshots=list((ROOT/'store/screenshots/phone').glob('*.png'))
for path in screenshots:
    with Image.open(path) as image:
        if image.size!=(1080,1920) or image.mode!='RGB':errors.append(path.name+' screenshot format')
state=json.loads((ROOT/'store/RELEASE_STATUS.json').read_text())
blockers=[key for key in ['play_console_access','support_email','privacy_policy_url','owned_backend_configured','ai_provider_configured','gif_provider_configured','billing_products_configured','full_ui_parity_verified','all_features_verified','native_64bit_verified','native_16kb_verified','physical_device_verified','content_rights_verified','sdk_permission_runtime_review_verified'] if not state.get(key)]
if len(screenshots)<2:blockers.append('at least two verified replacement-app screenshots')
result={'listing_lengths':counts,'asset_checks_passed':not errors,'asset_errors':errors,'assets':assets,
        'phone_screenshots':len(screenshots),'release_ready':not errors and not blockers,'release_blockers':blockers,
        'note':'Asset format validation is separate from app functionality, native ABI, signing, policy, and Play account verification.'}
(ROOT/'store/validation.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print(json.dumps(result,indent=2))
if errors or (args.release and blockers):raise SystemExit(1)
