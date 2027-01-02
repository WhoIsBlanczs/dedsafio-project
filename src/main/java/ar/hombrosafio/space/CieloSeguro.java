package ar.hombrosafio.space;

import ar.hombrosafio.limbo.Limbo;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.minecraft.client.Minecraft;

public final class CieloSeguro {
   static final int CUADROS = 120;
   private static boolean leido;
   private static boolean apagado;
   private static boolean avisado;
   private static boolean probando;
   private static int buenos;

   private CieloSeguro() {
   }

   private static Path archivo(String var0) {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(var0);
   }

   private static void escribe(String var0, String var1) {
      try {
         Path var2 = archivo(var0);
         Files.createDirectories(var2.getParent(), new FileAttribute[0]);
         Files.writeString(var2, var1, new OpenOption[0]);
      } catch (Exception var3) {
      }
   }

   private static void borra(String var0) {
      try {
         Files.deleteIfExists(archivo(var0));
      } catch (Exception var2) {
      }
   }

   private static void apaga(String var0) {
      apagado = true;
      borra("micosafio_limbo_probando.txt");
      System.err.println("[Micosafio] Cielo del Limbo apagado en este equipo: " + var0);
   }

   public static void dibuja() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && Limbo.is(var0.level)) {
         if (!leido) {
            leido = true;
            if (Files.exists(archivo("micosafio_limbo_probando.txt"), new LinkOption[0])) {
               escribe(
                  "micosafio_limbo_sin_cielo.txt",
                  "El juego se cerro al dibujar el cielo del Limbo, asi que quedo apagado.\nBorra este archivo para volver a probarlo.\n"
               );
               apaga("la vez anterior el juego se cerro");
            } else if (Files.exists(archivo("micosafio_limbo_sin_cielo.txt"), new LinkOption[0])) {
               apaga("config/micosafio_limbo_sin_cielo.txt");
            }
         }

         if (!apagado) {
            try {
               if (!probando) {
                  probando = true;
                  escribe("micosafio_limbo_probando.txt", "Prueba en curso.\n");
               }

               if (ar.hombrosafio.compat.cliente.Sombreadores.de(OrbitSkyRenderer.LIMBO_PIPELINE) == null) {
                  if (!avisado) {
                     avisado = true;
                     buenos = 120;
                     borra("micosafio_limbo_probando.txt");
                     System.err.println("[Micosafio] El shader del cielo del Limbo no esta disponible en este equipo");
                  }

                  return;
               }

               OrbitSkyRenderer.dibujaCielo();
               if (buenos < 120 && ++buenos == 120) {
                  borra("micosafio_limbo_probando.txt");
               }
            } catch (RuntimeException | LinkageError var2) {
               apaga(var2.toString());
            }
         }
      } else {
         OrbitSkyRenderer.dibujaCielo();
      }
   }
}
