package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import com.google.gson.Gson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.time.Instant;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ShipAudit {
   private static final Logger LOG = LoggerFactory.getLogger("hombrosafio-ships");
   private static boolean ledgerReady;

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         ledgerReady = false;
         if (FabricLoader.getInstance().isModLoaded("ledger")) {
            try {
               ledgerReady = false;
            } catch (LinkageError | RuntimeException e) {
               LOG.warn("No se pudo activar el registro de naves en Ledger; se conserva la auditoría JSONL", e);
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> ledgerReady = false);
   }

   public static void record(ServerPlayer p, Spaceship ship, String action, ItemStack item) {
      LinkedHashMap<String, Object> row = new LinkedHashMap();
      row.put("time", Instant.now().toString());
      row.put("action", action);
      row.put("player", p.getName().getString());
      row.put("player_uuid", p.getUUID().toString());
      row.put("ship_uuid", ship.getUUID().toString());
      row.put("owner", ship.ownerLabel());
      row.put("owner_uuid", ship.owner == null ? "" : ship.owner.toString());
      row.put("dimension", ship.level().dimension().location().toString());
      row.put("x", ship.getX());
      row.put("y", ship.getY());
      row.put("z", ship.getZ());

      try {
         Path file = p.level().getServer().getWorldPath(LevelResource.ROOT).resolve("hombrosafio/ships-audit.jsonl");
         Files.createDirectories(file.getParent(), new FileAttribute[0]);
         Files.writeString(file, new Gson().toJson(row) + "\n", StandardCharsets.UTF_8, new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.APPEND});
      } catch (IOException e) {
         LOG.warn("No se pudo guardar la auditoría de la nave", e);
      }

   }

   private ShipAudit() {
   }
}
