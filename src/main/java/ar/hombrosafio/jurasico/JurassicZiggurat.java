package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.jurasico.JurassicTerrain.Column;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.LootTable;

public final class JurassicZiggurat {
   public static final int CELL = 512;
   public static final int PLAZA = 34;
   public static final int CLEARING = 60;
   public static final int REACH = 40;
   public static final int[] TIER = new int[]{24, 19, 14, 9};
   public static final ResourceKey<LootTable> HALL_LOOT = loot("chests/zigurat_salon");
   public static final ResourceKey<LootTable> SHRINE_LOOT = loot("chests/zigurat_santuario");
   public static final ResourceKey<LootTable> CRYPT_LOOT = loot("chests/zigurat_cripta");
   private static final Map<Long, Optional<JurassicZiggurat.Site>> CACHE = new ConcurrentHashMap();

   private JurassicZiggurat() {
   }

   private static ResourceKey<LootTable> loot(String path) {
      return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("hombrosafio", path));
   }

   public static Optional<JurassicZiggurat.Site> site(long seed, int cx, int cz) {
      if (CACHE.size() > 4096) {
         CACHE.clear();
      }

      long key = JurassicTerrain.hash(seed + 5807L, cx, cz) ^ seed * 31L;
      return (Optional<JurassicZiggurat.Site>)CACHE.computeIfAbsent(key, k -> plan(seed, cx, cz));
   }

   static Optional<JurassicZiggurat.Site> plan(long seed, int cx, int cz) {
      long h = JurassicTerrain.hash(seed + 5807L, cx, cz);
      if (JurassicTerrain.unit(h) > 0.8) {
         return Optional.empty();
      }

      int x = cx * 512 + 96 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 4)) * 320.0);
      int z = cz * 512 + 96 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 4)) * 320.0);
      if (!(Math.hypot(x, z) < 180.0) && !(JurassicTerrain.arenaDistance(seed, x, z) < 230.0)) {
         List<Integer> floors = new ArrayList();
         int water = 0;

         for (int dx = -48; dx <= 48; dx += 6) {
            for (int dz = -48; dz <= 48; dz += 6) {
               double r = Math.hypot(dx, dz);
               if (!(r > 50.0)) {
                  Column c = JurassicTerrain.column(seed, x + dx, z + dz);
                  if (c.protectedArea() || c.pillar() != null || c.floor() <= c.water() + 1) {
                     return Optional.empty();
                  }

                  water = Math.max(water, c.water());
                  if (r <= 36.0) {
                     floors.add(c.floor());
                  }
               }
            }
         }

         Collections.sort(floors);
         if ((Integer)floors.getLast() - (Integer)floors.getFirst() > 16) {
            return Optional.empty();
         }

         int y = (Integer)floors.get(floors.size() / 2);
         return y > water + 1 && y + 45 <= JurassicTerrain.column(seed, x, z).roof()
            ? Optional.of(new JurassicZiggurat.Site(h, x, z, y, Math.floorMod(JurassicTerrain.hash(h, 3, 4), 4)))
            : Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   public static List<JurassicZiggurat.Site> sites(long seed, int minX, int minZ, int maxX, int maxZ, int margin) {
      List<JurassicZiggurat.Site> out = new ArrayList();

      for (int cx = Math.floorDiv(minX - margin, 512); cx <= Math.floorDiv(maxX + margin, 512); cx++) {
         for (int cz = Math.floorDiv(minZ - margin, 512); cz <= Math.floorDiv(maxZ + margin, 512); cz++) {
            site(seed, cx, cz).ifPresent(s -> {
               if (s.x() + margin >= minX && s.x() - margin <= maxX && s.z() + margin >= minZ && s.z() - margin <= maxZ) {
                  out.add(s);
               }
            });
         }
      }

      return out;
   }

   public static boolean near(long seed, int x, int z, int radius) {
      for (JurassicZiggurat.Site s : sites(seed, x, z, x, z, radius)) {
         if (Math.hypot(x - s.x(), z - s.z()) < radius) {
            return true;
         }
      }

      return false;
   }

   public static Optional<JurassicZiggurat.Site> nearest(long seed, int x, int z, int maxRings) {
      int ox = Math.floorDiv(x, 512);
      int oz = Math.floorDiv(z, 512);
      JurassicZiggurat.Site best = null;

      for (int ring = 0; ring <= maxRings; ring++) {
         for (int cx = ox - ring; cx <= ox + ring; cx++) {
            for (int cz = oz - ring; cz <= oz + ring; cz++) {
               if (Math.max(Math.abs(cx - ox), Math.abs(cz - oz)) == ring) {
                  JurassicZiggurat.Site s = (JurassicZiggurat.Site)site(seed, cx, cz).orElse(null);
                  if (s != null && (best == null || Math.hypot(s.x() - x, s.z() - z) < Math.hypot(best.x() - x, best.z() - z))) {
                     best = s;
                  }
               }
            }
         }

         if (best != null && ring > 0) {
            return Optional.of(best);
         }
      }

      return Optional.ofNullable(best);
   }

   public static BlockPos world(JurassicZiggurat.Site s, int x, int y, int z) {
      return new BlockPos(wx(s, x, z), s.y() + y, wz(s, x, z));
   }

   static int wx(JurassicZiggurat.Site s, int x, int z) {
      return s.x() + switch (s.rotation()) {
         case 1 -> -z;
         case 2 -> -x;
         case 3 -> z;
         default -> x;
      };
   }

   static int wz(JurassicZiggurat.Site s, int x, int z) {
      return s.z() + switch (s.rotation()) {
         case 1 -> x;
         case 2 -> -z;
         case 3 -> -x;
         default -> z;
      };
   }

   public static int bodyTop(int x, int z) {
      int m = Math.max(Math.abs(x), Math.abs(z));

      for (int k = TIER.length - 1; k >= 0; k--) {
         if (m <= TIER[k]) {
            return 6 * (k + 1);
         }
      }

      return 0;
   }

   static boolean inHall(int x, int y, int z) {
      return Math.abs(x) <= 15 && Math.abs(z) <= 15 && y >= 1 && y <= 10;
   }

   public static void decorate(ChunkAccess chunk, long seed) {
      ChunkPos p = chunk.getPos();

      for (JurassicZiggurat.Site s : sites(seed, p.getMinBlockX(), p.getMinBlockZ(), p.getMaxBlockX(), p.getMaxBlockZ(), 48)) {
         new JurassicZiggurat.Builder(chunk, seed, s).build();
      }
   }

   private static BlockState block(String name) {
      return JurassicContent.block(name).defaultBlockState();
   }

   private static final class Builder {
      final ChunkAccess chunk;
      final long seed;
      final JurassicZiggurat.Site s;
      final Rotation rot;
      final int minX;
      final int minZ;
      final int maxX;
      final int maxZ;

      Builder(ChunkAccess c, long seed, JurassicZiggurat.Site s) {
         this.chunk = c;
         this.seed = seed;
         this.s = s;
         this.rot = Rotation.values()[s.rotation()];
         this.minX = c.getPos().getMinBlockX();
         this.minZ = c.getPos().getMinBlockZ();
         this.maxX = c.getPos().getMaxBlockX();
         this.maxZ = c.getPos().getMaxBlockZ();
      }

      long hash(int a, int b, int c) {
         return JurassicTerrain.hash(this.s.key() + c * 7919L, a, b);
      }

      boolean column(int x, int z) {
         int X = JurassicZiggurat.wx(this.s, x, z);
         int Z = JurassicZiggurat.wz(this.s, x, z);
         return X >= this.minX && X <= this.maxX && Z >= this.minZ && Z <= this.maxZ;
      }

      boolean inside(int x, int y, int z) {
         int Y = this.s.y() + y;
         return this.column(x, z) && Y > 3 && Y < 280;
      }

      BlockPos pos(int x, int y, int z) {
         return JurassicZiggurat.world(this.s, x, y, z);
      }

      BlockState get(int x, int y, int z) {
         return this.chunk.getBlockState(this.pos(x, y, z));
      }

      void at(int x, int y, int z, BlockState state) {
         if (this.inside(x, y, z)) {
            BlockPos pos = this.pos(x, y, z);
            BlockState old = this.chunk.getBlockState(pos);
            if (old.getBlock() instanceof DoublePlantBlock && old.hasProperty(DoublePlantBlock.HALF)) {
               BlockPos other = old.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
               if (other.getX() >= this.minX
                  && other.getX() <= this.maxX
                  && other.getZ() >= this.minZ
                  && other.getZ() <= this.maxZ
                  && this.chunk.getBlockState(other).is(old.getBlock())) {
                  P.setBlockState(this.chunk, other, Blocks.AIR.defaultBlockState());
               }
            }

            if (old.hasBlockEntity()) {
               this.chunk.removeBlockEntity(pos);
            }

            P.setBlockState(this.chunk, pos, state);
         }
      }

      void at(int x, int y, int z, Block b) {
         this.at(x, y, z, b.defaultBlockState());
      }

      BlockState turn(BlockState state) {
         return state.rotate(this.rot);
      }

      BlockState axis(String name, Axis axis) {
         if (axis != Axis.Y && this.s.rotation() % 2 == 1) {
            axis = axis == Axis.X ? Axis.Z : Axis.X;
         }

         return (BlockState)JurassicZiggurat.block(name).setValue(RotatedPillarBlock.AXIS, axis);
      }

      void entity(int x, int y, int z, BlockState state, BlockEntity be) {
         if (this.inside(x, y, z)) {
            this.at(x, y, z, state);
            this.chunk.setBlockEntity(be);
         }
      }

      BlockState brick(int x, int y, int z) {
         int r = Math.floorMod(this.hash(x, z, y + 11), 100);
         return (r < 44
               ? Blocks.MOSSY_STONE_BRICKS
               : (r < 76 ? Blocks.STONE_BRICKS : (r < 94 ? Blocks.CRACKED_STONE_BRICKS : JurassicContent.block("mossy_ancestral_rock"))))
            .defaultBlockState();
      }

      BlockState paving(int x, int z) {
         int r = Math.floorMod(this.hash(x, z, 3), 100);
         return r < 38
            ? JurassicZiggurat.block("ancestral_rock")
            : (
               r < 68
                  ? JurassicZiggurat.block("mossy_ancestral_rock")
                  : (
                     r < 84
                        ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : (r < 95 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState())
                  )
            );
      }

      BlockState body(int x, int y, int z) {
         int m = Math.max(Math.abs(x), Math.abs(z));
         int top = JurassicZiggurat.bodyTop(x, z);
         int along = Math.abs(x) == m ? z : x;
         boolean face = m == JurassicZiggurat.TIER[Math.max(0, top / 6 - 1)];
         if (face && y == top) {
            return Math.floorMod(along, 4) == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : JurassicZiggurat.block("mossy_ancestral_rock");
         } else if (face && y == top - 3 && Math.floorMod(along, 4) == 0) {
            return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
         } else if (face && y == top - 3 && along == 2) {
            return JurassicZiggurat.block("amber_block");
         } else {
            return m == 24 && y == 1 ? JurassicZiggurat.block("ancestral_rock") : this.brick(x, y, z);
         }
      }

      void build() {
         this.ground();
         this.hall();
         this.crypt();
         this.pitTrap();
         this.staircase();
         this.shrine();

         for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
               this.obelisk(sx * 30, sz * 30);
            }
         }

         this.roots();
         this.overgrowth();
      }

      void ground() {
         for (int x = -35; x <= 35; x++) {
            for (int z = -35; z <= 35; z++) {
               if (this.column(x, z)) {
                  int m = Math.max(Math.abs(x), Math.abs(z));
                  int edge = 33 + Math.floorMod(this.hash(x, z, 1), 3);
                  if (m <= edge) {
                     int floor = JurassicTerrain.floor(this.seed, JurassicZiggurat.wx(this.s, x, z), JurassicZiggurat.wz(this.s, x, z)) - this.s.y();

                     for (int y = 1; y <= Math.max(floor, 0) + 4; y++) {
                        this.at(x, y, z, Blocks.AIR);
                     }

                     boolean rim = m >= edge - 1 && Math.floorMod(this.hash(x, z, 2), 3) == 0;
                     this.at(x, 0, z, rim ? JurassicZiggurat.block("jurassic_grass_block") : this.paving(x, z));

                     for (int y = -1; y > -48; y--) {
                        BlockState old = this.inside(x, y, z) ? this.get(x, y, z) : null;
                        if (old == null) {
                           break;
                        }

                        boolean soft = old.isAir() || !old.getFluidState().isEmpty() || old.canBeReplaced();
                        if (y < floor - 1 && !soft) {
                           break;
                        }

                        this.at(x, y, z, y >= -2 && rim ? JurassicZiggurat.block("ancestral_soil") : JurassicZiggurat.block("ancestral_rock"));
                     }

                     int top = JurassicZiggurat.bodyTop(x, z);

                     for (int y = 1; y <= top; y++) {
                        this.at(x, y, z, this.body(x, y, z));
                     }
                  }
               }
            }
         }
      }

      void hall() {
         for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
               if (this.column(x, z)) {
                  for (int y = 1; y <= 10; y++) {
                     this.at(x, y, z, Blocks.AIR);
                  }

                  boolean soil = Math.min(Math.hypot(x - 12, z + 12), Math.hypot(x + 12, z + 12)) < 3.6 + Math.floorMod(this.hash(x, z, 4), 3) * 0.4;
                  this.at(
                     x,
                     0,
                     z,
                     soil
                        ? JurassicZiggurat.block("ancestral_soil")
                        : (Math.floorMod(x + z, 2) == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState())
                  );
                  if (Math.abs(x) <= 2 && Math.abs(z) <= 2) {
                     this.at(
                        x,
                        0,
                        z,
                        Math.max(Math.abs(x), Math.abs(z)) == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : JurassicZiggurat.block("amber_block")
                     );
                  }

                  this.at(x, 11, z, Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : this.brick(x, 11, z));
               }
            }
         }

         for (int cx : new int[]{-9, 9}) {
            for (int cz : new int[]{-9, 0, 9}) {
               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     for (int y = 1; y <= 10; y++) {
                        this.at(
                           cx + dx,
                           y,
                           cz + dz,
                           y == 1 || y == 10
                              ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                              : (y == 5 && dx == 0 && dz == 0 ? JurassicZiggurat.block("amber_block") : this.brick(cx + dx, y, cz + dz))
                        );
                     }
                  }
               }
            }
         }

         for (int x = -14; x <= 14; x++) {
            for (int z = -14; z <= 14; z++) {
               if (Math.floorMod(this.hash(x, z, 5), 9) == 0 && this.inside(x, 10, z) && this.get(x, 10, z).isAir()) {
                  int length = 1 + Math.floorMod(this.hash(x, z, 6), 4);

                  for (int n = 0; n < length; n++) {
                     int y = 10 - n;
                     if (!this.get(x, y, z).isAir()) {
                        break;
                     }

                     boolean tip = n == length - 1;
                     this.at(
                        x,
                        y,
                        z,
                        tip
                           ? (BlockState)Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, Math.floorMod(this.hash(x, z, 7), 3) == 0)
                           : (BlockState)Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, false)
                     );
                  }
               }
            }
         }

         this.at(0, 1, 0, Blocks.CHISELED_STONE_BRICKS);
         this.at(0, 2, 0, JurassicZiggurat.block("amber_block"));
         this.at(0, 3, 0, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, Direction.UP));

         for (int sign : new int[]{-1, 1}) {
            for (int t = 16; t <= 24; t++) {
               for (int z = -1; z <= 1; z++) {
                  for (int y = 1; y <= 4; y++) {
                     this.at(sign * t, y, z, Blocks.AIR);
                  }

                  this.at(sign * t, 0, z, Blocks.MOSSY_STONE_BRICKS);
                  if (t == 24) {
                     this.at(sign * t, 5, z, Blocks.CHISELED_STONE_BRICKS);
                  }
               }
            }
         }

         for (int sign : new int[]{-1, 1}) {
            for (int y = 1; y <= 4; y++) {
               for (int z : new int[]{-2, 2}) {
                  this.at(sign * 24, y, z, y == 4 ? JurassicZiggurat.block("amber_block") : Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
               }
            }
         }

         for (int sign : new int[]{-1, 1}) {
            this.spawner(sign * 12, 1, -12, (EntityType<?>)JurassicEntities.DINOSAURS.get("veloxar"));
            this.chest(sign * 13, 1, 13, Direction.NORTH, JurassicZiggurat.HALL_LOOT);
         }
      }

      void pitTrap() {
         for (int x = -23; x <= -17; x++) {
            for (int z = -2; z <= 2; z++) {
               for (int y = -8; y <= -1; y++) {
                  boolean hole = x >= -22 && x <= -18 && Math.abs(z) <= 1 && y >= -7;
                  if (!hole) {
                     this.at(x, y, z, y == -8 ? JurassicZiggurat.block("ancestral_rock") : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                  }
               }
            }
         }

         for (int x = -22; x <= -18; x++) {
            for (int z = -1; z <= 1; z++) {
               this.at(x, -7, z, Blocks.MOSS_BLOCK);

               for (int y = -6; y <= -1; y++) {
                  this.at(x, y, z, this.turn((BlockState)Blocks.BIG_DRIPLEAF_STEM.defaultBlockState().setValue(BigDripleafStemBlock.FACING, Direction.EAST)));
               }

               this.at(x, 0, z, this.turn((BlockState)Blocks.BIG_DRIPLEAF.defaultBlockState().setValue(BigDripleafBlock.FACING, Direction.EAST)));
            }
         }
      }

      void crypt() {
         for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
               for (int y = -11; y <= -1; y++) {
                  boolean shell = Math.abs(x) == 8 || Math.abs(z) == 8 || y <= -11 || y >= -2;
                  if (y == -10 && !shell) {
                     this.at(x, y, z, JurassicZiggurat.block("ancestral_soil"));
                  } else if (shell) {
                     boolean frieze = y == -6 && (Math.abs(x) == 8 || Math.abs(z) == 8) && Math.floorMod(x + z, 3) == 0;
                     this.at(
                        x,
                        y,
                        z,
                        frieze
                           ? Blocks.BONE_BLOCK.defaultBlockState()
                           : (Math.floorMod(this.hash(x, z, y + 40), 4) == 0 ? JurassicZiggurat.block("fossil_rock") : JurassicZiggurat.block("ancestral_rock"))
                     );
                  } else {
                     this.at(x, y, z, Blocks.AIR);
                  }
               }
            }
         }

         for (int t = -6; t <= 6; t += 4) {
            this.at(7, -6, t, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, this.turnDir(Direction.WEST)));
            this.at(-7, -6, t, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, this.turnDir(Direction.EAST)));
            if (Math.abs(t) > 2) {
               this.at(
                  t, -6, 7, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, this.turnDir(Direction.NORTH))
               );
            }
         }

         for (int x = -1; x <= 1; x++) {
            for (int z = 1; z <= 5; z++) {
               this.at(x, -9, z, Blocks.MOSSY_STONE_BRICKS);
               this.at(x, -8, z, x == 0 ? JurassicZiggurat.block("amber_block") : Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            }
         }

         this.chest(0, -9, 6, Direction.NORTH, JurassicZiggurat.CRYPT_LOOT);
         this.spawner(5, -9, -3, (EntityType<?>)JurassicEntities.DINOSAURS.get("toxilofo"));

         for (int z = -15; z <= -7; z++) {
            int y = -1 - (z + 15);

            for (int x = -2; x <= 2; x++) {
               if (Math.abs(x) == 2) {
                  for (int w = y - 1; w <= -1; w++) {
                     this.at(x, w, z, this.brick(x, w, z));
                  }
               } else {
                  this.at(x, y - 1, z, this.brick(x, y - 1, z));
                  this.at(x, y, z, this.turn((BlockState)Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)));

                  for (int w = y + 1; w <= 0; w++) {
                     this.at(x, w, z, Blocks.AIR);
                  }
               }
            }
         }

         for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 0; y++) {
               this.at(x, y, -16, Blocks.CHISELED_STONE_BRICKS);
            }
         }
      }

      Direction turnDir(Direction d) {
         return this.rot.rotate(d);
      }

      void staircase() {
         for (int z = 9; z <= 32; z++) {
            int h = 33 - z;

            for (int x = -4; x <= 4; x++) {
               boolean rail = Math.abs(x) == 4;
               int top = rail ? h + 1 : h - 1;

               for (int y = 1; y <= top; y++) {
                  if (!JurassicZiggurat.inHall(x, y, z) && y > JurassicZiggurat.bodyTop(x, z)) {
                     this.at(x, y, z, rail && y == h + 1 ? JurassicZiggurat.block("mossy_ancestral_rock") : this.brick(x, y, z));
                  }
               }

               if (!rail) {
                  this.at(x, h, z, this.turn((BlockState)Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)));

                  for (int y = h + 1; y <= h + 4; y++) {
                     if (y > JurassicZiggurat.bodyTop(x, z) || z > 9) {
                        this.at(x, y, z, Blocks.AIR);
                     }
                  }
               }
            }
         }

         for (int sign : new int[]{-1, 1}) {
            for (int x = 4; x <= 5; x++) {
               for (int z = 33; z <= 35; z++) {
                  for (int y = 1; y <= 2; y++) {
                     this.at(
                        sign * x,
                        y,
                        z,
                        z == 35 && y == 2
                           ? JurassicZiggurat.block("amber_block")
                           : (y == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState())
                     );
                  }
               }
            }

            this.at(sign * 8, 1, 34, Blocks.CHISELED_STONE_BRICKS);
            this.campfire(sign * 8, 2, 34);
         }
      }

      void shrine() {
         for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
               int m = Math.max(Math.abs(x), Math.abs(z));
               this.at(
                  x,
                  24,
                  z,
                  m <= 4
                     ? (Math.floorMod(x + z, 2) == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState())
                     : this.body(x, 24, z)
               );

               for (int y = 25; y <= 30; y++) {
                  this.at(
                     x,
                     y,
                     z,
                     m == 5
                        ? (Math.abs(x) == 5 && Math.abs(z) == 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : this.brick(x, y, z))
                        : Blocks.AIR.defaultBlockState()
                  );
               }

               this.at(x, 31, z, m == 5 ? JurassicZiggurat.block("mossy_ancestral_rock") : this.brick(x, 31, z));
               if (m <= 4) {
                  this.at(x, 32, z, this.brick(x, 32, z));
               }

               if (m <= 2) {
                  this.at(x, 33, z, Blocks.CHISELED_STONE_BRICKS);
               }
            }
         }

         this.at(0, 34, 0, JurassicZiggurat.block("amber_block"));
         this.at(0, 35, 0, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, Direction.UP));

         for (int x = -1; x <= 1; x++) {
            for (int y = 25; y <= 27; y++) {
               this.at(x, y, 5, Blocks.AIR);
            }
         }

         for (int x = -1; x <= 1; x++) {
            this.at(
               x,
               25,
               5,
               this.turn(
                  (BlockState)((BlockState)((BlockState)Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true))
                        .setValue(TripWireBlock.EAST, true))
                     .setValue(TripWireBlock.WEST, true)
               )
            );
         }

         for (int sign : new int[]{-1, 1}) {
            Direction inward = sign < 0 ? Direction.EAST : Direction.WEST;
            this.at(
               sign * 2,
               25,
               5,
               this.turn(
                  (BlockState)((BlockState)Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, inward))
                     .setValue(TripWireHookBlock.ATTACHED, true)
               )
            );
            this.dispenser(sign * 2, 26, 5, inward);
            this.at(sign * 2, 27, 5, Blocks.CHISELED_STONE_BRICKS);
         }

         this.chest(0, 25, -4, Direction.SOUTH, JurassicZiggurat.SHRINE_LOOT);

         for (int sign : new int[]{-1, 1}) {
            this.at(sign, 25, -4, JurassicZiggurat.block("amber_block"));
            this.at(sign, 26, -4, JurassicZiggurat.block("pale_crystal_block"));
            this.at(sign * 2, 25, -4, JurassicZiggurat.block("pale_crystal_block"));
            this.campfire(sign * 3, 25, -3);
         }

         for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
               this.campfire(sx * 8, 25, sz * 8);
            }
         }
      }

      void obelisk(int cx, int cz) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               for (int y = 1; y <= 2; y++) {
                  this.at(
                     cx + dx,
                     y,
                     cz + dz,
                     y != 2 || dx != 0 && dz != 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                  );
               }
            }
         }

         for (int y = 3; y <= 9; y++) {
            this.at(cx, y, cz, y % 3 == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : this.brick(cx, y, cz));
         }

         this.at(cx, 10, cz, JurassicZiggurat.block("amber_block"));
         this.at(cx, 11, cz, (BlockState)JurassicZiggurat.block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, Direction.UP));
      }

      void roots() {
         int[][] faces = new int[][]{{1, 0}, {-1, 0}, {0, -1}};

         for (int f = 0; f < faces.length; f++) {
            for (int n = 0; n < 2; n++) {
               long rh = this.hash(f, n, 8);
               int lateral = (n == 0 ? -1 : 1) * (4 + Math.floorMod(rh, 5));
               int end = 27 + Math.floorMod(this.hash(f, n, 9), 6);
               int[] prev = new int[]{-1, -1};

               for (int t = 6; t <= end; t++) {
                  if (t > 6 && Math.floorMod(this.hash(f * 10 + n, t, 10), 5) == 0) {
                     lateral += Math.floorMod(this.hash(t, n, 11), 2) == 0 ? 1 : -1;
                  }

                  lateral = Math.max(-(t - 2), Math.min(t - 2, lateral));
                  if (Math.abs(lateral) <= 3) {
                     lateral = lateral < 0 ? -4 : 4;
                  }

                  for (int w = 0; w <= 1; w++) {
                     int x = faces[f][0] != 0 ? faces[f][0] * t : lateral + w;
                     int z = faces[f][0] != 0 ? lateral + w : faces[f][1] * t;
                     Axis along = faces[f][0] != 0 ? Axis.X : Axis.Z;
                     int top = JurassicZiggurat.bodyTop(x, z);
                     int y = t > end - 2 ? 0 : top + 1;
                     this.at(x, y, z, this.axis("giant_root", along));

                     for (int v = y + 1; v <= prev[w]; v++) {
                        this.at(x, v, z, this.axis("giant_root", Axis.Y));
                     }

                     prev[w] = y;
                  }
               }
            }
         }
      }

      void overgrowth() {
         for (int x = -34; x <= 34; x++) {
            for (int z = -34; z <= 34; z++) {
               if (this.column(x, z)) {
                  int m = Math.max(Math.abs(x), Math.abs(z));
                  boolean stair = Math.abs(x) <= 5 && z >= 8 || m <= 5;
                  int ground = JurassicZiggurat.bodyTop(x, z);
                  if (!stair && this.inside(x, ground + 1, z) && this.get(x, ground + 1, z).isAir() && !this.get(x, ground, z).isAir()) {
                     long r = Math.floorMod(this.hash(x, z, 12), 100);
                     if (ground > 0 && r < 18L) {
                        this.at(x, ground + 1, z, Blocks.MOSS_CARPET);
                     } else if (ground > 0 && r < 23L) {
                        this.at(x, ground + 1, z, JurassicZiggurat.block("resin_leaves"));
                        if (r < 20L && this.get(x, ground + 2, z).isAir()) {
                           this.at(x, ground + 2, z, JurassicZiggurat.block("resin_leaves"));
                        }
                     } else if (ground == 0 && m < 32 && r < 7L) {
                        this.at(x, 1, z, Blocks.MOSS_CARPET);
                     }
                  }

                  for (int k = 0; k < JurassicZiggurat.TIER.length; k++) {
                     if (m == JurassicZiggurat.TIER[k] + 1 && !stair && Math.floorMod(this.hash(x, z, 13 + k), 4) == 0) {
                        int dx = Math.abs(x) == m ? -Integer.signum(x) : 0;
                        int dz = dx == 0 ? -Integer.signum(z) : 0;
                        if ((Math.abs(x) != m || Math.abs(z) != m) && this.column(x + dx, z + dz)) {
                           BlockPos wall = this.pos(x + dx, 0, z + dz);
                           BlockPos here = this.pos(x, 0, z);
                           int ddx = wall.getX() - here.getX();
                           int ddz = wall.getZ() - here.getZ();
                           Direction toWall = ddx > 0 ? Direction.EAST : (ddx < 0 ? Direction.WEST : (ddz > 0 ? Direction.SOUTH : Direction.NORTH));
                           BlockState vine = (BlockState)Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(toWall), true);
                           int top = 6 * (k + 1);
                           int length = 1 + Math.floorMod(this.hash(x, z, 14), 5);

                           for (int y = top;
                              y > top - length && y > 0 && this.inside(x, y, z) && this.get(x, y, z).isAir() && !this.get(x + dx, y, z + dz).isAir();
                              y--
                           ) {
                              this.at(x, y, z, vine);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> loot) {
         if (this.inside(x, y, z)) {
            BlockState state = this.turn((BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
            ChestBlockEntity be = new ChestBlockEntity(this.pos(x, y, z), state);
            be.setLootTable(loot);
            be.setLootTableSeed(this.hash(x, z, y + 90));
            this.entity(x, y, z, state, be);
         }
      }

      void spawner(int x, int y, int z, EntityType<?> type) {
         if (this.inside(x, y, z)) {
            BlockState state = Blocks.SPAWNER.defaultBlockState();
            SpawnerBlockEntity be = new SpawnerBlockEntity(this.pos(x, y, z), state);
            be.setEntityId(type, RandomSource.create(this.hash(x, z, y + 70)));
            this.entity(x, y, z, state, be);
         }
      }

      void dispenser(int x, int y, int z, Direction facing) {
         if (this.inside(x, y, z)) {
            BlockState state = this.turn((BlockState)Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, facing));
            DispenserBlockEntity be = new DispenserBlockEntity(this.pos(x, y, z), state);
            ItemStack darts = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON);
            darts.setCount(16);
            be.setItem(0, darts);
            be.setItem(4, new ItemStack(Items.ARROW, 24));
            this.entity(x, y, z, state, be);
         }
      }

      void campfire(int x, int y, int z) {
         if (this.inside(x, y, z)) {
            BlockState state = Blocks.CAMPFIRE.defaultBlockState();
            this.entity(x, y, z, state, new CampfireBlockEntity(this.pos(x, y, z), state));
         }
      }
   }

   public record Site(long key, int x, int z, int y, int rotation) {
   }
}
