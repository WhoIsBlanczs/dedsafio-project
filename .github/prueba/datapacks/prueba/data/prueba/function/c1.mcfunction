execute at @e[tag=o,limit=1] run tp @p ~0 ~ ~-6 facing ~0 ~1 ~-2
execute at @e[tag=o,limit=1] run setblock ~0 ~ ~-3 ruletafanproject:cajero
give @p hombrosafio:casino_token_green 5
give @p hombrosafio:casino_token_blue 7
give @p hombrosafio:casino_token_red 1
say CAJERO_ABRIR
schedule function prueba:e1 600t
