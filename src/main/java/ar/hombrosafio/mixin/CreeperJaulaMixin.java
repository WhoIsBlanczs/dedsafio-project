package ar.hombrosafio.mixin;

import ar.hombrosafio.CreeperReemplazo;
import ar.hombrosafio.compat.EntitySpawnReason;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({BaseSpawner.class, TrialSpawner.class})
public abstract class CreeperJaulaMixin {
   @WrapOperation(
      method = {"serverTick", "spawnMob"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;loadEntityRecursive(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/Level;Ljava/util/function/Function;)Lnet/minecraft/world/entity/Entity;"),
      require = 0
   )
   private Entity hs$creeper(CompoundTag tag, Level level, Function<Entity, Entity> f, Operation<Entity> original) {
      return CreeperReemplazo.cambia(original.call(tag, level, f), level, EntitySpawnReason.SPAWNER);
   }
}
