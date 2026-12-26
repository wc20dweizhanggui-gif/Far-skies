"""Build Far Skies on top of the unmodified Cubism binary."""
import os,sys,json,zipfile,hashlib,subprocess,shutil,concurrent.futures
from pathlib import Path
from tools.worlds import worlds
base=Path(sys.argv[1]).resolve()
os.chdir(Path(__file__).resolve().parent)
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
if digest(base)!='06a009a6ab0d1896c64f27726b5588ecf1337964d5001abc31046bc8922e41ee':sys.exit("Use the original Cubism 0.5.1 Fabric 26.4 JAR")
cache=Path('build/compile');cache.mkdir(exist_ok=True,parents=True)
def fetch(t):
 n,url,h=t;p=cache/n
 if not p.exists() or digest(p)!=h:
  subprocess.run(['curl','-fsSL','--retry','3',url,'-o',str(p)],check=True)
 if digest(p)!=h:raise ValueError(n)
 return p
def classpath():
 with concurrent.futures.ThreadPoolExecutor(8) as pool:deps=list(pool.map(fetch,json.loads(Path('tools/lock.json').read_text())))
 for name in ['fabric-loader.jar','api.jar']:
  with zipfile.ZipFile(cache/name) as z:
   for f in z.namelist():
    if f.startswith('META-INF/jars/') and f.endswith('.jar'):
     p=cache/Path(f).name;p.write_bytes(z.read(f));deps.append(p)
 return os.pathsep.join(map(str,[base,*deps]))
cp=os.getenv('FAR_SKIES_CP') or classpath()
cls=Path('build/classes')
if cls.exists():shutil.rmtree(cls)
cls.mkdir()
src=sorted(map(str,Path('src').rglob('*.java')))
subprocess.run(['javac','--release','25','-encoding','UTF-8','-proc:none','-cp',cp,'-d',str(cls),*src],check=True)
def encode(v):return json.dumps(v,indent=2,ensure_ascii=False).encode()
with zipfile.ZipFile(base) as z:
 data={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
 for k,v in worlds(z):data[k]=encode(v)
for root in [cls,Path('resources')]:
 for p in root.rglob('*'):
  if p.is_file():data[p.relative_to(root).as_posix()]=p.read_bytes()
m=json.loads(data['fabric.mod.json'])
m.update(name='Cubism • Far Skies',description='An expedition fork of Cubism by Coolpick. Explore a boundless galaxy aboard the Kestrel.',version='0.5.1+farskies.5')
m['contact'].pop('issues',None)
m['depends'].update({'minecraft':'>=26.4 <=26.4.1','fabric-api':'>=0.169.4'})
m['entrypoints']['main'].append('dev.farskies.FarSkies')
m['entrypoints']['client'].append('dev.farskies.client.FarClient')
m['mixins'].append('farskies.mixins.json')
data['fabric.mod.json']=encode(m)
data['LICENSE-Cubism.txt']=Path('LICENSE-Cubism.txt').read_bytes()
out=Path('build/cubism-far-skies-1.4.0-fabric-26.4.1.jar')
with zipfile.ZipFile(out,'w') as z:
 for n in sorted(data):z.writestr(zipfile.ZipInfo(n,(2026,12,20,0,0,0)),data[n],zipfile.ZIP_DEFLATED,compresslevel=7)
print(out,digest(out))
