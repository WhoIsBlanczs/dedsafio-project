package ar.hombrosafio.gleba;

import ar.hombrosafio.jurasico.client.QueenAttackClient;
import ar.hombrosafio.space.Spaceflight;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;

public final class DevourerGrabClient {
   private static UUID session;
   private static int sequence;
   private static boolean held;

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(DevourerGrabPayload.TYPE, (p, c) -> c.client().execute(() -> {
         if (!p.active()) {
            if (p.session().equals(session)) {
               clear();
            }
         } else {
            if (!p.session().equals(session)) {
               QueenAttackClient.key(0, 32);
               session = p.session();
               sequence = 0;
               held = false;
            }
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clear());
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (mc.player != null && mc.level != null && mc.player.isAlive()) {
            if (held && !mc.isWindowActive()) {
               key(0, 32);
            }
         } else {
            clear();
         }
      });
      HudElementRegistry.addLast(Spaceflight.id("devourer_escape"), (g, d) -> {
         Minecraft mc = Minecraft.getInstance();
         if (active() && mc.player != null && !mc.gui.hud.isHidden()) {
            QueenAttackClient.drawSpaceButton(g, held);
         }
      });
   }

   public static boolean active() {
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
               if (ClientPlayNetworking.canSend(DevourerEscapePayload.TYPE)) {
                  ClientPlayNetworking.send(new DevourerEscapePayload(session, ++sequence, down));
               }
            }
         }
      }
   }

   private static void clear() {
      session = null;
      sequence = 0;
      held = false;
   }

   private DevourerGrabClient() {
   }
}
