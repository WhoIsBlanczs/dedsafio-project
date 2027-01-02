package ar.hombrosafio.space;

import ar.hombrosafio.gleba.GlebaResources;
import ar.hombrosafio.space.GlebaTerrain.Column;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GlebaLandingPlatform extends ar.hombrosafio.compat.SavedData26 {
   public static final int HALF = 40;
   public static final int CAPACITY = 64;
   public static final Codec<GlebaLandingPlatform> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            BlockPos.CODEC.optionalFieldOf("center").forGetter(d -> Optional.ofNullable(d.center)),
            Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 63)).optionalFieldOf("claims", Map.of()).forGetter(d -> d.claims),
            Codec.INT.optionalFieldOf("structure_version", 0).forGetter(d -> d.structureVersion)
         )
         .apply(i, GlebaLandingPlatform::new)
   );
   public static final SavedDataType<GlebaLandingPlatform> TYPE = new SavedDataType(
      Spaceflight.id("gleba_landing_platform"), GlebaLandingPlatform::new, CODEC, DataFixTypes.LEVEL
   );
   private BlockPos center;
   private final Map<String, Integer> claims;
   private int structureVersion;

   public GlebaLandingPlatform() {
      this(Optional.empty(), Map.of(), 0);
   }

   private GlebaLandingPlatform(Optional<BlockPos> center, Map<String, Integer> claims, int version) {
      this.center = (BlockPos)center.orElse(null);
      this.claims = new HashMap(claims);
      this.structureVersion = version;
   }

   public static GlebaLandingPlatform get(ServerLevel level) {
      return (GlebaLandingPlatform)ar.hombrosafio.compat.P.dato(level.getDataStorage(), TYPE);
   }

   public BlockPos center() {
      return this.center;
   }

   public void release(UUID ship) {
      if (this.claims.remove(ship.toString()) != null) {
         this.setDirty();
      }
   }

   public static BlockState floor(int dx, int dz) {
      boolean frame = Math.abs(dx) == 40 || Math.abs(dz) == 40 || Math.floorMod(dx + 40, 10) == 0 || Math.floorMod(dz + 40, 10) == 0;
      return (frame ? GlebaContent.LANDING_FRAME : GlebaContent.LANDING_DECK).defaultBlockState();
   }

   private void upgrade(ServerLevel level) {
      if (this.structureVersion < 1) {
         for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
               BlockPos p = this.center.offset(dx, 0, dz);
               if (level.getBlockState(p).is(GlebaContent.LANDING_DECK)) {
                  level.setBlock(p, floor(dx, dz), 2);
               }

               if (Math.floorMod(dx + 40, 20) == 0 && Math.floorMod(dz + 40, 20) == 0) {
                  for (int y = this.center.getY() - 1; y > sea(level); y--) {
                     BlockPos below = new BlockPos(p.getX(), y, p.getZ());
                     if (!level.getBlockState(below).is(GlebaContent.LANDING_DECK)) {
                        break;
                     }

                     level.setBlock(below, GlebaContent.LANDING_FRAME.defaultBlockState(), 2);
                  }
               }
            }
         }

         this.structureVersion = 1;
         this.setDirty();
      }
   }

   public static boolean natural(BlockState s) {
      return s.isAir()
         || s.is(GlebaContent.CHALK)
         || s.is(GlebaContent.SKIN_PATCH)
         || s.is(GlebaContent.STONE)
         || s.is(GlebaContent.STEM)
         || s.is(GlebaContent.BUD)
         || s.is(GlebaContent.CANOPY)
         || s.is(GlebaContent.GRASS)
         || s.is(GlebaResources.CLAWS)
         || s.is(GlebaResources.EGG)
         || s.is(GlebaResources.DARK_WART)
         || s.is(GlebaResources.LIGHT_WART);
   }

   private static int sea(ServerLevel level) {
      return ThalassaWorld.is(level) ? 96 : 42;
   }

   private boolean createOnSea(ServerLevel level, int x, int z) {
      int deck = 102;
      if (level.getWorldBorder().isWithinBounds(new BlockPos(x - 40, deck, z - 40))
         && level.getWorldBorder().isWithinBounds(new BlockPos(x + 40, deck, z + 40))) {
         MutableBlockPos p = new MutableBlockPos();

         for (int dx = -40; dx <= 40; dx += 16) {
            for (int dz = -40; dz <= 40; dz += 16) {
               level.getChunk(x + dx >> 4, z + dz >> 4);
            }
         }

         level.getChunk(x + 40 >> 4, z + 40 >> 4);

         for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
               for (int y = deck; y <= deck + 64; y++) {
                  p.set(x + dx, y, z + dz);
                  BlockState s = level.getBlockState(p);
                  if (!s.isAir() && !s.is(Blocks.JUNGLE_LEAVES) && !s.is(Blocks.JUNGLE_LOG) || level.getBlockEntity(p) != null) {
                     return false;
                  }
               }
            }
         }

         for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
               for (int y = deck + 1; y <= deck + 64; y++) {
                  p.set(x + dx, y, z + dz);
                  if (!level.getBlockState(p).isAir()) {
                     level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                  }
               }

               level.setBlock(p.set(x + dx, deck, z + dz), floor(dx, dz), 2);
               if (Math.floorMod(dx + 40, 20) == 0 && Math.floorMod(dz + 40, 20) == 0) {
                  for (int y = deck - 1; y > 1; y--) {
                     BlockState s = level.getBlockState(p.set(x + dx, y, z + dz));
                     if (!s.isAir() && !s.getFluidState().is(FluidTags.WATER) && !s.canBeReplaced()) {
                        break;
                     }

                     level.setBlock(p, GlebaContent.LANDING_FRAME.defaultBlockState(), 2);
                  }
               }
            }
         }

         this.center = new BlockPos(x, deck, z);
         this.structureVersion = 1;
         this.setDirty();
         return true;
      } else {
         return false;
      }
   }

   private boolean create(ServerLevel level, int x, int z) {
      if (ThalassaWorld.is(level)) {
         return this.createOnSea(level, x, z);
      }

      long seed = level.getChunkSource().randomState().seed();
      Column plan = GlebaTerrain.column(seed, x, z);
      if (plan.floor() >= 100 && !(plan.edge() < 0.95)) {
         level.getChunk(x >> 4, z >> 4);
         int actual = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;

         while (
            actual > 42
               && (
                  level.getBlockState(new BlockPos(x, actual, z)).isAir()
                     || level.getBlockState(new BlockPos(x, actual, z)).is(GlebaContent.GRASS)
                     || level.getBlockState(new BlockPos(x, actual, z)).is(GlebaContent.STEM)
                     || level.getBlockState(new BlockPos(x, actual, z)).is(GlebaContent.CANOPY)
                     || level.getBlockState(new BlockPos(x, actual, z)).is(GlebaContent.BUD)
               )
         ) {
            actual--;
         }

         BlockState ground = level.getBlockState(new BlockPos(x, actual, z));
         if (!ground.is(GlebaContent.CHALK) && !ground.is(GlebaContent.SKIN_PATCH) && !ground.is(GlebaContent.STONE)) {
            return false;
         }

         int deck = actual + 1;

         for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
               deck = Math.max(deck, GlebaTerrain.surface(seed, x + dx, z + dz) + 1);
            }
         }

         if (deck <= 174
            && level.getWorldBorder().isWithinBounds(new BlockPos(x - 40, deck, z - 40))
            && level.getWorldBorder().isWithinBounds(new BlockPos(x + 40, deck, z + 40))) {
            MutableBlockPos p = new MutableBlockPos();

            for (int dx = -40; dx <= 40; dx++) {
               for (int dz = -40; dz <= 40; dz++) {
                  for (int y = deck; y <= deck + 64; y++) {
                     p.set(x + dx, y, z + dz);
                     if (!natural(level.getBlockState(p)) || level.getBlockEntity(p) != null) {
                        return false;
                     }
                  }
               }
            }

            for (int dx = -40; dx <= 40; dx++) {
               for (int dz = -40; dz <= 40; dz++) {
                  for (int y = deck + 1; y <= deck + 64; y++) {
                     p.set(x + dx, y, z + dz);
                     if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                     }
                  }

                  level.setBlock(p.set(x + dx, deck, z + dz), floor(dx, dz), 2);
                  if (Math.floorMod(dx + 40, 20) == 0 && Math.floorMod(dz + 40, 20) == 0) {
                     for (int y = deck - 1; y > 42 && level.getBlockState(p.set(x + dx, y, z + dz)).isAir(); y--) {
                        level.setBlock(p, GlebaContent.LANDING_FRAME.defaultBlockState(), 2);
                     }
                  }
               }
            }

            this.center = new BlockPos(x, deck, z);
            this.structureVersion = 1;
            this.setDirty();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public BlockPos reserve(ServerLevel level, UUID ship) {
      if (this.center == null && !this.create(level, 0, 0)) {
         boolean found = false;

         label110:
         for (int r = 512; r <= 32768; r *= 2) {
            for (int[] d : new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}}) {
               if (this.create(level, r * d[0], r * d[1])) {
                  found = true;
                  break label110;
               }
            }
         }

         if (!found) {
            return null;
         }
      }

      this.upgrade(level);
      String key = ship.toString();
      Integer previous = (Integer)this.claims.get(key);
      if (previous != null) {
         return this.bay(previous);
      }

      ArrayList<Integer> order = new ArrayList();

      for (int i = 0; i < 64; i++) {
         order.add(i);
      }

      for (int i = order.size() - 1; i > 0; i--) {
         Collections.swap(order, i, level.getRandom().nextInt(i + 1));
      }

      List<Spaceship> ships = level.getEntitiesOfClass(Spaceship.class, new AABB(this.center).inflate(48.0, 900.0, 48.0));

      for (int index : order) {
         if (!this.claims.containsValue(index)) {
            BlockPos site = this.bay(index);
            if (!ships.stream()
               .anyMatch(s -> !s.getUUID().equals(ship) && (s.redSite().distSqr(site) < 64.0 || s.position().distanceToSqr(Vec3.atBottomCenterOf(site)) < 64.0))
               )
             {
               boolean free = true;

               for (int dx = -3; dx <= 3 && free; dx++) {
                  for (int dz = -3; dz <= 3 && free; dz++) {
                     for (int dy = 0; dy < 7; dy++) {
                        if (!level.getBlockState(site.offset(dx, dy, dz)).isAir()) {
                           free = false;
                           break;
                        }
                     }
                  }
               }

               if (free) {
                  this.claims.put(key, index);
                  this.setDirty();
                  return site;
               }
            }
         }
      }

      return null;
   }

   public BlockPos reserveAt(ServerLevel level, UUID ship, BlockPos deck) {
      if (this.center != null
         && deck.getY() == this.center.getY()
         && Math.abs(deck.getX() - this.center.getX()) <= 40
         && Math.abs(deck.getZ() - this.center.getZ()) <= 40) {
         this.upgrade(level);
         int x = Math.clamp(Math.round((deck.getX() - this.center.getX() + 35) / 10.0F), 0, 7);
         int z = Math.clamp(Math.round((deck.getZ() - this.center.getZ() + 35) / 10.0F), 0, 7);
         int index = z * 8 + x;
         if (this.claims.containsValue(index)) {
            return null;
         }

         BlockPos site = this.bay(index);
         List<Spaceship> ships = level.getEntitiesOfClass(Spaceship.class, new AABB(site).inflate(8.0, 900.0, 8.0));
         if (ships.stream()
            .anyMatch(s -> !s.getUUID().equals(ship) && (s.redSite().distSqr(site) < 64.0 || s.position().distanceToSqr(Vec3.atBottomCenterOf(site)) < 64.0))) {
            return null;
         }

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               BlockState floor = level.getBlockState(site.offset(dx, -1, dz));
               if (!floor.is(GlebaContent.LANDING_DECK) && !floor.is(GlebaContent.LANDING_FRAME)) {
                  return null;
               }

               for (int dy = 0; dy < 7; dy++) {
                  if (!level.getBlockState(site.offset(dx, dy, dz)).isAir()) {
                     return null;
                  }
               }
            }
         }

         this.claims.put(ship.toString(), index);
         this.setDirty();
         return site;
      } else {
         return null;
      }
   }

   private BlockPos bay(int i) {
      return this.center.offset(-35 + i % 8 * 10, 1, -35 + i / 8 * 10);
   }
}
