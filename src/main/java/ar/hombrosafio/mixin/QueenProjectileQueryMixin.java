package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.QueenHitboxes;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileUtil.class)
public abstract class QueenProjectileQueryMixin {
   @Inject(
      method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
      at = @At("RETURN"),
      cancellable = true
   )
   private static void hs$insideQueen(
      Level level, Entity source, Vec3 from, Vec3 to, AABB area, Predicate<Entity> predicate, float margin, CallbackInfoReturnable<EntityHitResult> cir
   ) {
      Mob queen = QueenHitboxes.inside(level, source, from, predicate);
      if (queen != null) {
         cir.setReturnValue(new EntityHitResult(queen, from));
      }
   }

   @Inject(
      method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",
      at = @At("RETURN")
   )
   private static void hs$insideQueenArrows(
      Level level,
      Entity source,
      Vec3 from,
      Vec3 to,
      AABB area,
      Predicate<Entity> predicate,
      float margin,
      Block clip,
      boolean includeFrom,
      boolean projectSurface,
      CallbackInfoReturnable<Collection<EntityHitResult>> cir
   ) {
      Mob queen = QueenHitboxes.inside(level, source, from, predicate);
      if (queen != null) {
         Collection<EntityHitResult> results = (Collection<EntityHitResult>)cir.getReturnValue();
         results.removeIf(hit -> hit.getEntity() == queen);
         results.add(new EntityHitResult(queen, from));
      }
   }
}
