package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.SavedDataType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class LimboLoot extends ar.hombrosafio.compat.SavedData26 {
   private static final Codec<Map<String, Long>> TIMERS = Codec.unboundedMap(Codec.STRING, Codec.LONG);
   private static final Codec<LimboLoot> CURRENT = RecordCodecBuilder.create(
      i -> i.group(
            TIMERS.fieldOf("refills").forGetter(d -> d.refills),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("filled", Map.of()).forGetter(d -> d.filled)
         )
         .apply(i, LimboLoot::new)
   );
   public static final Codec<LimboLoot> CODEC = Codec.withAlternative(CURRENT, TIMERS.xmap(m -> new LimboLoot(m, Map.of()), d -> d.refills));
   public static final long REFILL_TICKS = 12000L;
   public static final SavedDataType<LimboLoot> TYPE = new SavedDataType(Limbo.id("limbo_loot"), LimboLoot::new, CODEC, DataFixTypes.LEVEL);
   private final Map<String, Long> refills;
   private final Map<String, Integer> filled;
   public static final ResourceKey<LootTable> TABLE = ResourceKey.create(Registries.LOOT_TABLE, Limbo.id("chests/limbo_exterior"));

   public LimboLoot() {
      this(Map.of(), Map.of());
   }

   private LimboLoot(Map<String, Long> map, Map<String, Integer> counts) {
      this.refills = new HashMap(map);
      this.filled = new HashMap(counts);
   }

   public static void register() {
      PlayerBlockBreakEvents.BEFORE
         .register(
            (Before)(l, p, pos, state, be) -> !(
               l instanceof ServerLevel sl
                  && Limbo.is(sl)
                  && !p.isCreative()
                  && ((LimboLoot)ar.hombrosafio.compat.P.dato(sl.getDataStorage(), TYPE)).refills.containsKey(pos.getX() + "," + pos.getY() + "," + pos.getZ())
            )
         );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (s.getTickCount() % 100 == 0) {
            ServerLevel l = s.getLevel(Limbo.DIMENSION);
            if (l != null && !l.players().isEmpty()) {
               LimboLoot data = (LimboLoot)ar.hombrosafio.compat.P.dato(l.getDataStorage(), TYPE);

               for (String key : List.copyOf(data.refills.keySet())) {
                  String[] xyz = key.split(",");
                  if (xyz.length == 3) {
                     BlockPos p = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                     if (mazeChest(p)) {
                        if (l.hasChunkAt(p)) {
                           removeMazeChest(l, p);
                        }

                        data.refills.remove(key);
                        data.setDirty();
                     }
                  }
               }

               for (BlockPos pos : ((LimboChunkGenerator)l.getChunkSource().getGenerator()).layout(l.getSeed()).exterior().chestLoot()) {
                  data.chest(l, pos);
               }
            }
         }
      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(p, l, hand, hit) -> {
         if (l instanceof ServerLevel sl && Limbo.is(sl) && sl.getBlockState(hit.getBlockPos()).getBlock() instanceof ChestBlock) {
            ((LimboLoot)ar.hombrosafio.compat.P.dato(sl.getDataStorage(), TYPE)).opened(sl, hit.getBlockPos());
         }

         return InteractionResult.PASS;
      });
      ServerChunkEvents.CHUNK_LOAD.register((Load)(l, chunk, generated) -> {
         if (Limbo.is(l)) {
            for (BlockPos pos : List.copyOf(chunk.getBlockEntitiesPos())) {
               if (mazeChest(pos)) {
                  removeMazeChest(l, pos);
               }
            }
         }
      });
   }

   public static boolean mazeChest(BlockPos p) {
      for (int origin : new int[]{0, 4096, 8192}) {
         if (LimboLayout.maze(p.getX() - origin, p.getZ())) {
            return true;
         }
      }

      return false;
   }

   public static void removeMazeChest(ServerLevel l, BlockPos p) {
      if (l.getBlockEntity(p) instanceof ChestBlockEntity chest) {
         chest.clearContent();
         l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
      }
   }

   public static void fill(ServerLevel level, Container chest, RandomSource random) {
      fill(level, chest, BlockPos.ZERO, random);
   }

   private static void fill(ServerLevel level, Container chest, BlockPos pos, RandomSource random) {
      if (!chest.isEmpty()) {
         throw new IllegalArgumentException("Loot cannot overwrite a non-empty container");
      }

      LootParams params = new Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
      level.getServer().reloadableRegistries().getLootTable(TABLE).fill(chest, params, random.nextLong());
   }

   private void chest(ServerLevel l, BlockPos p) {
      if (l.hasChunkAt(p)) {
         String key = p.getX() + "," + p.getY() + "," + p.getZ();
         if (!this.refills.containsKey(key)) {
            if (!l.getBlockState(p).isAir() || !P.isSolidRender(l.getBlockState(p.below()))) {
               return;
            }

            l.setBlock(p, Blocks.CHEST.defaultBlockState(), 3);
            this.refills.put(key, 0L);
            this.setDirty();
         }

         if (!(l.getBlockEntity(p) instanceof ChestBlockEntity)) {
            if (!l.getBlockState(p).isAir() || !P.isSolidRender(l.getBlockState(p.below()))) {
               return;
            }

            l.setBlock(p, Blocks.CHEST.defaultBlockState(), 3);
            this.refills.put(key, 0L);
            this.filled.remove(key);
            this.setDirty();
         }

         if (l.getBlockEntity(p) instanceof ChestBlockEntity chest) {
            long time = (Long)this.refills.get(key);
            if (time >= 0L && l.getGameTime() >= time) {
               Integer full = (Integer)this.filled.get(key);
               if (full != null && items(chest) >= full) {
                  this.refills.put(key, -1L);
                  this.setDirty();
               } else {
                  chest.clearContent();
                  fill(l, chest, p, l.getRandom());
                  chest.setChanged();
                  this.filled.put(key, items(chest));
                  this.refills.put(key, -1L);
                  this.setDirty();
               }
            }
         }
      }
   }

   public void opened(ServerLevel l, BlockPos p) {
      String key = p.getX() + "," + p.getY() + "," + p.getZ();
      if ((Long)this.refills.getOrDefault(key, 0L) == -1L) {
         this.refills.put(key, l.getGameTime() + 12000L);
         this.setDirty();
      }
   }

   private static int items(Container c) {
      int n = 0;

      for (int i = 0; i < c.getContainerSize(); i++) {
         n += c.getItem(i).getCount();
      }

      return n;
   }
}
