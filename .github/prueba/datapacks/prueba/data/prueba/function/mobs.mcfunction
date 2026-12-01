gamemode creative @a
time set noon
weather clear
difficulty normal
execute as @p at @s run tp @s ~ ~20 ~
execute as @p at @s run fill ~-40 ~-1 ~-5 ~40 ~-1 ~80 minecraft:smooth_stone
execute as @p at @s run fill ~-40 ~ ~-5 ~40 ~30 ~80 minecraft:air
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o"]}
execute as @p at @s run summon modminds:soldado_reviil ~-21 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:nereida ~-15 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:torreta_tiki ~-9 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:grim_reaper ~-3 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:radicora ~3 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:gream_reaper_pequena ~9 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:creeper_cake ~15 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:flash_bang ~21 ~ ~12 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bomba_roja ~-21 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bomba_amarilla ~-15 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:wild_fire ~-9 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:piglin_del_limbo ~-3 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:bone_spider ~3 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:casino ~9 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:gorgona ~15 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:sapito ~21 ~ ~22 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:hydra ~-24 ~ ~50 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:limbo_titan ~0 ~ ~50 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
execute as @p at @s run summon modminds:warden_mounstrosity ~24 ~ ~50 {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}
say MOBS_LISTOS
schedule function prueba:vista1 100t
