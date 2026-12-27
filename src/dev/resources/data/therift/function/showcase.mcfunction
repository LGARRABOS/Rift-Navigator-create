# Vitrine de dev : les créatures de The Rift en ligne, à 14 blocs devant le joueur (généré par gen_java.py)
function therift:showcase_clear
execute rotated ~ 0 run summon therift:showcase_rift_gleaner ^34.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_cloud_bird ^32.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_crystal_turtle ^29.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_rift_fish ^27.5 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_rift_firefly ^25.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_rift_ray ^21.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_bark_larva ^17.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_petrified_sentinel ^15.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_crystal_bramble ^12.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_shard_swarm ^10.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_prismatic_strider ^8.2 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_crystal_shooter ^6.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_abyss_prowler ^3.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_void_jelly ^1.1 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_torn_shade ^-1.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_sylvan_guardian ^-5.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_shard_queen ^-10.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_rift_creature ^-15.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_sky_whale ^-23.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_prism_moth ^-29.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon therift:showcase_isle_glider ^-33.1 ^ ^14 {Tags:["rift_showcase"]}
execute as @e[tag=rift_showcase] at @s rotated as @p run tp @s ~ ~ ~ ~180 0
tellraw @s {"text":"Showcase: 21 creatures (left to right: passive, mount, hostile, bosses, sky fliers). Run /function therift:showcase_clear to remove them.","color":"light_purple"}
