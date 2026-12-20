# Vitrine de dev : les 18 créatures de The Rift en ligne, à 14 blocs devant le joueur (généré par gen_java.py)
function riftnavigator:showcase_clear
execute rotated ~ 0 run summon riftnavigator:showcase_rift_gleaner ^26.2 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_cloud_bird ^24.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_turtle ^21.6 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_fish ^19.5 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_firefly ^17.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_ray ^13.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_bark_larva ^9.3 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_petrified_sentinel ^7.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_bramble ^4.5 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_shard_swarm ^2.2 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_prismatic_strider ^0.1 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_crystal_shooter ^-2.1 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_abyss_prowler ^-4.4 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_void_jelly ^-7.0 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_torn_shade ^-9.7 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_sylvan_guardian ^-13.8 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_shard_queen ^-18.1 ^ ^14 {Tags:["rift_showcase"]}
execute rotated ~ 0 run summon riftnavigator:showcase_rift_creature ^-23.5 ^ ^14 {Tags:["rift_showcase"]}
execute as @e[tag=rift_showcase] at @s rotated as @p run tp @s ~ ~ ~ ~180 0
tellraw @s {"text":"Vitrine : 18 créatures (de gauche à droite : passives, monture, hostiles, boss). /function riftnavigator:showcase_clear pour les retirer.","color":"light_purple"}
