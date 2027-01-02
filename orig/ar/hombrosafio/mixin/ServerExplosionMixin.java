package ar.hombrosafio.mixin;

import ar.hombrosafio.nuclear.NuclearCreeper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
   @Shadow
   @Nullable
   private Entity source;

   @Inject(method = "hurtEntities", at = @At("HEAD"), cancellable = true)
   private void hs$skipNuclearCreeperHurt(CallbackInfo ci) {
      if (this.source instanceof NuclearCreeper) {
         ci.cancel();
      }
   }
}
