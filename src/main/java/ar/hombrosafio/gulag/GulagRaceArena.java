package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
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

public final class GulagRaceArena {
   public static final int X = 14848;
   public static final int Z = 8192;
   public static final int Y = 140;
   public static final int RX = 96;
   public static final int RZ = 60;
   public static final int WAVE = 16;
   public static final int GATES = 16;
   public static final int RING = 6;
   public static final int BUDGET = 2500;
   public static final int GRID_COLUMNS = 6;
   public static final Set<Integer> BOOSTS = Set.of(4, 12);
   public static final Arena ARENA = new Arena("Circuito orbital", 14848.5, 174.0, 8192.5, 200, "16 aros en el aire · vueltas con naves");
   private static ServerLevel owner;
   private static Iterator<Entry<BlockPos, BlockState>> build;
   private static List<long[]> chunks;
   private static int chunk;
   private static boolean ready;
   private static boolean building;
   private static Map<BlockPos, BlockState> blueprint;

   private GulagRaceArena() {
   }

   public static Vec3 point(double t) {
      return new Vec3(14848.5 + 96.0 * Math.cos(t), 140.0 + 16.0 * Math.sin(2.0 * t), 8192.5 + 60.0 * Math.sin(t));
   }

   public static Vec3 tangent(double t) {
      return new Vec3(-96.0 * Math.sin(t), 32.0 * Math.cos(2.0 * t), 60.0 * Math.cos(t)).normalize();
   }

   public static double gateT(int i) {
      return (Math.PI * 2) * Math.floorMod(i, 16) / 16.0;
   }

   public static Vec3 gate(int i) {
      return point(gateT(i));
   }

   public static Vec3 gateNormal(int i) {
      return tangent(gateT(i));
   }

   public static float yawAt(int i) {
      Vec3 d = gateNormal(i);
      return (float)Math.toDegrees(Math.atan2(-d.x, d.z));
   }

   public static float pitchAt(int i) {
      Vec3 d = gateNormal(i);
      return (float)(-Math.toDegrees(Math.asin(Mth.clamp(d.y, -1.0, 1.0))));
   }

   public static boolean crossed(int i, Vec3 a, Vec3 b) {
      Vec3 c = gate(i);
      Vec3 n = gateNormal(i);
      double sa = a.subtract(c).dot(n);
      double sb = b.subtract(c).dot(n);
      if (b.distanceTo(c) < 2.5) {
         return true;
      } else if (sa < 0.0 && sb >= 0.0) {
         Vec3 hit = a.add(b.subtract(a).scale(sa / (sa - sb)));
         return hit.distanceTo(c) <= 7.5;
      } else {
         return false;
      }
   }

   public static Vec3 slot(int index) {
      Vec3 n = gateNormal(0);
      Vec3 side = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      int row = index / 6;
      int col = index % 6;
      return gate(0).subtract(n.scale(7 + row * 4)).add(side.scale((col - 2.5) * 3.0)).subtract(0.0, 1.0, 0.0);
   }

   public static boolean outside(Vec3 p) {
      return Math.abs(p.x - 14848.0) > 141.0 || Math.abs(p.z - 8192.0) > 105.0 || p.y < 79.0 || p.y > 201.0;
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
         chunk = 0;
         chunks = null;
         build = null;
      }
   }

   public static void invalidate() {
      ready = false;
      building = false;
      build = null;
      chunks = null;
   }

   public static int progress() {
      if (ready) {
         return 100;
      } else if (chunks != null && build != null) {
         return 60;
      } else {
         return chunks == null ? 0 : Math.min(40, chunk * 40 / Math.max(1, chunks.size()));
      }
   }

   public static void buildTick(ServerLevel level) {
      if (!ready(level) && building) {
         if (blueprint == null) {
            blueprint = blueprint();
         }

         if (chunks == null) {
            chunks = new ArrayList();
            HashSet<Long> seen = new HashSet();

            for (BlockPos p : blueprint.keySet()) {
               long k = (long)(p.getX() >> 4) << 32 | p.getZ() >> 4 & 4294967295L;
               if (seen.add(k)) {
                  chunks.add(new long[]{p.getX() >> 4, p.getZ() >> 4});
               }
            }
         }

         if (chunk < chunks.size()) {
            long[] c = (long[])chunks.get(chunk++);
            level.getChunk((int)c[0], (int)c[1]);
         } else {
            if (build == null) {
               build = blueprint.entrySet().iterator();
            }

            for (int n = 0; n < 2500 && build.hasNext(); n++) {
               Entry<BlockPos, BlockState> e = (Entry<BlockPos, BlockState>)build.next();
               if (!level.getBlockState((BlockPos)e.getKey()).equals(e.getValue())) {
                  level.setBlock((BlockPos)e.getKey(), (BlockState)e.getValue(), 2);
               }
            }

            if (!build.hasNext()) {
               ready = true;
               building = false;
               build = null;
            }
         }
      }
   }

   static Map<BlockPos, BlockState> blueprint() {
      LinkedHashMap<BlockPos, BlockState> map = new LinkedHashMap();
      Random r = new Random(14848L);
      BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
      BlockState glow = Blocks.GLOWSTONE.defaultBlockState();

      for (int k = 0; k < 32; k++) {
         double t = (Math.PI * 2) * (k + 0.5) / 32.0;
         Vec3 c = point(t);
         Vec3 n = tangent(t);
         Vec3 side = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 at = c.add(side.scale((r.nextBoolean() ? 1 : -1) * (13 + r.nextInt(9)))).add(0.0, r.nextInt(17) - 8, 0.0);
         int rad = 2 + r.nextInt(3);

         for (int x = -rad; x <= rad; x++) {
            for (int y = -rad; y <= rad; y++) {
               for (int z = -rad; z <= rad; z++) {
                  if (x * x + y * y + z * z <= rad * rad + r.nextInt(3)) {
                     map.put(BlockPos.containing(at.x + x, at.y + y, at.z + z), switch (r.nextInt(6)) {
                        case 0 -> Blocks.TUFF.defaultBlockState();
                        case 1 -> Blocks.BLACKSTONE.defaultBlockState();
                        case 2 -> Blocks.MAGMA_BLOCK.defaultBlockState();
                        default -> Blocks.STONE.defaultBlockState();
                     });
                  }
               }
            }
         }
      }

      for (int k = 0; k < 192; k++) {
         double t = (Math.PI * 2) * k / 192.0;
         Vec3 p = point(t).subtract(0.0, 8.0, 0.0);
         map.put(BlockPos.containing(p), k % 3 == 0 ? glow : lantern);
      }

      for (int i = 0; i < 16; i++) {
         Vec3 c = gate(i);
         Vec3 n = gateNormal(i);
         Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 v = u.cross(n).normalize();
         boolean start = i == 0;
         boolean boost = BOOSTS.contains(i);

         for (int a = 0; a < 360; a += 3) {
            double rad = Math.toRadians(a);

            for (double ring = 6.0; ring <= 7.0; ring += 0.5) {
               Vec3 p = c.add(u.scale(Math.cos(rad) * ring)).add(v.scale(Math.sin(rad) * ring));
               BlockState s = start
                  ? ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(a / 15 % 2 == 0 ? DyeColor.BLACK : DyeColor.WHITE)).defaultBlockState()
                  : (
                     boost
                        ? (a % 30 == 0 ? glow : (Blocks.LIME_CONCRETE).defaultBlockState())
                        : (a % 45 == 0 ? lantern : ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(i % 2 == 0 ? DyeColor.CYAN : DyeColor.LIGHT_BLUE)).defaultBlockState())
                  );
               map.put(BlockPos.containing(p), s);
            }
         }
      }

      for (int i = 0; i < 60; i++) {
         Vec3 s = slot(i);

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               map.put(
                  BlockPos.containing(s.x + dx, s.y - 1.5, s.z + dz),
                  ((Block)ar.hombrosafio.compat.P.STAINED_GLASS.pick(i % 2 == 0 ? DyeColor.WHITE : DyeColor.LIGHT_GRAY)).defaultBlockState()
               );
            }
         }
      }

      return map;
   }
}
