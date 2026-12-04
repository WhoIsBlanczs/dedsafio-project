time set day
weather clear
effect give @a resistance 99999 255 true
effect give @a regeneration 99999 255 true
effect give @a saturation 99999 255 true
effect give @a slow_falling 99999 0 true
execute at @p run tp @p ~ ~ ~ facing ~ ~ ~20
execute at @p run summon qumara:qumara ~ ~ ~22
say QUMARA_INVOCADO
schedule function prueba:mira 300t
