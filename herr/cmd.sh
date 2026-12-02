J=$(ls *.jar|tr "\n" ":")
javap -p -c -cp "$J" 'net.minecraft.world.entity.EntityType$Builder' | sed -n 60,82p
