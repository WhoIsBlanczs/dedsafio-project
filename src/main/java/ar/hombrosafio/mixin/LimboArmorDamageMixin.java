package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.LimboContent;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LimboArmorDamageMixin {
   @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
   private float hs$limboArmor(float damage, DamageSource source, float incoming) {
      return !(damage <= 0.0F) && (Object)this instanceof ServerPlayer player && !source.is(DamageTypeTags.BYPASSES_ARMOR)
         ? damage * (1.0F - LimboContent.armorCount(player) * 0.065F)
         : damage;
   }
}
