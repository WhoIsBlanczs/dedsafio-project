package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.JurassicCreeper;
import ar.hombrosafio.jurasico.JurassicCreepers;
import ar.hombrosafio.jurasico.VineTrapPayload;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.StartTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class JurassicCreeperClient {
   private static VineTrapScreen screen;
   private static ClientLevel trappedLevel;

   public static void register() {
      EntityRendererRegistry.register(JurassicCreepers.TYPE, JurassicCreeperClient.Renderer::new);
      ClientPlayNetworking.registerGlobalReceiver(VineTrapPayload.TYPE, (payload, context) -> context.client().execute(() -> receive(payload)));
      ClientTickEvents.START_CLIENT_TICK.register((StartTick)client -> {
         if (screen != null) {
            if (client.player != null && client.level != null && client.level == trappedLevel && client.player.isAlive() && !client.player.isSpectator()) {
               KeyMapping.releaseAll();
               if (client.gui.screen() != screen) {
                  client.gui.setScreen(screen);
               }

               screen.freezePlayer();
            } else {
               clear(client);
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         if (screen != null && client.level == trappedLevel) {
            screen.freezePlayer();
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clear(client));
   }

   public static boolean trapped() {
      return screen != null;
   }

   private static void receive(VineTrapPayload payload) {
      Minecraft client = Minecraft.getInstance();
      if (!payload.active()) {
         if (screen != null && screen.session().equals(payload.session())) {
            clear(client);
         }
      } else if (payload.letter() >= 65 && payload.letter() <= 90 && client.player != null && client.player.isAlive() && !client.player.isSpectator()) {
         if (screen != null && screen.session().equals(payload.session())) {
            screen.update(payload);
         } else {
            screen = new VineTrapScreen(payload);
            trappedLevel = client.level;
         }

         KeyMapping.releaseAll();
         if (client.gui.screen() != screen) {
            client.gui.setScreen(screen);
         }

         screen.freezePlayer();
      }
   }

   private static void clear(Minecraft client) {
      VineTrapScreen old = screen;
      screen = null;
      trappedLevel = null;
      KeyMapping.releaseAll();
      if (old != null && client.gui.screen() == old) {
         client.gui.setScreen(null);
      }
   }

   private static final class Renderer extends GeoEntityRenderer<JurassicCreeper, LivingEntityRenderState> {
      Renderer(Context context) {
         super(context, new DefaultedEntityGeoModel(JurassicContent.id("jurassic_creeper")));
         this.shadowRadius = 0.4F;
      }
   }
}
