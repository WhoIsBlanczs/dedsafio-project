j=~/.gradle/caches/fabric-loom/26.3/minecraft-common.jar
unzip -l $j | grep -iE 'worldgen/feature/' | grep -iE 'grass|fern' | awk '{print $4}'
unzip -p $j data/minecraft/worldgen/placed_feature/patch_grass_normal.json | tr -d ' \n' | head -c 700; echo
unzip -p $j data/minecraft/worldgen/placed_feature/patch_grass_jungle.json | tr -d ' \n' | head -c 700; echo
