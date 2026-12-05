package net.ruleta.bunker;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.ruleta.MomentosBunker;

/** /bunker abrir | cerrar: abre o cierra el portón del búnker (el refugio de Micosafío si está). */
public final class ComandoPuertas {
   private ComandoPuertas() {
   }

   public static void alRegistrar(CommandDispatcher<CommandSourceStack> d) {
      d.register(Commands.literal("bunker")
         .requires(s -> net.ruleta.compat.Compat.permiso(s, 2))
         .then(Commands.literal("abrir").executes(c -> mover(c.getSource(), true)))
         .then(Commands.literal("cerrar").executes(c -> mover(c.getSource(), false))));
   }

   private static int mover(CommandSourceStack src, boolean abrir) {
      if (RefugioHS.disponible()) {
         RefugioHS.puerta(src.getServer(), abrir);
         src.sendSuccess(() -> Component.literal(abrir ? "Abriendo el portón del búnker de Micosafío." : "Cerrando el portón del búnker de Micosafío."), true);
         return 1;
      }

      if (MomentosBunker.puertaManual(src.getServer(), abrir)) {
         src.sendSuccess(() -> Component.literal(abrir ? "Abriendo la puerta del búnker." : "Cerrando la puerta del búnker."), true);
         return 1;
      }

      src.sendFailure(Component.literal("No hay ningún búnker activo (y Micosafío no está instalado)."));
      return 0;
   }
}
