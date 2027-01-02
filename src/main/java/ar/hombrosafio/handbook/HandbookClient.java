package ar.hombrosafio.handbook;

import ar.hombrosafio.ActiveChangesPayload;
import ar.hombrosafio.handbook.HandbookCatalog.Entry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class HandbookClient {
   public static KeyMapping OPEN_KEY;
   public static HandbookPayload snapshot = HandbookPayload.empty();
   public static List<Entry> catalog = List.of();
   public static boolean hasCatalog;
   public static boolean hasSnapshot;
   public static List<String> activeChanges = List.of();
   public static Map<String, Long> activeSince = Map.of();
   public static long serverClockOffset;

   private HandbookClient() {
   }

   public static void register() {
      Category category = Category.register(ResourceLocation.fromNamespaceAndPath("hombrosafio", "menu"));
      OPEN_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.hombrosafio.handbook", 16, category));
      ClientPlayNetworking.registerGlobalReceiver(HandbookPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         snapshot = payload;
         hasSnapshot = true;
         if (payload.catalog() && context.client().level != null) {
            catalog = HandbookCatalog.build(context.client().level, payload.items(), payload.recipes());
            hasCatalog = true;
            if (context.client().screen instanceof HandbookScreen screen) {
               screen.catalogChanged();
            }
         }

         if (payload.open()) {
            context.client().setScreen(new HandbookScreen());
         }
      }));
      MissionAdminScreen.registerClient();
      ClientPlayNetworking.registerGlobalReceiver(ActiveChangesPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         activeChanges = payload.changes().stream().map(ar.hombrosafio.ActiveChangesPayload.Entry::id).toList();
         HashMap<String, Long> since = new HashMap();

         for (ar.hombrosafio.ActiveChangesPayload.Entry e : payload.changes()) {
            since.put(e.id(), e.since());
         }

         activeSince = since;
         serverClockOffset = payload.serverNow() - System.currentTimeMillis();
      }));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (OPEN_KEY.consumeClick()) {
            if (client.player != null && client.level != null && client.screen == null) {
               client.setScreen(new HandbookScreen());
            }
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         snapshot = HandbookPayload.empty();
         catalog = List.of();
         hasCatalog = false;
         hasSnapshot = false;
         activeChanges = List.of();
         activeSince = Map.of();
      });
   }

   public static boolean request(boolean catalog) {
      if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(HandbookRequestPayload.TYPE)) {
         ClientPlayNetworking.send(new HandbookRequestPayload(catalog));
         return true;
      } else {
         return false;
      }
   }
}
