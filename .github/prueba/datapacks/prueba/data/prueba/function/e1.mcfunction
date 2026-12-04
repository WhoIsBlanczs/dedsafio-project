time set day
weather clear
gamerule doDaylightCycle false
effect give @a resistance 99999 255 true
effect give @a regeneration 99999 255 true
effect give @a saturation 99999 255 true
execute at @p run tp @p ~ ~ ~ facing ~ ~ ~20
execute at @p run summon qumara:qumara ~ ~ ~22
say QUMARA_INVOCADO
schedule function prueba:v1 50t
schedule function prueba:v2 150t
schedule function prueba:v3 320t
schedule function prueba:v4 600t
schedule function prueba:e2 800t
