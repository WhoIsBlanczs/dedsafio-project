meteoritos detener
kill @e[type=ruletafanproject:meteorito]
execute at @e[tag=o,limit=1] run tp @p ~0 ~4 ~-6 facing ~0 ~120 ~320
blackhole run
execute at @e[tag=o,limit=1] run blackhole agujero ~0 ~120 ~320 tamano 15
schedule function prueba:s2 200t
