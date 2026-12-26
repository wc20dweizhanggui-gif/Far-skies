import json,copy
def worlds(z):
 tag='data/minecraft/tags/worldgen/world_preset/normal.json'
 listing=json.loads(z.read(tag))
 for variant in ['genesis','giant','nova','titan','atlas','galaxy','edited']:
  yield 'data/cubism/dimension_type/cube_overworld_'+variant+'.json',json.loads(z.read('data/cubism/dimension_type/cube_overworld.json'))
 for name in ['genesis','atlas','giants','galaxy']:
  p=json.loads(z.read('data/cubism/worldgen/world_preset/cube.json'))
  dims=p['dimensions'];home=dims['minecraft:overworld']
  for key,size,edge,temp,h,land,palette in [
    ('minecraft:overworld',128,28,0,0,8,''),
    ('farskies:sirocco',112,18,67,-44,48,'badlands eroded_badlands wooded_badlands desert savanna_plateau|windswept_savanna desert savanna_plateau stony_peaks|eroded_badlands badlands desert'),
    ('farskies:boreal',144,54,-68,14,12,'snowy_plains snowy_taiga ice_spikes grove frozen_peaks jagged_peaks|snowy_slopes grove ice_spikes snowy_plains windswept_hills snowy_taiga|old_growth_spruce_taiga taiga snowy_taiga frozen_peaks grove'),
    ('farskies:pelagos',160,76,46,41,-25,'bamboo_jungle jungle sparse_jungle mangrove_swamp beach stony_shore|jungle beach mangrove_swamp savanna sparse_jungle|mushroom_fields beach jungle sparse_jungle'),
    ('farskies:viridia',192,44,1,28,39,'cherry_grove meadow flower_forest birch_forest forest jagged_peaks|old_growth_pine_taiga old_growth_spruce_taiga stony_peaks windswept_forest|dark_forest pale_garden old_growth_birch_forest flower_forest swamp river'),
    ('farskies:mosaic',96,32,0,0,23,'')]:
   stem=copy.deepcopy(home);c=stem['generator']['cubism']
   c.update(diameter_chunks=(size//4)*(4 if name=='giants' else 1),edge_rounding=min(size//4,edge),pregen='off',temperature=temp,humidity=h,land=land,climate='even' if temp>40 else 'poles')
   if palette:
    c['face_biomes']={d:['minecraft:'+v for v in palette.split('|')[i%3].split()] for i,d in enumerate(['up','east','down','west','south','north'])}
   if name=='galaxy' and key!='minecraft:overworld':continue
   mode='galaxy' if name=='galaxy' else ('titan' if name=='giants' else 'nova') if name=='genesis' or key=='farskies:mosaic' else 'atlas'
   stem['type']='cubism:cube_overworld_'+mode
   dims[key]=stem
  listing['values'].append('farskies:'+name)
  yield 'data/farskies/worldgen/world_preset/'+name+'.json',p
 yield tag,listing
