package ar.hombrosafio.limbo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class LimboExterior {
   private static final int MIN = 244;
   private static final int MAX = 1280;
   private static final int ZMIN = -623;
   private static final int ZMAX = 337;
   private static final int W = 1037;
   private final List<LimboExterior.Site> sites = new ArrayList();
   private final List<LimboExterior.Link> links = new ArrayList();
   private final short[] roads = new short[996557];
   private final short[] owners = new short[this.roads.length];
   private final long seed;
   private final LimboOcean ocean;
   private final short[] elevations = new short[this.roads.length];
   private int[] levels;

   public LimboExterior(long seed) {
      this(seed, new LimboOcean(seed));
   }

   public LimboExterior(long seed, LimboOcean ocean) {
      this.ocean = ocean;
      this.seed = seed;
      Arrays.fill(this.roads, (short)-1);
      Arrays.fill(this.owners, (short)-1);
      Random r = new Random(seed ^ 4848499216349744450L);
      this.sites.add(new LimboExterior.Site(318, -143, 4, 16, 16, 12, 0, 0));

      for (int i = 0; i < 7; i++) {
         this.add(r, 390 + i * 100, -143 + r.nextInt(121) - 60, i % 4);
      }

      for (int tries = 0; this.sites.size() < 44 && tries < 6000; tries++) {
         int x = 355 + r.nextInt(760);
         int z = -143 + r.nextInt(581) - 290;
         if (!this.sites.stream().anyMatch(s -> Math.hypot(s.x - x, s.z - z) < 65.0)) {
            this.add(r, x, z, r.nextInt(5));
         }
      }

      HashSet<Integer> reached = new HashSet();
      reached.add(0);

      while (reached.size() < this.sites.size()) {
         int a = -1;
         int b = -1;
         double best = Double.MAX_VALUE;

         for (int i : reached) {
            for (int j = 0; j < this.sites.size(); j++) {
               if (!reached.contains(j)) {
                  double d = this.distance(i, j);
                  if (d < best) {
                     best = d;
                     a = i;
                     b = j;
                  }
               }
            }
         }

         this.links.add(new LimboExterior.Link(a, b, 4 + r.nextInt(3), r.nextInt(1000)));
         reached.add(b);
      }

      for (int i = 0; i < this.sites.size(); i++) {
         for (int j = i + 1; j < this.sites.size(); j++) {
            if (this.distance(i, j) < 145.0 && r.nextInt(5) == 0 && !this.linked(i, j)) {
               this.links.add(new LimboExterior.Link(i, j, 4 + r.nextInt(3), r.nextInt(1000)));
            }
         }
      }

      for (int i = 0; i < this.links.size(); i++) {
         this.paintLink(i);
      }

      for (int i = 0; i < this.sites.size(); i++) {
         this.paintSite(i);
      }

      this.buildElevations();
   }

   private void buildElevations() {
      Arrays.fill(this.elevations, (short)-1);
      int[] travel = new int[this.elevations.length];
      Arrays.fill(travel, Integer.MAX_VALUE);
      ArrayDeque<LimboExterior.HeightNode> queue = new ArrayDeque();

      for (int z = -623; z <= 337; z++) {
         for (int x = 244; x <= 1280; x++) {
            int idx = index(x, z);
            if (this.deck(x, z)) {
               this.elevations[idx] = 0;
               if (x <= 330 && Math.abs(z - -143) <= 68) {
                  travel[idx] = 0;
                  queue.addLast(new LimboExterior.HeightNode(idx, 0));
               }
            }
         }
      }

      while (!queue.isEmpty()) {
         LimboExterior.HeightNode n = (LimboExterior.HeightNode)queue.removeFirst();
         if (travel[n.index] == n.height) {
            int col = n.index % 1037;

            for (int next : new int[]{col > 0 ? n.index - 1 : -1, col < 1036 ? n.index + 1 : -1, n.index - 1037, n.index + 1037}) {
               if (next >= 0 && next < this.elevations.length && this.elevations[next] >= 0) {
                  int cost = this.owners[n.index] >= 0 && this.owners[n.index] == this.owners[next] ? 0 : 1;
                  int value = n.height + cost;
                  if (value < travel[next]) {
                     travel[next] = value;
                     LimboExterior.HeightNode node = new LimboExterior.HeightNode(next, value);
                     if (cost == 0) {
                        queue.addFirst(node);
                     } else {
                        queue.addLast(node);
                     }
                  }
               }
            }
         }
      }

      int farthest = 24;

      for (LimboExterior.Site site : this.sites) {
         farthest = Math.max(farthest, travel[index(site.x, site.z)]);
      }

      for (int i = 0; i < this.elevations.length; i++) {
         if (this.elevations[i] >= 0) {
            this.elevations[i] = (short)(3 * (24 - (int)Math.min(24L, travel[i] * 24L / farthest)));
         }
      }

      this.levels = new int[this.sites.size()];

      for (int i = 0; i < this.sites.size(); i++) {
         LimboExterior.Site site = (LimboExterior.Site)this.sites.get(i);
         this.levels[i] = this.elevations[index(site.x, site.z)] / 3;
      }
   }

   public int floor(int x, int z) {
      int i = index(x, z);
      return i >= 0 && this.elevations[i] >= 0 ? 40 + this.elevations[i] / 3 : 64;
   }

   public int siteFloor(LimboExterior.Site site) {
      return 40 + this.levels[this.sites.indexOf(site)];
   }

   private Direction uphill(int x, int z) {
      int y = this.floor(x, z);

      for (Direction d : Plane.HORIZONTAL) {
         if (this.deck(x + d.getStepX(), z + d.getStepZ()) && this.floor(x + d.getStepX(), z + d.getStepZ()) > y) {
            return d;
         }
      }

      return null;
   }

   public boolean puddle(int x, int z) {
      int dz = z - -143;
      if (Math.pow((x - 317) / 2.2, 2.0) + Math.pow((Math.abs(dz) - 19) / 3.2, 2.0) < 1.0) {
         return true;
      }

      int idx = index(x, z);
      if (idx < 0 || !this.deck(x, z)) {
         return false;
      }

      if (this.owners[idx] >= 0) {
         LimboExterior.Site site = (LimboExterior.Site)this.sites.get(this.owners[idx]);
         if (site.kind == 4 && site != this.sites.getFirst()) {
            int[] local = local(site, x, z);
            return Math.pow((local[0] - (site.width - 3)) / 2.2, 2.0) + Math.pow((local[1] - 6) / 3.0, 2.0) < 1.0 && this.roads[idx] < 0;
         } else {
            return false;
         }
      } else {
         if (this.roads[idx] < 0) {
            return false;
         }

         LimboExterior.Link e = (LimboExterior.Link)this.links.get(this.roads[idx]);
         if (e.salt % 4 == 0) {
            return false;
         }

         LimboExterior.Site a = (LimboExterior.Site)this.sites.get(e.a);
         LimboExterior.Site b = (LimboExterior.Site)this.sites.get(e.b);
         double[] p = projection(x, z, a, b);
         double signed = ((b.x - a.x) * (z - a.z) - (b.z - a.z) * (x - a.x)) / this.distance(e.a, e.b) * (e.salt % 2 == 0 ? 1 : -1);
         int period = 24 + e.salt % 9;
         int bay = Math.floorMod((int)Math.round(p[0]) + e.salt, period);
         return bay >= 8
            && bay <= 12
            && signed >= Math.max(2, e.width - 3)
            && signed <= e.width - 1
            && this.floor(x - 1, z) == this.floor(x, z)
            && this.floor(x + 1, z) == this.floor(x, z)
            && this.floor(x, z - 1) == this.floor(x, z)
            && this.floor(x, z + 1) == this.floor(x, z);
      }
   }

   private void add(Random r, int x, int z, int kind) {
      this.sites
         .add(
            new LimboExterior.Site(
               x, z, kind, 11 + r.nextInt(7), kind == 1 ? 22 + r.nextInt(9) : 13 + r.nextInt(5), 34 + r.nextInt(29), r.nextInt(4), r.nextInt(10000)
            )
         );
   }

   private boolean linked(int a, int b) {
      return this.links.stream().anyMatch(e -> e.a == a && e.b == b || e.a == b && e.b == a);
   }

   private double distance(int a, int b) {
      LimboExterior.Site x = (LimboExterior.Site)this.sites.get(a);
      LimboExterior.Site y = (LimboExterior.Site)this.sites.get(b);
      return Math.hypot(x.x - y.x, x.z - y.z);
   }

   private static int index(int x, int z) {
      return x >= 244 && x <= 1280 && z >= -623 && z <= 337 ? (z - -623) * 1037 + x - 244 : -1;
   }

   private void paintLink(int id) {
      LimboExterior.Link e = (LimboExterior.Link)this.links.get(id);
      LimboExterior.Site a = (LimboExterior.Site)this.sites.get(e.a);
      LimboExterior.Site b = (LimboExterior.Site)this.sites.get(e.b);

      for (int x = Math.max(244, Math.min(a.x, b.x) - e.width); x <= Math.min(1280, Math.max(a.x, b.x) + e.width); x++) {
         for (int z = Math.max(-623, Math.min(a.z, b.z) - e.width); z <= Math.min(337, Math.max(a.z, b.z) + e.width); z++) {
            if (projection(x, z, a, b)[1] <= e.width) {
               this.roads[index(x, z)] = (short)id;
            }
         }
      }
   }

   private void paintSite(int id) {
      LimboExterior.Site s = (LimboExterior.Site)this.sites.get(id);
      int radius = Math.max(s.width, s.length) + 7;

      for (int x = s.x - radius; x <= s.x + radius; x++) {
         for (int z = s.z - radius; z <= s.z + radius; z++) {
            int idx = index(x, z);
            if (idx >= 0) {
               int[] p = local(s, x, z);
               if (Math.pow((double)p[0] / (s.width + 7), 2.0) + Math.pow((double)p[1] / (s.length + 7), 2.0) <= 1.0) {
                  this.owners[idx] = (short)id;
               }
            }
         }
      }
   }

   private static int[] local(LimboExterior.Site s, int x, int z) {
      int a = x - s.x;
      int b = z - s.z;

      return switch (s.rotation) {
         case 1 -> new int[]{b, -a};
         case 2 -> new int[]{-a, -b};
         case 3 -> new int[]{-b, a};
         default -> new int[]{a, b};
      };
   }

   private static double[] projection(int x, int z, LimboExterior.Site a, LimboExterior.Site b) {
      double dx = b.x - a.x;
      double dz = b.z - a.z;
      double len = Math.hypot(dx, dz);
      double t = Math.clamp(((x - a.x) * dx + (z - a.z) * dz) / (len * len), 0.0, 1.0);
      return new double[]{t * len, Math.hypot(x - a.x - t * dx, z - a.z - t * dz)};
   }

   public List<LimboExterior.Site> sites() {
      return List.copyOf(this.sites);
   }

   public List<LimboExterior.Link> links() {
      return List.copyOf(this.links);
   }

   public List<BlockPos> towerLoot() {
      return this.sites.stream().filter(s -> s.kind == 0).map(s -> new BlockPos(8192 + s.x, this.siteFloor(s) + 21, s.z)).toList();
   }

   public List<BlockPos> chestLoot() {
      LinkedHashSet<BlockPos> result = new LinkedHashSet();

      for (LimboExterior.Site site : this.sites) {
         int a = site.kind == 0 ? site.width - 5 : (site.kind == 1 ? site.width - 4 : (site.kind == 3 ? site.width - 7 : -6));
         int b = site.kind == 1 ? site.length - 4 : (site.kind == 4 ? -5 : 2);
         this.addChest(result, site, a, b);
         if (site.kind == 0 || site.kind == 1) {
            this.addChest(result, site, -a, b);
         }
      }

      for (LimboExterior.Link e : this.links) {
         if (e.salt % 2 == 0) {
            LimboExterior.Site a = (LimboExterior.Site)this.sites.get(e.a);
            LimboExterior.Site b = (LimboExterior.Site)this.sites.get(e.b);
            double len = this.distance(e.a, e.b);
            double dx = (b.x - a.x) / len;
            double dz = (b.z - a.z) / len;
            int x = (int)Math.round((a.x + b.x) / 2.0 - dz * (e.width - 2));
            int z = (int)Math.round((a.z + b.z) / 2.0 + dx * (e.width - 2));
            this.addChest(result, x, z);
         }
      }

      return List.copyOf(result);
   }

   private void addChest(Set<BlockPos> out, LimboExterior.Site s, int a, int b) {
      int dx = switch (s.rotation) {
         case 1 -> -b;
         case 2 -> -a;
         case 3 -> b;
         default -> a;
      };

      int dz = switch (s.rotation) {
         case 1 -> a;
         case 2 -> -b;
         case 3 -> -a;
         default -> b;
      };
      this.addChest(out, s.x + dx, s.z + dz);
   }

   private void addChest(Set<BlockPos> out, int x, int z) {
      int y = this.floor(x, z) + 1;
      if (this.state(x, y, z).isAir() && this.state(x, y + 1, z).isAir() && this.state(x, y - 1, z).isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
         out.add(new BlockPos(8192 + x, y, z));
      }
   }

   public BlockPos soulAnchor(UUID id) {
      List<BlockPos> towers = this.towerLoot();
      BlockPos p = (BlockPos)towers.get(Math.floorMod(id.hashCode(), towers.size()));
      return p.above();
   }

   public boolean deck(int x, int z) {
      if (x >= 244 && x <= 330 && Math.abs(z - -143) <= 68) {
         return true;
      }

      int i = index(x, z);
      return i >= 0 && (this.roads[i] >= 0 || this.owners[i] >= 0);
   }

   private static BlockState b(Block b) {
      return b.defaultBlockState();
   }

   private static BlockState stone(int x, int y, int z) {
      return b(y % 8 == 0 ? Blocks.POLISHED_DEEPSLATE : (Math.floorMod(x + z, 11) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS));
   }

   private static BlockState paving(int x, int z) {
      return b(Math.floorMod(x, 4) != 0 && Math.floorMod(z, 4) != 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CHISELED_POLISHED_BLACKSTONE);
   }

   private double noise(int x, int z) {
      long n = this.seed ^ x * -7046029254386353131L ^ z * -4417276706812531889L;
      n ^= n >>> 30;
      n *= -4658895280553007687L;
      n ^= n >>> 27;
      return (n & 65535L) / 65535.0;
   }

   public boolean ceiling(int x, int y, int z) {
      return y >= 139 + (int)(this.noise(Math.floorDiv(x, 14), Math.floorDiv(z, 14)) * 12.0) + Math.floorMod(x + z, 4);
   }

   public BlockState ceilingStone(int x, int y, int z) {
      return stone(x, y, z);
   }

   public BlockState state(int x, int y, int z) {
      return this.state(x, y, z, x + 8192);
   }

   public BlockState state(int x, int y, int z, int worldX) {
      int dz = z - -143;
      if (this.ceiling(x, y, z)) {
         return stone(x, y, z);
      }

      boolean deck = this.deck(x, z);
      int floor = this.floor(x, z);
      int relative = y - floor + 64;
      if (deck && y < floor) {
         return b(y == 0 ? Blocks.BEDROCK : (y % 9 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE));
      }

      if (deck && y == floor) {
         return this.puddle(x, z) ? LimboWater.BLOCK.defaultBlockState() : paving(x, z);
      }

      if (deck && y == floor + 1) {
         Direction up = this.uphill(x, z);
         if (up != null) {
            return (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
         }
      }

      if (x <= 330 && Math.abs(dz) <= 68) {
         BlockState entry = this.entrance(x, y, dz);
         if (entry != null) {
            return entry;
         }
      }

      int idx = index(x, z);
      if (idx < 0) {
         return this.ocean.state(worldX, y, z);
      }

      int owner = this.owners[idx];
      if (owner >= 0) {
         LimboExterior.Site s = (LimboExterior.Site)this.sites.get(owner);
         if (this.roads[idx] >= 0 && (relative >= 65 && relative <= 69 || s.kind == 2 || s.kind == 4)) {
            return b(Blocks.AIR);
         }

         int[] p = local(s, x, z);
         BlockState feature = this.building(s, p[0], y - this.levels[owner] + 24, p[1]);
         if (feature != null) {
            return feature;
         }
      }

      if (!deck) {
         return this.ocean.state(worldX, y, z);
      }

      boolean border = !this.deck(x - 1, z) || !this.deck(x + 1, z) || !this.deck(x, z - 1) || !this.deck(x, z + 1);
      if (border && relative == 65) {
         return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
      }

      if (border && relative >= 66 && relative <= 69 && Math.floorMod(x * 3 + z * 5, 11) <= 1) {
         return b(relative == 69 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_WALL);
      }

      if (border && relative == 70 && Math.floorMod(x * 3 + z * 5, 11) == 0) {
         return b(Blocks.SOUL_LANTERN);
      }

      int road = this.roads[idx];
      if (owner < 0 && road >= 0) {
         LimboExterior.Link e = (LimboExterior.Link)this.links.get(road);
         double[] p = projection(x, z, (LimboExterior.Site)this.sites.get(e.a), (LimboExterior.Site)this.sites.get(e.b));
         int along = (int)p[0];
         int cross = (int)Math.round(p[1]);
         int bay = Math.floorMod(along + e.salt, 32 + e.salt % 13);
         int top = 88 - cross * 2;
         if (bay < 3 && (relative == top || relative == top + 1 || cross >= e.width - 1 && relative > 64 && relative < top)) {
            return b(relative == top + 1 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
         }

         if (border && Math.floorMod(along + e.salt, 9) < 2 && relative >= 66 && relative <= 68) {
            return b(relative == 68 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_WALL);
         }
      }

      return b(Blocks.AIR);
   }

   private BlockState entrance(int x, int y, int dz) {
      int side = Math.abs(dz);
      int front = 278 + side / 14 * 2;
      if (x <= front + 3 && side <= 63) {
         boolean passage = side <= 9 && y >= 65 && y < 90 - side * 2;
         if (passage) {
            return b(Blocks.AIR);
         }

         if (y >= 65 && y <= 139) {
            boolean rib = side % 12 <= 2;
            return b(!rib && y % 14 >= 2 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE_BRICKS);
         }
      }

      int pillar = Math.max(Math.abs(x - 302), Math.abs(side - 41));
      if (pillar <= 4 && y > 64 && y <= 130) {
         return b(y % 10 < 2 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE);
      } else if (x == front + 4 && side <= 10 && y == 91 - side * 2) {
         return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
      } else if (x >= front + 4 && x <= 330 && side <= 55) {
         return null;
      } else {
         return y >= 65 ? b(Blocks.AIR) : null;
      }
   }

   private static BlockState tracery(int across, int f, int bottom, int top) {
      int c = Math.abs(across);
      if (c <= 3 && f >= bottom && f <= top - c * 2) {
         if (c == 3 || f == bottom || f >= top - c * 2 - 1) {
            return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else {
            return across != 0 && f != bottom + 5 ? b(Blocks.PURPLE_STAINED_GLASS) : b(Blocks.CHISELED_POLISHED_BLACKSTONE);
         }
      } else {
         return null;
      }
   }

   private BlockState building(LimboExterior.Site s, int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      int f = y - 64;
      if (f <= 0) {
         return null;
      }

      int w = s.width;
      int l = s.length;
      int h = s.height;
      if (s.kind == 0) {
         double edge = Math.max(ax, az) + Math.min(ax, az) * 0.414;
         int cross = Math.min(ax, az);
         if (edge > w + 5) {
            return null;
         }

         if (cross <= 1 && edge >= w - 1 && edge <= w + 3 && f <= h + 8 - Math.max(0, (int)edge - w) * 3) {
            return b(f % 10 < 2 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
         }

         if (edge > w) {
            return null;
         }

         boolean wall = edge >= w - 3;
         boolean door = cross <= 3 && f < 14 - cross * 2;
         if (wall && f < h && !door) {
            int story = Math.floorMod(f, 20);
            BlockState window = tracery(cross, story, 5, 18);
            return window != null
               ? window
               : b(
                  story < 2
                     ? Blocks.POLISHED_BLACKSTONE_BRICKS
                     : (
                        cross == 4
                           ? Blocks.POLISHED_DEEPSLATE
                           : (Math.floorMod(x + z + s.salt, 13) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS)
                     )
               );
         }

         if ((f == 20 || f == 40 || f == h) && edge < w - 3) {
            return paving(x, z);
         }

         if (f < h && edge >= w - 6 && edge < w - 3) {
            int step = (int)((Math.atan2(z, x) + Math.PI) / (Math.PI * 2) * 20.0);
            if (f == step + 1 || f == step + 21 || f == step + 41) {
               return paving(x, z);
            }
         }

         int roofHeight = (int)Math.ceil(w / 0.75);
         if (f >= h && f <= h + roofHeight) {
            double peak = w - (f - h) * 0.75;
            if (edge <= peak && edge >= peak - 2.2) {
               return b(cross <= 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES);
            }
         }

         return ax == 0 && az == 0 && f > h + roofHeight && f <= h + roofHeight + 4 ? b(Blocks.POLISHED_BLACKSTONE_WALL) : b(Blocks.AIR);
      } else if (s.kind == 1) {
         if (ax <= w + 6 && az <= l + 4) {
            int bay = Math.floorMod(z + l, 9);
            int across = bay - 4;
            int roof = 35 + Math.max(0, w - ax);
            if ((bay <= 1 || bay >= 8) && ax >= w - 5 && ax <= w + 5) {
               int flying = 38 - (ax - (w - 5)) * 2;
               if (ax >= w && f <= 29 - (ax - w) * 2 || f >= flying && f <= flying + 2) {
                  return b(f % 9 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
               }

               if (ax == w + 2 && f >= 30 && f <= 34) {
                  return b(Blocks.POLISHED_BLACKSTONE_WALL);
               }
            }

            int tx = ax - (w - 3);
            int tz = z + (l - 3);
            int towerEdge = Math.max(Math.abs(tx), Math.abs(tz));
            int towerH = 44 + s.salt % 12;
            if (towerEdge <= 3) {
               if (f <= towerH) {
                  if (towerEdge < 2) {
                     if (f % 18 == 0) {
                        return paving(x, z);
                     }

                     return b(Blocks.AIR);
                  }

                  boolean slit = (Math.abs(tx) == 0 || Math.abs(tz) == 0) && f % 18 >= 8 && f % 18 <= 14;
                  return b(
                     slit ? Blocks.PURPLE_STAINED_GLASS : (f % 12 < 2 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.DEEPSLATE_BRICKS)
                  );
               }

               int cap = 3 - (f - towerH) / 2;
               if (cap >= 0 && towerEdge <= cap) {
                  return b(Blocks.DEEPSLATE_TILES);
               }

               if (towerEdge == 0 && f <= towerH + 11) {
                  return b(Blocks.POLISHED_BLACKSTONE_WALL);
               }
            }

            if (ax <= w + 1 && az <= l + 1 && (f == roof || f == roof + 1)) {
               return b(ax > 1 && bay > 1 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }

            if (ax == 0 && az <= l && bay == 0 && f > roof + 1 && f <= roof + 5) {
               return b(Blocks.POLISHED_BLACKSTONE_WALL);
            }

            boolean wall = (ax >= w - 1 || az >= l - 1) && ax <= w + 1 && az <= l + 1 && f < roof;
            boolean door = az >= l - 1 && ax <= 5 && f < 20 - ax * 2 || ax >= w - 1 && az <= 3 && f < 15 - az * 2;
            if (wall && !door) {
               if (az >= l - 1) {
                  int rose = ax * ax + (f - 30) * (f - 30);
                  if (rose <= 25) {
                     if (rose < 16 && x != 0 && f != 30) {
                        return b(Blocks.PURPLE_STAINED_GLASS);
                     }

                     return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
                  }
               }

               if (ax >= w - 1) {
                  BlockState window = tracery(across, f, 8, 29);
                  if (window != null) {
                     return window;
                  }
               }

               return b(f != 6 && f != 20 && f != 32 ? (bay <= 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS) : Blocks.CHISELED_POLISHED_BLACKSTONE);
            } else if (ax >= w - 1 || az >= l - 1) {
               return null;
            } else if (f == 20 && (ax >= w - 6 || az >= l - 6)) {
               return paving(x, z);
            } else if (f == 21 && (ax == w - 6 || az == l - 6)) {
               return b(Blocks.POLISHED_BLACKSTONE_WALL);
            } else if (ax == w - 7 && bay <= 1 && f < 32) {
               return b(f != 7 && f != 20 && f != 31 ? Blocks.POLISHED_DEEPSLATE : Blocks.CHISELED_POLISHED_BLACKSTONE);
            } else if (bay <= 1 && f >= roof - 3 && f <= roof - 2) {
               return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
            } else {
               return az >= l - 6 && ax <= 4 && f <= 2 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : b(Blocks.AIR);
            }
         } else {
            return null;
         }
      } else if (s.kind == 2) {
         if (ax <= w + 3 && az <= l + 3) {
            boolean pier = ax >= w - 2 && ax <= w + 1 && az >= l - 2 && az <= l + 1;
            int broken = 10 + (int)(this.noise(Math.floorDiv(x, 4) + s.salt, Math.floorDiv(z, 4)) * 22.0);
            if (pier && f <= broken) {
               return b(f % 8 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }

            boolean wall = (ax >= w - 1 || az >= l - 1) && ax <= w && az <= l;
            int along = ax >= w - 1 ? z : x;
            int bay = Math.floorMod(along + 64, 9) - 4;
            if (wall && f < broken) {
               boolean opening = Math.abs(bay) <= 2 && f >= 5 && f < 19 - Math.abs(bay) * 3;
               if (!opening) {
                  return stone(x, y, z);
               }
            }

            return ax <= 3 && az <= 3 && f <= 2 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : b(Blocks.AIR);
         } else {
            return null;
         }
      } else if (s.kind != 3) {
         if (ax > 7 && az > 7) {
            double radius = Math.hypot(x, z);
            return radius >= w - 3 && radius <= w - 1 && Math.floorMod((int)Math.toDegrees(Math.atan2(z, x)) + 360, 45) < 8 && f <= 18
               ? b(f == 18 ? Blocks.SOUL_LANTERN : (f % 5 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE))
               : null;
         } else {
            return null;
         }
      } else if (ax <= w && az <= l) {
         boolean eastWest = ax >= w - 5;
         boolean northSouth = az >= l - 5;
         int along = eastWest ? z : x;
         int bay = Math.abs(Math.floorMod(along + 64, 9) - 4);
         if (eastWest || northSouth) {
            if (bay >= 3 && f <= 23 || f >= 23 - bay * 2 && f <= 25 - bay * 2) {
               return b(f % 7 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE);
            }

            if (f == 25 || f == 26) {
               return b(Blocks.DEEPSLATE_TILES);
            }

            if (ax >= w - 3 && az >= l - 3 && f > 26 && f <= 35 - Math.max(w - ax, l - az) * 2) {
               return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
         }

         if (ax <= 2 && az <= 2 && f <= 3) {
            return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
         } else {
            return ax == 0 && az == 0 && f == 4 ? b(Blocks.SOUL_LANTERN) : b(Blocks.AIR);
         }
      } else {
         return null;
      }
   }

   private record HeightNode(int index, int height) {
   }

   public record Link(int a, int b, int width, int salt) {
   }

   public record Site(int x, int z, int kind, int width, int length, int height, int rotation, int salt) {
   }
}
