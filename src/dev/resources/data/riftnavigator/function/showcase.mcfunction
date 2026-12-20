# Vitrine de dev : les créatures de The Rift en ligne, à 14 blocs devant le joueur (généré par gen_java.py)
function riftnavigator:showcase_clear
execute rotated ~ 0 run summon riftnavigator:showcase_rift_gleaner ^34.5 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_cloud_bird ^32.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_turtle ^30.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_fish ^27.8 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_firefly ^25.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_ray ^21.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_bark_larva ^17.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_petrified_sentinel ^15.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_bramble ^12.9 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_shard_swarm ^10.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_prismatic_strider ^8.5 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_shooter ^6.2 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_abyss_prowler ^3.9 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_void_jelly ^1.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_torn_shade ^-1.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_sylvan_guardian ^-5.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_shard_queen ^-9.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_creature ^-15.2 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_sky_whale ^-23.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_prism_moth ^-29.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_isle_glider ^-33.4 ^ ^14 {Tags:["rift_showcase"]}
execute as @e[tag=rift_showcase] at @s rotated as @p run tp @s ~ ~ ~ ~180 0
tellraw @s {"text":"Showcase: 21 creatures (left to right: passive, mount, hostile, bosses, sky fliers). Run /function riftnavigator:showcase_clear to remove them.","color":"light_purple"}
