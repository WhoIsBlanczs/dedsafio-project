package dev.qumara;

import dev.qumara.cinematic.QumaraCinematic;
import dev.qumara.combat.RootedManager;
import dev.qumara.combat.VenomManager;
import dev.qumara.net.QumaraNetworking;
import dev.qumara.ofidia.OfidiaCinematic;
import dev.qumara.ofidia.OfidiaConfig;
import dev.qumara.registry.ModEntities;
import dev.qumara.registry.ModItems;
import dev.qumara.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class QumaraMod implements ModInitializer {
   public static final String MOD_ID = "qumara";

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("qumara", path);
   }

   public void onInitialize() {
      OfidiaConfig.load();
      OfidiaCinematic.init();
      QumaraCinematic.init();
      ModSounds.init();
      ModEntities.init();
      ModItems.init();
      QumaraNetworking.registerPayloads();
      RootedManager.init();
      VenomManager.init();
   }
}
