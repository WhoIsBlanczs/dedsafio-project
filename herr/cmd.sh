J=$(ls *.jar|tr "\n" ":")
for c in net.minecraft.world.entity.monster.Monster net.minecraft.world.entity.Mob net.minecraft.world.entity.Entity; do javap -p -cp "$J" $c | grep -iE "peaceful|despawn|Difficulty" ; done
javap -p -c -cp "$J" net.minecraft.world.entity.Mob | sed -n '/void checkDespawn()/,/return$/p' | head -40
