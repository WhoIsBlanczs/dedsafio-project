package ar.hombrosafio;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class RouletteHud {
   private static RoulettePayload state = RoulettePayload.NONE;
   private static double lastElapsed;
   private static long originNanos;
   private static boolean preview;
   private static long previewSequence = -4611686018427387904L;
   static double testClock = -1.0;

   public static void register() {
      RouletteSounds.register();
      ClientPlayNetworking.registerGlobalReceiver(RoulettePayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (payload.active()) {
            preview = false;
         }

         accept(payload, context.client());
      }));
      ClientPlayNetworking.registerGlobalReceiver(RoulettePreviewPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (!state.active() || preview) {
            startPreview(RouletteColor.values()[payload.color()]);
         }
      }));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (preview && state.active() && elapsed() >= 278.0) {
            preview = false;
            accept(new RoulettePayload(state.sequence(), -1, state.color(), ""), mc);
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         state = RoulettePayload.NONE;
         preview = false;
         RouletteSounds.reset(client);
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null && active()) {
            lastElapsed = Math.max(lastElapsed, elapsed());
            RouletteBrillo.render(g, state, (float)lastElapsed);
         }
      });
   }

   private static void accept(RoulettePayload payload, Minecraft mc) {
      long now = System.nanoTime();
      if (!state.active() || payload.sequence() != state.sequence()) {
         originNanos = now - payload.elapsed() * 50000000L;
         lastElapsed = payload.elapsed();
         RouletteBrillo.NEEDLE.reset();
      } else if (payload.active()) {
         originNanos = Math.min(originNanos, now - payload.elapsed() * 50000000L);
      }

      RouletteSounds.receive(payload, mc);
      state = payload;
   }

   private static void startPreview(RouletteColor color) {
      preview = true;
      accept(new RoulettePayload(++previewSequence, 0, color.ordinal(), ""), Minecraft.getInstance());
   }

   public static boolean active() {
      return state.active();
   }

   static double elapsed() {
      if (!state.active()) {
         return 0.0;
      } else {
         return testClock >= 0.0 ? testClock : Math.max(lastElapsed, (System.nanoTime() - originNanos) / 5.0E7);
      }
   }

   static void testPreview(RouletteColor color) {
      startPreview(color);
   }

   private RouletteHud() {
   }
}
