package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.gleba.DevourerGrabClient;
import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.JurassicEntities;
import ar.hombrosafio.jurasico.QueenEscapePayload;
import ar.hombrosafio.jurasico.QueenHazard;
import ar.hombrosafio.jurasico.QueenPullPayload;
import java.util.ArrayList;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class QueenAttackClient {
   private static Vec3 center = Vec3.ZERO;
   private static UUID session;
   private static int presses;
   private static int sequence;
   private static boolean held;

   public static void register() {
      EntityRendererRegistry.register(JurassicEntities.QUEEN_HAZARD, QueenHazardRenderer::new);
      ClientPlayNetworking.registerGlobalReceiver(QueenPullPayload.TYPE, (p, c) -> c.client().execute(() -> {
         if (!p.active()) {
            if (p.session().equals(session)) {
               clear();
            }
         } else {
            if (!p.session().equals(session)) {
               session = p.session();
               sequence = 0;
               held = false;
            }

            presses = p.presses();
            center = p.center();
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> clear());
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)mc -> {
               if (mc.player != null && mc.level != null && mc.player.isAlive()) {
                  if (held && !mc.isWindowActive()) {
                     key(0, 32);
                  }

                  if (mc.level != null) {
                     ArrayList<QueenHazard> clouds = new ArrayList();

                     for (Entity e : mc.level.entitiesForRendering()) {
                        if (e instanceof QueenHazard h && h.kind() == 0 && h.age() >= 24 && mc.player.distanceToSqr(h) < 2304.0) {
                           clouds.add(h);
                        }
                     }

                     for (int i = 0; i < Math.min(36, clouds.size() * 3); i++) {
                        QueenHazard h = (QueenHazard)clouds.get(Math.floorMod(mc.player.tickCount * 36 + i, clouds.size()));
                        double a = mc.level.getRandom().nextDouble() * Math.PI * 2.0;
                        double r = Math.sqrt(mc.level.getRandom().nextDouble()) * 3.8;
                        mc.level
                           .addParticle(
                              new DustParticleOptions(9583034, 2.0F),
                              h.getX() + Math.cos(a) * r,
                              h.getY() + 0.3 + mc.level.getRandom().nextDouble() * 1.4,
                              h.getZ() + Math.sin(a) * r,
                              0.0,
                              0.015,
                              0.0
                           );
                     }
                  }
               } else {
                  clear();
               }
            }
         );
      HudElementRegistry.addLast(JurassicContent.id("queen_escape"), (g, d) -> draw(g));
   }

   public static Vec3 pullMovement(LocalPlayer player, Vec3 movement) {
      if (session != null && !JurassicCreeperClient.trapped() && player.isAlive() && !player.isSpectator() && !player.isCreative()) {
         Vec3 direction = center.subtract(player.position()).multiply(1.0, 0.0, 1.0);
         double distance = direction.length();
         return distance < 0.001 ? movement : movement.add(direction.scale(Math.min(0.05, distance) / distance));
      } else {
         return movement;
      }
   }

   public static boolean pulling() {
      return session != null;
   }

   public static boolean spaceHeld() {
      return held;
   }

   public static void key(int action, int key) {
      if (session != null && key == 32 && action != 2) {
         Minecraft mc = Minecraft.getInstance();
         boolean down = action == 1;
         if (!down || mc.gui.screen() == null && mc.isWindowActive()) {
            if (down != held) {
               held = down;
               if (ClientPlayNetworking.canSend(QueenEscapePayload.TYPE)) {
                  ClientPlayNetworking.send(new QueenEscapePayload(session, ++sequence, down));
               }
            }
         }
      }
   }

   public static void clear() {
      session = null;
      presses = 0;
      sequence = 0;
      held = false;
   }

   private static void draw(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (session != null && mc.player != null && !mc.gui.hud.isHidden() && !DevourerGrabClient.active()) {
         drawSpaceButton(g, spaceHeld());
      }
   }

   public static void drawSpaceButton(GuiGraphicsExtractor g, boolean down) {
      Minecraft mc = Minecraft.getInstance();
      int x = g.guiWidth() / 2;
      int y = g.guiHeight() - 72;
      int offset = down ? 2 : 0;
      g.fill(x - 37, y + 3, x + 37, y + 14, -1156573673);
      g.fill(x - 36, y + offset, x + 36, y + 11 + offset, -6377550);
      g.fill(x - 34, y + offset, x + 34, y + 8 + offset, -1576721);
      g.fill(x - 33, y + 1 + offset, x + 33, y + 2 + offset, -1);
      g.fill(x - 29, y + 8 + offset, x + 29, y + 10 + offset, -4665648);
      g.centeredText(mc.font, "ESPACIO", x, y - 11, down ? -39335 : -1181969);
      if (down) {
         g.fill(x - 42, y + 3, x - 40, y + 8, -2015943);
         g.fill(x + 40, y + 3, x + 42, y + 8, -2015943);
      }
   }
}
