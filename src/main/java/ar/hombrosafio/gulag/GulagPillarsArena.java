package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

public final class GulagPillarsArena {
   public static final int MAX_PLAYERS = 60;
   public static final int X = 9472;
   public static final int Z = 8192;
   public static final int RADIUS = 51;
   public static final int FLOOR = 96;
   public static final int TOP = 112;
   public static final int MIN = 80;
   public static final int MAX = 145;
   public static final int BUDGET = 1800;
   public static final Arena ARENA = new Arena("Pilares de la fortuna", 9472.5, 130.0, 8192.5, 74, "60 pilares · tres variantes");
   private static ServerLevel owner;
   private static GulagPillarsArena.Layout layout;
   private static boolean ready;
   private static boolean building;
   private static int cursor;
   private static int chunk;

   public static boolean ready(ServerLevel world) {
      if (ColiseoGulag.activo()) {
         return ColiseoGulag.ready(world);
      }

      if (owner != world) {
         owner = world;
         invalidate();
      }

      return ready;
   }

   public static GulagPillarsArena.Layout layout() {
      return ColiseoGulag.activo() ? GulagPillarsArena.Layout.SUELO : layout;
   }

   public static void invalidate() {
      ColiseoGulag.invalidate();
      ready = false;
      building = false;
      chunk = 0;
      cursor = 0;
   }

   public static void prepare(ServerLevel world, GulagPillarsArena.Layout selected) {
      if (ColiseoGulag.activo()) {
         ColiseoGulag.prepare(world);
      } else if ((!ready(world) || layout != selected) && (!building || layout != selected)) {
         layout = selected;
         invalidate();
         building = true;
      }
   }

   public static boolean core(BlockPos pos) {
      int x = pos.getX() - 9472;
      int z = pos.getZ() - 8192;
      return pos.getY() >= 96
         && pos.getY() <= 112
         && Math.abs(x) <= 42
         && Math.abs(z) <= 42
         && Math.floorMod(x + 42, 12) == 0
         && Math.floorMod(z + 42, 12) == 0
         && (Math.abs(x) != 42 || Math.abs(z) != 42);
   }

   public static boolean inside(BlockPos pos) {
      return Math.abs(pos.getX() - 9472) <= 51 && Math.abs(pos.getZ() - 8192) <= 51 && pos.getY() >= 96 && pos.getY() < 145;
   }

   public static boolean editable(BlockPos pos) {
      return ColiseoGulag.activo() ? ColiseoGulag.editable(pos) : inside(pos) && !core(pos);
   }

   public static BlockState blueprint(GulagPillarsArena.Layout selected, int x, int y, int z) {
      BlockPos pos = new BlockPos(9472 + x, y, 8192 + z);
      if (core(pos)) {
         return Blocks.BEDROCK.defaultBlockState();
      }

      if (y == 96 && selected != GulagPillarsArena.Layout.VACIO) {
         boolean island = Math.floorMod(x + 46, 12) < 9
            && Math.floorMod(z + 46, 12) < 9
            && Math.abs(x) <= 46
            && Math.abs(z) <= 46
            && (Math.abs(x) < 38 || Math.abs(z) < 38);
         if (selected == GulagPillarsArena.Layout.SUELO || island) {
            return (Math.floorMod(Math.floorDiv(x, 4) + Math.floorDiv(z, 4), 2) == 0
                  ? (Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.pick(DyeColor.WHITE)
                  : (Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.pick(DyeColor.ORANGE))
               .defaultBlockState();
         }
      }

      return Blocks.AIR.defaultBlockState();
   }

   public static void buildTick(ServerLevel world) {
      if (ColiseoGulag.activo()) {
         ColiseoGulag.buildTick(world);
      } else if (!ready(world) && building) {
         int minX = 588;
         int minZ = 508;
         int nx = 595 - minX + 1;
         int nz = 515 - minZ + 1;
         if (chunk < nx * nz) {
            world.getChunk(minX + chunk % nx, minZ + chunk / nx);
            chunk++;
         } else {
            int side = 103;
            int total = side * side * 66;
            int end = Math.min(total, cursor + 1800);

            while (cursor < end) {
               int i = cursor++;
               int x = i % side - 51;
               int z = i / side % side - 51;
               int y = 80 + i / (side * side);
               BlockPos pos = new BlockPos(9472 + x, y, 8192 + z);
               BlockState target = blueprint(layout, x, y, z);
               if (!world.getBlockState(pos).equals(target)) {
                  world.setBlock(pos, target, 2);
               }
            }

            if (cursor == total) {
               ready = true;
               building = false;
            }
         }
      }
   }

   public static int progress() {
      if (ColiseoGulag.activo()) {
         return ColiseoGulag.progress();
      }

      int side = 103;
      return ready ? 100 : Math.min(99, cursor * 100 / (side * side * 66));
   }

   public static List<Vec3> spawns() {
      if (ColiseoGulag.activo()) {
         return ColiseoGulag.spawns();
      }

      ArrayList<Vec3> result = new ArrayList();

      for (int x = -42; x <= 42; x += 12) {
         for (int z = -42; z <= 42; z += 12) {
            if (Math.abs(x) != 42 || Math.abs(z) != 42) {
               result.add(new Vec3(9472 + x + 0.5, 113.0, 8192 + z + 0.5));
            }
         }
      }

      return result;
   }

   public static Vec3 observer() {
      return ColiseoGulag.activo() ? ColiseoGulag.observer() : new Vec3(9472.5, 130.0, 8192.5);
   }

   public static boolean outside(Vec3 p) {
      return ColiseoGulag.activo() ? ColiseoGulag.outside(p) : Math.abs(p.x - 9472.5) > 51.5 || Math.abs(p.z - 8192.5) > 51.5 || p.y < 80.0;
   }

   public static void cleanup(ServerLevel world) {
      if (ColiseoGulag.activo()) {
         ColiseoGulag.cleanup(world);
      } else {
         AABB area = new AABB(9419.0, P.getMinY(world), 8139.0, 9526.0, P.getMaxY(world), 8246.0);

         for (Entity entity : new ArrayList<>(world.getEntities((Entity)null, area, e -> !(e instanceof Player)))) {
            entity.discard();
         }
      }
   }

   public enum Layout {
      VACIO("Vacío"),
      SUELO("Suelo frágil"),
      ISLAS("Islas");

      public final String label;

      Layout(String label) {
         this.label = label;
      }

      public static GulagPillarsArena.Layout select(String name, int round) {
         if (ColiseoGulag.activo()) {
            return SUELO;
         } else {
            return name.equals("rotacion") ? values()[Math.floorMod(round, 3)] : valueOf(name.toUpperCase(Locale.ROOT));
         }
      }
   }
}
