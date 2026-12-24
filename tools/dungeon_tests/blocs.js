const{def}=require('./vox');
for(const t of['forest','crystal','abyss']){def(t+'_dungeon_pillar',{side:t+'_dungeon_pillar',top:t+'_dungeon_pillar_top'});def(t+'_dungeon_lamp',{light:15});
 def(t+'_slab',{tex:t+'_dungeon_tiles',slab:[0,0,0,1,.5,1]});def(t+'_stub',{tex:t+'_dungeon_bricks',slab:[0,0,0,1,.5,1]})}
def('creature_generator',{light:7,clear:1});def('dungeon_mechanism_powered',{light:10});def('final_dungeon_door_open',{clear:1});
def('rift_grass',{top:'rift_grass_block_top',side:'rift_grass_block_side'});def('rift_slate',{top:'rift_slate_top',side:'rift_slate'});
def('petrified_log',{top:'petrified_log_top',side:'petrified_log'});def('bone_log',{top:'bone_log_top',side:'bone_log'});
def('veined_moss',{top:'veined_abyss_moss_top',side:'abyss_moss_side'});def('abyss_moss',{top:'abyss_moss_top',side:'abyss_moss_side'});
def('pulse',{tex:'crimson_pulse_mushroom_block',light:9});def('stem',{tex:'pulse_mushroom_stem'});
def('pink_band',{tex:'pink_banded_stone'});def('white_band',{tex:'white_banded_stone'});def('banded',{side:'banded_stone',top:'banded_stone_top'});
def('cyan_c',{tex:'cyan_crystal_block',light:8});def('mag_c',{tex:'magenta_crystal_block',light:8});
for(const p of['cyan_crystal_cluster','magenta_crystal_cluster','large_rift_crystal_cluster'])def(p,{cross:p,light:6});
for(const p of['dead_rift_bush','hanging_roots','hanging_roots_plant','black_fern','abyss_tendrils','abyss_tendrils_plant','ash_mushroom','crystal_sprouts','rift_short_grass'])def(p,{cross:p});
def('red_bulb',{cross:'red_bulb',light:6});def('rift_glass',{clear:1});
def('chest',{tex:'mist_planks',slab:[.06,0,.06,.94,.87,.94]});
def('battery',{model:'rift_battery_level_4',light:6});def('conduit',{tex:'cyan_crystal_block',slab:[.3,.3,0,.7,.7,1],light:11});def('conduitx',{tex:'cyan_crystal_block',slab:[0,.3,.3,1,.7,.7],light:11});
def('conduit_off',{tex:'machine/trim',slab:[.3,.3,0,.7,.7,1]});def('conduitx_off',{tex:'machine/trim',slab:[0,.3,.3,1,.7,.7]});
def('condenser',{model:'rift_condenser',light:8});
def('chain',{tex:'abyss_dungeon_pillar_top',slab:[.35,0,.35,.65,1,.65]});def('veil',{tex:'mag_veil',light:12});
