package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Sanctuary.Data;
import ar.hombrosafio.SlotMachineBlock.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BillboardConstraints;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

public final class MountainInterior {
   public static final int VERSION = 2;
   public static final int MIN_X = -95;
   public static final int MAX_X = 93;
   public static final int MIN_Z = -91;
   public static final int MAX_Z = 90;
   public static final int WIDTH = 189;
   public static final int TOTAL = 34398;

   public static boolean begin(Data d) {
      if (d.ready && d.revision >= 7 && d.interiorVersion < 2 && !d.interiorBuilding) {
         if (d.interiorVersion == 0) {
            d.interiorHeight = d.revision >= 8 ? 70 : MountainShape.height(-79, 79);
         }

         d.interiorCursor = 0;
         d.interiorBuildVersion = 2;
         d.interiorBuilding = true;
         return true;
      } else {
         return false;
      }
   }

   static double oval(int x, int z, int cx, int cz, double rx, double rz) {
      return (x - cx) * (x - cx) / (rx * rx) + (z - cz) * (z - cz) / (rz * rz);
   }

   static boolean room(int x, int z) {
      return oval(x, z, 0, 0, 32.0, 28.0) <= 1.0
         || oval(x, z, 0, -59, 31.0, 27.0) <= 1.0
         || oval(x, z, 62, 0, 28.0, 30.0) <= 1.0
         || oval(x, z, 0, 60, 28.0, 24.0) <= 1.0;
   }

   static boolean passage(int x, int z) {
      return Math.abs(x) <= 5 && (z >= -36 && z <= -23 || z >= 23 && z <= 43) || x >= 26 && x <= 43 && Math.abs(z) <= 5;
   }

   static boolean tunnel(int x, int z) {
      return z >= 17 && z <= 85 && Math.abs(x + z) <= 7;
   }

   public static boolean column(int x, int z) {
      return oval(x, z, 0, 0, 40.0, 32.0) <= 1.1
         || oval(x, z, 0, -59, 33.0, 29.0) <= 1.0
         || oval(x, z, 62, 0, 30.0, 32.0) <= 1.0
         || oval(x, z, 0, 60, 30.0, 26.0) <= 1.0
         || Math.abs(x) <= 7 && z >= -38 && z <= 45
         || x >= 24 && x <= 45 && Math.abs(z) <= 7
         || z >= 17 && z <= 87 && Math.abs(x + z) <= 10;
   }

   static int ceiling(int x, int z) {
      if (oval(x, z, 0, 0, 32.0, 28.0) <= 1.0) {
         return 12 + (int)Math.round(5.0 * Math.sqrt(1.0 - oval(x, z, 0, 0, 32.0, 28.0)));
      } else if (oval(x, z, 0, -59, 31.0, 27.0) <= 1.0) {
         return 12 + (int)Math.round(6.0 * Math.sqrt(1.0 - oval(x, z, 0, -59, 31.0, 27.0)));
      } else if (oval(x, z, 62, 0, 28.0, 30.0) <= 1.0) {
         return 10 + (int)Math.round(5.0 * Math.sqrt(1.0 - oval(x, z, 62, 0, 28.0, 30.0)));
      } else {
         return oval(x, z, 0, 60, 28.0, 24.0) <= 1.0 ? 10 + (int)Math.round(4.0 * Math.sqrt(1.0 - oval(x, z, 0, 60, 28.0, 24.0))) : 8;
      }
   }

   public static boolean tick(ServerLevel level, Data d) {
      if (!d.interiorBuilding) {
         return false;
      }

      if (d.interiorBuildVersion != 2) {
         d.interiorCursor = 0;
         d.interiorBuildVersion = 2;
      }

      long deadline = System.nanoTime() + 6000000L;

      for (int n = 0; n < 80 && d.interiorCursor < 34398 && (n <= 0 || System.nanoTime() <= deadline); d.interiorCursor++) {
         int x = d.interiorCursor % 189 + -95;
         int z = d.interiorCursor / 189 + -91;
         if (column(x, z)) {
            int roof = ceiling(x, z);
            boolean open = room(x, z) || passage(x, z) || tunnel(x, z);
            int top = z > 30 && x < -35 ? 10 : 21;

            for (int y = -1; y <= top; y++) {
               BlockPos pos = new BlockPos(d.x + x, d.y + d.interiorHeight + y, d.z + z);
               BlockState old = level.getBlockState(pos);
               if (!old.is(Blocks.BEDROCK)) {
                  if (old.is(Casino.MACHINE) && old.getValue(SlotMachineBlock.PART) == Part.BASE) {
                     Casino.remove(level, pos);
                  }

                  if (old.is(SafeManager.SAFE_BLOCK)) {
                     SafeManager.removeDisplay(level, SafeBlock.origin(pos, old));
                  }

                  if (level.getBlockEntity(pos) instanceof Container container && !container.isEmpty()) {
                     BlockPos drop = MountainPortal.arrival(MountainPortal.upper(d));
                     Containers.dropContents(level, drop, container);
                     container.clearContent();
                  }

                  BlockState state;
                  if (!open) {
                     state = (y % 5 == 2 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS).defaultBlockState();
                  } else if (y < 0) {
                     state = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                  } else if (y != 0) {
                     if (y > roof) {
                        state = (y == roof + 1 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE).defaultBlockState();
                     } else {
                        state = Blocks.AIR.defaultBlockState();
                     }
                  } else {
                     boolean light = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0;
                     boolean casino = oval(x, z, 0, -59, 31.0, 27.0) <= 1.0;
                     state = (light
                           ? Blocks.SEA_LANTERN
                           : (casino ? Blocks.DARK_OAK_PLANKS : (Math.floorMod(x + z, 9) == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE)))
                        .defaultBlockState();
                  }

                  level.setBlock(pos, state, 2);
               }
            }
         }

         n++;
      }

      if (d.interiorCursor < 34398) {
         return false;
      }

      decorate(level, d);
      d.interiorVersion = 2;
      d.interiorBuilding = false;
      d.interiorCursor = 0;
      return true;
   }

   private static void put(ServerLevel l, BlockPos p, Block b) {
      l.setBlock(p, b.defaultBlockState(), 2);
   }

   private static void label(ServerLevel l, BlockPos p, String text) {
      String tag = "hs_mountain_interior_label";

      for (TextDisplay old : l.getEntitiesOfClass(TextDisplay.class, new AABB(p).inflate(2.0), e -> P.entityTags(e).contains(tag))) {
         old.discard();
      }

      TextDisplay display = (TextDisplay)ar.hombrosafio.compat.P.create(EntityType.TEXT_DISPLAY, l, EntitySpawnReason.COMMAND);
      if (display != null) {
         display.setPos(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
         display.setText(Component.literal(text));
         display.setLineWidth(260);
         display.setBillboardConstraints(BillboardConstraints.CENTER);
         display.setBrightnessOverride(new Brightness(15, 15));
         display.setBackgroundColor(-2011162352);
         display.setViewRange(1.2F);
         display.addTag(tag);
         l.addFreshEntity(display);
      }
   }

   private static void stair(ServerLevel l, BlockPos p, Direction face) {
      l.setBlock(p, (BlockState)Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face), 2);
   }

   private static void lamp(ServerLevel l, BlockPos c, int x, int z) {
      int roof = ceiling(x, z);

      for (int y = roof - 1; y > 6; y--) {
         put(l, c.offset(x, y, z), Blocks.CHAIN);
      }

      l.setBlock(c.offset(x, 6, z), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true), 2);
   }

   private static void chandelier(ServerLevel l, BlockPos c, int x, int z) {
      lamp(l, c, x, z);
      put(l, c.offset(x, 6, z), Blocks.GOLD_BLOCK);

      for (int i : new int[]{-2, -1, 1, 2}) {
         put(l, c.offset(x + i, 6, z), Blocks.DARK_OAK_FENCE);
         put(l, c.offset(x, 6, z + i), Blocks.DARK_OAK_FENCE);
      }

      for (int[] q : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
         l.setBlock(c.offset(x + q[0], 5, z + q[1]), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true), 2);
      }
   }

   private static void plant(ServerLevel l, BlockPos p) {
      put(l, p, Blocks.COMPOSTER);
      l.setBlock(p.above(), (BlockState)Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
      l.setBlock(p.above(2), (BlockState)Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
   }

   private static void arch(ServerLevel l, BlockPos c, int z) {
      for (int x : new int[]{-6, 6}) {
         for (int y = 0; y <= 8; y++) {
            put(l, c.offset(x, y, z), y != 0 && y != 8 ? Blocks.DARK_OAK_LOG : Blocks.CHISELED_POLISHED_BLACKSTONE);
         }
      }

      for (int x = -5; x <= 5; x++) {
         put(l, c.offset(x, 8, z), Blocks.DARK_OAK_SLAB);
      }

      for (int x : new int[]{-5, 5}) {
         put(l, c.offset(x, 5, z), Blocks.LANTERN);
      }
   }

   public static void decorate(ServerLevel l, Data d) {
      BlockPos c = new BlockPos(d.x, d.y + d.interiorHeight + 1, d.z);
      AABB area = new AABB(c).inflate(100.0, 25.0, 100.0);

      for (TextDisplay old : l.getEntitiesOfClass(TextDisplay.class, area, e -> P.entityTags(e).contains("hs_mountain_interior_label"))) {
         old.discard();
      }

      for (GreenMerchantEntity old : l.getEntitiesOfClass(GreenMerchantEntity.class, area, vx -> P.entityTags(vx).contains("hs_cambista"))) {
         old.discard();
      }

      int[][] halls = new int[][]{{0, 0, 32, 28}, {0, -59, 31, 27}, {62, 0, 28, 30}, {0, 60, 28, 24}};

      for (int[] hall : halls) {
         for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0;
            int x = hall[0] + (int)Math.round((hall[2] - 3) * Math.cos(a));
            int z = hall[1] + (int)Math.round((hall[3] - 3) * Math.sin(a));
            if (!passage(x, z) && !tunnel(x, z)) {
               int roof = ceiling(x, z);

               for (int y = 0; y < roof; y++) {
                  put(l, c.offset(x, y, z), y != 0 && y != roof - 1 ? Blocks.DARK_OAK_LOG : Blocks.CHISELED_POLISHED_BLACKSTONE);
               }

               lamp(l, c, x + (int)Math.round(-Math.cos(a) * 2.0), z + (int)Math.round(-Math.sin(a) * 2.0));
            }
         }
      }

      arch(l, c, -30);
      arch(l, c, 32);

      for (int x = -12; x <= 12; x++) {
         for (int z = -13; z <= 9; z++) {
            if (x * x + (z + 2) * (z + 2) <= 170) {
               put(l, c.offset(x, 0, z), x * x + (z + 2) * (z + 2) > 130 ? (Block)ar.hombrosafio.compat.P.CARPET.yellow() : (Block)ar.hombrosafio.compat.P.CARPET.green());
            }
         }
      }

      BlockPos safe = c.offset(-2, 0, -9);

      for (int x = 0; x < 4; x++) {
         for (int y = 0; y < 4; y++) {
            for (int z = 0; z < 4; z++) {
               l.setBlock(
                  safe.offset(x, y, z),
                  (BlockState)((BlockState)((BlockState)((BlockState)SafeManager.SAFE_BLOCK.defaultBlockState().setValue(SafeBlock.FACING, Direction.SOUTH))
                           .setValue(SafeBlock.X, x))
                        .setValue(SafeBlock.Y, y))
                     .setValue(SafeBlock.Z, z),
                  2
               );
            }
         }
      }

      SafeManager.ensureDisplay(l, safe, Direction.SOUTH);

      for (int side : new int[]{-1, 1}) {
         for (int z = -5; z <= 3; z++) {
            stair(l, c.offset(side * 20, 0, z), side < 0 ? Direction.EAST : Direction.WEST);
         }

         for (int z : new int[]{-7, 5}) {
            plant(l, c.offset(side * 21, 0, z));
         }

         for (int x = 15; x <= 17; x++) {
            for (int z = -3; z <= 1; z++) {
               put(l, c.offset(side * x, 0, z), Blocks.DARK_OAK_SLAB);
            }
         }

         for (int z = 10; z <= 13; z++) {
            for (int y = 0; y < 3; y++) {
               put(l, c.offset(side * 18, y, z), Blocks.BOOKSHELF);
            }
         }
      }

      chandelier(l, c, 0, 5);
      label(l, c.offset(0, 6, -8), "§a§lSAFE DE FICHAS\n§fDepósito personal");
      label(l, c.offset(0, 7, 11), "§6§lREFUGIO DE LA MONTAÑA");

      for (int x = -26; x <= 26; x++) {
         for (int z = -81; z <= -37; z++) {
            if (oval(x, z, 0, -59, 27.0, 23.0) <= 1.0) {
               double edge = oval(x, z, 0, -59, 27.0, 23.0);
               put(l, c.offset(x, 0, z), edge > 0.84 ? (Block)ar.hombrosafio.compat.P.CARPET.yellow() : (Block)ar.hombrosafio.compat.P.CARPET.red());
            }
         }
      }

      for (int x : new int[]{-22, -14, -6, 6, 14, 22}) {
         for (int z : new int[]{-73, -45}) {
            BlockPos pos = c.offset(x, 0, z);
            BlockState state = (BlockState)Casino.MACHINE.defaultBlockState().setValue(SlotMachineBlock.FACING, z == -73 ? Direction.SOUTH : Direction.NORTH);
            l.setBlock(pos, state, 2);
            Casino.MACHINE.setPlacedBy(l, pos, state, null, new ItemStack(Casino.MACHINE_ITEM));
            put(l, pos.offset(2, 0, 0), Blocks.POLISHED_BLACKSTONE_WALL);
            put(l, pos.offset(2, 1, 0), Blocks.LANTERN);
         }
      }

      for (int tx : new int[]{-12, 12}) {
         for (int tz : new int[]{-65, -57, -49}) {
            for (int x = -2; x <= 2; x++) {
               for (int z = -2; z <= 2; z++) {
                  l.setBlock(
                     c.offset(tx + x, 0, tz + z),
                     Math.abs(x) != 2 && Math.abs(z) != 2
                        ? Blocks.MOSS_BLOCK.defaultBlockState()
                        : (BlockState)Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP),
                     2
                  );
               }
            }

            for (int q : new int[]{-1, 1}) {
               stair(l, c.offset(tx + q * 4, 0, tz), q < 0 ? Direction.EAST : Direction.WEST);
               stair(l, c.offset(tx, 0, tz + q * 4), q < 0 ? Direction.SOUTH : Direction.NORTH);
            }
         }
      }

      for (int x = -10; x <= 10; x++) {
         put(l, c.offset(x, 0, -78), Blocks.DARK_OAK_PLANKS);
         put(l, c.offset(x, 1, -78), Blocks.DARK_OAK_SLAB);

         for (int y = 0; y < 4; y++) {
            put(l, c.offset(x, y, -82), y != 1 && y != 2 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF);
         }
      }

      for (int x : new int[]{-9, -3, 3, 9}) {
         put(l, c.offset(x, 2, -78), Blocks.LANTERN);
         put(l, c.offset(x, 2, -81), Blocks.FLOWER_POT);
      }

      chandelier(l, c, 0, -59);
      chandelier(l, c, -15, -67);
      chandelier(l, c, 15, -51);

      for (int x : new int[]{-12, 12}) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int y = 0; y <= 2; y++) {
               for (int dz = -1; dz <= 1; dz++) {
                  put(l, c.offset(x + dx, y, -38 + dz), Blocks.SMOOTH_QUARTZ);
               }
            }
         }

         put(l, c.offset(x, 1, -36), Blocks.POLISHED_BLACKSTONE_BUTTON);
         plant(l, c.offset(x > 0 ? 24 : -24, 0, -58));
      }

      for (int side : new int[]{-1, 1}) {
         for (int z = -67; z <= -51; z += 2) {
            stair(l, c.offset(side * 26, 0, z), side < 0 ? Direction.EAST : Direction.WEST);
         }
      }

      for (int z = -75; z <= -39; z++) {
         if (oval(0, z, 0, -59, 27.0, 23.0) < 0.8) {
            put(l, c.offset(0, 0, z), (Block)ar.hombrosafio.compat.P.CARPET.yellow());
         }
      }

      label(l, c.offset(0, 7, -31), "§6§lCASINO\n§fTragamonedas • Mesas");

      for (int[] hall : new int[][]{{62, 0, 28, 30}, {0, 60, 28, 24}}) {
         for (int x = hall[0] - hall[2] + 3; x <= hall[0] + hall[2] - 3; x++) {
            for (int z = hall[1] - hall[3] + 3; z <= hall[1] + hall[3] - 3; z++) {
               double v = oval(x, z, hall[0], hall[1], hall[2] - 3, hall[3] - 3);
               if (v > 0.82 && v <= 1.0) {
                  put(l, c.offset(x, -1, z), Blocks.CHISELED_DEEPSLATE);
               }
            }
         }
      }

      label(l, c.offset(36, 6, 0), "§d§lSALA DE RECOMPENSAS");
      label(l, c.offset(0, 6, 34), "§7§lSALA DISPONIBLE");

      for (int z = 30; z <= 80; z += 10) {
         put(l, c.offset(-z - 6, 1, z), Blocks.MOSSY_COBBLESTONE);
         put(l, c.offset(-z - 6, 2, z), Blocks.LANTERN);
      }

      label(l, c.offset(-80, 6, 84), "§a§lREFUGIO\n§fCasino • Safe • Recompensas");
      if (d.portals == null) {
         MountainPortal.build(l, MountainPortal.upper(d));
         MountainPortal.build(l, MountainPortal.lower(d));
      }
   }

   public static void removeCasinoMerchants(ServerLevel level, Data d) {
      if (d.ready && d.interiorVersion != 0) {
         int floor = d.y + d.interiorHeight + 1;
         AABB casino = new AABB(d.x - 33, floor - 1, d.z - 88, d.x + 34, floor + 23, d.z - 30);

         for (GreenMerchantEntity merchant : level.getEntitiesOfClass(GreenMerchantEntity.class, casino)) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
               if (player.containerMenu instanceof ManagedMerchantMenu menu && menu.merchant() == merchant) {
                  player.closeContainer();
               }
            }

            if (merchant.getTradingPlayer() instanceof ServerPlayer trader) {
               trader.closeContainer();
            }

            merchant.discard();
         }
      }
   }

   private MountainInterior() {
   }
}
