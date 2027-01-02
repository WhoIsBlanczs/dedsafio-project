package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;

public final class JurassicBossManager {
   private static final Set<String> ACTIVE = new HashSet();
   private static final Set<String> CANCELLED = new HashSet();
   private static MinecraftServer server;

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         server = s;
         ACTIVE.clear();
         CANCELLED.clear();
         Path p = path();
         if (Files.exists(p, new LinkOption[0])) {
            try {
               JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
               if (root.has("active")) {
                  root.getAsJsonArray("active").forEach(v -> ACTIVE.add(v.getAsString()));
               }

               if (root.has("cancelled")) {
                  root.getAsJsonArray("cancelled").forEach(v -> CANCELLED.add(v.getAsString()));
               }
            } catch (Exception e) {
               throw new IllegalStateException("Cannot load queen encounter state", e);
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         server = null;
         ACTIVE.clear();
         CANCELLED.clear();
      });
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof CarnivorousQueen q) {
            String uuid = q.getUUID().toString();
            if (CANCELLED.contains(uuid)) {
               q.cancel();
               return;
            }

            if (ACTIVE.add(uuid)) {
               save();
            }
         } else if (P.entityTags(entity).stream().anyMatch(t -> t.startsWith("queen_") && CANCELLED.contains(t.substring(6)))) {
            entity.discard();
         }
      });
      ServerEntityEvents.ENTITY_UNLOAD.register((Unload)(entity, level) -> {
         if (entity instanceof CarnivorousQueen q) {
            q.clearBossBar();
         }
      });
   }

   public static boolean hasActive() {
      return !ACTIVE.isEmpty();
   }

   public static void finished(UUID uuid) {
      String id = uuid.toString();
      boolean changed = ACTIVE.remove(id);
      changed |= CANCELLED.add(id);
      if (changed) {
         save();
      }
   }

   public static int cancelAll(ServerLevel level) {
      int count = ACTIVE.size();
      CANCELLED.addAll(ACTIVE);
      ACTIVE.clear();
      save();
      ArrayList<Entity> snapshot = new ArrayList();

      for (ServerLevel world : level.getServer().getAllLevels()) {
         world.getAllEntities().forEach(snapshot::add);
      }

      for (Entity e : snapshot) {
         if (e instanceof CarnivorousQueen q) {
            q.cancel();
         } else if (P.entityTags(e).stream().anyMatch(t -> t.startsWith("queen_") && CANCELLED.contains(t.substring(6)))) {
            e.discard();
         }
      }

      return count;
   }

   private static Path path() {
      return server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/queen.json");
   }

   private static void save() {
      if (server != null) {
         try {
            JsonObject root = new JsonObject();
            JsonArray active = new JsonArray();
            JsonArray cancelled = new JsonArray();
            ACTIVE.stream().sorted().forEach(active::add);
            CANCELLED.stream().sorted().forEach(cancelled::add);
            root.add("active", active);
            root.add("cancelled", cancelled);
            Files.createDirectories(path().getParent(), new FileAttribute[0]);
            Path temp = path().resolveSibling("queen.json.tmp");
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root), new OpenOption[0]);
            Files.move(temp, path(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         } catch (Exception e) {
            throw new IllegalStateException("Cannot save queen encounter state", e);
         }
      }
   }
}
