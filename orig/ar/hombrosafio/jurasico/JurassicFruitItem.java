package ar.hombrosafio.jurasico;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class JurassicFruitItem extends Item {
   private final int kind;

   public JurassicFruitItem(Properties p, int kind) {
      super(p);
      this.kind = kind;
   }

   public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
      ItemStack result = super.finishUsingItem(s, l, e);
      if (!l.isClientSide()) {
         switch (this.kind) {
            case 0:
            default:
               break;
            case 1:
               e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200));
               break;
            case 2:
               e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
               break;
            case 3:
               e.removeEffect(JurassicContent.POISON);
               e.removeEffect(MobEffects.POISON);
               break;
            case 4:
               if (e instanceof ServerPlayer player) {
                  PreservationFruit.activate(player);
               }
         }
      }

      return result;
   }
}
