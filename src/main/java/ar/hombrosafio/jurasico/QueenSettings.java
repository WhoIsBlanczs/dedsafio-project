package ar.hombrosafio.jurasico;

import ar.hombrosafio.ModeratorAccess;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;

public final class QueenSettings {
   public static final int DEFAULT_HEARTS = 15000;
   public static final int DEFAULT_PRESSES = 30;
   private static int hearts = 15000;
   private static int presses = 30;
   private static Path file;

   public static int hearts() {
      return hearts;
   }

   public static int presses() {
      return presses;
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         hearts = 15000;
         presses = 30;
         file = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/queen-settings.json");
         if (Files.exists(file, new LinkOption[0])) {
            try {
               JsonObject d = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
               if (d.has("hearts")) {
                  hearts = Math.clamp(d.get("hearts").getAsInt(), 100, 1000000);
               }

               if (d.has("escape_presses")) {
                  presses = Math.clamp(d.get("escape_presses").getAsInt(), 1, 200);
               }
            } catch (Exception e) {
               throw new IllegalStateException("No se pudo leer queen-settings.json", e);
            }
         }

         for (ServerLevel l : s.getAllLevels()) {
            for (Entity entity : l.getAllEntities()) {
               if (entity instanceof CarnivorousQueen q) {
                  q.applyFixedHealth(false);
               }
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         file = null;
         hearts = 15000;
         presses = 30;
      });
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("reina")
                           .requires(ModeratorAccess::admin))
                        .then(
                           Commands.literal("config")
                              .executes(
                                 c -> {
                                    ((CommandSourceStack)c.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("Reina: " + hearts + " corazones fijos; atracción: " + presses + " espacios."), false
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("espacios")
                           .then(
                              Commands.argument("cantidad", IntegerArgumentType.integer(1, 200))
                                 .executes(
                                    c -> {
                                       setPresses(IntegerArgumentType.getInteger(c, "cantidad"));
                                       ((CommandSourceStack)c.getSource())
                                          .sendSuccess(
                                             () -> Component.literal("Las próximas atracciones requieren " + presses + " pulsaciones de espacio."), true
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("vida")
                        .then(
                           Commands.argument("corazones", IntegerArgumentType.integer(100, 1000000))
                              .executes(
                                 c -> {
                                    setHearts(((CommandSourceStack)c.getSource()).getServer(), IntegerArgumentType.getInteger(c, "corazones"));
                                    ((CommandSourceStack)c.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("Reina: " + hearts + " corazones fijos. Las Reinas activas conservan su porcentaje de vida."),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        )
                  )
            )
         );
   }

   public static void setPresses(int amount) {
      if (amount >= 1 && amount <= 200) {
         presses = amount;
         save();
      } else {
         throw new IllegalArgumentException("Espacios fuera de rango");
      }
   }

   public static void setHearts(MinecraftServer server, int amount) {
      if (amount >= 100 && amount <= 1000000) {
         hearts = amount;
         save();

         for (ServerLevel l : server.getAllLevels()) {
            for (Entity e : l.getAllEntities()) {
               if (e instanceof CarnivorousQueen q) {
                  q.applyFixedHealth(false);
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Vida fuera de rango");
      }
   }

   private static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            JsonObject d = new JsonObject();
            d.addProperty("hearts", hearts);
            d.addProperty("escape_presses", presses);
            Path tmp = file.resolveSibling("queen-settings.json.tmp");
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().create().toJson(d), new OpenOption[0]);

            try {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar queen-settings.json", e);
         }
      }
   }
}
