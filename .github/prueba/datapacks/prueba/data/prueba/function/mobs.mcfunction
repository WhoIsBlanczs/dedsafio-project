gamemode creative @a
time set noon
weather clear
difficulty normal
gamerule doDaylightCycle false
execute as @p at @s run tp @s ~ ~20 ~
execute as @p at @s run fill ~-40 ~-1 ~-5 ~200 ~-1 ~20 minecraft:smooth_stone
execute as @p at @s run fill ~-40 ~ ~-5 ~200 ~30 ~20 minecraft:air
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o"]}
execute as @p at @s run summon modminds:soldado_reviil ~-2 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bone_spider ~2 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:nereida ~28 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:piglin_del_limbo ~32 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:torreta_tiki ~58 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:radicora ~62 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:grim_reaper ~88 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:gream_reaper_pequena ~92 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bomba_roja ~118 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bomba_amarilla ~122 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:creeper_cake ~148 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:flash_bang ~152 ~ ~7 {PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
say MOBS_LISTOS
schedule function prueba:vista1 100t
