J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" 'net.minecraft.world.entity.EntityType$Builder' | grep -iE "peaceful|allowed"
javap -p -c -cp "$J" 'net.minecraft.world.entity.EntityType$Builder' | grep -n -iE "peaceful|allowedInPeaceful" | head
javap -p -c -cp "$J" 'net.minecraft.world.entity.EntityType$Builder' | sed -n '/private EntityType\$Builder(/,/return/p' | grep -iE "MONSTER|putfield" | head -20
