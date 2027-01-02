package ar.hombrosafio.space;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class ThalassaWorld {
   public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Spaceflight.id("thalassa"));

   public static boolean is(Level level) {
      return level != null && level.dimension().equals(KEY);
   }

   public static void register() {
      Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Spaceflight.id("thalassa"), ThalassaChunkGenerator.CODEC);
   }

   public static BlockPos landing(MinecraftServer server, UUID ship) {
      ServerLevel level = server.getLevel(KEY);
      return level == null ? null : GlebaLandingPlatform.get(level).reserve(level, ship);
   }

   private ThalassaWorld() {
   }
}
