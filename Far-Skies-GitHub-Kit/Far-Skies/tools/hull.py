from pathlib import Path
import json
def save(p,d):
 p=Path('resources')/p;p.parent.mkdir(exist_ok=True,parents=True)
 if p.parent.name=='lang' and p.exists():d={**json.loads(p.read_text(encoding='utf-8')),**d}
 p.write_text(json.dumps(d,ensure_ascii=False,indent=1))
a='assets/farskies/'
tex={'white':'white_concrete','iron':'iron_block','dark':'gray_concrete','titanium':'smooth_stone','window':'cyan_stained_glass','teal':'cyan_concrete','orange':'orange_concrete','nozzle':'black_concrete','glow':'sea_lantern'}
boxes=[]
def part(m,*v):boxes.append((m,*v))
part('dark',5.8,5.9,2,10.2,7.2,13)
part('white',6,7.2,2,10,8.55,13.65)
part('iron',6.6,6.58,13,9.4,7.96,15.9)
part('dark',6.75,8.4,8.7,9.25,9.15,12.6)
part('teal',6.84,9.15,9.1,9.16,9.78,11.9)
part('dark',6.3,8.51,4.4,9.7,8.74,8.65)
part('orange',7.77,8.56,12.6,8.23,8.68,13.5)
for side in [0,1]:
 def wing(m,x,y,z,X,Y,Z):
  if side:x,X=16-X,16-x
  part(m,x,y,z,X,Y,Z)
 wing('titanium',1.25,6.46,3.4,6.2,7.29,7.9)
 wing('white',2.92,6.77,7.9,6.11,7.51,9.62)
 wing('white',4.14,6.91,9.62,6.3,7.72,11.46)
 wing('orange',2.21,7.29,5.55,6.15,7.43,6.12)
 wing('dark',4.68,7.34,2.03,5.94,8.33,9.33)
 wing('white',4.87,8.33,3.2,5.94,8.66,7.86)
 wing('dark',.23,6.27,1.33,2.76,7.88,8.9)
 wing('white',.38,7.88,1.53,2.56,8.32,8.51)
 wing('orange',.22,6.25,6.37,2.78,8.36,7.15)
 wing('dark',.25,8.31,1.9,.68,10.23,4.95)
 wing('orange',.24,10.23,1.87,.69,10.61,4.96)
 wing('nozzle',.19,6.16,.63,2.78,8.16,1.5)
 wing('titanium',.38,6.34,.52,2.59,7.99,.63)
 wing('glow',.52,6.54,.46,2.42,7.79,.52)
 wing('glow',.68,6.67,8.9,2.08,7.36,9.02)
 wing('teal',3.6,7.32,3.66,4.22,7.44,5.05)
part('nozzle',6,6.25,.2,10,8.58,2.43)
part('orange',6.21,6.57,.09,9.79,8.28,.2)
part('glow',6.49,6.85,.01,9.51,8.0,.09)
def element(m,x,y,z,X,Y,Z):
 return {'light_emission':15 if m=='glow' else 0,'from':[x,y,z],'to':[X,Y,Z],'faces':{k:{'texture':'#'+m,'uv':[0,0,16,16]} for k in ('north','south','up','down','east','west')}}
def pose(x,y,z,s):return dict(rotation=[x,y,z],translation=[0,0,0],scale=[s]*3)
mesh={'textures':{k:'minecraft:block/'+v for k,v in tex.items()},'elements':[element(*b) for b in boxes],'display':{'gui':pose(29,147,-6,.76),'ground':pose(0,0,0,.42),'firstperson_righthand':pose(0,145,0,.4),'firstperson_lefthand':pose(0,145,0,.4),'thirdperson_righthand':pose(0,180,0,.44),'thirdperson_lefthand':pose(0,180,0,.44)}}
mesh["textures"]["particle"]="minecraft:block/iron_block"
save(a+'models/item/kestrel.json',mesh)
save(a+'items/kestrel.json',{'model':{'type':'minecraft:model','model':'farskies:item/kestrel'}})
save(a+'sounds.json',{'transit':{'sounds':['farskies:transit']}})
save('data/farskies/recipe/kestrel.json',dict(type='minecraft:crafting_shaped',pattern=[' A ','ICI','RFR'],key={k:'minecraft:'+v for k,v in zip('AICRF',['amethyst_shard','iron_ingot','compass','redstone','fire_charge'])},result=dict(id='farskies:kestrel',count=1)))
keys=['generator.farskies.'+n for n in ['genesis','atlas','giants','galaxy']]+['item.farskies.kestrel','entity.farskies.kestrel','key.farskies.chart','key.category.farskies.navigation']
save(a+'lang/en_us.json',dict(zip(keys,['Far Skies • Genesis','Far Skies • Atlas','Far Skies • Giants','Far Skies • Infinite Galaxy','Kestrel Flight Core','Kestrel','Open star chart / skip sequence','Far Skies'])))
save(a+'lang/zh_cn.json',dict(zip(keys,['远空 • 星系生成器','远空 • 星图','远空 • 巨行星','远空 • 无限星系','红隼号飞行核心','红隼号','打开星图 / 跳过动画','远空'])))
Path('tools/hull.dat').write_text(''.join(' '.join(map(str,b))+'\n' for b in boxes))
