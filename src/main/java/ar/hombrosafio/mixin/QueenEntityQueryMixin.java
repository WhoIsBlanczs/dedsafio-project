package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.QueenHitboxes;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class QueenEntityQueryMixin {
   @Inject(
      method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
      at = @At("RETURN")
   )
   private void hs$largeQueen(Entity except, AABB box, Predicate<? super Entity> predicate, CallbackInfoReturnable<List<Entity>> cir) {
      QueenHitboxes.append((Level)(Object)this, except, box, predicate, (List)cir.getReturnValue());
   }

   @Inject(
      method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
      at = @At("RETURN")
   )
   private <T extends Entity> void hs$typedLargeQueen(
      EntityTypeTest<Entity, T> type, AABB box, Predicate<? super T> predicate, List<? super T> output, int limit, CallbackInfo ci
   ) {
      QueenHitboxes.append((Level)(Object)this, type, box, predicate, output, limit);
   }
}
