say CERRAR_PANTALLA
time set noon
weather clear
execute as @p at @s run tp @s ~ ~30 ~
execute as @p at @s run fill ~-30 ~-1 ~-5 ~30 ~-1 ~55 minecraft:grass_block
execute as @p at @s run fill ~-30 ~-3 ~-5 ~30 ~-2 ~55 minecraft:dirt
execute as @p at @s run fill ~-30 ~ ~-5 ~30 ~25 ~55 minecraft:air
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o2"]}
execute as @p at @s run summon minecraft:cow ~5 ~ ~10
execute as @p at @s run summon minecraft:pig ~-5 ~ ~12
execute as @p at @s run summon minecraft:zombie ~0 ~ ~15 {PersistenceRequired:1b}
ruletaprueba {"tipo":"reviil","titulo":"Momento Reviil","mensaje":"Agujeros","reviil":true,"ver_mensaje":false,"ver_animacion":false,"ver_cielo":true,"segundos":-1,"girar":false,"momentos":[{"id":"r:bunker_agujeros","segundos":90,"segundos2":20,"num":1,"texto":""}]}
execute at @e[tag=o2,limit=1] run blackhole agujero ~ ~22 ~30 tamano 2
gamemode survival @a
effect give @a resistance 99999 255 true
effect give @a regeneration 99999 255 true
execute at @e[tag=o2,limit=1] run tp @p ~ ~ ~ facing ~ ~22 ~30
say QTE_PULSAR
say VISTA1
schedule function prueba:n3a 300t
schedule function prueba:n3c 420t
schedule function prueba:n3d 700t
