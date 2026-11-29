J=$(ls *.jar | tr "\n" ":")
javap -p -cp $J net.minecraft.world.level.biome.Biome | grep -i mob
javap -p -cp $J net.minecraft.world.level.biome.MobSpawnSettings | grep -iE 'getMobs|spawners'
