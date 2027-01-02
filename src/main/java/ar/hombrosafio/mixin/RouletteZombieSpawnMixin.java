package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.RouletteDifficultyChanges;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Monster.class)
public abstract class RouletteZombieSpawnMixin {
   @Inject(method = "checkMonsterSpawnRules", at = @At("HEAD"), cancellable = true)
   private static void hs$anyLight(
      EntityType<? extends Mob> type,
      ServerLevelAccessor level,
      net.minecraft.world.entity.MobSpawnType reason,
      BlockPos pos,
      RandomSource random,
      CallbackInfoReturnable<Boolean> result
   ) {
      boolean zombie = type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.ZOMBIE_VILLAGER;
      if (zombie && RouletteDifficultyChanges.zombiesAnyLight() || type == EntityType.CREEPER && RouletteDifficultyChanges.creepersAnyLight()) {
         result.setReturnValue(Mob.checkMobSpawnRules(type, level, reason, pos, random));
      }
   }
}
