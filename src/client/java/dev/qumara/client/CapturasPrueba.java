package dev.qumara.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Screenshot;

/** Solo para las pruebas automáticas (-Dqumara.capturas=true): captura cuando el chat dice VISTAn. */
public final class CapturasPrueba {
   private static int espera = -1;

   private CapturasPrueba() {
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
         if (espera > 0 && --espera == 0) {
            espera = -1;
            Screenshot.grab(mc, false);
            System.out.println("CAPTURA_HECHA");
         }
      });
   }
}
