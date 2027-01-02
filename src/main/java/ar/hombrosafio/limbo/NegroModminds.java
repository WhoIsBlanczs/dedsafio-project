package ar.hombrosafio.limbo;

import ar.hombrosafio.limbo.LimboClient.GhostState;
import net.minecraft.resources.ResourceLocation;

final class NegroModminds {
   private static final int NEGRO = -433379533;
   private static final ResourceLocation TEXTURA = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modminds")
      ? ResourceLocation.fromNamespaceAndPath("modminds", "textures/entities/fantasmanegro.png")
      : ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/limbo_ghost_nexo_black.png");

   private NegroModminds() {
   }

   static boolean es(GhostState var0) {
      return !var0.soul && !var0.eye && var0.tint == -433379533;
   }

   static boolean forma(GhostState var0) {
      return es(var0) || NexoGhostModel.isNexo0(var0);
   }

   static ResourceLocation textura(ResourceLocation var0, GhostState var1) {
      return es(var1) ? TEXTURA : NexoGhostModel.texture0(var0, var1);
   }
}
