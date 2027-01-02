package ar.hombrosafio.mixin;

import ar.hombrosafio.CreeperReemplazo;
import ar.hombrosafio.compat.EntitySpawnReason;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NaturalSpawner.class)
public abstract class CreeperNaturalMixin {
   @WrapOperation(
      method = {"getMobForSpawn", "spawnMobsForChunkGeneration"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;")
   )
   private static Entity hs$creeper(EntityType<?> type, Level level, Operation<Entity> original) {
      return original.call(CreeperReemplazo.elige(type, level, EntitySpawnReason.NATURAL), level);
   }
}
