package ar.hombrosafio.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface GlebaArrowAccessor {
   @Invoker("setPierceLevel")
   void hs$setPierceLevel(byte var1);
}
