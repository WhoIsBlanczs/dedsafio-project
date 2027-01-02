package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.dungeon.DungeonData.Instance;
import ar.hombrosafio.mixin.DungeonChunkSaveAccessor;
import ar.hombrosafio.mixin.DungeonEntityManagerAccessor;
import ar.hombrosafio.mixin.DungeonEntitySaveAccessor;
import ar.hombrosafio.mixin.DungeonEntityStorageAccessor;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;

final class DungeonCommit {
   private DungeonCommit() {
   }

   static boolean tick(ServerLevel level, Instance i) {
      PersistentEntitySectionManager<Entity> manager = ((DungeonEntityManagerAccessor)level).hs$dungeonEntityManager();
      DungeonEntitySaveAccessor entities = (DungeonEntitySaveAccessor)manager;
      entities.hs$processDungeonLoads();
      int width = i.chunksWide();
      int total = width * i.chunksDeep();
      if (i.commitCursor < total) {
         ChunkPos pos = new ChunkPos((i.x >> 4) + i.commitCursor % width, (i.z >> 4) + i.commitCursor / width);
         if (!entities.hs$queueDungeonEntities(P.pack(pos), entity -> {})) {
            return false;
         }

         ((DungeonChunkSaveAccessor)level.getChunkSource().chunkMap).hs$queueDungeonChunkSave(level.getChunk(pos.x, pos.z));
         i.commitCursor++;
         return false;
      } else {
         if (i.commitFuture == null) {
            SimpleRegionStorage regions = ((DungeonEntityStorageAccessor)entities.hs$dungeonEntityStorage()).hs$dungeonRegions();
            i.commitFuture = CompletableFuture.allOf(new CompletableFuture[]{((ar.hombrosafio.mixin.ChunkStorageAccessor)level.getChunkSource().chunkMap).hs$worker().synchronize(true), regions.synchronize(true)});
            return false;
         }

         if (!i.commitFuture.isDone()) {
            return false;
         }

         i.commitFuture.join();
         return true;
      }
   }
}
