package net.ruleta.client.fx;

import com.supernova.client.ScreenEffectHandler;

import net.ruleta.client.agujero.AgujeroCliente;
import net.ruleta.client.meteoritos.MeteoritosCliente;
import net.ruleta.client.tornado.TornadoCliente;

/** Cuándo un Momento Reviil tapa el cielo o las nubes de Minecraft (EfectosEclipse.omitirCielo/omitirNubes en 1.21.1). */
public final class Cielos {
   private Cielos() {
   }

   public static boolean omitirCielo() {
      return AgujeroCliente.tapaCielo() || ScreenEffectHandler.skyMix > 0.02F || MeteoritosCliente.tapaCielo();
   }

   public static boolean omitirNubes() {
      return omitirCielo() || TornadoCliente.tapaCielo();
   }
}
