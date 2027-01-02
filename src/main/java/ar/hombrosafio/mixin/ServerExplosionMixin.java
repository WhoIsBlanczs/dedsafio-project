package ar.hombrosafio.mixin;

import ar.hombrosafio.nuclear.NuclearCreeper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class ServerExplosionMixin {
   @Shadow
   @org.spongepowered.asm.mixin.Final
   private Entity source;

   @com.llamalad7.mixinextras.injector.ModifyExpressionValue(
      method = "explode",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;")
   )
   private java.util.List<Entity> hs$skipNuclearCreeperHurt(java.util.List<Entity> found) {
      return this.source instanceof NuclearCreeper ? java.util.List.of() : found;
   }
}
