package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ColorCollection;
import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GulagPotatoArena {
   public static final int X = 9984;
   public static final int Z = 8192;
   public static final int BASE = 96;
   public static final int RADIUS = 34;
   public static final int DECK = 102;
   public static final int ROOF = 120;
   public static final int BUILD_BUDGET = 1800;
   public static final Arena ARENA = new Arena("La Cocina Gigante", 9984.5, 103.0, 8192.5, 48, "Tres alturas · armarios, puentes y rampas");
   private static ServerLevel owner;
   private static int cursor;
   private static int chunk;
   private static boolean ready;
   private static boolean building;
   private static BlockState[] bloques;

   private GulagPotatoArena() {
   }

   public static boolean ready(ServerLevel var0) {
      if (owner != var0) {
         owner = var0;
         ready = false;
         building = false;
         chunk = 0;
         cursor = 0;
      }

      return ready;
   }

   public static void prepare(ServerLevel var0) {
      if (!ready(var0) && !building) {
         building = true;
         chunk = 0;
         cursor = 0;
      }
   }

   public static void invalidate() {
      ready = false;
      building = false;
      chunk = 0;
      cursor = 0;
   }

   private static BlockState color(ColorCollection<Block> var0, String var1) {
      return ((Block)var0.pick(DyeColor.valueOf(var1.toUpperCase(Locale.ROOT)))).defaultBlockState();
   }

   private static BlockState estado(String var0) {
      int var1 = var0.indexOf(58);
      if (var1 > 0) {
         String var5 = var0.substring(0, var1);
         String var6 = var0.substring(var1 + 1);
         if (var5.equals("concrete")) {
            return color(ar.hombrosafio.compat.P.CONCRETE, var6);
         }

         if (var5.equals("glass")) {
            return color(ar.hombrosafio.compat.P.STAINED_GLASS, var6);
         }

         if (var5.equals("wool")) {
            return color(ar.hombrosafio.compat.P.WOOL, var6);
         }

         if (var5.equals("terracotta")) {
            return color(ar.hombrosafio.compat.P.DYED_TERRACOTTA, var6);
         }

         Direction var7 = var6.equals("north")
            ? Direction.NORTH
            : (var6.equals("south") ? Direction.SOUTH : (var6.equals("east") ? Direction.EAST : Direction.WEST));
         return (BlockState)(var5.equals("oak_stairs") ? Blocks.OAK_STAIRS : Blocks.SPRUCE_STAIRS).defaultBlockState().setValue(StairBlock.FACING, var7);
      } else {
         return (switch (var0) {
            case "air" -> Blocks.AIR;
            case "smooth_quartz" -> Blocks.SMOOTH_QUARTZ;
            case "iron_block" -> Blocks.IRON_BLOCK;
            case "gold_block" -> Blocks.GOLD_BLOCK;
            case "smooth_stone" -> Blocks.SMOOTH_STONE;
            case "polished_andesite" -> Blocks.POLISHED_ANDESITE;
            case "polished_deepslate" -> Blocks.POLISHED_DEEPSLATE;
            case "polished_blackstone" -> Blocks.POLISHED_BLACKSTONE;
            case "coal_block" -> Blocks.COAL_BLOCK;
            case "oak_planks" -> Blocks.OAK_PLANKS;
            case "spruce_planks" -> Blocks.SPRUCE_PLANKS;
            case "dark_oak_planks" -> Blocks.DARK_OAK_PLANKS;
            case "bookshelf" -> Blocks.BOOKSHELF;
            case "sea_lantern" -> Blocks.SEA_LANTERN;
            case "ochre_froglight" -> Blocks.OCHRE_FROGLIGHT;
            case "shroomlight" -> Blocks.SHROOMLIGHT;
            case "packed_mud" -> Blocks.PACKED_MUD;
            default -> throw new IllegalStateException(var0);
         }).defaultBlockState();
      }
   }

   static BlockState blueprint(int var0, int var1, int var2) {
      if (bloques == null) {
         BlockState[] var3 = new BlockState[CocinaPapa.PALETA.length];

         for (int var4 = 0; var4 < var3.length; var4++) {
            var3[var4] = estado(CocinaPapa.PALETA[var4]);
         }

         bloques = var3;
      }

      return bloques[CocinaPapa.plano().en(var0, var1 - 96, var2)];
   }

   public static void buildTick(ServerLevel var0) {
      if (!ready(var0) && building) {
         short var1 = 621;
         short var2 = 509;
         int var3 = 626 - var1 + 1;
         if (chunk < var3 * var3) {
            var0.getChunk(var1 + chunk % var3, var2 + chunk / var3);
            chunk++;
         } else {
            byte var4 = 71;
            int var5 = var4 * var4 * 25;
            int var6 = Math.min(var5, cursor + 1800);

            while (cursor < var6) {
               int var7 = cursor++;
               int var8 = var7 % var4 - 35;
               int var9 = var7 / var4 % var4 - 35;
               int var10 = 96 + var7 / (var4 * var4);
               BlockPos var11 = new BlockPos(9984 + var8, var10, 8192 + var9);
               BlockState var12 = blueprint(var8, var10, var9);
               if (!var0.getBlockState(var11).equals(var12)) {
                  var0.setBlock(var11, var12, 2);
               }
            }

            if (cursor == var5) {
               ready = true;
               building = false;
            }
         }
      }
   }

   public static int progress() {
      return ready ? 100 : Math.min(99, cursor * 100 / 126025);
   }

   public static List<Vec3> spawns() {
      ArrayList var0 = new ArrayList();

      for (int var4 : new int[]{96, 102, 108}) {
         for (byte var5 = -32; var5 <= 32; var5 += 4) {
            for (byte var6 = -32; var6 <= 32; var6 += 4) {
               if P.isSolidRender((blueprint(var5, var4, var6)) && blueprint(var5, var4 + 1, var6).isAir() && blueprint(var5, var4 + 2, var6).isAir()) {
                  var0.add(new Vec3(9984 + var5 + 0.5, var4 + 1, 8192 + var6 + 0.5));
               }
            }
         }
      }

      return var0;
   }

   public static boolean outside(Vec3 var0) {
      return Math.abs(var0.x - 9984.5) > 35.0 || Math.abs(var0.z - 8192.5) > 35.0 || var0.y < 95.0 || var0.y > 120.0;
   }
}
