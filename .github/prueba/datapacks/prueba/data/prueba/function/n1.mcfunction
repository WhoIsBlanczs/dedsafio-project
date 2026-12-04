say CERRAR_PANTALLA
gamemode creative @a
time set noon
weather clear
execute as @p at @s run tp @s ~ ~30 ~
execute as @p at @s run fill ~-30 ~-1 ~-5 ~30 ~-1 ~55 minecraft:grass_block
execute as @p at @s run fill ~-30 ~-3 ~-5 ~30 ~-2 ~55 minecraft:dirt
execute as @p at @s run fill ~-30 ~ ~-5 ~30 ~25 ~55 minecraft:air
execute as @p at @s run fill ~-8 ~ ~20 ~8 ~3 ~34 minecraft:stone
execute as @p at @s run fill ~10 ~ ~24 ~12 ~6 ~26 minecraft:oak_log
execute as @p at @s run fill ~9 ~5 ~23 ~13 ~8 ~27 minecraft:oak_leaves keep
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o2"]}
ruletaprueba {"tipo":"reviil","titulo":"Momento Reviil","mensaje":"Agujeros","reviil":true,"ver_mensaje":false,"ver_animacion":false,"ver_cielo":true,"segundos":-1,"girar":false,"momentos":[{"id":"r:bunker_agujeros","segundos":60,"segundos2":20,"num":1,"texto":""}]}
execute at @e[tag=o2,limit=1] run blackhole agujero ~ ~40 ~27 tamano 15
schedule function prueba:n1a 200t
schedule function prueba:n1b 600t
schedule function prueba:n1c 900t
schedule function prueba:n1d 1100t
schedule function prueba:n1e 1200t
schedule function prueba:n1f 1300t

schedule function prueba:n1g 1400t
