"""Fetch pinned, licensed build inputs. No reference APK, keys or accounts are read."""
from pathlib import Path
import argparse,hashlib,json,shutil,subprocess,urllib.request

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('--work',type=Path,default=ROOT/'.tools/play-deps')
args=parser.parse_args();work=args.work.resolve();work.mkdir(parents=True,exist_ok=True)
lock=json.loads((ROOT/'play-app/dependencies.lock.json').read_text())
native=work/'llama.cpp';spec=lock['llama_cpp']
if not native.exists():
    subprocess.run(['git','init',str(native)],check=True)
    subprocess.run(['git','-C',str(native),'remote','add','origin',spec['repository']],check=True)
    subprocess.run(['git','-C',str(native),'fetch','--depth','1','origin',spec['commit']],check=True)
    subprocess.run(['git','-C',str(native),'checkout','--detach','FETCH_HEAD'],check=True)
head=subprocess.check_output(['git','-C',str(native),'rev-parse','HEAD'],text=True).strip()
assert head==spec['commit'],'Native source revision differs from the lock'
assert subprocess.check_output(['git','-C',str(native),'remote','get-url','origin'],text=True).strip()==spec['repository']
model=lock['writing_model'];assets=work/'model-assets';target=assets/model['asset'];target.parent.mkdir(parents=True,exist_ok=True)
if not target.exists():
    url=f"https://huggingface.co/{model['repository']}/resolve/{model['revision']}/{model['file']}?download=true"
    partial=target.with_suffix('.partial');count=0;digest=hashlib.sha256()
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'LumaKeyboard-build/1.0'}),timeout=60) as response,partial.open('wb') as output:
        while data:=response.read(1024*1024):
            count+=len(data)
            if count>model['bytes']:raise ValueError('Model exceeds its pinned size')
            output.write(data);digest.update(data)
            if count%(16*1024*1024)==0:print('Model download:',count,'/',model['bytes'],flush=True)
    assert count==model['bytes'] and digest.hexdigest()==model['sha256'],'Model download integrity failure'
    partial.replace(target)
with target.open('rb') as stream:actual=hashlib.file_digest(stream,'sha256').hexdigest()
assert target.stat().st_size==model['bytes'] and actual==model['sha256']
licenses=ROOT/'play-app/src/main/assets/licenses';licenses.mkdir(parents=True,exist_ok=True)
shutil.copyfile(native/'LICENSE',licenses/'llama.cpp-MIT.txt')
apache=licenses/'Apache-2.0.txt'
if not apache.exists():
    with urllib.request.urlopen('https://www.apache.org/licenses/LICENSE-2.0.txt',timeout=30) as response:apache.write_bytes(response.read(30000))
report=dict(llama_source=str(native),model_assets=str(assets),native_commit=head,model_sha256=actual,model_bytes=target.stat().st_size,reference_input_used=False)
(work/'PREPARED.json').write_text(json.dumps(report,indent=2),encoding='utf8')
print(json.dumps(report,indent=2),flush=True)
