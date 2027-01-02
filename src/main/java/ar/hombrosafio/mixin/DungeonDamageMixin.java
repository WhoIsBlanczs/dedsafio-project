package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.P;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class DungeonDamageMixin {
   @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
   private float hs$extraDungeonHeart(float damage, DamageSource source, float incoming) {
      return !(damage <= 0.0F) && (Object)this instanceof ServerPlayer && source.getEntity() != null && P.entityTags(source.getEntity()).contains("hs_crypt_member")
         ? damage + 2.0F
         : damage;
   }
}
