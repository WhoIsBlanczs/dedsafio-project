package ar.hombrosafio.mixin;

import ar.hombrosafio.space.RedPlanetWorld;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class GlebaFallDamageMixin {
   @ModifyReturnValue(method = "calculateFallDamage", at = @At("RETURN"))
   private int hs$glebaFall(int damage) {
      return (Object)this instanceof Player p && RedPlanetWorld.is(p.level()) ? damage * 2 : damage;
   }
}
