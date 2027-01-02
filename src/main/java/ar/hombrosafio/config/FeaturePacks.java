package ar.hombrosafio.config;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import org.slf4j.Logger;

public final class FeaturePacks {
   private static final Logger LOG = LogUtils.getLogger();

   private FeaturePacks() {
   }

   public static void register() {
      ModContainer mod = (ModContainer)FabricLoader.getInstance().getModContainer("hombrosafio").orElseThrow();

      for (Feature f : Feature.values()) {
         if (f.pack != null) {
            ResourceManagerHelper.registerBuiltinResourcePack(
               ResourceLocation.fromNamespaceAndPath("hombrosafio", f.pack), mod, Component.literal("Micosafío · " + f.title), ResourcePackActivationType.DEFAULT_ENABLED
            );
         }
      }

      ServerLifecycleEvents.SERVER_STARTED.register(FeaturePacks::reconcile);
      SeasonConfig.onAnyChange(FeaturePacks::reconcile);
   }

   public static String packId(Feature f) {
      return "hombrosafio:" + f.pack;
   }

   public static boolean loaded(MinecraftServer server, Feature f) {
      return f.pack == null || server.getPackRepository().getSelectedIds().contains(packId(f));
   }

   public static void reconcile(MinecraftServer server) {
      PackRepository repository = server.getPackRepository();
      ArrayList<String> selected = new ArrayList(repository.getSelectedIds());
      boolean change = false;

      for (Feature f : Feature.values()) {
         if (f.pack != null) {
            String id = packId(f);
            if (!repository.isAvailable(id)) {
               LOG.warn("Micosafío: no se encontró el datapack {}", id);
            } else {
               boolean want = f.on();
               boolean has = selected.contains(id);
               if (want && !has) {
                  selected.add(id);
                  change = true;
               } else if (!want && has) {
                  selected.remove(id);
                  change = true;
               }
            }
         }
      }

      if (change) {
         LOG.info("Micosafío: recargando datos de la temporada ({} datapacks)", selected.size());
         server.reloadResources(selected).exceptionally(e -> {
            LOG.error("Micosafío: no se pudieron recargar los datos", e);
            return null;
         });
      }
   }
}
