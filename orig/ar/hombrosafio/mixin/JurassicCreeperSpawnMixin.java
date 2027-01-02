package ar.hombrosafio.mixin;

import ar.hombrosafio.RouletteDifficultyChanges;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.jurasico.JurassicCreepers;
import ar.hombrosafio.nuclear.NuclearCreepers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
public abstract class JurassicCreeperSpawnMixin {
   @Inject(
      method = "create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnRequest;)Lnet/minecraft/world/entity/Entity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$jurassicSpawn(Level level, EntitySpawnRequest request, CallbackInfoReturnable<Entity> result) {
      if (this == EntityTypes.CREEPER
         && level instanceof ServerLevel server
         && JurassicCreepers.TYPE != null
         && JurassicCreepers.isFreshSpawn(request.reason())
         && (request.ignoreChecks() || EntityTypes.CREEPER.canSpawn(level))) {
         if (Feature.CREEPERS_JURASICOS.on() && server.getRandom().nextDouble() < Settings.CREEPER_JURASICO.chance()) {
            result.setReturnValue(JurassicCreepers.TYPE.create(level, request));
         }
      }
   }

   @Inject(
      method = "create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnRequest;)Lnet/minecraft/world/entity/Entity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$nuclearSpawn(Level level, EntitySpawnRequest request, CallbackInfoReturnable<Entity> result) {
      if (this == EntityTypes.CREEPER && level instanceof ServerLevel server && NuclearCreepers.TYPE != null) {
         if (!result.isCancelled() || RouletteDifficultyChanges.nuclearCreepers() || RouletteDifficultyChanges.someNuclearCreepers()) {
            EntitySpawnReason reason = request.reason();
            if (reason == EntitySpawnReason.NATURAL
               || reason == EntitySpawnReason.CHUNK_GENERATION
               || reason == EntitySpawnReason.SPAWNER
               || reason == EntitySpawnReason.TRIAL_SPAWNER) {
               EntityType<?> replacement = RouletteDifficultyChanges.creeperReplacement(server.getRandom());
               if (replacement != null) {
                  if (!result.isCancelled() || replacement == NuclearCreepers.TYPE) {
                     result.setReturnValue(replacement.create(level, request));
                  }
               }
            }
         }
      }
   }
}
