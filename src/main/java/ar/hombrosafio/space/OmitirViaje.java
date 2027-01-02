package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class OmitirViaje {
   static final int COSTO = 20;

   private OmitirViaje() {
   }

   static void pedir(Spaceship var0, ServerPlayer var1) {
      if (var0.fuel() >= 20) {
         var0.skipTravel(var1);
      } else {
         var0.held = false;
         var0.skipArmed = false;
         P.sendOverlayMessage(var1, Component.literal("§cPara omitir el viaje necesitás 20% de combustible. Tenés " + var0.fuel() + "%."));
      }
   }

   static void llegar(Spaceship var0, float var1) {
      var0.setTilt(var1);
      var0.fuel(var0.fuel() - 20);
   }
}
