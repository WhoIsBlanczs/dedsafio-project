package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.RespawnData;
import ar.hombrosafio.MountainPortal.Configuration;
import ar.hombrosafio.MountainShape.TreePosition;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class Sanctuary {
   public static final int RADIUS = 145;
   public static final int HEIGHT = 175;
   public static final int WIDTH = 291;
   private final Sanctuary.Data data;
   private final Consumer<String> announce;
   private final Runnable save;

   public Sanctuary(Sanctuary.Data data, Consumer<String> announce, Runnable save) {
      this.data = data;
      this.announce = announce;
      this.save = save;
      if (data.builders == null) {
         data.builders = new HashMap();
      }

      if (data.phase == null) {
         data.phase = "";
      }

      if (data.phase.equals("scan")) {
         data.phase = "build";
         data.cursor = 0;
      }
   }

   public boolean busy() {
      return !this.data.phase.isEmpty() || this.data.interiorBuilding;
   }

   public int radius() {
      return this.data.revision >= 8
         ? 199
         : (
            this.data.revision >= 7
               ? 145
               : (this.data.revision >= 6 ? 100 : (this.data.revision >= 5 ? 100 : (this.data.revision >= 4 ? 100 : (this.data.revision >= 3 ? 64 : 40))))
         );
   }

   public int width() {
      return this.radius() * 2 + 1;
   }

   public int progress() {
      if (!this.data.phase.isEmpty() && this.data.revision >= 8) {
         return this.data.phase.equals("biomes")
            ? 90 + this.data.cursor * 10 / ImportedMountain.get().biomeChunks(this.data)
            : this.data.cursor * 90 / ImportedMountain.get().total();
      } else {
         return this.data.interiorBuilding
            ? this.data.interiorCursor * 100 / 34398
            : (this.busy() ? this.data.cursor * 100 / (this.data.revision >= 8 ? ImportedMountain.get().total() : this.width() * this.width()) : -1);
      }
   }

   public BlockPos heart() {
      return new BlockPos(
         this.data.x,
         this.data.y
            + (
               this.data.revision >= 8
                  ? ImportedMountain.get().heartHeight - 1
                  : (
                     this.data.revision >= 7
                        ? MountainShape.height(0, 0)
                        : (
                           this.data.revision >= 6
                              ? MountainShapeV6.height(0, 0)
                              : (this.data.revision >= 5 ? 94 : (this.data.revision >= 4 ? 94 : (this.data.revision >= 3 ? 68 : 28)))
                        )
                  )
            )
            + 1,
         this.data.z
      );
   }

   public BlockPos arrival() {
      return this.heart().offset(0, 0, 9);
   }

   public BlockPos shop() {
      return this.heart().offset(0, 0, -15);
   }

   public boolean near(Level level, double x, double y, double z) {
      return this.data.ready
         && level.dimension().equals(Level.OVERWORLD)
         && Math.abs(y - this.heart().getY()) < 8.0
         && Math.hypot(x - this.data.x, z - this.data.z) <= 13.0;
   }

   public boolean nearShop(Level level, double x, double y, double z) {
      BlockPos pos = this.shop();
      return this.data.ready
         && this.data.revision >= 3
         && level.dimension().equals(Level.OVERWORLD)
         && Math.abs(y - pos.getY()) < 4.0
         && Math.hypot(x - pos.getX(), z - pos.getZ()) <= 6.0;
   }

   public boolean addInterior() {
      boolean started = MountainInterior.begin(this.data);
      if (started) {
         this.announce.accept("Construyendo el refugio y los portales sin rehacer la montaña.");
         this.save.run();
      }

      return started;
   }

   public boolean start(ServerLevel level, int x, int z) {
      return !this.data.ready && this.begin(level, x, z);
   }

   public boolean startNew(ServerLevel level, int x, int z) {
      return !this.busy() && (!this.data.ready || !(Math.hypot(x - this.data.x, z - this.data.z) < 145 + this.radius() + 10)) ? this.begin(level, x, z) : false;
   }

   public boolean importNew(ServerLevel level, int x, int z) {
      if (!this.busy() && (!this.data.ready || !(Math.hypot(x - this.data.x, z - this.data.z) < 199 + this.radius() + 10))) {
         ImportedMountain template = ImportedMountain.get();
         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
         if (y + template.height < P.getMaxY(level)
            && level.getWorldBorder().isWithinBounds(new BlockPos(x - 199, y, z - 199))
            && level.getWorldBorder().isWithinBounds(new BlockPos(x + 199, y, z + 199))) {
            Sanctuary.Data prior = null;
            if (this.data.ready) {
               prior = new Sanctuary.Data();
               copy(this.data, prior);
               prior.previous = null;
            }

            this.data.previous = prior;
            this.data.ready = false;
            this.data.revision = 8;
            this.data.x = x;
            this.data.y = y;
            this.data.z = z;
            this.data.cursor = 0;
            this.data.phase = "build";
            this.data.interiorVersion = 0;
            this.data.interiorBuilding = false;
            this.data.interiorCursor = 0;
            this.data.portals = null;
            this.announce
               .accept("Importando la montaña del mapa (346 × 281 bloques). Se reemplaza el terreno de esta zona; el santuario anterior se conserva.");
            this.save.run();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean begin(ServerLevel level, int x, int z) {
      if (this.busy()) {
         return false;
      }

      int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
      if (y + 175 + 18 < P.getMaxY(level)
         && level.getWorldBorder().isWithinBounds(new BlockPos(x - 145, y, z - 145))
         && level.getWorldBorder().isWithinBounds(new BlockPos(x + 145, y, z + 145))) {
         Sanctuary.Data prior = null;
         if (this.data.ready) {
            prior = new Sanctuary.Data();
            copy(this.data, prior);
            prior.previous = null;
         }

         this.data.previous = prior;
         this.data.ready = false;
         this.data.revision = 7;
         this.data.x = x;
         this.data.y = y;
         this.data.z = z;
         this.data.cursor = 0;
         this.data.phase = "build";
         this.data.interiorVersion = 0;
         this.data.interiorBuilding = false;
         this.data.interiorCursor = 0;
         this.data.portals = null;
         this.announce
            .accept("Construyendo la montaña en un área de 291 × 291 bloques: se reemplaza el terreno existente. Espectador temporal dentro del área.");
         this.save.run();
         return true;
      } else {
         return false;
      }
   }

   private static void copy(Sanctuary.Data from, Sanctuary.Data to) {
      to.ready = from.ready;
      to.phase = from.phase;
      to.x = from.x;
      to.y = from.y;
      to.z = from.z;
      to.cursor = from.cursor;
      to.charges = from.charges;
      to.revision = from.revision;
      to.interiorVersion = from.interiorVersion;
      to.interiorCursor = from.interiorCursor;
      to.interiorHeight = from.interiorHeight;
      to.interiorBuildVersion = from.interiorBuildVersion;
      to.interiorBuilding = from.interiorBuilding;
      to.builders = new HashMap(from.builders);
      to.previous = from.previous;
      to.portals = from.portals == null ? null : from.portals.copy();
   }

   public static int surface(int x, int z) {
      return MountainShape.height(x, z);
   }

   private static int surface(int x, int z, int revision) {
      return revision >= 7
         ? MountainShape.height(x, z)
         : (
            revision >= 6
               ? MountainShapeV6.height(x, z)
               : (
                  revision >= 5
                     ? MountainShapeV5.height(x, z)
                     : (revision >= 4 ? MountainShapeV4.height(x, z) : (revision >= 3 ? MountainShapeV3.height(x, z) : legacySurface(x, z)))
               )
         );
   }

   private static boolean trail(int x, int z, int revision) {
      return revision >= 7
         ? MountainShape.trail(x, z)
         : (
            revision >= 6
               ? MountainShapeV6.trail(x, z)
               : (revision >= 5 ? MountainShapeV5.trail(x, z) : (revision >= 4 ? MountainShapeV4.trail(x, z) : MountainShapeV3.trail(x, z)))
         );
   }

   static int legacySurface(int x, int z) {
      double r = Math.hypot(x, z);
      if (r <= 12.0) {
         return 28;
      }

      double slope = Math.max(0.0, 1.0 - (r - 12.0) / 28.0);
      int h = (int)Math.round(28.0 * Math.pow(slope, 1.15)) + (int)Math.round(Math.sin(x * 0.55 + z * 0.29) * Math.sin(z * 0.47) * 2.0 * slope);
      if (Math.abs(x) <= 2 && z > 10) {
         h = Math.max(0, 28 - (z - 12));
      }

      return Math.max(0, h);
   }

   public void tick(MinecraftServer server) {
      ServerLevel level = server.overworld();
      if (this.data.ready) {
         this.restoreBuilders(server);
         if (server.getTickCount() % 20 == 0) {
            MountainInterior.removeCasinoMerchants(level, this.data);
         }

         if (this.data.interiorBuilding) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (p.level() == level
                  && !p.isSpectator()
                  && p.getY() < this.data.y + this.data.interiorHeight + 20
                  && MountainInterior.column(p.blockPosition().getX() - this.data.x, p.blockPosition().getZ() - this.data.z)) {
                  BlockPos safe = this.arrival();
                  P.teleportTo(p, level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
               }
            }

            if (MountainInterior.tick(level, this.data)) {
               this.announce.accept("Refugio terminado: casino, safe y portal de ida y vuelta.");
               this.save.run();
            }
         }

         MountainPortal.tick(server, this.data);
      } else if (this.busy()) {
         int radius = this.radius();
         int width = this.width();
         if (this.data.phase.equals("build") || this.data.phase.equals("biomes")) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (p.level() == level
                  && !(Math.abs(p.getX() - this.data.x) > radius + 3)
                  && !(Math.abs(p.getZ() - this.data.z) > radius + 3)
                  && !p.isSpectator()) {
                  this.data.builders.putIfAbsent(p.getUUID().toString(), p.gameMode.getGameModeForPlayer().getName());
                  p.setGameMode(GameType.SPECTATOR);
               }
            }
         }

         if (this.data.revision >= 8) {
            ImportedMountain template = ImportedMountain.get();
            long end = System.nanoTime() + 6000000L;
            if (this.data.phase.equals("build")) {
               for (int n = 0; n < 64 && this.data.cursor < template.total() && (n <= 0 || System.nanoTime() <= end); this.data.cursor++) {
                  template.placeColumn(level, this.data, this.data.cursor);
                  n++;
               }

               if (this.data.cursor >= template.total()) {
                  this.data.phase = "biomes";
                  this.data.cursor = 0;
                  this.save.run();
               }
            } else {
               for (int n = 0; n < 8 && this.data.cursor < template.biomeChunks(this.data) && (n <= 0 || System.nanoTime() <= end); this.data.cursor++) {
                  template.placeBiomes(level, this.data, this.data.cursor);
                  n++;
               }

               if (this.data.cursor >= template.biomeChunks(this.data)) {
                  template.decorate(level, this.data);
                  this.data.ready = true;
                  this.data.phase = "";
                  this.data.cursor = 0;
                  this.data.previous = null;
                  P.setRespawnData(server, RespawnData.of(Level.OVERWORLD, this.arrival(), 180.0F, 0.0F));
                  this.restoreBuilders(server);
                  this.announce.accept("Montaña importada. /micosafio spawn · La viga de acero está disponible en creativo.");
                  this.save.run();
               }
            }
         } else {
            long deadline = System.nanoTime() + 6000000L;

            for (int n = 0; n < 64 && this.data.cursor < width * width && (n <= 0 || System.nanoTime() <= deadline); this.data.cursor++) {
               int dx = this.data.cursor % width - radius;
               int dz = this.data.cursor / width - radius;
               if (dx * dx + dz * dz <= radius * radius) {
                  int h = surface(dx, dz, this.data.revision);
                  int top = this.data.y + h;
                  int low = Math.max(P.getMinY(level), Math.min(this.data.y - 8, level.getHeight(Types.OCEAN_FLOOR, this.data.x + dx, this.data.z + dz) - 1));
                  int high = Math.min(P.getMaxY(level) - 1, Math.max(top + 16, level.getHeight(Types.MOTION_BLOCKING, this.data.x + dx, this.data.z + dz) + 2));

                  for (int y = low; y <= high; y++) {
                     BlockPos pos = new BlockPos(this.data.x + dx, y, this.data.z + dz);
                     if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
                        int noise = Math.floorMod(dx * 31 + dz * 17 + y * 13, 19);
                        boolean plaza = Math.hypot(dx, dz) <= 10.0;
                        Block block;
                        if (y > top) {
                           block = Blocks.AIR;
                        } else if (y == top && plaza) {
                           block = noise < 3 ? Blocks.MOSSY_STONE_BRICKS : (noise < 6 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                        } else if (y == top && this.data.revision >= 3 && trail(dx, dz, this.data.revision)) {
                           block = noise < 7 ? Blocks.COARSE_DIRT : (noise < 10 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK);
                        } else if (y != top
                           || (
                              this.data.revision >= 7
                                 ? !MountainShape.rock(dx, dz)
                                 : (this.data.revision >= 6 ? !MountainShapeV6.rock(dx, dz) : this.data.revision < 5 || !MountainShapeV5.rock(dx, dz))
                           )) {
                           if (y == top) {
                              block = Blocks.GRASS_BLOCK;
                           } else if (y >= top - 2 && !plaza) {
                              block = Blocks.DIRT;
                           } else {
                              block = noise < 3 ? Blocks.TUFF : (noise < 7 ? Blocks.BASALT : Blocks.DEEPSLATE);
                           }
                        } else {
                           block = noise < 4 ? Blocks.TUFF : (noise < 9 ? Blocks.BASALT : Blocks.DEEPSLATE);
                        }

                        level.setBlock(pos, block.defaultBlockState(), 2);
                     }
                  }
               }

               n++;
            }

            if (this.data.cursor >= width * width) {
               this.decorate(level);
               this.data.phase = "";
               this.data.ready = true;
               this.data.cursor = 0;
               this.data.previous = null;
               if (this.data.revision >= 7) {
                  MountainInterior.begin(this.data);
               }

               P.setRespawnData(server, RespawnData.of(Level.OVERWORLD, this.arrival(), 180.0F, 0.0F));
               this.restoreBuilders(server);
               this.announce.accept("Santuario terminado. /micosafio spawn · /micosafio admin probar_ritual");
               this.save.run();
            }
         }
      }
   }

   private void restoreBuilders(MinecraftServer server) {
      if (this.data.ready && !this.data.builders.isEmpty()) {
         boolean changed = false;

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String mode = (String)this.data.builders.remove(p.getUUID().toString());
            if (mode != null) {
               BlockPos pos = this.arrival();
               P.teleportTo(p, server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
               p.setGameMode(GameType.byName(mode));
               changed = true;
            }
         }

         if (changed) {
            this.save.run();
         }
      }
   }

   private void decorate(ServerLevel level) {
      BlockPos c = this.heart();

      for (int x = -5; x <= 5; x++) {
         for (int z = -5; z <= 5; z++) {
            int r = x * x + z * z;
            if (r <= 25) {
               put(level, c.offset(x, 0, z), r >= 18 ? Blocks.COBBLED_DEEPSLATE : (r < 8 ? Blocks.MAGMA_BLOCK : Blocks.COAL_BLOCK));
            }

            if (r == 0 || r == 4) {
               level.setBlock(
                  c.offset(x, 1, z),
                  (BlockState)((BlockState)Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true))
                     .setValue(BlockStateProperties.SIGNAL_FIRE, true),
                  2
               );
            }
         }
      }

      BonfireModel.place(level, c);

      for (int x = -2; x <= 2; x++) {
         for (int z = 7; z <= 11; z++) {
            if (x * x + (z - 9) * (z - 9) <= 5) {
               put(level, c.offset(x, -1, z), x != 0 && z != 9 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CHISELED_STONE_BRICKS);
            }
         }
      }

      for (int i = 0; i < 8; i++) {
         double a = i * Math.PI / 4.0;
         int x = (int)Math.round(Math.cos(a) * 11.0);
         int z = (int)Math.round(Math.sin(a) * 11.0);
         put(level, c.offset(x, 0, z), Blocks.COBBLESTONE_WALL);
         put(level, c.offset(x, 1, z), Blocks.SPRUCE_FENCE);
         put(level, c.offset(x, 2, z), Blocks.LANTERN);
      }

      if (this.data.revision >= 3) {
         this.buildShop(level);

         for (int side : new int[]{-1, 1}) {
            for (int z = -2; z <= 2; z++) {
               put(level, c.offset(side * 12, 0, z), Blocks.SPRUCE_SLAB);
            }

            for (int z : new int[]{-3, 3}) {
               put(level, c.offset(side * 12, 0, z), Blocks.STRIPPED_SPRUCE_LOG);
            }

            this.tent(level, c.offset(side * 15, 0, 6), side < 0);
            put(level, c.offset(side * 13, 0, -8), Blocks.BARREL);
            put(level, c.offset(side * 14, 0, -8), Blocks.HAY_BLOCK);
            put(level, c.offset(side * 14, 1, -8), Blocks.HAY_BLOCK);
            put(level, c.offset(side * 13, 1, -8), Blocks.FLOWER_POT);
         }

         if (this.data.revision >= 7) {
            int i = 0;

            for (TreePosition tree : MountainShape.trees()) {
               int x = tree.x();
               int z = tree.z();
               BlockPos foot = new BlockPos(this.data.x + x, this.data.y + surface(x, z, this.data.revision) + 1, this.data.z + z);
               this.ancientTree(level, foot, i++);
            }
         } else if (this.data.revision >= 6) {
            int i = 0;

            for (ar.hombrosafio.MountainShapeV6.TreePosition tree : MountainShapeV6.trees()) {
               int x = tree.x();
               int z = tree.z();
               BlockPos foot = new BlockPos(this.data.x + x, this.data.y + surface(x, z, this.data.revision) + 1, this.data.z + z);
               this.ancientTree(level, foot, i++);
            }
         } else if (this.data.revision >= 5) {
            for (int i = 0; i < 26; i++) {
               double a = i * 2 * Math.PI / 26.0;
               int r = 45 + Math.floorMod(i * 7, 5);
               int x = (int)Math.round(Math.cos(a) * r);
               int z = (int)Math.round(Math.sin(a) * r);
               if (x >= -39 || Math.abs(z) >= 17) {
                  this.ancientTree(level, c.offset(x, 0, z), i);
               }
            }
         } else if (this.data.revision >= 4) {
            for (int i = 0; i < 28; i++) {
               double a = i * 2 * Math.PI / 28.0;
               int r = 33 + Math.floorMod(i * 7, 4);
               int x = (int)Math.round(Math.cos(a) * r);
               int z = (int)Math.round(Math.sin(a) * r);
               if (x >= -30 || Math.abs(z) >= 10) {
                  this.tree(level, c.offset(x, 0, z));
               }
            }
         } else {
            int[][] trees = new int[][]{{-18, -9}, {18, -9}, {-14, -16}, {14, -16}, {-19, 1}, {19, 1}, {-9, 18}, {10, 18}, {-16, 14}, {17, 13}};

            for (int[] p : trees) {
               this.tree(level, c.offset(p[0], 0, p[1]));
            }
         }

         for (int i = 0; i < 18; i++) {
            double a = i * 2.39996;
            int x = (int)Math.round(Math.cos(a) * 17.0);
            int z = (int)Math.round(Math.sin(a) * 17.0);
            if (z >= -10 && Math.abs(x) >= 4) {
               putIfAir(level, c.offset(x, 0, z), i % 2 == 0 ? Blocks.FERN : Blocks.POPPY);
            }
         }

         int trailLanterns = this.data.revision >= 7 ? 32 : 24;

         for (int i = 1; i < trailLanterns; i++) {
            double t = (double)i / trailLanterns;
            double a = (Math.PI / 2) + t * Math.PI * 4.5;
            double r = (
                  this.data.revision >= 7
                     ? 142.0 - 60.0 * t
                     : (
                        this.data.revision >= 6
                           ? 98.0 - 46.0 * t
                           : (this.data.revision >= 5 ? 98.0 - 46.0 * t : (this.data.revision >= 4 ? 96.0 - 59.0 * t : 61.0 - 39.0 * t))
                     )
               )
               + 2.7;
            int x = (int)Math.round(Math.cos(a) * r);
            int z = (int)Math.round(Math.sin(a) * r);
            BlockPos post = new BlockPos(this.data.x + x, this.data.y + surface(x, z, this.data.revision) + 1, this.data.z + z);
            put(level, post, Blocks.SPRUCE_FENCE);
            put(level, post.above(), Blocks.LANTERN);
         }
      }
   }

   private void buildShop(ServerLevel level) {
      BlockPos c = this.shop();

      for (int x = -4; x <= 4; x++) {
         for (int z = -3; z <= 2; z++) {
            put(level, c.offset(x, -1, z), Blocks.SPRUCE_PLANKS);
            if (z == -3 || Math.abs(x) == 4) {
               put(level, c.offset(x, 0, z), Blocks.SPRUCE_PLANKS);
            }

            put(level, c.offset(x, 4 + (Math.abs(x) < 2 ? 1 : 0), z), Math.floorMod(x, 2) == 0 ? (Block)ar.hombrosafio.compat.P.WOOL.purple() : (Block)ar.hombrosafio.compat.P.WOOL.yellow());
         }
      }

      for (int x : new int[]{-4, 4}) {
         for (int z : new int[]{-3, 2}) {
            for (int y = 0; y < 4; y++) {
               put(level, c.offset(x, y, z), Blocks.SPRUCE_FENCE);
            }
         }
      }

      for (int x = -3; x <= 3; x++) {
         put(level, c.offset(x, 0, 2), Blocks.SPRUCE_PLANKS);
      }

      put(level, c.offset(-2, 1, 2), Blocks.LANTERN);
      put(level, c.offset(2, 1, 2), Blocks.FLOWER_POT);
      put(level, c.offset(-2, 0, -2), Blocks.BARREL);
      put(level, c.offset(2, 0, -2), Blocks.BARREL);
      put(level, c.offset(0, 0, -2), Blocks.CRAFTING_TABLE);
      BonfireModel.shopLabel(level, c.offset(0, 0, 2));
   }

   private void tent(ServerLevel level, BlockPos c, boolean blue) {
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            int y = 3 - Math.abs(x);
            put(level, c.offset(x, y, z), blue ? (Block)ar.hombrosafio.compat.P.WOOL.cyan() : (Block)ar.hombrosafio.compat.P.WOOL.orange());
            if (z == -2) {
               for (int j = 0; j < y; j++) {
                  put(level, c.offset(x, j, z), (Block)ar.hombrosafio.compat.P.WOOL.brown());
               }
            }
         }
      }

      put(level, c.offset(0, 0, -1), Blocks.BARREL);
      put(level, c.offset(0, 2, 1), Blocks.LANTERN);
   }

   private void tree(ServerLevel level, BlockPos c) {
      for (int y = 3; y <= 6; y++) {
         for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
               if (x * x + z * z + (y - 4) * (y - 4) <= 9) {
                  level.setBlock(c.offset(x, y, z), (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
               }
            }
         }
      }

      for (int y = 0; y <= 4; y++) {
         put(level, c.offset(0, y, 0), Blocks.OAK_LOG);
      }

      for (int x = -2; x <= 2; x++) {
         if (x != 0) {
            putIfAir(level, c.offset(x, 0, 0), Blocks.MOSS_CARPET);
         }
      }
   }

   private void ancientTree(ServerLevel level, BlockPos c, int variant) {
      int crown = 12 + Math.floorMod(variant * 5, 6);

      for (int y = 0; y <= crown; y++) {
         int thickness = y < crown - 3 ? 2 : 1;

         for (int x = 0; x < thickness; x++) {
            for (int z = 0; z < thickness; z++) {
               put(level, c.offset(x, y, z), Blocks.DARK_OAK_LOG);
            }
         }
      }

      for (int direction = 0; direction < 4; direction++) {
         double a = direction * Math.PI / 2.0 + variant * 0.07;
         int x = (int)Math.round(Math.cos(a) * 2.0);
         int z = (int)Math.round(Math.sin(a) * 2.0);
         put(level, c.offset(x, 0, z), Blocks.DARK_OAK_LOG);
         put(level, c.offset(x / 2, 1, z / 2), Blocks.DARK_OAK_LOG);
      }

      for (int b = 0; b < 6; b++) {
         double angle = b * Math.PI / 3.0 + variant * 0.37;
         double vx = Math.cos(angle);
         double vz = Math.sin(angle);
         int length = 4 + Math.floorMod(variant + b, 3);
         int base = 6 + b % 3 * 2;
         Axis axis = Math.abs(vx) > Math.abs(vz) ? Axis.X : Axis.Z;

         for (int j = 1; j <= length; j++) {
            BlockPos limb = c.offset((int)Math.round(vx * j), base + j / 2, (int)Math.round(vz * j));
            level.setBlock(limb, (BlockState)Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, axis), 2);
         }

         BlockPos tip = c.offset((int)Math.round(vx * length), base + length / 2, (int)Math.round(vz * length));
         this.leafCrown(level, tip, 3 + b % 2, 2, variant * 31 + b);
      }

      this.leafCrown(level, c.offset(0, crown + 1, 0), 4, 3, variant * 31 + 17);
   }

   private void leafCrown(ServerLevel level, BlockPos center, int radius, int height, int seed) {
      for (int x = -radius; x <= radius; x++) {
         for (int y = -height; y <= height; y++) {
            for (int z = -radius; z <= radius; z++) {
               double volume = (double)(x * x + z * z) / (radius * radius) + (double)(y * y) / (height * height);
               int grain = Math.floorMod(x * 37 + y * 19 + z * 53 + seed * 71, 17);
               if (!(volume > 1.1) && grain != 0 && (grain != 4 || !(volume > 0.65))) {
                  BlockPos pos = center.offset(x, y, z);
                  if (level.getBlockState(pos).isAir()) {
                     Block leaves = grain % 5 == 0 ? Blocks.OAK_LEAVES : Blocks.DARK_OAK_LEAVES;
                     level.setBlock(pos, (BlockState)leaves.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
                  }
               }
            }
         }
      }
   }

   private static void put(ServerLevel level, BlockPos pos, Block block) {
      level.setBlock(pos, block.defaultBlockState(), 2);
   }

   private static void putIfAir(ServerLevel level, BlockPos pos, Block block) {
      if (level.getBlockState(pos).isAir()) {
         put(level, pos, block);
      }
   }

   public static final class Data {
      public boolean ready;
      public String phase = "";
      public int x;
      public int y;
      public int z;
      public int cursor;
      public int charges;
      public int revision;
      public int interiorVersion;
      public int interiorCursor;
      public int interiorHeight;
      public int interiorBuildVersion;
      public boolean interiorBuilding;
      public Configuration portals;
      public Map<String, String> builders = new HashMap();
      public Sanctuary.Data previous;
   }
}
