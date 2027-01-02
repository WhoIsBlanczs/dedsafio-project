package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import ar.hombrosafio.space.Planet;
import ar.hombrosafio.space.SpaceWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GulagLongRaceArena {
   public static final int LIFT = 520;
   public static final int X = 18432;
   public static final int Z = 8192;
   public static final int GATES = 30;
   public static final int RING = 14;
   public static final int TUBE = 16;
   public static final int BUDGET = 6000;
   public static final int CHUNKS_PER_TICK = 4;
   public static final int GRID_COLUMNS = 4;
   public static final int MAX_RACERS = 60;
   private static final long TICK_NANOS = 10000000L;
   public static final Set<Integer> RECHARGE = Set.of(5, 10, 15, 20, 25);
   public static final double LOST = 85.0;
   private static final double[][] CONTROL = new double[][]{
      {0.0, 0.0, 150.0},
      {260.0, 0.0, 150.0},
      {500.0, -60.0, 165.0},
      {620.0, -250.0, 185.0},
      {540.0, -440.0, 205.0},
      {330.0, -500.0, 220.0},
      {150.0, -400.0, 195.0},
      {20.0, -260.0, 165.0},
      {-150.0, -330.0, 140.0},
      {-330.0, -430.0, 118.0},
      {-540.0, -360.0, 130.0},
      {-640.0, -150.0, 160.0},
      {-560.0, 60.0, 200.0},
      {-600.0, 270.0, 235.0},
      {-430.0, 440.0, 248.0},
      {-200.0, 400.0, 215.0},
      {-60.0, 260.0, 170.0},
      {130.0, 330.0, 135.0},
      {330.0, 450.0, 120.0},
      {540.0, 360.0, 135.0},
      {560.0, 170.0, 150.0},
      {380.0, 120.0, 150.0},
      {200.0, 180.0, 150.0},
      {10.0, 195.0, 150.0},
      {-100.0, 190.0, 150.0},
      {-167.0, 162.0, 150.0},
      {-195.0, 95.0, 150.0},
      {-167.0, 28.0, 150.0},
      {-100.0, 0.0, 150.0}
   };
   private static final int PER_SEGMENT = 200;
   private static final Vec3[] LINE;
   private static final double[] ARC;
   public static final double LENGTH;
   public static final double START;
   public static final Arena ARENA;
   private static ServerLevel owner;
   private static Iterator<Entry<BlockPos, BlockState>> build;
   private static Entry<BlockPos, BlockState> pending;
   private static int total;
   private static int done;
   private static boolean ready;
   private static boolean building;
   private static Map<BlockPos, BlockState> blueprint;
   private static Planet blueprintFor;

   private GulagLongRaceArena() {
   }

   private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
      double t0 = 0.0;
      double t1 = t0 + Math.sqrt(p0.distanceTo(p1));
      double t2 = t1 + Math.sqrt(p1.distanceTo(p2));
      double t3 = t2 + Math.sqrt(p2.distanceTo(p3));
      double tt = t1 + (t2 - t1) * t;
      Vec3 a1 = p0.scale((t1 - tt) / (t1 - t0)).add(p1.scale((tt - t0) / (t1 - t0)));
      Vec3 a2 = p1.scale((t2 - tt) / (t2 - t1)).add(p2.scale((tt - t1) / (t2 - t1)));
      Vec3 a3 = p2.scale((t3 - tt) / (t3 - t2)).add(p3.scale((tt - t2) / (t3 - t2)));
      Vec3 b1 = a1.scale((t2 - tt) / (t2 - t0)).add(a2.scale((tt - t0) / (t2 - t0)));
      Vec3 b2 = a2.scale((t3 - tt) / (t3 - t1)).add(a3.scale((tt - t1) / (t3 - t1)));
      return b1.scale((t2 - tt) / (t2 - t1)).add(b2.scale((tt - t1) / (t2 - t1)));
   }

   public static Vec3 at(double s) {
      s = (s % LENGTH + LENGTH) % LENGTH;
      int lo = 0;
      int hi = LINE.length;

      while (hi - lo > 1) {
         int mid = lo + hi >>> 1;
         if (ARC[mid] <= s) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      double f = (s - ARC[lo]) / Math.max(1.0E-9, ARC[lo + 1] - ARC[lo]);
      return LINE[lo].lerp(LINE[(lo + 1) % LINE.length], f);
   }

   public static Vec3 direction(double s) {
      return at(s + 3.0).subtract(at(s - 3.0)).normalize();
   }

   public static double gateS(int i) {
      return START + LENGTH * Math.floorMod(i, 30) / 30.0;
   }

   public static Vec3 gate(int i) {
      return at(gateS(i));
   }

   public static Vec3 gateNormal(int i) {
      return direction(gateS(i));
   }

   public static float yawAt(int i) {
      Vec3 d = gateNormal(i);
      return (float)Math.toDegrees(Math.atan2(-d.x, d.z));
   }

   public static boolean crossed(int i, Vec3 a, Vec3 b) {
      Vec3 c = gate(i);
      Vec3 n = gateNormal(i);
      double sa = a.subtract(c).dot(n);
      double sb = b.subtract(c).dot(n);
      if (b.distanceTo(c) < 4.0) {
         return true;
      } else if (sa < 0.0 && sb >= 0.0) {
         Vec3 hit = a.add(b.subtract(a).scale(sa / (sa - sb)));
         return hit.distanceTo(c) <= 16.0;
      } else {
         return false;
      }
   }

   public static double distanceToTrack(Vec3 p, int next) {
      double from = gateS(next - 1) - 80.0;
      double to = gateS(next) + 80.0;
      if (to < from) {
         to += LENGTH;
      }

      double best = Double.MAX_VALUE;

      for (double s = from; s <= to; s += 4.0) {
         best = Math.min(best, at(s).distanceToSqr(p));
      }

      return Math.sqrt(best);
   }

   public static boolean lost(Vec3 centre, int next) {
      return centre.y < 575.0 || centre.y > 1500.0 || distanceToTrack(centre, next) > 85.0;
   }

   public static boolean wrongWay(Vec3 centre, Vec3 heading, int next) {
      if (heading.lengthSqr() < 1.0E-6) {
         return false;
      }

      double from = gateS(next - 1) - 40.0;
      double to = gateS(next) + 40.0;
      if (to < from) {
         to += LENGTH;
      }

      double best = Double.MAX_VALUE;
      double bestS = from;

      for (double s = from; s <= to; s += 4.0) {
         double d = at(s).distanceToSqr(centre);
         if (d < best) {
            best = d;
            bestS = s;
         }
      }

      return heading.normalize().dot(direction(bestS)) < -0.45;
   }

   public static Vec3 slot(int index) {
      Vec3 n = gateNormal(0);
      Vec3 side = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      int row = index / 4;
      int col = index % 4;
      return gate(0).subtract(n.scale(12 + row * 9)).add(side.scale((col - 1.5) * 6.0));
   }

   public static Vec3 centre(Vec3 entityPos) {
      return entityPos.add(0.0, 2.75, 0.0);
   }

   public static Vec3 entityPos(Vec3 centre) {
      return centre.subtract(0.0, 2.75, 0.0);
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
         long until = System.nanoTime() + 10000000L;
         int chunks = 0;

         for (int n = 0; n < 6000 && (pending != null || build.hasNext()) && (n % 64 != 0 || System.nanoTime() < until); n++) {
            Entry<BlockPos, BlockState> e = pending != null ? pending : (Entry)build.next();
            pending = null;
            long key = chunkKey((BlockPos)e.getKey());
            if (key != chunk) {
               chunk = key;
               if (++chunks > 4) {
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
      HashMap<BlockPos, BlockState> map = new HashMap();
      Random r = new Random(18432L);

      BlockState[] rocks = switch (below) {
         case EARTH -> new BlockState[]{
            Blocks.STONE.defaultBlockState(),
            Blocks.TUFF.defaultBlockState(),
            Blocks.BLACKSTONE.defaultBlockState(),
            Blocks.MAGMA_BLOCK.defaultBlockState(),
            Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
            Blocks.STONE.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState()
         };
         case GLEBA -> new BlockState[]{
            ((Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.pick(DyeColor.RED)).defaultBlockState(),
            Blocks.RED_SANDSTONE.defaultBlockState(),
            Blocks.MAGMA_BLOCK.defaultBlockState(),
            Blocks.TERRACOTTA.defaultBlockState(),
            Blocks.BLACKSTONE.defaultBlockState(),
            ((Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.pick(DyeColor.ORANGE)).defaultBlockState(),
            Blocks.TUFF.defaultBlockState()
         };
         case THALASSA -> new BlockState[]{
            Blocks.PACKED_ICE.defaultBlockState(),
            Blocks.BLUE_ICE.defaultBlockState(),
            Blocks.PRISMARINE.defaultBlockState(),
            Blocks.CALCITE.defaultBlockState(),
            Blocks.DARK_PRISMARINE.defaultBlockState(),
            Blocks.PACKED_ICE.defaultBlockState(),
            Blocks.TUFF.defaultBlockState()
         };
         default -> throw new MatchException(null, null);
      };
      BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
      BlockState glow = Blocks.GLOWSTONE.defaultBlockState();
      BlockState froglight = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
      planet(
         map,
         new Vec3(18102.0, 670.0, 8132.0),
         34,
         r,
         new BlockState[]{
            ((Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.pick(DyeColor.RED)).defaultBlockState(),
            Blocks.TERRACOTTA.defaultBlockState(),
            Blocks.MAGMA_BLOCK.defaultBlockState(),
            Blocks.RED_SANDSTONE.defaultBlockState()
         }
      );
      planet(
         map,
         new Vec3(18772.0, 660.0, 7962.0),
         30,
         r,
         new BlockState[]{
            Blocks.PRISMARINE.defaultBlockState(),
            Blocks.DARK_PRISMARINE.defaultBlockState(),
            Blocks.WARPED_WART_BLOCK.defaultBlockState(),
            Blocks.PRISMARINE_BRICKS.defaultBlockState()
         }
      );
      planet(
         map,
         new Vec3(18762.0, 720.0, 8462.0),
         22,
         r,
         new BlockState[]{Blocks.END_STONE.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState(), Blocks.CALCITE.defaultBlockState()}
      );

      for (int k = 0; k < 140; k++) {
         double s = r.nextDouble() * LENGTH;
         Vec3 c = at(s);
         Vec3 n = direction(s);
         Vec3 side = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 at = c.add(side.scale((r.nextBoolean() ? 1 : -1) * (32 + r.nextInt(40)))).add(0.0, r.nextInt(51) - 25, 0.0);
         int rad = 3 + r.nextInt(5);
         if (!nearLine(at, 14 + rad + 10)) {
            for (int x = -rad; x <= rad; x++) {
               for (int y = -rad; y <= rad; y++) {
                  for (int z = -rad; z <= rad; z++) {
                     if (!(x * x + y * y * 1.4 + z * z > rad * rad + r.nextInt(4))) {
                        map.put(BlockPos.containing(at.x + x, at.y + y, at.z + z), rocks[r.nextInt(rocks.length)]);
                     }
                  }
               }
            }
         }
      }

      for (double s = 0.0; s < LENGTH; s += 6.0) {
         Vec3 c = at(s);
         Vec3 n = direction(s);
         Vec3 side = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         int k = (int)(s / 6.0);
         BlockState rail = k % 5 == 0 ? glow : (k % 5 == 2 ? froglight : lantern);
         map.put(BlockPos.containing(c.add(side.scale(19.0)).subtract(0.0, 4.0, 0.0)), rail);
         map.put(BlockPos.containing(c.subtract(side.scale(19.0)).subtract(0.0, 4.0, 0.0)), rail);
      }

      BlockState glass = Blocks.GLASS.defaultBlockState();
      BlockState orangeGlass = (Blocks.ORANGE_STAINED_GLASS).defaultBlockState();
      BlockState yellowGlass = (Blocks.YELLOW_STAINED_GLASS).defaultBlockState();
      BlockState redGlass = (Blocks.RED_STAINED_GLASS).defaultBlockState();
      int tubeSteps = 120;
      double[] cos = new double[tubeSteps];
      double[] sin = new double[tubeSteps];

      for (int a = 0; a < tubeSteps; a++) {
         double rad = a * ((Math.PI * 2) / tubeSteps);
         cos[a] = Math.cos(rad);
         sin[a] = Math.sin(rad);
      }

      double[] rechargeS = RECHARGE.stream().mapToDouble(GulagLongRaceArena::gateS).toArray();

      for (double s = 0.0; s < LENGTH; s += 0.75) {
         Vec3 c = at(s);
         Vec3 n = direction(s);
         Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 v = u.cross(n).normalize();
         boolean nitroZone = false;

         for (double rs : rechargeS) {
            double dist = ((rs - s) % LENGTH + LENGTH) % LENGTH;
            if (dist >= 2.0 && dist <= 26.0) {
               nitroZone = true;
               break;
            }
         }

         Vec3 bend = direction(s + 12.0).subtract(direction(s - 12.0));
         double bendLen = bend.length();
         boolean sharpTurn = bendLen > 0.28;
         Vec3 bendDir = sharpTurn ? bend.scale(1.0 / bendLen) : Vec3.ZERO;
         BlockState curveGlass = (int)(s / 4.0) % 2 == 0 ? yellowGlass : redGlass;

         for (int a = 0; a < tubeSteps; a++) {
            Vec3 radial = u.scale(cos[a]).add(v.scale(sin[a]));
            BlockState wall = glass;
            if (!nitroZone || a % 3 != 0 && (int)(s / 3.0) % 2 != 0) {
               if (sharpTurn && radial.dot(bendDir) < -0.5) {
                  wall = curveGlass;
               }
            } else {
               wall = orangeGlass;
            }

            map.put(BlockPos.containing(c.add(radial.scale(16.0))), wall);
         }
      }

      for (double s = 0.0; s < LENGTH; s += 2.0) {
         Vec3 c = at(s);
         Vec3 n = direction(s);
         Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 v = u.cross(n).normalize();
         map.put(BlockPos.containing(c.subtract(v.scale(16.0))), lantern);
      }

      for (double s = 15.0; s < LENGTH; s += 30.0) {
         for (int k = 0; k <= 5; k++) {
            double sk = s - k;
            Vec3 c = at(sk);
            Vec3 n = direction(sk);
            Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            Vec3 v = u.cross(n).normalize();
            double spread = Math.toRadians(k * 6.0);

            for (int sign = -1; sign <= 1; sign += 2) {
               double ang = (-Math.PI / 2) + sign * spread;
               Vec3 p = c.add(u.scale(Math.cos(ang) * 16.0)).add(v.scale(Math.sin(ang) * 16.0));
               map.put(BlockPos.containing(p), k == 0 ? glow : lantern);
            }

            if (k <= 4) {
               for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                  for (int ySign = -1; ySign <= 1; ySign += 2) {
                     double base = sideSign > 0 ? 0.0 : Math.PI;
                     double ang = base + ySign * Math.toRadians(k * 5.0);
                     Vec3 p = c.add(u.scale(Math.cos(ang) * 16.0)).add(v.scale(Math.sin(ang) * 16.0));
                     map.put(BlockPos.containing(p), k == 0 ? glow : froglight);
                  }
               }
            }
         }
      }

      for (int i = 0; i < 30; i++) {
         Vec3 c = gate(i);
         Vec3 n = gateNormal(i);
         Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 v = u.cross(n).normalize();
         boolean start = i == 0;
         boolean recharge = RECHARGE.contains(i);
         DyeColor sector = i < 10 ? DyeColor.CYAN : (i < 20 ? DyeColor.MAGENTA : DyeColor.LIME);

         for (int a = 0; a < 360; a += 2) {
            double rad = Math.toRadians(a);

            for (double ring = 14.0; ring <= 15.0; ring += 0.5) {
               Vec3 p = c.add(u.scale(Math.cos(rad) * ring)).add(v.scale(Math.sin(rad) * ring));
               BlockState s = start
                  ? ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(a / 12 % 2 == 0 ? DyeColor.BLACK : DyeColor.WHITE)).defaultBlockState()
                  : (
                     recharge
                        ? (a % 24 == 0 ? glow : (Blocks.ORANGE_CONCRETE).defaultBlockState())
                        : (a % 30 == 0 ? lantern : ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(sector)).defaultBlockState())
                  );
               map.put(BlockPos.containing(p), s);
            }
         }
      }

      Vec3 c0 = gate(0);
      Vec3 side0 = gateNormal(0).cross(new Vec3(0.0, 1.0, 0.0)).normalize();

      for (int sign = -1; sign <= 1; sign += 2) {
         for (int y = -60; y <= 20; y++) {
            for (int dx = -1; dx <= 1; dx++) {
               for (int dz = -1; dz <= 1; dz++) {
                  Vec3 p = c0.add(side0.scale(sign * 18)).add(dx, y, dz);
                  map.put(
                     BlockPos.containing(p), ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(((y >> 1) + dx + dz & 1) == 0 ? DyeColor.BLACK : DyeColor.WHITE)).defaultBlockState()
                  );
               }
            }
         }
      }

      for (int i = 0; i < 60; i++) {
         Vec3 s = entityPos(slot(i));

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               map.put(
                  BlockPos.containing(s.x + dx, s.y - 1.5, s.z + dz),
                  ((Block)ar.hombrosafio.compat.P.STAINED_GLASS.pick(i % 2 == 0 ? DyeColor.WHITE : DyeColor.LIGHT_GRAY)).defaultBlockState()
               );
            }
         }
      }

      ArrayList<Entry<BlockPos, BlockState>> sorted = new ArrayList(map.entrySet());
      sorted.sort(Comparator.comparingLong((java.util.Map.Entry<BlockPos, ?> ex) -> chunkKey((BlockPos)ex.getKey())).thenComparingLong(ex -> ((BlockPos)ex.getKey()).asLong()));
      LinkedHashMap<BlockPos, BlockState> result = new LinkedHashMap();

      for (Entry<BlockPos, BlockState> e : sorted) {
         result.put((BlockPos)e.getKey(), (BlockState)e.getValue());
      }

      return result;
   }

   private static boolean nearLine(Vec3 p, double distance) {
      for (double s = 0.0; s < LENGTH; s += 5.0) {
         if (at(s).distanceToSqr(p) < distance * distance) {
            return true;
         }
      }

      return false;
   }

   private static void planet(Map<BlockPos, BlockState> map, Vec3 c, int radius, Random r, BlockState[] blocks) {
      if (!nearLine(c, radius + 14 + 20)) {
         for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
               for (int z = -radius; z <= radius; z++) {
                  double d = Math.sqrt(x * x + y * y + z * z);
                  if (!(d > radius) && !(d < radius - 2)) {
                     int band = Mth.floor((y + radius) * blocks.length / (2.0 * radius + 1.0) + r.nextGaussian() * 0.4);
                     map.put(BlockPos.containing(c.x + x, c.y + y, c.z + z), blocks[Math.floorMod(band, blocks.length)]);
                  }
               }
            }
         }
      }
   }

   static {
      int n = CONTROL.length;
      Vec3[] p = new Vec3[n];

      for (int i = 0; i < n; i++) {
         p[i] = new Vec3(18432.5 + CONTROL[i][0], 520.0 + CONTROL[i][2], 8192.5 + CONTROL[i][1]);
      }

      LINE = new Vec3[n * 200];
      ARC = new double[LINE.length + 1];

      for (int i = 0; i < n; i++) {
         for (int k = 0; k < 200; k++) {
            LINE[i * 200 + k] = catmullRom(p[Math.floorMod(i - 1, n)], p[i], p[(i + 1) % n], p[(i + 2) % n], k / 200.0);
         }
      }

      for (int i = 0; i < LINE.length; i++) {
         ARC[i + 1] = ARC[i] + LINE[i].distanceTo(LINE[(i + 1) % LINE.length]);
      }

      LENGTH = ARC[LINE.length];
      double best = 1.0E18;
      double start = 0.0;
      Vec3 want = new Vec3(18572.5, 670.0, 8192.5);

      for (int i = 0; i < LINE.length; i++) {
         double d = LINE[i].distanceToSqr(want);
         if (d < best) {
            best = d;
            start = ARC[i];
         }
      }

      START = start;
      ARENA = new Arena("Gran Premio Orbital", 18432.5, 820.0, 8192.5, 760, "5,5 km en el espacio · 30 aros · naves del espacio");
   }
}
