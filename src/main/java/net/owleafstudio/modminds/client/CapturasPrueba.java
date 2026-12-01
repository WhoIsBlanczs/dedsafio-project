package net.owleafstudio.modminds.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Solo para las pruebas automáticas (-Dmodminds.capturas=true): hace una captura del juego cuando el chat dice VISTAn. */
public final class CapturasPrueba {
   private static int espera = -1;

   private CapturasPrueba() {
   }

   public static void instalar() {
      if (!Boolean.getBoolean("modminds.capturas")) {
         return;
      }

      System.out.println("CAPTURAS_ACTIVAS");
      ClientReceiveMessageEvents.GAME.register((mensaje, encima) -> {
         if (mensaje.getString().contains("VISTA")) {
            espera = 80;
         }
      });
      ClientReceiveMessageEvents.CHAT.register((mensaje, firmado, quien, tipo, cuando) -> {
         if (mensaje.getString().contains("VISTA")) {
            espera = 80;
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
