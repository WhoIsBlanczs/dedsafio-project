package ar.hombrosafio.handbook;

import ar.hombrosafio.config.Feature;
import ar.hombrosafio.jurasico.JurassicWorld;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.space.RedPlanetWorld;
import ar.hombrosafio.space.ThalassaWorld;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class HandbookWorlds {
   public static final List<HandbookWorlds.World> ALL = List.of(
      new HandbookWorlds.World("selva", Feature.SELVA_ANCESTRAL, JurassicWorld.DIMENSION),
      new HandbookWorlds.World("gleba", Feature.GLEBA, RedPlanetWorld.KEY),
      new HandbookWorlds.World("limbo", Feature.LIMBO, Limbo.DIMENSION),
      new HandbookWorlds.World("thalassa", Feature.THALASSA, ThalassaWorld.KEY)
   );
   public static final AttachmentType<List<String>> VISITED = AttachmentRegistry.create(
      ResourceLocation.fromNamespaceAndPath("hombrosafio", "visited_worlds"), builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath()
   );

   private HandbookWorlds() {
   }

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (server.getTickCount() % 40 == 11) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               mark(p);
            }
         }
      });
   }

   public static void mark(ServerPlayer p) {
      ResourceKey<Level> here = p.level().dimension();

      for (HandbookWorlds.World w : ALL) {
         if (w.dimension().equals(here)) {
            List<String> seen = visited(p);
            if (!seen.contains(w.id())) {
               ArrayList<String> next = new ArrayList(seen);
               next.add(w.id());
               p.setAttached(VISITED, List.copyOf(next));
            }
         }
      }
   }

   public static List<String> visited(ServerPlayer p) {
      return (List<String>)p.getAttachedOrElse(VISITED, List.of());
   }

   public record World(String id, Feature feature, ResourceKey<Level> dimension) {
   }
}
