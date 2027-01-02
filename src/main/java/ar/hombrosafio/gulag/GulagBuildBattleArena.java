package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GulagBuildBattleArena {
   public static final int X = 12288;
   public static final int Z = 8192;
   public static final int FLOOR = 96;
   public static final int MAX_Y = 120;
   public static final int SIDE = 21;
   public static final int SPACING = 24;
   public static final int MAX_PLOTS = 64;
   public static final int BUDGET = 3000;
   public static final Arena ARENA = new Arena("Build Battle", 12372.0, 132.0, 8276.0, 160, "Parcelas individuales de 19 × 19");
   private static ServerLevel owner;
   private static int plot;
   private static int cursor;
   private static int chunk;
   private static boolean building;
   private static boolean ready;

   public static int x(int slot) {
      return 12288 + slot % 8 * 24;
   }

   public static int z(int slot) {
      return 8192 + slot / 8 * 24;
   }

   public static Vec3 spawn(int slot) {
      return new Vec3(x(slot) + 10 + 0.5, 98.0, z(slot) + 10 + 0.5);
   }

   public static Vec3 view(int slot) {
      return new Vec3(x(slot) + 10 + 0.5, 105.0, z(slot) - 4);
   }

   public static boolean editable(int slot, BlockPos p) {
      return slot >= 0
         && slot < 64
         && p.getX() > x(slot)
         && p.getX() < x(slot) + 21 - 1
         && p.getZ() > z(slot)
         && p.getZ() < z(slot) + 21 - 1
         && p.getY() > 96
         && p.getY() <= 120;
   }

   public static boolean buildingBounds(int slot, Vec3 p) {
      return p.x > x(slot) && p.x < x(slot) + 21 - 1 && p.z > z(slot) && p.z < z(slot) + 21 - 1 && p.y > 96.0 && p.y <= 119.0;
   }

   public static boolean waitingBounds(Vec3 p) {
      return Math.abs(p.x - ARENA.x()) <= 12.0 && Math.abs(p.z - ARENA.z()) <= 12.0 && p.y >= 124.0 && p.y <= 140.0;
   }

   public static boolean viewingBounds(int slot, Vec3 p) {
      return p.x >= x(slot) - 6 && p.x <= x(slot) + 21 + 6 && p.z >= z(slot) - 6 && p.z <= z(slot) + 21 + 6 && p.y >= 94.0 && p.y <= 134.0;
   }

   public static boolean ready(ServerLevel level) {
      if (owner != level) {
         owner = level;
         invalidate();
      }

      return ready;
   }

   public static void invalidate() {
      chunk = 0;
      cursor = 0;
      plot = 0;
      building = false;
      ready = false;
   }

   public static void prepare(ServerLevel level) {
      if (!ready(level) && !building) {
         building = true;
      }
   }

   public static int progress() {
      return ready ? 100 : Math.min(99, plot * 100 / 64);
   }

   public static void reveal(ServerLevel level, int slot) {
      for (int px = 0; px < 21; px++) {
         for (int pz = 0; pz < 21; pz++) {
            if (px == 0 || pz == 0 || px == 20 || pz == 20) {
               for (int y = 98; y <= 121; y++) {
                  level.setBlock(new BlockPos(x(slot) + px, y, z(slot) + pz), Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      for (int px = 0; px < 21; px++) {
         for (int pz = 0; pz < 21; pz++) {
            level.setBlock(new BlockPos(x(slot) + px, 121, z(slot) + pz), Blocks.AIR.defaultBlockState(), 2);
         }
      }
   }

   private static BlockState blueprint(int slot, int px, int y, int pz) {
      boolean edge = px == 0 || pz == 0 || px == 20 || pz == 20;
      if (y == 121) {
         return (px % 6 == 0 && pz % 6 == 0 ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ).defaultBlockState();
      } else if (y == 96) {
         return edge
            ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
            : (px % 6 == 0 && pz % 6 == 0 ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ).defaultBlockState();
      } else if (edge) {
         return y == 97 ? ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(DyeColor.values()[slot % 16])).defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
      } else {
         return Blocks.AIR.defaultBlockState();
      }
   }

   public static void tick(ServerLevel level) {
      if (!ready(level) && building) {
         int minX = x(plot) >> 4;
         int minZ = z(plot) >> 4;
         int nx = (x(plot) + 21 - 1 >> 4) - minX + 1;
         int nz = (z(plot) + 21 - 1 >> 4) - minZ + 1;
         if (chunk < nx * nz) {
            level.getChunk(minX + chunk % nx, minZ + chunk / nx);
            chunk++;
         } else {
            int total = 11466;
            int end = Math.min(total, cursor + 3000);

            while (cursor < end) {
               int i = cursor++;
               int px = i % 21;
               int pz = i / 21 % 21;
               int y = 96 + i / 441;
               BlockPos pos = new BlockPos(x(plot) + px, y, z(plot) + pz);
               BlockState target = blueprint(plot, px, y, pz);
               if (!level.getBlockState(pos).equals(target)) {
                  level.setBlock(pos, target, 2);
               }
            }

            if (cursor == total) {
               AABB area = new AABB(x(plot), 96.0, z(plot), x(plot) + 21, 122.0, z(plot) + 21);

               for (Entity e : new ArrayList<>(level.getEntities((Entity)null, area, ex -> !(ex instanceof Player)))) {
                  e.discard();
               }

               chunk = 0;
               cursor = 0;
               if (++plot == 64) {
                  ready = true;
                  building = false;
               }
            }
         }
      }
   }
}
