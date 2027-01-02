package ar.hombrosafio.dungeon;

import ar.hombrosafio.dungeon.CryptLayout.Spawn;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class DungeonData {
   public Map<String, DungeonData.Instance> instances = new LinkedHashMap();

   public static final class Instance {
      public String id;
      public String dimension;
      public String creator;
      public int x;
      public int y;
      public int z;
      public int cursor;
      public int spawnCursor;
      public int decorCursor;
      public int layoutVersion;
      public long seed;
      public DungeonData.Stage stage = DungeonData.Stage.SHELL;
      public Set<String> dead = new HashSet();
      public Set<Integer> loot = new HashSet();
      public transient CryptLayout layout;
      public transient int chunkCursor;
      public transient int releaseCursor;
      public transient int warmup;
      public transient boolean ticketsReady;
      public transient int commitCursor;
      public transient CompletableFuture<Void> commitFuture;

      public CryptLayout layout() {
         if (this.layout == null) {
            this.layout = new CryptLayout(this.seed, this.layoutVersion);
         }

         return this.layout;
      }

      public boolean generating() {
         return this.stage.ordinal() < DungeonData.Stage.READY.ordinal();
      }

      public boolean contains(BlockPos pos) {
         return pos.getX() >= this.x
            && pos.getX() < this.x + 161
            && pos.getY() >= this.y
            && pos.getY() < this.y + 61
            && pos.getZ() >= this.z
            && pos.getZ() < this.z + 161;
      }

      public BlockPos origin() {
         return new BlockPos(this.x, this.y, this.z);
      }

      public ServerLevel level(MinecraftServer server) {
         return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(this.dimension)));
      }

      public UUID mobId(Spawn spawn) {
         return UUID.nameUUIDFromBytes((this.id + ":" + spawn.room() + ":" + spawn.slot()).getBytes(StandardCharsets.UTF_8));
      }

      public int alive(int room) {
         return (int)this.layout().spawns.stream().filter(s -> s.room() == room && !this.dead.contains(this.mobId(s).toString())).count();
      }

      public int chunksWide() {
         return (this.x + 161 - 1 >> 4) - (this.x >> 4) + 1;
      }

      public int chunksDeep() {
         return (this.z + 161 - 1 >> 4) - (this.z >> 4) + 1;
      }
   }

   public enum Stage {
      SHELL,
      CLEAR,
      BUILD,
      DECORATE,
      SPAWN,
      READY,
      CANCELLED,
      RETIRED;
   }
}
