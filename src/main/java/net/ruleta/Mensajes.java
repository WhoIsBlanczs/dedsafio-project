package net.ruleta;

import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;

/**
 * Avisos de la ruleta original, hechos con la tirada del menú G: gira la ruleta de Hombrosafío
 * del color pedido y al pararse sale el aviso y se ejecuta la acción.
 */
public final class Mensajes {
   private Mensajes() {
   }

   static void programar(RuletaColor c, String quien, String titulo, String txt, int segundos, Collection<ServerPlayer> a, String idCambio, Runnable alEnviar, boolean conAnimacion) {
      programar(c, quien, titulo, txt, segundos, a, idCambio, alEnviar, conAnimacion, false);
   }

   static void programar(RuletaColor c, String quien, String titulo, String txt, int segundos, Collection<ServerPlayer> a, String idCambio, Runnable alEnviar, boolean conAnimacion, boolean sinRuleta) {
      String texto = txt == null ? "" : txt.replace("{jugador}", quien == null ? "" : quien);
      Servidor.tiradaInterna(c.ordinal(), titulo, texto, segundos, alEnviar, !sinRuleta);
   }

   static boolean ocupado() {
      return Servidor.tiradaOcupada();
   }
}
