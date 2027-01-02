package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import ar.hombrosafio.space.CubeBlocks;
import ar.hombrosafio.space.Planet;
import ar.hombrosafio.space.SpaceWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GulagDeathmatchArena {
   public static final int X = -18432;
   public static final int Y = 1000;
   public static final int Z = 9216;
   public static final int R = 64;
   public static final int OCT = 98;
   public static final int HALF_H = 26;
   public static final int BUDGET = 4500;
   public static final int CHUNKS_PER_TICK = 6;
   public static final int MAX_PLAYERS = 60;
   private static final long TICK_NANOS = 12000000L;
   public static final Arena ARENA = new Arena(
      "Estación Orbital 0G", -18431.5, 1018.0, 9161.5, 66, "Deathmatch 0G cerrado en el espacio · Traje espacial · Arsenal Phora"
   );
   private static final List<Vec3> SPAWNS;
   private static ServerLevel owner;
   private static Iterator<Entry<BlockPos, BlockState>> build;
   private static Entry<BlockPos, BlockState> pending;
   private static int total;
   private static int done;
   private static boolean ready;
   private static boolean building;
   private static Map<BlockPos, BlockState> blueprint;
   private static Planet blueprintFor;

   private GulagDeathmatchArena() {
   }

   public static Vec3 center() {
      return new Vec3(-18431.5, 1000.0, 9216.5);
   }

   public static Vec3 observer() {
      return new Vec3(-18431.5, 1018.0, 9161.5);
   }

   public static List<Vec3> spawns() {
      return SPAWNS;
   }

   public static float yawTowardCenter(Vec3 pos) {
      double dx = -18431.5 - pos.x;
      double dz = 9216.5 - pos.z;
      return (float)Math.toDegrees(Math.atan2(-dx, dz));
   }

   public static boolean insideOctagon(int dx, int dz) {
      int adx = Math.abs(dx);
      int adz = Math.abs(dz);
      return adx <= 64 && adz <= 64 && adx + adz <= 98;
   }

   public static boolean onOuterWall(int dx, int dz) {
      int adx = Math.abs(dx);
      int adz = Math.abs(dz);
      return insideOctagon(dx, dz) && (adx == 64 || adz == 64 || adx + adz == 98);
   }

   public static boolean outside(Vec3 p) {
      double adx = Math.abs(p.x - -18431.5);
      double adz = Math.abs(p.z - 9216.5);
      double ady = Math.abs(p.y - 1000.0);
      return adx > 62.5 || adz > 62.5 || adx + adz > 96.5 || ady > 24.5;
   }

   public static Vec3 clampInside(Vec3 p) {
      double cx = -18431.5;
      double cz = 9216.5;
      double dx = p.x - cx;
      double dz = p.z - cz;
      double adx = Math.abs(dx);
      double adz = Math.abs(dz);
      double scale = 1.0;
      double maxComp = Math.max(adx, adz);
      if (maxComp > 61.5 && maxComp > 1.0E-4) {
         scale = Math.min(scale, 61.5 / maxComp);
      }

      double sumComp = adx + adz;
      if (sumComp > 95.5 && sumComp > 1.0E-4) {
         scale = Math.min(scale, 95.5 / sumComp);
      }

      double ny = Math.clamp(p.y, 976.5, 1023.5);
      return new Vec3(cx + dx * scale, ny, cz + dz * scale);
   }

   public static boolean ready(ServerLevel level) {
      if (owner != level) {
         owner = level;
         ready = false;
         building = false;
      }

      return ready;
   }

   public static void prepare(ServerLevel level) {
      if (!ready(level) && !building) {
         building = true;
         build = null;
         pending = null;
      }
   }

   public static void invalidate() {
      ready = false;
      building = false;
      build = null;
      pending = null;
   }

   public static int progress() {
      return ready ? 100 : (build != null && total != 0 ? Math.min(99, done * 100 / total) : 0);
   }

   public static void buildTick(ServerLevel level) {
      if (!ready(level) && building) {
         Planet planet = SpaceWorld.is(level) ? SpaceWorld.planet(level) : Planet.EARTH;
         if (blueprint == null || blueprintFor != planet) {
            blueprint = blueprint(planet);
            blueprintFor = planet;
         }

         if (build == null) {
            build = blueprint.entrySet().iterator();
            total = blueprint.size();
            done = 0;
         }

         long chunk = Long.MIN_VALUE;
         long until = System.nanoTime() + 12000000L;
         int chunks = 0;

         for (int n = 0; n < 4500 && (pending != null || build.hasNext()) && (n % 64 != 0 || System.nanoTime() < until); n++) {
            Entry<BlockPos, BlockState> e = pending != null ? pending : (Entry)build.next();
            pending = null;
            long key = chunkKey((BlockPos)e.getKey());
            if (key != chunk) {
               chunk = key;
               if (++chunks > 6) {
                  pending = e;
                  break;
               }
            }

            done++;
            if (!level.getBlockState((BlockPos)e.getKey()).equals(e.getValue())) {
               level.setBlock((BlockPos)e.getKey(), (BlockState)e.getValue(), 2);
            }
         }

         if (pending == null && !build.hasNext()) {
            ready = true;
            building = false;
            build = null;
         }
      }
   }

   private static long chunkKey(BlockPos p) {
      return (long)(p.getX() >> 4) << 32 | p.getZ() >> 4 & 4294967295L;
   }

   static Map<BlockPos, BlockState> blueprint(Planet below) {
      HashMap<BlockPos, BlockState> map = new HashMap(110000);
      BlockState hull = CubeBlocks.HULL.defaultBlockState();
      BlockState plate = CubeBlocks.HULL_PLATE.defaultBlockState();
      BlockState seam = CubeBlocks.HULL_SEAM.defaultBlockState();
      BlockState vent = CubeBlocks.HULL_VENT.defaultBlockState();
      BlockState panel = CubeBlocks.PANEL.defaultBlockState();
      BlockState trim = CubeBlocks.PANEL_TRIM.defaultBlockState();
      BlockState frame = CubeBlocks.FRAME.defaultBlockState();
      BlockState machine = CubeBlocks.MACHINE.defaultBlockState();
      BlockState greeble = CubeBlocks.GREEBLE.defaultBlockState();
      BlockState stripe = CubeBlocks.STRIPE.defaultBlockState();
      BlockState conduit = CubeBlocks.CONDUIT.defaultBlockState();
      BlockState glass = CubeBlocks.GLASS.defaultBlockState();
      BlockState coreLit = CubeBlocks.CORE_LIT.defaultBlockState();
      BlockState light = CubeBlocks.LIGHT.defaultBlockState();

      BlockState planetAccent = switch (below) {
         case EARTH -> vent;
         case GLEBA -> ((Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.RED)).defaultBlockState();
         case THALASSA -> Blocks.DARK_PRISMARINE.defaultBlockState();
         default -> throw new MatchException(null, null);
      };

      BlockState planetGlass = switch (below) {
         case EARTH -> ((Block)Blocks.STAINED_GLASS.pick(DyeColor.LIME)).defaultBlockState();
         case GLEBA -> ((Block)Blocks.STAINED_GLASS.pick(DyeColor.RED)).defaultBlockState();
         case THALASSA -> ((Block)Blocks.STAINED_GLASS.pick(DyeColor.CYAN)).defaultBlockState();
         default -> throw new MatchException(null, null);
      };

      for (int dx = -64; dx <= 64; dx++) {
         for (int dz = -64; dz <= 64; dz++) {
            if (insideOctagon(dx, dz)) {
               int adx = Math.abs(dx);
               int adz = Math.abs(dz);
               boolean border = adx >= 62 || adz >= 62 || adx + adz >= 96;
               boolean beamX = Math.floorMod(dx, 12) == 0;
               boolean beamZ = Math.floorMod(dz, 12) == 0;
               boolean skylightCell = !border
                  && adx <= 46
                  && adz <= 46
                  && (adx <= 14 && adz <= 14 || (Math.floorDiv(dx + 64, 12) + Math.floorDiv(dz + 64, 12) & 1) == 0);
               BlockState cap;
               if (border) {
                  cap = (adx + adz) % 8 == 0 ? stripe : plate;
               } else if (beamX && beamZ) {
                  cap = light;
               } else if (beamX || beamZ) {
                  cap = (adx + adz) % 6 == 0 ? stripe : frame;
               } else if (skylightCell) {
                  cap = glass;
               } else {
                  cap = ((adx ^ adz) & 3) == 0 ? trim : ((adx + adz) % 5 == 0 ? seam : hull);
               }

               map.put(new BlockPos(-18432 + dx, 974, 9216 + dz), cap);
               map.put(new BlockPos(-18432 + dx, 1026, 9216 + dz), cap);
            }
         }
      }

      for (int dx = -64; dx <= 64; dx++) {
         for (int dz = -64; dz <= 64; dz++) {
            if (onOuterWall(dx, dz)) {
               int adx = Math.abs(dx);
               int adz = Math.abs(dz);
               boolean rib = (adx + adz) % 8 == 0 || adx == 34 || adz == 34;

               for (int dy = -25; dy <= 25; dy++) {
                  int ady = Math.abs(dy);
                  BlockState wall;
                  if (rib) {
                     wall = ady % 8 == 0 ? light : (ady == 0 ? stripe : frame);
                  } else if (ady < 24 && ady > 1 && ady != 12 && ady != 13) {
                     if (ady != 11 && ady != 22) {
                        if (ady >= 4 && ady <= 9 || ady >= 16 && ady <= 20) {
                           wall = (adx + adz) % 4 == 0 ? planetGlass : glass;
                        } else {
                           wall = ady % 2 == 0 ? seam : hull;
                        }
                     } else {
                        wall = planetAccent;
                     }
                  } else {
                     wall = ady != 0 && ady != 13 && ady != 25 ? plate : stripe;
                  }

                  map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), wall);
               }
            }
         }
      }

      for (int dx = -15; dx <= 15; dx++) {
         for (int dz = -15; dz <= 15; dz++) {
            int adx = Math.abs(dx);
            int adz = Math.abs(dz);
            int sum = adx + adz;
            if (sum <= 22) {
               double radSq = dx * dx + dz * dz;
               double rad = Math.sqrt(radSq);
               if (radSq <= 12.25) {
                  for (int dy = -25; dy <= 25; dy++) {
                     int ady = Math.abs(dy);
                     BlockState b;
                     if (radSq <= 4.25) {
                        b = ady % 4 == 0 ? light : coreLit;
                     } else if (ady != 5 && ady != 11 && ady != 17 && ady != 23) {
                        b = glass;
                     } else {
                        b = (dx + dz) % 2 == 0 ? stripe : frame;
                     }

                     map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                  }
               } else {
                  if (rad >= 8.2 && rad <= 13.8 && adx != 15 && adz != 15 && sum != 22) {
                     boolean diagWindow = adx >= 5 && adz >= 5 && (adx + adz & 1) == 0;
                     BlockState deck = diagWindow ? glass : (rad < 9.5 ? stripe : trim);
                     map.put(new BlockPos(-18432 + dx, 990, 9216 + dz), deck);
                     map.put(new BlockPos(-18432 + dx, 1010, 9216 + dz), deck);
                  }

                  if (adx == 15 || adz == 15 || sum == 22) {
                     boolean diagDoorXZ = adx >= 9 && adx <= 12 && adz >= 9 && adz <= 12;
                     int perp = Math.min(adx, adz);
                     boolean cardDoorXZ = (adx == 15 || adz == 15) && perp <= 3;

                     for (int dy = -25; dy <= 25; dy++) {
                        int ady = Math.abs(dy);
                        boolean midOpen = ady <= 3;
                        boolean highLowCard = ady >= 11 && ady <= 17;
                        boolean highDiag = dy >= 11 && dy <= 16;
                        if ((!cardDoorXZ || !midOpen && !highLowCard) && (!diagDoorXZ || !midOpen && !highDiag)) {
                           boolean frameEdge = cardDoorXZ && (ady == 4 || ady == 10 || ady == 18) || diagDoorXZ && (ady == 4 || dy == 10 || dy == 17);
                           BlockState b;
                           if (!frameEdge) {
                              if (ady >= 5 && ady <= 8 && perp >= 5) {
                                 b = glass;
                              } else if (sum == 22 && ady % 6 == 0) {
                                 b = light;
                              } else if (ady % 10 == 0) {
                                 b = planetAccent;
                              } else {
                                 b = (adx + adz + ady) % 5 == 0 ? machine : plate;
                              }
                           } else {
                              b = perp != 0 && adx != 10 && adz != 10 ? stripe : light;
                           }

                           map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                        }
                     }
                  }
               }
            }
         }
      }

      for (int dx = -46; dx <= 46; dx++) {
         for (int dz = -46; dz <= 46; dz++) {
            int adx = Math.abs(dx);
            int adz = Math.abs(dz);
            boolean inEW = adx >= 16 && adx <= 46 && adz <= 8;
            boolean inNS = adz >= 16 && adz <= 46 && adx <= 8;
            if (inEW || inNS) {
               int dist = inEW ? adx : adz;
               int sPerp = inEW ? dz : dx;
               int perp = Math.abs(sPerp);
               if (perp == 8) {
                  boolean breachX = dist >= 22 && dist <= 27 || dist >= 35 && dist <= 40;
                  boolean windowX = dist >= 29 && dist <= 33;

                  for (int dy = -25; dy <= 25; dy++) {
                     int ady = Math.abs(dy);
                     boolean breachY = ady <= 4 || ady >= 13 && ady <= 19;
                     if (!breachX || !breachY) {
                        BlockState b;
                        if (!breachX || ady != 5 && ady != 12 && ady != 20) {
                           if (windowX && ady >= 1 && ady <= 3) {
                              b = glass;
                           } else if (dist % 8 != 0 || ady != 4 && ady != 14) {
                              if (ady != 10 && ady != 22) {
                                 b = (dist + ady) % 6 == 0 ? greeble : panel;
                              } else {
                                 b = stripe;
                              }
                           } else {
                              b = light;
                           }
                        } else {
                           b = dist != 24 && dist != 37 ? stripe : light;
                        }

                        map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                     }
                  }
               } else {
                  boolean shaft = (dist >= 22 && dist <= 26 || dist >= 36 && dist <= 40) && perp <= 2;
                  if (!shaft) {
                     boolean rim = (dist == 21 || dist == 27 || dist == 35 || dist == 41) && perp <= 3
                        || (dist >= 21 && dist <= 27 || dist >= 35 && dist <= 41) && perp == 3;
                     BlockState deck = rim ? (perp == 0 ? light : stripe) : (dist % 6 != 0 && perp != 0 ? plate : trim);
                     map.put(new BlockPos(-18432 + dx, 990, 9216 + dz), deck);
                     map.put(new BlockPos(-18432 + dx, 1010, 9216 + dz), deck);
                  }

                  if (dist == 19) {
                     if (sPerp <= -3) {
                        putCoverRange(map, -18432 + dx, 9216 + dz, -5, 5, plate, stripe, light, glass, true);
                     }

                     if (sPerp >= 3) {
                        putCoverRange(map, -18432 + dx, 9216 + dz, 12, 19, plate, stripe, light, glass, false);
                        putCoverRange(map, -18432 + dx, 9216 + dz, -19, -12, plate, stripe, light, glass, false);
                     }
                  } else if (dist == 31) {
                     if (sPerp >= 3) {
                        putCoverRange(map, -18432 + dx, 9216 + dz, -5, 5, plate, stripe, light, glass, true);
                     }

                     if (sPerp <= -2) {
                        putCoverRange(map, -18432 + dx, 9216 + dz, 12, 19, plate, stripe, light, glass, false);
                        putCoverRange(map, -18432 + dx, 9216 + dz, -19, -12, plate, stripe, light, glass, false);
                     }
                  } else if (dist == 43 && perp <= 3) {
                     for (int dy = -4; dy <= 4; dy++) {
                        boolean slit = Math.abs(dy) >= 1 && Math.abs(dy) <= 2 && perp <= 1;
                        BlockState b = slit ? glass : (Math.abs(dy) == 4 ? (perp == 0 ? light : stripe) : plate);
                        map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                     }
                  }
               }
            }
         }
      }

      for (int dx = -46; dx <= 46; dx++) {
         for (int dz = -46; dz <= 46; dz++) {
            int adx = Math.abs(dx);
            int adz = Math.abs(dz);
            int sum = adx + adz;
            if (adx >= 9 && adz >= 9 && sum > 22 && sum <= 77) {
               boolean wallX28 = adx == 28 && adz >= 9 && adz <= 46;
               boolean wallZ28 = adz == 28 && adx >= 9 && adx <= 46;
               if (!wallX28 && !wallZ28) {
                  boolean innerMezz = adx >= 17 && adx <= 21 && adz >= 17 && adz <= 21;
                  boolean outerMezz = adx >= 34 && adx <= 40 && adz >= 34 && adz <= 40;
                  if (innerMezz || outerMezz) {
                     boolean cornerRim = innerMezz && (adx == 17 || adx == 21) && (adz == 17 || adz == 21)
                        || outerMezz && (adx == 34 || adx == 40) && (adz == 34 || adz == 40);
                     BlockState plat = cornerRim ? light : (adx != 28 && adz != 28 ? panel : stripe);
                     map.put(new BlockPos(-18432 + dx, 991, 9216 + dz), plat);
                     map.put(new BlockPos(-18432 + dx, 1009, 9216 + dz), plat);
                     if (outerMezz && (adx == 34 && adz <= 37 || adz == 34 && adx <= 37)) {
                        map.put(new BlockPos(-18432 + dx, 1010, 9216 + dz), plate);
                        map.put(new BlockPos(-18432 + dx, 990, 9216 + dz), plate);
                        if (adx == 35 || adz == 35) {
                           map.put(new BlockPos(-18432 + dx, 1011, 9216 + dz), glass);
                           map.put(new BlockPos(-18432 + dx, 989, 9216 + dz), glass);
                        }
                     }
                  }

                  if (adx >= 39 && adx <= 43 && adz >= 31 && adz <= 35 && Math.abs(adx - 41 + (adz - 33)) <= 1) {
                     for (int dy = -3; dy <= 3; dy++) {
                        BlockState b = dy == 1 && adx == 41 ? glass : (Math.abs(dy) == 3 ? stripe : machine);
                        map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                     }

                     map.put(new BlockPos(-18432 + dx, 1004, 9216 + dz), light);
                     map.put(new BlockPos(-18432 + dx, 996, 9216 + dz), light);
                  }
               } else {
                  int along = wallX28 ? adz : adx;
                  boolean doorAlong = along >= 16 && along <= 21 || along >= 34 && along <= 39;
                  boolean windowAlong = along >= 24 && along <= 31 && (adx != 28 || adz != 28);

                  for (int dy = -25; dy <= 25; dy++) {
                     int ady = Math.abs(dy);
                     boolean doorY = dy >= -3 && dy <= 2 || dy >= 13 && dy <= 18 || dy >= -19 && dy <= -14;
                     if (!doorAlong || !doorY || adx == 28 && adz == 28) {
                        BlockState b;
                        if (adx == 28 && adz == 28) {
                           b = ady % 6 == 0 ? light : conduit;
                        } else if (!doorAlong || dy != -4 && dy != 3 && dy != 12 && dy != 19 && dy != -20 && dy != -13) {
                           if (!windowAlong || ady > 2 && (ady < 6 || ady > 8)) {
                              if (ady != 9 && ady != 21) {
                                 b = (along + ady) % 5 == 0 ? seam : ((ady & 1) == 0 ? hull : plate);
                              } else {
                                 b = planetAccent;
                              }
                           } else {
                              b = glass;
                           }
                        } else {
                           b = along != 18 && along != 36 ? stripe : light;
                        }

                        map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                     }
                  }
               }
            }
         }
      }

      for (int dx = -63; dx <= 63; dx++) {
         for (int dz = -63; dz <= 63; dz++) {
            if (insideOctagon(dx, dz) && !onOuterWall(dx, dz)) {
               int adx = Math.abs(dx);
               int adz = Math.abs(dz);
               int sum = adx + adz;
               boolean innerRingWall = adx == 47 && adz <= 31 || adz == 47 && adx <= 31 || adx <= 47 && adz <= 47 && sum == 78;
               if (innerRingWall) {
                  int perp = Math.min(adx, adz);
                  boolean cardGate = (adx == 47 || adz == 47) && perp <= 3;
                  boolean diagGate = sum == 78 && adx >= 36 && adx <= 42 && adz >= 36 && adz <= 42;

                  for (int dy = -25; dy <= 25; dy++) {
                     int ady = Math.abs(dy);
                     boolean gateY = ady <= 3 || ady >= 12 && ady <= 18;
                     if (!cardGate && !diagGate || !gateY) {
                        BlockState b;
                        if ((cardGate || diagGate) && (ady == 4 || ady == 11 || ady == 19)) {
                           b = perp != 0 && adx != 39 ? stripe : light;
                        } else if (ady < 5 || ady > 7 || perp < 10 && sum != 78) {
                           if ((adx + adz) % 8 == 0 && ady % 8 == 0) {
                              b = light;
                           } else if (ady != 10 && ady != 22) {
                              b = (adx + adz + ady) % 4 == 0 ? frame : hull;
                           } else {
                              b = planetAccent;
                           }
                        } else {
                           b = glass;
                        }

                        map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                     }
                  }
               } else {
                  boolean inServiceRing = adx > 47 || adz > 47 || sum > 78;
                  if (inServiceRing) {
                     boolean radialGateNS = adx == 24 && adz >= 48;
                     boolean radialGateEW = adz == 24 && adx >= 48;
                     if (!radialGateNS && !radialGateEW) {
                        boolean bridgeNS = adx >= 16 && adx <= 32 && adx != 24 && adz >= 52 && adz <= 58;
                        boolean bridgeEW = adz >= 16 && adz <= 32 && adz != 24 && adx >= 52 && adx <= 58;
                        if (bridgeNS || bridgeEW) {
                           boolean edge = adx == 52 || adx == 58 || adz == 52 || adz == 58;
                           map.put(new BlockPos(-18432 + dx, 996, 9216 + dz), edge ? stripe : trim);
                        }
                     } else {
                        int dist = radialGateNS ? adz : adx;
                        boolean airlockHole = dist >= 52 && dist <= 58;
                        boolean ventHole = dist >= 53 && dist <= 57;

                        for (int dy = -25; dy <= 25; dy++) {
                           int ady = Math.abs(dy);
                           if ((!airlockHole || ady > 3) && (!ventHole || ady < 12 || ady > 17)) {
                              BlockState b;
                              if (airlockHole && ady == 4) {
                                 b = dist == 55 ? light : stripe;
                              } else if (!ventHole || ady != 11 && ady != 18) {
                                 if (dist != 51 && dist != 59) {
                                    b = ady != 0 && ady != 21 ? plate : planetAccent;
                                 } else {
                                    b = conduit;
                                 }
                              } else {
                                 b = stripe;
                              }

                              map.put(new BlockPos(-18432 + dx, 1000 + dy, 9216 + dz), b);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      for (Vec3 sp : SPAWNS) {
         clearPocket(map, BlockPos.containing(sp));
      }

      clearPocket(map, BlockPos.containing(observer()));
      ArrayList<Entry<BlockPos, BlockState>> sorted = new ArrayList(map.entrySet());
      sorted.sort(Comparator.comparingLong(ex -> chunkKey((BlockPos)ex.getKey())).thenComparingLong(ex -> ((BlockPos)ex.getKey()).asLong()));
      LinkedHashMap<BlockPos, BlockState> result = new LinkedHashMap(sorted.size());

      for (Entry<BlockPos, BlockState> e : sorted) {
         result.put((BlockPos)e.getKey(), (BlockState)e.getValue());
      }

      return result;
   }

   private static void putCoverRange(
      Map<BlockPos, BlockState> map,
      int wx,
      int wz,
      int yMin,
      int yMax,
      BlockState body,
      BlockState trim,
      BlockState light,
      BlockState glass,
      boolean withWindow
   ) {
      for (int dy = yMin; dy <= yMax; dy++) {
         BlockState b = dy != yMin && dy != yMax ? (withWindow && dy == 1 ? glass : body) : trim;
         map.put(new BlockPos(wx, 1000 + dy, wz), b);
      }

      map.put(new BlockPos(wx, 1000 + yMax, wz), light);
   }

   private static void clearPocket(Map<BlockPos, BlockState> map, BlockPos feet) {
      for (int dx = -2; dx <= 2; dx++) {
         for (int dy = -1; dy <= 2; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
               BlockPos pos = feet.offset(dx, dy, dz);
               int rdx = pos.getX() - -18432;
               int rdy = pos.getY() - 1000;
               int rdz = pos.getZ() - 9216;
               if (Math.abs(rdy) < 26 && !onOuterWall(rdx, rdz)) {
                  map.remove(pos);
               }
            }
         }
      }
   }

   static {
      ArrayList<Vec3> list = new ArrayList(40);
      double[] cardMain = new double[]{24.0, -24.0};

      for (double c : cardMain) {
         list.add(new Vec3(-18431.5 + c, 1000.0, 9216.5));
         list.add(new Vec3(-18431.5, 1000.0, 9216.5 + c));
      }

      double[] cardUpper = new double[]{38.0, -38.0};

      for (double c : cardUpper) {
         list.add(new Vec3(-18431.5 + c, 1015.0, 9216.5));
         list.add(new Vec3(-18431.5, 1015.0, 9216.5 + c));
      }

      int[] signs = new int[]{-1, 1};

      for (int sx : signs) {
         for (int sz : signs) {
            list.add(new Vec3(-18431.5 + sx * 19.0, 998.0, 9216.5 + sz * 19.0));
            list.add(new Vec3(-18431.5 + sx * 37.0, 1004.0, 9216.5 + sz * 19.0));
            list.add(new Vec3(-18431.5 + sx * 19.0, 1016.0, 9216.5 + sz * 37.0));
            list.add(new Vec3(-18431.5 + sx * 37.0, 984.0, 9216.5 + sz * 37.0));
         }
      }

      double[] ringCard = new double[]{55.0, -55.0};

      for (double c : ringCard) {
         list.add(new Vec3(-18431.5 + c, 1015.0, 9216.5));
         list.add(new Vec3(-18431.5, 1015.0, 9216.5 + c));
         list.add(new Vec3(-18431.5 + c, 985.0, 9216.5));
         list.add(new Vec3(-18431.5, 985.0, 9216.5 + c));
      }

      for (int sx : signs) {
         for (int sz : signs) {
            list.add(new Vec3(-18431.5 + sx * 44.0, 1002.0, 9216.5 + sz * 44.0));
            list.add(new Vec3(-18431.5 + sx * 44.0, 985.0, 9216.5 + sz * 44.0));
         }
      }

      SPAWNS = List.copyOf(list);
   }
}
