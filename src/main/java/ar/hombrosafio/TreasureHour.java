package ar.hombrosafio;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class TreasureHour {
   public static final int NORMAL_BOUND = 80000;
   public static final int TREASURE_BOUND = 16000;
   public static final int DEFAULT_MINUTES = 60;
   private static volatile long hasta = -1L;

   private TreasureHour() {
   }

   private static Path archivo() {
      return FabricLoader.getInstance().getConfigDir().resolve("micosafio_hora_tesoro.txt");
   }

   private static void guarda() {
      try {
         if (hasta < 0L) {
            Files.deleteIfExists(archivo());
         } else {
            Files.createDirectories(archivo().getParent(), new FileAttribute[0]);
            Files.writeString(archivo(), Long.toString(hasta), new OpenOption[0]);
         }
      } catch (Exception var1) {
         System.err.println("[Micosafio] No se pudo guardar la hora del tesoro: " + var1);
      }
   }

   static void lee() {
      try {
         if (Files.exists(archivo(), new LinkOption[0])) {
            hasta = Long.parseLong(Files.readString(archivo()).trim());
         }
      } catch (Exception var1) {
         hasta = -1L;
      }
   }

   public static void register() {
      lee();
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(var0, var1, var2) -> var0.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "horadeltesoro"
                              )
                              .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                           .executes(var0x -> start((CommandSourceStack)var0x.getSource(), 60)))
                        .then(
                           Commands.argument("minutos", IntegerArgumentType.integer(1, 10080))
                              .executes(var0x -> start((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "minutos")))
                        ))
                     .then(Commands.literal("terminar").executes(var0x -> terminar((CommandSourceStack)var0x.getSource()))))
                  .then(Commands.literal("estado").executes(var0x -> estado((CommandSourceStack)var0x.getSource())))
            )
         );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)var0 -> {
         if (hasta >= 0L && var0.getTickCount() % 20 == 0 && !active()) {
            fin(var0);
         }
      });
   }

   public static boolean active() {
      return hasta >= 0L && System.currentTimeMillis() < hasta;
   }

   public static int tokenBound() {
      return active() ? 16000 : 80000;
   }

   static String tiempo(long var0) {
      long var2 = var0 / 3600L;
      long var4 = var0 / 60L % 60L;
      long var6 = var0 % 60L;
      StringBuilder var8 = new StringBuilder();
      if (var2 > 0L) {
         var8.append(var2).append(var2 == 1L ? " hora" : " horas");
      }

      if (var4 > 0L) {
         var8.append(var8.isEmpty() ? "" : " ").append(var4).append(var4 == 1L ? " minuto" : " minutos");
      }

      if (var8.isEmpty() || var2 == 0L && var4 < 5L && var6 > 0L) {
         var8.append(var8.isEmpty() ? "" : " ").append(var6).append(var6 == 1L ? " segundo" : " segundos");
      }

      return var8.toString();
   }

   public static int start(CommandSourceStack var0, int var1) {
      hasta = System.currentTimeMillis() + var1 * 60000L;
      guarda();
      anuncia(
         var0.getServer(),
         "✹ ¡HORA DEL TESORO x2! Durante " + tiempo(var1 * 60L) + " los premios con estrella y el Token Blanczs salen el doble de seguido en la tragamonedas."
      );
      return 1;
   }

   private static int terminar(CommandSourceStack var0) {
      if (!active()) {
         var0.sendFailure(Component.literal("No hay una hora del tesoro activa."));
         return 0;
      } else {
         fin(var0.getServer());
         return 1;
      }
   }

   private static int estado(CommandSourceStack var0) {
      String var1 = active()
         ? "Hora del tesoro x2 activa: quedan " + tiempo((hasta - System.currentTimeMillis()) / 1000L) + "."
         : "No hay una hora del tesoro activa.";
      var0.sendSuccess(() -> Component.literal(var1), false);
      return 1;
   }

   private static void fin(MinecraftServer var0) {
      hasta = -1L;
      guarda();
      anuncia(var0, "✹ Terminó la hora del tesoro. La tragamonedas vuelve a la normalidad.");
   }

   private static void anuncia(MinecraftServer var0, String var1) {
      var0.getPlayerList().broadcastSystemMessage(Component.literal(var1).withStyle(var0x -> var0x.withColor(16762161).withBold(true)), false);
   }

   public static void setForTest(boolean var0) {
      hasta = var0 ? Long.MAX_VALUE : -1L;
   }
}
