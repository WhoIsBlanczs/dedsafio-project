package ar.hombrosafio.jurasico;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class JurassicWorld {
   public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, JurassicContent.id("selva_ancestral"));

   public static void register() {
      Registry.register(BuiltInRegistries.CHUNK_GENERATOR, JurassicContent.id("jurassic"), JurassicChunkGenerator.CODEC);
      Registry.register(BuiltInRegistries.FEATURE_TYPE, JurassicContent.id("jurassic_entrance"), JurassicEntrance.CODEC);
   }
}
