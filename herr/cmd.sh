j=~/.gradle/caches/fabric-loom/26.3/minecraft-common.jar
unzip -p $j data/minecraft/worldgen/feature/oak.json | tr -d ' \n' | head -c 1800; echo
unzip -p $j data/minecraft/worldgen/feature/dark_oak.json | tr -d ' \n' | head -c 900; echo
unzip -l $j | grep -iE 'worldgen/(feature|placed_feature)/.*(grass|patch)' | awk '{print $4}' | head -20
