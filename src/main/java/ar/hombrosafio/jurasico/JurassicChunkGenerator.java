package ar.hombrosafio.jurasico;

import ar.hombrosafio.jurasico.JurassicTerrain.CaveKind;
import ar.hombrosafio.jurasico.JurassicTerrain.Caves;
import ar.hombrosafio.jurasico.JurassicTerrain.Column;
import ar.hombrosafio.jurasico.JurassicTerrain.Opening;
import ar.hombrosafio.jurasico.JurassicTerrain.Region;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;

public final class JurassicChunkGenerator extends ar.hombrosafio.Generador {
   public static ChunkAccess originalTerrain(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.ChunkPos pos) {
      net.minecraft.world.level.chunk.ProtoChunk chunk = new net.minecraft.world.level.chunk.ProtoChunk(pos, net.minecraft.world.level.chunk.UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME), null);
      JurassicChunkGenerator generator = new JurassicChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
      generator.conSemilla(level.getSeed());
      generator.fillFromNoise(Blender.empty(), level.getChunkSource().randomState(), level.structureManager(), chunk).join();
      return chunk;
   }

   public static final MapCodec<JurassicChunkGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(JurassicChunkGenerator::new, g -> g.biomeSource);

   public JurassicChunkGenerator(BiomeSource biome) {
      super(biome);
   }

   public static long hash(long seed, int x, int z) {
      return JurassicTerrain.hash(seed, x, z);
   }

   private static double unit(long h) {
      return JurassicTerrain.unit(h);
   }

   private static double noise(long seed, double x, double z, int cell) {
      return JurassicTerrain.noise(seed, x, z, cell);
   }

   public static BlockPos arena(long seed) {
      return new BlockPos(JurassicTerrain.arenaX(seed), 83, JurassicTerrain.arenaZ(seed));
   }

   public static int floor(long seed, int x, int z) {
      return JurassicTerrain.floor(seed, x, z);
   }

   public static boolean soilPatch(long seed, int x, int z) {
      return JurassicTerrain.soilPatch(seed, x, z);
   }

   private static boolean pillar(long seed, int x, int z) {
      Column c = JurassicTerrain.column(seed, x, z);
      return c.pillar() != null && c.pillar().solid(c.floor() + 1);
   }

   private static BlockState state(long seed, int x, int y, int z, Column c, List<Opening> caves, JurassicChunkGenerator.Palette p) {
      if (y < 3 || y >= 317) {
         return Blocks.BEDROCK.defaultBlockState();
      }

      if (y >= c.roof()) {
         return y == c.roof() && c.pendant() > 0 ? p.moss : p.rock;
      }

      if (c.pillar() != null && c.pillar().solid(y)) {
         return Math.floorMod(hash(seed + y / 7, x, z), 7) == 0 ? p.moss : p.rock;
      }

      if (c.pendant() > 0 && y >= c.roof() - c.pendant()) {
         return c.pendant() < 5 ? p.root : p.rock;
      }

      if (y > c.floor()) {
         return (y <= c.water() ? Blocks.WATER : Blocks.AIR).defaultBlockState();
      }

      boolean sealed = c.floor() < c.water() && y >= c.floor() - 4;
      if (!sealed && JurassicTerrain.open(caves, y)) {
         boolean pool = JurassicTerrain.kind(caves, y) == CaveKind.ROOTS && y <= 19;
         return (pool ? Blocks.WATER : Blocks.AIR).defaultBlockState();
      }

      if (y == c.floor()) {
         if (c.floor() < c.water()) {
            return c.river() > 0.6 ? Blocks.GRAVEL.defaultBlockState() : p.soil;
         } else if (!c.protectedArea() && c.rock() > 0.62) {
            return Math.floorMod(hash(seed, x / 3, z / 3), 6) == 0 ? p.moss : p.rock;
         } else {
            return soilPatch(seed, x, z) ? p.soil : p.grass;
         }
      } else {
         if (y >= c.floor() - 3) {
            return p.soil;
         }

         if (!sealed && (JurassicTerrain.open(caves, y + 1) || JurassicTerrain.open(caves, y - 1))) {
            CaveKind kind = JurassicTerrain.kind(caves, JurassicTerrain.open(caves, y + 1) ? y + 1 : y - 1);
            long h = hash(seed + y * 43L, x, z);
            if (kind == CaveKind.CRYSTAL && Math.floorMod(h, 65) == 0) {
               return p.crystal;
            }

            if (kind == CaveKind.FOSSIL && Math.floorMod(h, 4) == 0) {
               return p.fossil;
            }

            if (kind == CaveKind.ROOTS && Math.floorMod(h, 5) == 0) {
               return p.moss;
            }
         }
         return switch (JurassicTerrain.ore(seed, x, y, z, c)) {
            case CRYSTAL -> p.crystal;
            case AMBER -> p.amber;
            case FOSSIL -> p.fossil;
            default -> p.rock;
         };
      }
   }

   public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
      long seed = this.seed();
      MutableBlockPos pos = new MutableBlockPos();
      JurassicChunkGenerator.Palette palette = new JurassicChunkGenerator.Palette();
      int minX = chunk.getPos().getMinBlockX();
      int minZ = chunk.getPos().getMinBlockZ();
      Caves plan = new Caves(seed, minX - 40, minZ - 40, minX + 55, minZ + 55);

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            int wx = chunk.getPos().getMinBlockX() + x;
            int wz = chunk.getPos().getMinBlockZ() + z;
            Column column = JurassicTerrain.column(seed, wx, wz);
            List<Opening> caves = plan.openings(wx, wz);

            for (int y = 0; y < 320; y++) {
               BlockState s = state(seed, wx, y, wz, column, caves, palette);
               if (!s.isAir()) {
                  ar.hombrosafio.Generador.pon(chunk, pos.set(wx, y, wz), s);
               }
            }
         }
      }

      JurassicLandmarks.caveDetails(chunk, seed, plan);
      vegetation(chunk, seed, plan);
      JurassicLandmarks.decorate(chunk, seed);
      JurassicZiggurat.decorate(chunk, seed);
      Heightmap.primeHeightmaps(chunk, Set.of(Types.OCEAN_FLOOR_WG, Types.WORLD_SURFACE_WG));
      return CompletableFuture.completedFuture(chunk);
   }


   private static void put(ChunkAccess c, int x, int y, int z, BlockState s) {
      if (x >= c.getPos().getMinBlockX()
         && x <= c.getPos().getMaxBlockX()
         && z >= c.getPos().getMinBlockZ()
         && z <= c.getPos().getMaxBlockZ()
         && y > 3
         && y < 280) {
         ar.hombrosafio.Generador.pon(c, new BlockPos(x, y, z), s);
      }
   }

   private static boolean inChunk(ChunkAccess c, int x, int y, int z) {
      return x >= c.getPos().getMinBlockX()
         && x <= c.getPos().getMaxBlockX()
         && z >= c.getPos().getMinBlockZ()
         && z <= c.getPos().getMaxBlockZ()
         && y > 3
         && y < 280;
   }

   private static void treeBlock(ChunkAccess c, int x, int y, int z, BlockState state, boolean wood) {
      if (inChunk(c, x, y, z)) {
         BlockState old = c.getBlockState(new BlockPos(x, y, z));
         boolean leaf = old.is(JurassicContent.block("resin_leaves"))
            || old.is(JurassicContent.block("pod_leaves"))
            || old.is(JurassicContent.block("cycad_leaves"));
         if (old.isAir() || wood && leaf) {
            put(c, x, y, z, state);
         }
      }
   }

   private static int curve(long h, int height, int level, boolean z) {
      double t = (double)level / height;
      double bend = (unit(hash(h, z ? 19 : 17, 4)) - 0.5) * 13.0;
      return (int)Math.round(bend * t * t + Math.sin(t * Math.PI * 1.5) * 2.0 * (unit(hash(h, z ? 12 : 11, 7)) - 0.5));
   }

   private static void crown(ChunkAccess c, long h, int x, int y, int z, int rx, int ry, int rz, BlockState leaves, BlockState crop) {
      for (int dx = -rx; dx <= rx; dx++) {
         for (int dz = -rz; dz <= rz; dz++) {
            for (int dy = -ry; dy <= ry; dy++) {
               double shape = (double)(dx * dx) / (rx * rx) + (double)(dy * dy) / (ry * ry) + (double)(dz * dz) / (rz * rz);
               if (shape < 0.91 + unit(hash(h + dy * 31, dx, dz)) * 0.2) {
                  treeBlock(c, x + dx, y + dy, z + dz, leaves, false);
               }
            }
         }
      }

      for (int dx = -rx; dx <= rx; dx++) {
         for (int dz = -rz; dz <= rz; dz++) {
            if (Math.floorMod(hash(h + 301L, dx, dz), 43) == 0) {
               for (int dy = -ry; dy <= 0; dy++) {
                  int px = x + dx;
                  int py = y + dy;
                  int pz = z + dz;
                  if (inChunk(c, px, py - 1, pz)
                     && c.getBlockState(new BlockPos(px, py, pz)).is(leaves.getBlock())
                     && c.getBlockState(new BlockPos(px, py - 1, pz)).isAir()) {
                     put(c, px, py - 1, pz, (BlockState)crop.setValue(FruitCropBlock.FACING, Direction.UP));
                     break;
                  }
               }
            }
         }
      }
   }

   private static void vegetation(ChunkAccess c, long seed, Caves plan) {
      int minX = c.getPos().getMinBlockX();
      int minZ = c.getPos().getMinBlockZ();
      BlockPos arena = arena(seed);
      String[] logs = new String[]{"resin_log", "pod_log", "cycad_log"};
      String[] leaves = new String[]{"resin_leaves", "pod_leaves", "cycad_leaves"};
      String[] crops = new String[]{"resin_fruit_crop", "pod_fruit_crop", "melon_crop"};

      for (int gx = Math.floorDiv(minX - 40, 20); gx <= Math.floorDiv(minX + 55, 20); gx++) {
         for (int gz = Math.floorDiv(minZ - 40, 20); gz <= Math.floorDiv(minZ + 55, 20); gz++) {
            long h = hash(seed + 31L, gx, gz);
            int x = gx * 20 + 3 + (int)(unit(h) * 14.0);
            int z = gz * 20 + 3 + (int)(unit(hash(h, 4, 7)) * 14.0);
            if (x + 28 >= minX && x - 28 <= minX + 15 && z + 28 >= minZ && z - 28 <= minZ + 15) {
               Column terrain = JurassicTerrain.column(seed, x, z);
               int ground = terrain.floor();
               if (ground > terrain.water() + 1
                  && !pillar(seed, x, z)
                  && !terrain.protectedArea()
                  && !JurassicTerrain.treeClearing(seed, x, z)
                  && !JurassicZiggurat.near(seed, x, z, 60)
                  && !JurassicTerrain.open(plan.openings(x, z), ground)
                  && !(unit(hash(h, 8, 8)) > terrain.forest())) {
                  int species = Math.floorMod(h, 3);
                  if (terrain.region() == Region.AMBER_GROVE && unit(hash(h, 9, 1)) < 0.8) {
                     species = 0;
                  }

                  if (terrain.region() == Region.WETLAND && unit(hash(h, 9, 2)) < 0.7) {
                     species = 1;
                  }

                  if (terrain.region() == Region.FERN_CLEARING && unit(hash(h, 9, 3)) < 0.65) {
                     species = 2;
                  }

                  int height = (species == 0 ? 20 : (species == 1 ? 15 : 10)) + (int)(unit(hash(h, 8, 9)) * (species == 0 ? 13 : (species == 1 ? 10 : 7)));
                  boolean emergent = species == 0 && terrain.region() == Region.DENSE_FOREST && unit(hash(h, 9, 4)) > 0.96;
                  if (emergent) {
                     height += 10;
                  }

                  int trunk = species != 0 || !emergent && !(unit(hash(h, 14, 3)) > 0.7) ? 1 : 2;
                  BlockState log = JurassicContent.block(logs[species]).defaultBlockState();
                  BlockState leaf = JurassicContent.block(leaves[species]).defaultBlockState();
                  BlockState crop = (BlockState)JurassicContent.block(crops[species]).defaultBlockState().setValue(FruitCropBlock.AGE, 3);
                  int clearing = 3 + (int)(unit(hash(h, 25, 31)) * 3.0);

                  for (int dx = -clearing; dx <= clearing; dx++) {
                     for (int dz = -clearing; dz <= clearing; dz++) {
                        if (!(dx * dx + dz * dz > clearing * clearing * (0.65 + unit(hash(h + 432L, dx, dz)) * 0.45))) {
                           int px = x + dx;
                           int pz = z + dz;
                           int py = floor(seed, px, pz);
                           if (inChunk(c, px, py, pz) && c.getBlockState(new BlockPos(px, py, pz)).is(JurassicContent.block("jurassic_grass_block"))) {
                              put(c, px, py, pz, JurassicContent.block("ancestral_soil").defaultBlockState());
                           }
                        }
                     }
                  }

                  for (int level = 1; level <= height; level++) {
                     int tx = x + curve(h, height, level, false);
                     int tz = z + curve(h, height, level, true);
                     int radius = level > height * 0.78 ? 0 : (level > height * 0.4 ? 1 : trunk);

                     for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                           if (dx * dx + dz * dz <= radius * radius) {
                              treeBlock(c, tx + dx, ground + level, tz + dz, log, true);
                           }
                        }
                     }

                     if (radius == 0 && level > 1) {
                        int previousX = x + curve(h, height, level - 1, false);
                        int previousZ = z + curve(h, height, level - 1, true);
                        treeBlock(c, previousX, ground + level, previousZ, log, true);
                        treeBlock(c, tx, ground + level, previousZ, log, true);
                     }
                  }

                  for (Direction d : Plane.HORIZONTAL) {
                     for (int n = 1; n <= trunk + 2; n++) {
                        int px = x + d.getStepX() * n;
                        int pz = z + d.getStepZ() * n;
                        int py = floor(seed, px, pz) + 1;
                        treeBlock(c, px, py, pz, (BlockState)log.setValue(RotatedPillarBlock.AXIS, d.getAxis()), true);
                     }
                  }

                  int topX = x + curve(h, height, height, false);
                  int topZ = z + curve(h, height, height, true);
                  if (species != 2) {
                     crown(c, h, topX, ground + height, topZ, 5, 3, 5, leaf, crop);
                  }

                  int branches = species == 2 ? 7 : 4 + (int)(unit(hash(h, 6, 2)) * 3.0);

                  for (int b = 0; b < branches; b++) {
                     long bh = hash(h, b, 55);
                     double angle = (Math.PI * 2) * (b + unit(bh) * 0.6) / branches;
                     int start = species == 2 ? height - 2 : (int)(height * (0.55 + unit(hash(bh, 2, 1)) * 0.3));
                     int sx = x + curve(h, height, start, false);
                     int sz = z + curve(h, height, start, true);
                     int length = species == 2 ? 5 + (int)(unit(bh) * 4.0) : 5 + (int)(unit(bh) * 6.0);
                     int endX = sx;
                     int endZ = sz;
                     int endY = ground + start;

                     for (int n = 0; n <= length; n++) {
                        int px = sx + (int)Math.round(Math.cos(angle) * n);
                        int pz = sz + (int)Math.round(Math.sin(angle) * n);
                        int py = ground + start + (species == 2 ? (int)Math.round(Math.sin((double)n / length * Math.PI) * 2.0) : (int)Math.round(n * 0.45));
                        if (n < length - 1) {
                           treeBlock(c, px, py, pz, (BlockState)log.setValue(RotatedPillarBlock.AXIS, Math.abs(Math.cos(angle)) > 0.7 ? Axis.X : Axis.Z), true);
                        }

                        if (species == 2 && n > 1) {
                           int spread = n < length - 2 ? 2 : 1;

                           for (int k = -spread; k <= spread; k++) {
                              treeBlock(c, px + (int)Math.round(-Math.sin(angle) * k), py, pz + (int)Math.round(Math.cos(angle) * k), leaf, false);
                           }
                        }

                        endX = px;
                        endZ = pz;
                        endY = py;
                     }

                     if (species != 2) {
                        crown(
                           c,
                           bh,
                           endX,
                           endY,
                           endZ,
                           4 + (int)(unit(bh) * 3.0),
                           2 + (int)(unit(hash(bh, 2, 5)) * 2.0),
                           4 + (int)(unit(hash(bh, 3, 5)) * 2.0),
                           leaf,
                           crop
                        );
                     } else {
                        crown(c, bh, endX, endY, endZ, 2, 1, 2, leaf, crop);
                     }
                  }

                  int fruitLevel = 4;
                  int tx = x + curve(h, height, fruitLevel, false);
                  int tz = z + curve(h, height, fruitLevel, true);

                  for (Direction d : Plane.HORIZONTAL) {
                     int px = tx + d.getStepX() * (trunk + 1);
                     int pz = tz + d.getStepZ() * (trunk + 1);
                     int py = ground + fruitLevel;
                     BlockPos support = new BlockPos(px, py, pz).relative(d.getOpposite());
                     if (inChunk(c, px, py, pz) && inChunk(c, support.getX(), support.getY(), support.getZ()) && c.getBlockState(support).is(log.getBlock())) {
                        treeBlock(c, px, py, pz, (BlockState)crop.setValue(FruitCropBlock.FACING, d.getOpposite()), false);
                     }
                  }
               }
            }
         }
      }

      for (int x = minX; x < minX + 16; x++) {
         for (int z = minZ; z < minZ + 16; z++) {
            Column terrain = JurassicTerrain.column(seed, x, z);
            int y = terrain.floor() + 1;
            double r = Math.hypot(x - arena.getX(), z - arena.getZ());
            if (y > terrain.water() + 1 && !(r < 62.0) && !pillar(seed, x, z) && !(Math.hypot(x, z) < 30.0)) {
               BlockPos p = new BlockPos(x, y, z);
               if (c.getBlockState(p).isAir()) {
                  boolean soil = c.getBlockState(p.below()).is(JurassicContent.block("ancestral_soil"));
                  if (soil || c.getBlockState(p.below()).is(JurassicContent.block("jurassic_grass_block"))) {
                     long h = hash(seed + 78L, x, z);
                     int plantRoll = Math.floorMod(h, 100);
                     double density = soil ? 0.025 + noise(seed + 152L, x, z, 20) * 0.07 : terrain.grass() * (0.6 + noise(seed + 153L, x, z, 16));
                     if (unit(h) < density) {
                        if (!soil && plantRoll < 24 && c.getBlockState(p.above()).isAir()) {
                           put(c, x, y, z, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                           put(c, x, y + 1, z, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                        } else {
                           put(c, x, y, z, (terrain.region() == Region.FERN_CLEARING && plantRoll < 65 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState());
                        }
                     }

                     if (r > 64.0 && r < 69.0 && Math.floorMod(h, 9) == 0) {
                        for (int dy = 0; dy < 3; dy++) {
                           put(c, x, y + dy, z, JurassicContent.block("fossil_rock").defaultBlockState());
                        }
                     }
                  }
               }
            }
         }
      }
   }

   protected MapCodec<? extends ar.hombrosafio.Generador> codec() {
      return CODEC;
   }

   public int getGenDepth() {
      return 320;
   }

   public int getMinY() {
      return 0;
   }

   public int getSeaLevel() {
      return 66;
   }

   public int getBaseHeight(int x, int z, Types t, LevelHeightAccessor a, RandomState r) {
      return 320;
   }

   public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor a, RandomState r) {
      BlockState[] s = new BlockState[320];
      Column column = JurassicTerrain.column(this.seed(), x, z);
      List<Opening> caves = new Caves(this.seed(), x, z, x, z).openings(x, z);
      JurassicChunkGenerator.Palette palette = new JurassicChunkGenerator.Palette();

      for (int y = 0; y < 320; y++) {
         s[y] = state(this.seed(), x, y, z, column, caves, palette);
      }

      return new NoiseColumn(0, s);
   }

   public void spawnOriginalMobs(WorldGenRegion r) {
   }

   public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos p) {
      Column column = JurassicTerrain.column(this.seed(), p.getX(), p.getZ());
      out.add(
         "Selva Ancestral: " + column.region() + ", floor=" + column.floor() + ", river=" + String.format(Locale.ROOT, "%.2f", new Object[]{column.river()})
      );
   }

   private static final class Palette {
      final BlockState rock = JurassicContent.block("ancestral_rock").defaultBlockState();
      final BlockState moss = JurassicContent.block("mossy_ancestral_rock").defaultBlockState();
      final BlockState soil = JurassicContent.block("ancestral_soil").defaultBlockState();
      final BlockState grass = JurassicContent.block("jurassic_grass_block").defaultBlockState();
      final BlockState fossil = JurassicContent.block("fossil_rock").defaultBlockState();
      final BlockState crystal = JurassicContent.block("pale_crystal_ore").defaultBlockState();
      final BlockState amber = JurassicContent.block("amber_ore").defaultBlockState();
      final BlockState root = JurassicContent.block("giant_root").defaultBlockState();
   }
}
