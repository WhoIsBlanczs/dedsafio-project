gamemode creative @a
time set noon
weather clear
execute as @p at @s run tp @s ~ 200 ~
execute as @p at @s run fill ~-10 ~-1 ~-3 ~10 ~-1 ~10 minecraft:smooth_stone
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o"]}
execute as @p at @s run summon minecraft:mannequin ~-3 ~ ~4 {Rotation:[180f,0f],equipment:{head:{id:"modminds:armadura_infernal_helmet"},chest:{id:"modminds:armadura_infernal_chestplate"},legs:{id:"modminds:armadura_infernal_leggings"},feet:{id:"modminds:armadura_infernal_boots"}}}
execute as @p at @s run summon minecraft:mannequin ~0 ~ ~4 {Rotation:[180f,0f],equipment:{head:{id:"modminds:armaduras_naoneim_helmet"},chest:{id:"modminds:armaduras_naoneim_chestplate"},legs:{id:"modminds:armaduras_naoneim_leggings"},feet:{id:"modminds:armaduras_naoneim_boots"}}}
execute as @p at @s run summon minecraft:mannequin ~3 ~ ~4 {Rotation:[180f,0f],equipment:{head:{id:"modminds:armadura_dimensional_helmet"},chest:{id:"modminds:armadura_dimensional_chestplate"},legs:{id:"modminds:armadura_dimensional_leggings"},feet:{id:"modminds:armadura_dimensional_boots"}}}
execute as @p at @s run summon minecraft:armor_stand ~-3 ~ ~8 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"modminds:armadura_infernal_helmet"},chest:{id:"modminds:armadura_infernal_chestplate"},legs:{id:"modminds:armadura_infernal_leggings"},feet:{id:"modminds:armadura_infernal_boots"}}}
execute as @p at @s run summon minecraft:armor_stand ~0 ~ ~8 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"modminds:armaduras_naoneim_helmet"},chest:{id:"modminds:armaduras_naoneim_chestplate"},legs:{id:"modminds:armaduras_naoneim_leggings"},feet:{id:"modminds:armaduras_naoneim_boots"}}}
execute as @p at @s run summon minecraft:armor_stand ~3 ~ ~8 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"modminds:armadura_dimensional_helmet"},chest:{id:"modminds:armadura_dimensional_chestplate"},legs:{id:"modminds:armadura_dimensional_leggings"},feet:{id:"modminds:armadura_dimensional_boots"}}}
say MOBS_LISTOS
schedule function prueba:vista1 100t
