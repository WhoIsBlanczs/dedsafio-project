J=$(ls *.jar | tr "\n" ":")
javap -p -cp $J net.minecraft.world.level.block.LiquidBlock | grep -iE 'Fluid |shouldSpread'
javap -p -cp $J net.minecraft.world.item.BucketItem | grep -iE 'Fluid |use\('
javap -p -cp $J net.minecraft.world.item.BlockItem | grep -iE ' place\('
