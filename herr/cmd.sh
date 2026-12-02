J=$(ls *.jar|tr "\n" ":")
for c in net.minecraft.world.entity.monster.Monster net.minecraft.world.item.SpawnEggItem net.minecraft.server.level.ServerLevel net.minecraft.world.entity.LivingEntity; do echo "== $c"; javap -p -c -cp "$J" $c | grep -nE "PEACEFUL|monster/Enemy|isAllowedInPeaceful" | head; done
