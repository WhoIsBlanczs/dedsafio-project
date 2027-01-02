package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Vindicator;
import ar.hombrosafio.compat.EntitySpawnReason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class LimboEncounters {
   public static final String VINDICATOR_TAG = "hombrosafio_limbo_vindicator";
   public static final ResourceKey<DamageType> VINDICATOR_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Limbo.id("limbo_vindicator"));
   public static final float VINDICATOR_RAW = 55.555553F;

   public static boolean vindicator(Entity e) {
      return e.getType() == EntityType.VINDICATOR && P.entityTags(e).contains("hombrosafio_limbo_vindicator");
   }

   public static boolean trySpawnVindicator(ServerPlayer p) {
      if (Limbo.is(p.level()) && Limbo.eligible(p) && LimboAccess.allowed(p) && LimboLayout.logicalX(p.blockPosition().getX()) > 242) {
         ServerLevel level = ((net.minecraft.server.level.ServerLevel)p.level());
         int total = 0;
         int nearby = 0;

         for (Entity e : level.getAllEntities()) {
            if (vindicator(e)) {
               total++;
               if (e.distanceToSqr(p) < 4096.0) {
                  nearby++;
               }
            }
         }

         if (total < 40 && nearby < 5) {
            for (int attempt = 0; attempt < 48; attempt++) {
               double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
               double radius = 12 + level.getRandom().nextInt(20);
               int x = (int)Math.floor(p.getX() + Math.cos(angle) * radius);
               int z = (int)Math.floor(p.getZ() + Math.sin(angle) * radius);
               if (LimboLayout.logicalX(x) > 242 && level.hasChunkAt(new BlockPos(x, p.blockPosition().getY(), z))) {
                  for (int y = Math.min(120, p.blockPosition().getY() + 12); y >= Math.max(36, p.blockPosition().getY() - 24); y--) {
                     BlockPos pos = new BlockPos(x, y, z);
                     if (level.getBlockState(pos).isAir()
                        && level.getBlockState(pos.above()).isAir()
                        && P.isSolidRender(level.getBlockState(pos.below()))
                        && level.getFluidState(pos.below()).isEmpty()) {
                        Vindicator mob = (Vindicator)ar.hombrosafio.compat.P.create(EntityType.VINDICATOR, level, EntitySpawnReason.NATURAL);
                        if (mob == null) {
                           return false;
                        }

                        mob.setPos(x + 0.5, y, z + 0.5);
                        P.entityTags(mob).add("hombrosafio_limbo_vindicator");
                        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48.0);
                        mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(55.555553F);
                        if (level.noCollision(mob)) {
                           return level.addFreshEntity(mob);
                        }

                        mob.discard();
                     }
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
