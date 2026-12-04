execute at @e[type=qumara:qumara,limit=1] run tp @p ~ ~60 ~95 facing entity @e[type=qumara:qumara,limit=1] feet
scoreboard objectives add prueba dummy
scoreboard players add vistas prueba 1
say VISTA
execute if score vistas prueba matches ..40 run schedule function prueba:mira 18t
execute if score vistas prueba matches 41.. run say FIN_PRUEBA
