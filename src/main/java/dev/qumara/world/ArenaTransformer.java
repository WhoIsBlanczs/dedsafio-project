package dev.qumara.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public class ArenaTransformer {
   private final Map<BlockPos, ArenaTransformer.Change> changes = new LinkedHashMap<>();
   private final ArrayDeque<ArenaTransformer.Pending> queue = new ArrayDeque<>();
   private final List<ArenaTransformer.Pending> restoreQueue = new ArrayList<>();
   private final Random rng = new Random();
   private long restoreAt = Long.MIN_VALUE;

   public void mossDisc(ServerLevel w, BlockPos center, int radius, long startTime, long durationTicks) {
      List<ArenaTransformer.Pending> list = new ArrayList<>();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (!(d > radius) && !(this.rng.nextFloat() > 0.8F)) {
               int x = center.getX() + dx;
               int z = center.getZ() + dz;
               int y = w.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
               if (Math.abs(y - center.getY()) <= 6) {
                  BlockPos p = new BlockPos(x, y, z);
                  BlockState s = w.getBlockState(p);
                  if (s.is(BlockTags.DIRT) && !s.is(Blocks.MOSS_BLOCK)) {
                     list.add(
                        new ArenaTransformer.Pending(
                           p,
                           this.rng.nextFloat() < 0.15F ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState(),
                           startTime + (long)(d * 1.4)
                        )
                     );
                  }
               }
            }
         }
      }

      list.sort(Comparator.comparingLong(ArenaTransformer.Pending::when));
      this.queue.addAll(list);
      this.restoreAt = Math.max(this.restoreAt, startTime + durationTicks);
   }

   public void place(BlockPos pos, BlockState state, long when) {
      this.queue.add(new ArenaTransformer.Pending(pos, state, when));
   }

   public static BlockPos groundAbove(ServerLevel w, int x, int z, int refY) {
      int y = w.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
      if (Math.abs(y - refY) > 6) {
         y = refY;
      }

      return new BlockPos(x, y, z);
   }

   public void tick(ServerLevel w) {
      long now = w.getGameTime();
      int budget = 40;

      while (budget-- > 0 && !this.queue.isEmpty() && this.queue.peekFirst().when() <= now) {
         ArenaTransformer.Pending p = this.queue.pollFirst();
         BlockState cur = w.getBlockState(p.pos());
         if (!this.changes.containsKey(p.pos())) {
            boolean obstacle = !p.state().is(Blocks.MOSS_BLOCK) && !p.state().is(Blocks.ROOTED_DIRT);
            if (!obstacle || cur.isAir() || cur.canBeReplaced()) {
               this.changes.put(p.pos(), new ArenaTransformer.Change(p.pos(), cur, p.state()));
               w.setBlock(p.pos(), p.state(), 2);
            }
         }
      }

      if (this.queue.isEmpty() && !this.changes.isEmpty() && now >= this.restoreAt) {
         this.restoreSome(w, 60);
      }
   }

   public void scheduleRestore(long time) {
      this.restoreAt = Math.max(this.restoreAt, time);
   }

   private void restoreSome(ServerLevel w, int n) {
      Iterator<ArenaTransformer.Change> it = this.changes.values().iterator();

      while (n-- > 0 && it.hasNext()) {
         ArenaTransformer.Change c = it.next();
         it.remove();
         if (w.hasChunkAt(c.pos()) && w.getBlockState(c.pos()).is(c.applied().getBlock())) {
            w.setBlock(c.pos(), c.original(), 2);
         }
      }
   }

   public void restoreAll(ServerLevel w) {
      this.queue.clear();

      for (ArenaTransformer.Change c : this.changes.values()) {
         if (w.hasChunkAt(c.pos()) && w.getBlockState(c.pos()).is(c.applied().getBlock())) {
            w.setBlock(c.pos(), c.original(), 2);
         }
      }

      this.changes.clear();
   }

   public boolean isEmpty() {
      return this.changes.isEmpty() && this.queue.isEmpty();
   }

   public void write(CompoundTag nbt) {
      ListTag list = new ListTag();

      for (ArenaTransformer.Change c : this.changes.values()) {
         CompoundTag t = new CompoundTag();
         t.putLong("p", c.pos().asLong());
         t.put("o", NbtUtils.writeBlockState(c.original()));
         t.put("a", NbtUtils.writeBlockState(c.applied()));
         list.add(t);
      }

      nbt.put("ArenaChanges", list);
   }

   public void read(CompoundTag nbt) {
      this.changes.clear();
      ListTag list = nbt.getListOrEmpty("ArenaChanges");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.getCompoundOrEmpty(i);
         BlockPos p = BlockPos.of(t.getLongOr("p", 0L));
         BlockState o = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, t.getCompoundOrEmpty("o"));
         BlockState a = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, t.getCompoundOrEmpty("a"));
         this.changes.put(p, new ArenaTransformer.Change(p, o, a));
      }

      this.restoreAt = Long.MIN_VALUE;
   }

   private record Change(BlockPos pos, BlockState original, BlockState applied) {
   }

   private record Pending(BlockPos pos, BlockState state, long when) {
   }
}
