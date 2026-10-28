"""Build a dependency-free instrumentation APK with the Android command-line tools."""
from pathlib import Path
import os,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[2]
sdk=Path(os.environ['ANDROID_HOME']);java=Path(os.environ['JAVA_HOME'])/'bin'
tools=sdk/'build-tools/35.0.0';android=sdk/'platforms/android-36/android.jar'
out=ROOT/'.tools/client-qa-build';out.mkdir(parents=True,exist_ok=True)
classes=out/'classes';classes.mkdir(exist_ok=True);dex=out/'dex';dex.mkdir(exist_ok=True)
def run(*command):subprocess.run(list(map(str,command)),check=True)
def tool(name):
    suffix=('.bat' if name in ['d8','apksigner'] else '.exe') if os.name=='nt' else ''
    return tools/(name+suffix)
source=ROOT/'restored-client/qa'
run(java/'javac','-source','17','-target','17','-cp',android,'-d',classes,*sorted(source.glob('*.java')))
run(java/'jar','--create','--file',out/'classes.jar','-C',classes,'.')
run(tool('d8'),'--lib',android,'--min-api','26','--output',dex,out/'classes.jar')
run(tool('aapt'),'package','-f','-M',source/'AndroidManifest.xml','-I',android,'-F',out/'qa-unsigned.apk')
with zipfile.ZipFile(out/'qa-unsigned.apk','a') as archive:archive.write(dex/'classes.dex','classes.dex')
run(tool('zipalign'),'-f','4',out/'qa-unsigned.apk',out/'qa-aligned.apk')
run(tool('apksigner'),'sign','--ks',ROOT/'.tools/research-debug.p12','--ks-key-alias','research','--ks-pass','pass:android','--key-pass','pass:android','--out',out/'client-qa.apk',out/'qa-aligned.apk')
print('Test APK:',out/'client-qa.apk')
