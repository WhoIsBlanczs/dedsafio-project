package net.ruleta;

import java.nio.file.Files;
import java.nio.file.Path;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * La tienda /ah de Hombrosafío (función «subastas») viene apagada: se enciende una vez en cada mundo. Si un admin la apaga
 * después con /hombrosafio admin config desactivar subastas, se queda apagada.
 */
public final class SubastasHS {
   private static boolean pendiente;

   private SubastasHS() {
   }

   public static void registrar() {
      ServerLifecycleEvents.SERVER_STARTED.register(s -> pendiente = true);
      ServerTickEvents.END_SERVER_TICK.register(s -> {
         if (pendiente) {
            pendiente = false;
            activar(s);
         }
      });
   }

   private static void activar(MinecraftServer server) {
      Path marca = server.getWorldPath(LevelResource.ROOT).resolve("ruleta_subastas_activadas");
      if (Files.exists(marca)) {
         return;
      }

      try {
         Class<?> config = Class.forName("ar.hombrosafio.config.SeasonConfig");
         Class<?> funcion = Class.forName("ar.hombrosafio.config.Feature");
         @SuppressWarnings({"unchecked", "rawtypes"})
         Object subastas = Enum.valueOf((Class<Enum>)funcion, "SUBASTAS");
         config.getMethod("set", CommandSourceStack.class, funcion, boolean.class).invoke(null, server.createCommandSourceStack(), subastas, true);
         Files.writeString(marca, "La tienda /ah de Hombrosafío se activó una vez en este mundo.\n");
         RuletaMod.LOGGER.info("Tienda /ah de Hombrosafío activada");
      } catch (ClassNotFoundException e) {
         // sin Hombrosafío
      } catch (Exception | LinkageError e) {
         RuletaMod.LOGGER.warn("No se pudo activar la tienda /ah de Hombrosafío: {}", e.toString());
      }
   }
}
