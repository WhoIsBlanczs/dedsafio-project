package ar.hombrosafio;

import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.jurasico.JurassicCreepers;
import ar.hombrosafio.nuclear.NuclearCreepers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Cambia un creeper recien aparecido por uno jurasico o nuclear. */
public final class CreeperReemplazo {
   public static EntityType<?> elige(EntityType<?> type, Level level, EntitySpawnReason reason) {
      if (type != EntityType.CREEPER || !(level instanceof ServerLevel server)) {
         return type;
      }

      EntityType<?> out = type;
      if (JurassicCreepers.TYPE != null
         && JurassicCreepers.isFreshSpawn(reason)
         && Feature.CREEPERS_JURASICOS.on()
         && server.getRandom().nextDouble() < Settings.CREEPER_JURASICO.chance()) {
         out = JurassicCreepers.TYPE;
      }

      if (NuclearCreepers.TYPE != null && (out == type || RouletteDifficultyChanges.nuclearCreepers() || RouletteDifficultyChanges.someNuclearCreepers())) {
         EntityType<?> replacement = RouletteDifficultyChanges.creeperReplacement(server.getRandom());
         if (replacement != null && (out == type || replacement == NuclearCreepers.TYPE)) {
            out = replacement;
         }
      }

      return out;
   }

   public static Entity cambia(Entity e, Level level, EntitySpawnReason reason) {
      if (e == null) {
         return null;
      }

      EntityType<?> t = elige(e.getType(), level, reason);
      Entity n = t == e.getType() ? null : t.create(level);
      if (n == null) {
         return e;
      }

      n.moveTo(e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getXRot());
      return n;
   }

   private CreeperReemplazo() {
   }
}
