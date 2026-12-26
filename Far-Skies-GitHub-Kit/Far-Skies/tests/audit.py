"""Validate release structure, linkages and presets after running build.py."""
from pathlib import Path
import json,hashlib,zipfile,struct
root=Path(__file__).resolve().parents[1]
binary=root/'build/cubism-far-skies-1.4.0-fabric-26.4.1.jar'
with zipfile.ZipFile(binary) as jar:
 def read(name):return json.loads(jar.read(name))
 assert jar.testzip() is None
 files=set(jar.namelist())
 assert len(files)==len(jar.namelist())
 assert not any(n.startswith(('net/minecraft/','qa/','tests/')) for n in files)
 meta=read('fabric.mod.json')
 assert meta['id']=='cubism' and 'farskies.mixins.json' in meta['mixins']
 for phase in ('main','client'):
  for cls in meta['entrypoints'][phase]:assert cls.replace('.','/')+'.class' in files
 for path in (root/'src').rglob('*.java'):
  cls=path.relative_to(root/'src').with_suffix('.class').as_posix()
  assert jar.read(cls)[:8]==bytes.fromhex('cafebabe00000045'),cls
 worlds={'minecraft:overworld','minecraft:the_nether','minecraft:the_end',*('farskies:'+s for s in ('sirocco','boreal','pelagos','viridia','mosaic'))}
 tag=read('data/minecraft/tags/worldgen/world_preset/normal.json')['values']
 for preset in ['genesis','atlas','giants','galaxy']:
  assert tag.count('farskies:'+preset)==1
  dims=read('data/farskies/worldgen/world_preset/'+preset+'.json')['dimensions']
  assert set(dims)==(worlds if preset!='galaxy' else {v for v in worlds if v.startswith('minecraft:')})
  for name,stem in dims.items():
   if name in ('minecraft:the_nether','minecraft:the_end'):continue
   assert stem['generator']['cubism']['pregen']=='off'
   kind=stem['type'].split(':')[-1]
   assert 'data/cubism/dimension_type/'+kind+'.json' in files
   assert kind.endswith(('_nova','_titan'))==(name=='farskies:mosaic' or preset=='genesis')
 assert read('data/farskies/recipe/kestrel.json')['result']['id']=='farskies:kestrel'
 assert jar.read('assets/farskies/sounds/transit.ogg')[:4]==b'OggS'
 assert 'assets/farskies/shaders/core/limb.fsh' in files
 assert 'assets/cubism/shaders/core/planet.fsh' in files
 assert meta['version']=='0.5.1+farskies.5'
 assert all('assets/farskies/shaders/core/space.'+ext in files for ext in ('vsh','fsh'))
 for lang in ('en_us','zh_cn'):
  labels=read('assets/farskies/lang/'+lang+'.json')
  for key in ('expedition','survey_gate','fuel_multiplier','jump_height','damage_lock'):
   assert 'gamerule.farskies.'+key in labels
 for cls in ('RockProfile','RockTerrain','FlightPlan','Cargo','Supplies','Expedition','client/Handbook','client/SpaceSky','client/Entry'):
  assert 'dev/farskies/'+cls+'.class' in files
 assert not any(n.endswith(('/Probe.class','/Fares.class')) for n in files)
 assert not any('transit_' in f for f in files)
 for group in ('mixins','client'):
  for name in read('farskies.mixins.json')[group]:
   assert 'dev/farskies/mixin/'+name+'.class' in files
 for name in files:
  if name.startswith(('assets/farskies/','data/farskies/')) and name.endswith('.json'):read(name)
print('Passed',len(files),'entries',hashlib.sha256(binary.read_bytes()).hexdigest())
