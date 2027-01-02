package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.Spaceflight;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

public final class NonatoCueClient {
   private static final ResourceLocation VIGNETTE = Spaceflight.id("textures/entity/nonato_fx_vignette.png");
   private static int color;
   private static int age;
   private static float shake;
   private static float flash;
   private static int flashColor;

   private NonatoCueClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(NonatoCuePayload.TYPE, (p, c) -> c.client().execute(() -> {
         color = p.color();
         shake = Math.max(shake, p.shake());
         if (p.flash() > 0.0F) {
            flash = Math.max(flash, p.flash());
            flashColor = p.color() & 16777215;
         }
      }));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         age++;
         shake *= 0.86F;
         if (shake < 0.01F) {
            shake = 0.0F;
         }

         flash *= 0.9F;
         if (flash < 0.01F) {
            flash = 0.0F;
         }

         if (mc.level == null) {
            shake = 0.0F;
            flash = 0.0F;
         }
      });
      HudElementRegistry.addLast(Spaceflight.id("nonato_cue"), (g, d) -> draw(g));
   }

   public static float yawShake(float partial) {
      return shake == 0.0F ? 0.0F : (float)((Math.sin((age + partial) * 2.7) + Math.sin((age + partial) * 4.1)) * shake * 0.5);
   }

   public static float pitchShake(float partial) {
      return shake == 0.0F ? 0.0F : (float)((Math.sin((age + partial) * 3.3 + 1.0) + Math.sin((age + partial) * 5.3)) * shake * 0.5);
   }

   private static void draw(GuiGraphicsExtractor g) {
      if (flash > 0.0F) {
         int alpha = Math.round(Math.min(1.0F, flash) * 150.0F);
         g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), alpha << 24 | flashColor);
      }
   }
}
