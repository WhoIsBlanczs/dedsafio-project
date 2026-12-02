package net.ruleta.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Solo para las pruebas automáticas (-Druleta.capturas=true): hace una captura del juego cuando el chat dice VISTAn. */
public final class CapturasPrueba {
   private static int espera = -1;
   private static int abrirCajero = -1;

   private CapturasPrueba() {
   }

   public static void instalar() {
      if (!Boolean.getBoolean("ruleta.capturas")) {
         return;
      }

      System.out.println("CAPTURAS_ACTIVAS");
      ClientReceiveMessageEvents.CHAT.register((mensaje, firmado, quien, tipo, cuando) -> {
         if (mensaje.getString().contains("CAJERO_ABRIR")) {
            abrirCajero = 40;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (abrirCajero > 0 && --abrirCajero == 0 && mc.player != null) {
            net.minecraft.core.BlockPos c = mc.player.blockPosition();
            for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(c.offset(-6, -3, -6), c.offset(6, 3, 6))) {
               if (mc.level.getBlockState(p).getBlock() instanceof net.ruleta.cajero.CajeroBloque) {
                  net.ruleta.cajero.client.CajeroCliente.abrir(p.immutable(), net.ruleta.cajero.client.CajeroCliente.saldo);
                  System.out.println("CAJERO_ABIERTO " + p);
                  break;
               }
            }
         }
      });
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
