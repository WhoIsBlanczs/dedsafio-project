package dev.qumara.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Screenshot;

/** Solo para las pruebas automáticas (-Dqumara.capturas=true): captura cuando el chat dice VISTAn. */
public final class CapturasPrueba {
   private static int espera = -1;

   private CapturasPrueba() {
   }

   private static boolean probado;

   /** Como pulsar F1: busca el booleano "oculto" del HUD por reflexión (solo pruebas). */
   private static void ocultarHud(net.minecraft.client.Minecraft mc) {
      if (probado) {
         return;
      }
      probado = true;
      for (String n : new String[]{"isHidden", "hidden"}) {
         try {
            java.lang.reflect.Field f = mc.gui.hud.getClass().getDeclaredField(n);
            f.setAccessible(true);
            f.setBoolean(mc.gui.hud, true);
            System.out.println("HUD_OCULTO " + n);
            return;
         } catch (ReflectiveOperationException e) {
         }
      }
      System.out.println("HUD_SIN_CAMPO " + java.util.Arrays.toString(mc.gui.hud.getClass().getDeclaredFields()));
   }

   public static void init() {
      if (!Boolean.getBoolean("qumara.capturas")) {
         return;
      }
      ClientReceiveMessageEvents.GAME.register((m, encima) -> {
         if (m.getString().contains("VISTA")) {
            espera = 2;
         }
      });
      ClientReceiveMessageEvents.CHAT.register((m, firmado, quien, tipo, cuando) -> {
         if (m.getString().contains("VISTA")) {
            espera = 2;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (mc.level != null && !mc.gui.hud.isHidden()) {
            ocultarHud(mc);
         }
         if (espera > 0 && --espera == 0) {
            espera = -1;
            Screenshot.grab(mc, false);
            System.out.println("CAPTURA_HECHA");
         }
      });
   }
}
