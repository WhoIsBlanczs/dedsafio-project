gamemode creative @a
time set noon
weather clear
execute as @p at @s run tp @s ~ 200 ~
execute as @p at @s run fill ~-10 ~-1 ~-3 ~10 ~-1 ~10 minecraft:smooth_stone
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o"]}
execute as @p at @s run summon minecraft:armor_stand ~-4.5 ~ ~4 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"nexo:casco_espacial"},chest:{id:"nexo:pechera_espacial"},legs:{id:"nexo:pantalon_espacial"},feet:{id:"nexo:botas_espacial"}}}
execute as @p at @s run summon minecraft:armor_stand ~-1.5 ~ ~4 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"nexo:casco_hami"},chest:{id:"nexo:pechera_hami"},legs:{id:"nexo:pantalon_hami"},feet:{id:"nexo:botas_hami"}}}
execute as @p at @s run summon minecraft:armor_stand ~1.5 ~ ~4 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"nexo:casco_limbo"},chest:{id:"nexo:pechera_limbo"},legs:{id:"nexo:pantalon_limbo"},feet:{id:"nexo:botas_limbo"}}}
execute as @p at @s run summon minecraft:armor_stand ~4.5 ~ ~4 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:"nexo:casco_glebanoide"},chest:{id:"nexo:pechera_glebanoide"},legs:{id:"nexo:pantalon_glebanoide"},feet:{id:"nexo:botas_glebanoide"}}}
say MOBS_LISTOS
schedule function prueba:vista1 100t
