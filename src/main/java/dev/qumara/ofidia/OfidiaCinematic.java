package dev.qumara.ofidia;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;

public final class OfidiaCinematic {
   private static final Map<UUID, OfidiaCinematic.Saved> ACTIVE = new HashMap<>();
   private static boolean loaded;

   public static void init() {
      load();
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> restore(handler.player));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> restore(handler.player));
      ServerLifecycleEvents.SERVER_STOPPING.register(OfidiaCinematic::restoreOnlinePlayers);
   }

   public static void start(ServerLevel world, OfidiaCameraEntity camera, Entity boss) {
      for (ServerPlayer player : world.players()) {
         if (player.isAlive() && !player.isSpectator() && !(player.distanceToSqr(boss) > 5184.0)) {
            OfidiaCinematic.Saved saved = new OfidiaCinematic.Saved(
               world.dimension().identifier().toString(),
               boss.getStringUUID(),
               player.gameMode.getGameModeForPlayer(),
               player.getX(),
               player.getY(),
               player.getZ(),
               player.getYRot(),
               player.getXRot(),
               player.isInvulnerable()
            );
            ACTIVE.put(player.getUUID(), saved);
            player.setPermanentlyInvulnerable(true);
            player.setGameMode(GameType.SPECTATOR);
            player.connection.send(new ClientboundSetCameraPacket(camera));
         }
      }

      persist();
   }

   public static int participantCount(ServerLevel world, Entity boss) {
      int count = 0;

      for (ServerPlayer player : world.players()) {
         if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(boss) <= 16384.0) {
            count++;
         }
      }

      return count;
   }

   public static void end(ServerLevel world, Entity boss) {
      String dimension = world.dimension().identifier().toString();

      for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
         OfidiaCinematic.Saved saved = ACTIVE.get(id);
         if (saved != null && saved.world.equals(dimension) && saved.boss.equals(boss.getStringUUID())) {
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
               restore(player);
            }
         }
      }
   }

   public static void restore(ServerPlayer player) {
      OfidiaCinematic.Saved saved = ACTIVE.remove(player.getUUID());
      if (saved != null) {
         try {
            player.connection.send(new ClientboundSetCameraPacket(player));
            player.setPermanentlyInvulnerable(saved.invulnerable);
            player.setGameMode(saved.mode);
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, Identifier.parse(saved.world));
            ServerLevel destination = player.level().getServer().getLevel(key);
            if (destination != null) {
               dev.qumara.compat.Compat.teleport(player, destination, saved.x, saved.y, saved.z, saved.yaw, saved.pitch);
            } else {
               player.setYRot(saved.yaw);
               player.setXRot(saved.pitch);
               player.teleportTo(saved.x, saved.y, saved.z);
            }
         } finally {
            persist();
         }
      }
   }

   private static void restoreOnlinePlayers(MinecraftServer server) {
      for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
         ServerPlayer player = server.getPlayerList().getPlayer(id);
         if (player != null) {
            restore(player);
         }
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("ofidia_camera_restore.properties");
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         Path file = file();
         if (Files.exists(file)) {
            Properties p = new Properties();

            try (InputStream in = Files.newInputStream(file)) {
               p.load(in);

               for (String key : p.stringPropertyNames()) {
                  try {
                     ACTIVE.put(UUID.fromString(key), OfidiaCinematic.Saved.decode(p.getProperty(key)));
                  } catch (RuntimeException var7) {
                  }
               }
            } catch (IOException var9) {
            }
         }
      }
   }

   private static void persist() {
      Properties p = new Properties();
      ACTIVE.forEach((id, saved) -> p.setProperty(id.toString(), saved.encode()));

      try {
         Files.createDirectories(file().getParent());

         try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Restores players if an Ofidia intro is interrupted");
         }
      } catch (IOException var6) {
      }
   }

   private OfidiaCinematic() {
   }

   private record Saved(String world, String boss, GameType mode, double x, double y, double z, float yaw, float pitch, boolean invulnerable) {
      String encode() {
         return this.world
            + "|"
            + this.boss
            + "|"
            + this.mode.name()
            + "|"
            + this.x
            + "|"
            + this.y
            + "|"
            + this.z
            + "|"
            + this.yaw
            + "|"
            + this.pitch
            + "|"
            + this.invulnerable;
      }

      static OfidiaCinematic.Saved decode(String s) {
         String[] v = s.split("\\|", -1);
         return new OfidiaCinematic.Saved(
            v[0],
            v[1],
            GameType.valueOf(v[2]),
            Double.parseDouble(v[3]),
            Double.parseDouble(v[4]),
            Double.parseDouble(v[5]),
            Float.parseFloat(v[6]),
            Float.parseFloat(v[7]),
            Boolean.parseBoolean(v[8])
         );
      }
   }
}
