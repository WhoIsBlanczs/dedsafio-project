gamemode creative @a
time set noon
weather clear
execute as @p at @s run tp @s ~ ~20 ~
execute as @p at @s run fill ~-40 ~-1 ~-10 ~40 ~-1 ~90 minecraft:grass_block
execute as @p at @s run fill ~-40 ~ ~-10 ~40 ~25 ~90 minecraft:air
execute as @p at @s run summon minecraft:marker ~ ~ ~ {Tags:["o"]}
execute as @p at @s run fill ~-6 ~ ~20 ~-4 ~6 ~22 minecraft:stone_bricks
execute as @p at @s run fill ~4 ~ ~30 ~6 ~4 ~32 minecraft:oak_planks
say MOBS_LISTOS
schedule function prueba:c1 100t
