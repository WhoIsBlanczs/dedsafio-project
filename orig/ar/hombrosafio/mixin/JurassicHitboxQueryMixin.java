package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.JurassicDinosaur;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
public abstract class JurassicHitboxQueryMixin {
   @WrapOperation(
      method = {
            "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;"
      },
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )
   )
   private static List<Entity> hs$largeDinosaurs(Level level, Entity except, AABB area, Predicate<? super Entity> filter, Operation<List<Entity>> original) {
      List<Entity> result = (List<Entity>)original.call(new Object[]{level, except, area, filter});
      List<JurassicDinosaur> extra = level.getEntitiesOfClass(
         JurassicDinosaur.class, area.inflate(8.0, 4.0, 8.0), dx -> dx != except && filter.test(dx) && area.intersects(dx.getBoundingBox())
      );
      if (extra.isEmpty()) {
         return result;
      }

      ArrayList<Entity> combined = new ArrayList(result);

      for (JurassicDinosaur d : extra) {
         if (!combined.contains(d)) {
            combined.add(d);
         }
      }

      return combined;
   }
}
