"""Create a new local upload key; credentials never enter Git or command arguments."""
from pathlib import Path
import csv
import hashlib
import io
import json
import os
import secrets
import shutil
import subprocess

ROOT=Path(__file__).resolve().parents[1]
private=ROOT/'.signing';key=private/'luma-upload.p12';credentials=private/'credentials.json'
if key.exists() or credentials.exists():raise SystemExit('Existing upload key retained; no replacement was generated.')
if subprocess.run(['git','check-ignore','--quiet','.signing/luma-upload.p12'],cwd=ROOT).returncode:raise SystemExit('Signing directory must be Git-ignored before key generation.')
private.mkdir(mode=0o700,exist_ok=True)
if os.name=='nt':
    account=subprocess.check_output(['whoami','/user','/fo','csv','/nh'],text=True)
    sid=list(csv.reader(io.StringIO(account.strip())))[0][1]
    subprocess.run(['icacls',str(private),'/inheritance:r','/grant:r','*'+sid+':(OI)(CI)F'],capture_output=True,check=True)
java=Path(os.environ['JAVA_HOME'])/'bin'
keytool=java/('keytool.exe' if os.name=='nt' else 'keytool')
password=secrets.token_urlsafe(48)
environment=dict(os.environ,LUMA_SIGN_PASSWORD=password)
subprocess.run([str(keytool),'-genkeypair','-keystore',str(key),'-storetype','PKCS12','-alias','luma-upload','-keyalg','RSA','-keysize','3072','-validity','10000','-dname','CN=Luma Keyboard Upload','-storepass:env','LUMA_SIGN_PASSWORD','-keypass:env','LUMA_SIGN_PASSWORD'],env=environment,check=True,capture_output=True)
credentials.write_text(json.dumps({'store_file':str(key),'alias':'luma-upload','store_password':password,'key_password':password},indent=2),encoding='utf-8')
if os.name!='nt':os.chmod(credentials,0o600);os.chmod(key,0o600)
certificate=subprocess.check_output([str(keytool),'-exportcert','-keystore',str(key),'-alias','luma-upload','-storepass:env','LUMA_SIGN_PASSWORD'],env=environment)
public=ROOT/'artifacts/upload-certificate.json'
public.write_text(json.dumps({'certificate_sha256':hashlib.sha256(certificate).hexdigest(),'alias':'luma-upload','key_algorithm':'RSA-3072','private_material_location':'.signing/ (ignored, local only)','play_enrollment':'not configured'},indent=2),encoding='utf-8')
print('New upload key created in the ignored .signing directory. Back up the key and credentials together. No password was printed.')
