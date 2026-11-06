"""Build the owned JNI adapter against the locked MIT engine with an Android NDK."""
from pathlib import Path
import argparse,hashlib,json,os,shutil,subprocess

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('--source',type=Path,required=True)
parser.add_argument('--ndk',type=Path,required=True)
parser.add_argument('--work',type=Path,required=True)
parser.add_argument('--output',type=Path,required=True)
parser.add_argument('--cmake',default='cmake')
parser.add_argument('--abis',default='arm64-v8a,armeabi-v7a,x86_64')
args=parser.parse_args()
spec=json.loads((ROOT/'play-app/dependencies.lock.json').read_text())
head=subprocess.check_output(['git','-C',str(args.source),'rev-parse','HEAD'],text=True).strip()
assert head==spec['llama_cpp']['commit']
work=args.work.resolve();out=args.output.resolve();work.mkdir(parents=True,exist_ok=True);out.mkdir(parents=True,exist_ok=True)
files=[]
for abi in args.abis.split(','):
    build=work/abi
    command=[args.cmake,'-S',str(ROOT/'play-app/src/main/cpp'),'-B',str(build),'-G','Ninja',
        '-DCMAKE_BUILD_TYPE=Release','-DCMAKE_TOOLCHAIN_FILE='+str(args.ndk/'build/cmake/android.toolchain.cmake'),
        '-DANDROID_ABI='+abi,'-DANDROID_PLATFORM=android-26','-DANDROID_STL=c++_shared','-DLLAMA_SOURCE_DIR='+str(args.source.resolve())]
    subprocess.run(command,check=True)
    subprocess.run([args.cmake,'--build',str(build),'--target','luma_ai','--parallel','2'],check=True)
    target=out/abi;target.mkdir(exist_ok=True)
    shutil.copyfile(build/'out/libluma_ai.so',target/'libluma_ai.so')
    triple={'arm64-v8a':'aarch64-linux-android','armeabi-v7a':'arm-linux-androideabi','x86_64':'x86_64-linux-android'}[abi]
    host='windows-x86_64' if os.name=='nt' else 'linux-x86_64'
    runtime=args.ndk/'toolchains/llvm/prebuilt'/host/'sysroot/usr/lib'/triple/'libc++_shared.so'
    shutil.copyfile(runtime,target/'libc++_shared.so')
    for path in target.glob('*.so'):
        files.append(dict(file=path.relative_to(out).as_posix(),bytes=path.stat().st_size,sha256=hashlib.sha256(path.read_bytes()).hexdigest()))
notices=[]
for name in ['NOTICE','NOTICE.toolchain']:
    path=args.ndk/name
    if path.is_file():
        target=out/('NDK-'+name+'.txt');shutil.copyfile(path,target)
        notices.append(dict(file=target.name,sha256=hashlib.sha256(target.read_bytes()).hexdigest()))
receipt=dict(llama_commit=head,ndk='28.2.13676358',abis=args.abis.split(','),files=files,notices=notices,
    adapter_sources={name:hashlib.sha256((ROOT/'play-app/src/main/cpp'/name).read_text(encoding='utf8').encode()).hexdigest() for name in ['CMakeLists.txt','luma_ai.cpp']},
    reference_native_libraries_used=False,source_run=os.environ.get('GITHUB_SERVER_URL','https://github.com')+'/'+os.environ.get('GITHUB_REPOSITORY','utsavgarchar63/Clipboard-App')+'/actions/runs/'+os.environ.get('GITHUB_RUN_ID','local'))
(out/'NATIVE_BUILD.json').write_text(json.dumps(receipt,indent=2),encoding='utf8')
print(json.dumps(receipt,indent=2),flush=True)
