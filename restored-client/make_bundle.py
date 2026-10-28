"""Create and sign a structurally valid DRAFT AAB from the restored client APK.

Bundle conversion does not establish complete feature or release acceptance.
Readiness is recorded separately and this command performs no Play upload.
"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import tempfile
import zipfile

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('--apk',type=Path,required=True)
parser.add_argument('--aapt2',type=Path,required=True)
parser.add_argument('--bundletool',type=Path,required=True)
parser.add_argument('--output',type=Path,default=ROOT/'artifacts/LumaKeyboard-restored-DRAFT.aab')
parser.add_argument('--work-root',type=Path,default=Path(tempfile.gettempdir())/'luma-bundle-work')
args=parser.parse_args()
apk=args.apk.resolve();aapt=args.aapt2.resolve();bundletool=args.bundletool.resolve();output=args.output.resolve()
if output.exists():raise SystemExit('Output exists; choose a versioned output instead of replacing a prior bundle.')
delivery=(Path(tempfile.gettempdir())/'luma-delivery-artifacts').resolve()
if not any(output.is_relative_to(folder) for folder in [(ROOT/'artifacts').resolve(),delivery]):raise SystemExit('Bundle output must stay under artifacts or the isolated luma-delivery-artifacts temp directory.')
output.parent.mkdir(parents=True,exist_ok=True)
credentials=json.loads((ROOT/'.signing/credentials.json').read_text(encoding='utf-8'))
java=Path(os.environ['JAVA_HOME'])/'bin';suffix='.exe' if os.name=='nt' else ''
args.work_root.mkdir(parents=True,exist_ok=True)
work=Path(tempfile.mkdtemp(prefix='bundle-',dir=args.work_root.resolve()))
def run(*command,environment=None):
    result=subprocess.run(list(map(str,command)),capture_output=True,text=True,env=environment)
    if result.returncode:
        print(result.stdout,result.stderr);result.check_returncode()
    return result.stdout
proto=work/'proto.apk';module=work/'base.zip'
converter_info=subprocess.run([str(aapt),'version'],capture_output=True,text=True,check=True)
converter_version=(converter_info.stdout+converter_info.stderr).strip()
if not converter_version:raise ValueError('Asset packager did not report its version')
run(aapt,'convert','--output-format','proto','-o',proto,apk)
abis=set()
with zipfile.ZipFile(proto) as source,zipfile.ZipFile(module,'w',compression=zipfile.ZIP_DEFLATED) as target:
    names=source.namelist()
    if 'resources.pb' not in names:raise ValueError('AAPT2 did not produce protobuf resources')
    for item in source.infolist():
        name=item.filename
        if item.is_dir() or name=='resources.arsc' or re.fullmatch(r'META-INF/[^/]+\.(?:SF|RSA|DSA|EC|MF)',name,re.I) or name.startswith('stamp-cert'):continue
        if name=='AndroidManifest.xml':dest='manifest/AndroidManifest.xml'
        elif re.fullmatch(r'classes\d*\.dex',name):dest='dex/'+name
        elif name=='resources.pb' or name.startswith(('res/','assets/','lib/')):dest=name
        else:dest='root/'+name
        if name.startswith('lib/') and name.endswith('.so'):abis.add(name.split('/')[1])
        target.writestr(dest,source.read(item))
staged_bundle=work/'LumaKeyboard-DRAFT.aab'
config=work/'BundleConfig.json'
config.write_text(json.dumps({'optimizations':{'uncompress_native_libraries':{
    'enabled':True,'alignment':'PAGE_ALIGNMENT_16K'}}}),encoding='utf-8')
run(java/('java'+suffix),'-jar',bundletool,'build-bundle','--modules='+str(module),'--output='+str(staged_bundle),'--config='+str(config))
environment=dict(os.environ,LUMA_STORE_PASSWORD=credentials['store_password'],LUMA_KEY_PASSWORD=credentials['key_password'])
run(java/('jarsigner'+suffix),'-keystore',credentials['store_file'],'-storetype','PKCS12','-storepass:env','LUMA_STORE_PASSWORD','-keypass:env','LUMA_KEY_PASSWORD','-sigalg','SHA256withRSA','-digestalg','SHA-256',staged_bundle,credentials['alias'],environment=environment)
verification=run(java/('jarsigner'+suffix),'-verify',staged_bundle)
validation=run(java/('java'+suffix),'-jar',bundletool,'validate','--bundle='+str(staged_bundle))
bundle_config=run(java/('java'+suffix),'-jar',bundletool,'dump','config','--bundle='+str(staged_bundle))
if 'PAGE_ALIGNMENT_16K' not in bundle_config:raise ValueError('Bundle must request 16 KB native ZIP alignment')
shutil.copyfile(staged_bundle,output)
summary={'file':output.name,'bytes':output.stat().st_size,'sha256':hashlib.sha256(output.read_bytes()).hexdigest(),
 'source_apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'native_abis':sorted(abis),
 'asset_packager_version':converter_version,'asset_packager_sha256':hashlib.sha256(aapt.read_bytes()).hexdigest(),
 'bundletool_structural_validation':'passed','jar_signature_validation':'passed' if 'jar verified' in verification else verification.strip(),
 'native_zip_alignment_request':'PAGE_ALIGNMENT_16K',
 'signing_key':'New local upload key, not the research debug certificate','release_ready':False,
 'release_blockers':['Owned backend and provider integration','Play Console enrollment and app setup','Full runtime feature/parity acceptance','Matching 64-bit / 16 KB native dependencies' if 'arm64-v8a' not in abis else 'ARM64 / 16 KB runtime acceptance'],
 'warning':'DRAFT: structural validity and an upload signature do not establish Play acceptance or working online functionality.'}
(ROOT/'artifacts/bundle-summary.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
print(json.dumps(summary,indent=2))
