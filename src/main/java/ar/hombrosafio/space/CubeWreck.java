package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.Util;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CubeWreck {
   public static final String NAME = "Cubo Phora caído";
   public static final int RIN = 72;
   public static final int DEPTH = 14;
   public static final int RIM_H = 5;
   public static final int REACH = 130;
   public static final int SINK = 8;
   public static final int BOUND = 75;
   static final int COLUMNS_PER_TICK = 300;
   static final int OPS_PER_TICK = 16000;
   private static final TicketType TICKET = (TicketType)Registry.register(BuiltInRegistries.TICKET_TYPE, Spaceflight.id("cube_wreck"), new TicketType(0L, 14));
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static CubeWreck.Job job;
   private static CubeWreck.Undo undo;

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (job != null && job.level.getServer() == s) {
            step(job, 300, 16000);
         }

         if (undo != null && undo.level.getServer() == s) {
            undoStep(undo, 16000);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         if (job != null && job.level.getServer() == s) {
            while (job != null) {
               step(job, Integer.MAX_VALUE, Integer.MAX_VALUE);
            }
         }

         if (undo != null && undo.level.getServer() == s) {
            while (undo != null) {
               undoStep(undo, Integer.MAX_VALUE);
            }
         }

         job = null;
         undo = null;
      });
   }

   public static LiteralArgumentBuilder<CommandSourceStack> command() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("caido")
               .executes(c -> say((CommandSourceStack)c.getSource(), drop((CommandSourceStack)c.getSource(), null))))
            .then(Commands.literal("deshacer").executes(c -> say((CommandSourceStack)c.getSource(), undo((CommandSourceStack)c.getSource())))))
         .then(Commands.argument("lugar", ColumnPosArgument.columnPos()).executes(c -> {
            ColumnPos p = ColumnPosArgument.getColumnPos(c, "lugar");
            return say((CommandSourceStack)c.getSource(), drop((CommandSourceStack)c.getSource(), new int[]{p.x(), p.z()}));
         }));
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), true);
      return 1;
   }

   private static boolean busy() {
      return job != null || undo != null;
   }

   public static String drop(CommandSourceStack source, int[] at) {
      ServerLevel level = source.getServer().overworld();
      if (busy()) {
         return "Ya hay un Cubo Phora caído cayendo o deshaciéndose: esperá a que termine.";
      }

      int x;
      int z;
      if (at == null) {
         Entity e = source.getEntity();
         if (e == null) {
            return "Desde la consola indicá dónde: /cubo caido <x> <z>.";
         }

         if (e.level() != level) {
            return "El Cubo Phora caído va en el overworld: andá ahí o indicá dónde con /cubo caido <x> <z>.";
         }

         Vec3 look = e.getLookAngle();
         Vec3 flat = new Vec3(look.x, 0.0, look.z);
         flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
         Vec3 c = e.position().add(flat.scale(107.6F));
         x = (int)Math.floor(c.x);
         z = (int)Math.floor(c.z);
      } else {
         x = at[0];
         z = at[1];
      }

      if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) {
         return "Ese lugar está fuera del borde del mundo.";
      }

      for (ServerPlayer p : level.players()) {
         if (Math.hypot(p.getX() - x, p.getZ() - z) < 97.6F) {
            return "Hay alguien donde caería (" + p.getName().getString() + "): correlo o elegí otro lugar.";
         }
      }

      level.getChunk(x >> 4, z >> 4);
      int ground = ground(level, x, z);
      job = new CubeWreck.Job(level, x, z, ground, level.getRandom().nextLong(), source);
      P.addTicketWithRadius(level.getChunkSource(), TICKET, job.chunk(), 10);
      return "Un Cubo Phora caído se está estrellando en " + x + " " + ground + " " + z + ". Tarda unos segundos; avisa cuando termina.";
   }

   public static CubeWreck.Result dropNow(ServerLevel level, int x, int z, long seed) {
      if (busy()) {
         throw new IllegalStateException("busy");
      }

      level.getChunk(x >> 4, z >> 4);
      job = new CubeWreck.Job(level, x, z, ground(level, x, z), seed, null);
      P.addTicketWithRadius(level.getChunkSource(), TICKET, job.chunk(), 10);
      CubeWreck.Job current = job;

      while (job != null) {
         step(job, Integer.MAX_VALUE, Integer.MAX_VALUE);
      }

      return current.result;
   }

   public static String undo(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      ServerLevel level = server.overworld();
      if (busy()) {
         return "Ya hay un Cubo Phora caído cayendo o deshaciéndose: esperá a que termine.";
      }

      Path file = latest(server);
      if (file == null) {
         return "No hay ningún Cubo Phora caído para deshacer.";
      }

      try {
         undo = read(level, file);
      } catch (Exception e) {
         return "No se pudo leer la copia del terreno: " + e.getMessage();
      }

      P.addTicketWithRadius(level.getChunkSource(), TICKET, undo.chunk, 10);
      return "Deshaciendo el Cubo Phora caído de " + undo.chunk.getMiddleBlockX() + " " + undo.chunk.getMiddleBlockZ() + ": vuelve el terreno de antes.";
   }

   public static boolean undoNow(MinecraftServer server) {
      Path file = latest(server);
      if (file != null && !busy()) {
         try {
            undo = read(server.overworld(), file);
         } catch (Exception e) {
            throw new IllegalStateException(e);
         }

         while (undo != null) {
            undoStep(undo, Integer.MAX_VALUE);
         }

         return true;
      } else {
         return false;
      }
   }

   private static void step(CubeWreck.Job j, int columns, int ops) {
      try {
         switch (j.phase) {
            case CRATER:
               int side = 261;
               int total = side * side;
               int done = 0;

               while (j.index < total && done < columns) {
                  int dx = j.index % side - 130;
                  int dz = j.index / side - 130;
                  j.index++;
                  if (dx * dx + dz * dz <= 16900) {
                     column(j, dx, dz);
                     done++;
                  }
               }

               if (j.index >= total) {
                  j.phase = CubeWreck.Phase.CUBE;
                  j.index = 0;
               }
               break;
            case CUBE:
               if (!j.plan.isDone() && ops != Integer.MAX_VALUE) {
                  return;
               }

               CubeWreck.Plan plan = (CubeWreck.Plan)j.plan.join();
               MutableBlockPos p = new MutableBlockPos();

               for (int n = 0; j.index < plan.pos.length && n++ < ops; j.index++) {
                  p.set(BlockPos.getX(plan.pos[j.index]), BlockPos.getY(plan.pos[j.index]), BlockPos.getZ(plan.pos[j.index]));
                  set(j, p, plan.palette[plan.state[j.index]]);
               }

               if (j.index >= plan.pos.length) {
                  j.phase = CubeWreck.Phase.DECOR;
                  j.index = 0;
               }
               break;
            case DECOR:
               CubeWreck.Plan plan = (CubeWreck.Plan)j.plan.join();
               decor(j, plan);
               save(j);
               j.result = new CubeWreck.Result(j.center(), j.ground, plan.chests, j.before.size());
               P.removeTicketWithRadius(j.level.getChunkSource(), TICKET, j.chunk(), 10);
               job = null;
               BlockPos c = j.center();

               for (ServerPlayer player : j.level.players()) {
                  if (player.distanceToSqr(c.getX(), c.getY(), c.getZ()) < 90000.0) {
                     j.level.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.MASTER, 2.0F, 0.5F);
                  }
               }

               if (j.source != null) {
                  j.source
                     .sendSuccess(
                        () -> Component.literal(
                           "El Cubo Phora caído quedó en "
                              + c.getX()
                              + " "
                              + j.ground
                              + " "
                              + c.getZ()
                              + ". Para sacarlo y devolver el terreno: /cubo caido deshacer."
                        ),
                        true
                     );
               }
         }
      } catch (RuntimeException e) {
         P.removeTicketWithRadius(j.level.getChunkSource(), TICKET, j.chunk(), 10);
         job = null;

         try {
            save(j);
         } catch (RuntimeException var8) {
         }

         if (j.source != null) {
            j.source
               .sendFailure(
                  Component.literal(
                     "El Cubo Phora caído se detuvo: " + e.getMessage() + ". Lo que alcanzó a cambiar se puede deshacer con /cubo caido deshacer."
                  )
               );
         }

         throw e;
      }
   }

   static int ground(ServerLevel level, int x, int z) {
      MutableBlockPos p = new MutableBlockPos(x, level.getHeight(Types.WORLD_SURFACE, x, z) - 1, z);

      while (p.getY() > P.getMinY(level)) {
         BlockState s = level.getBlockState(p);
         if (!s.isAir()
            && !s.is(BlockTags.LOGS)
            && !s.is(BlockTags.LEAVES)
            && !s.canBeReplaced()
            && s.getFluidState().isEmpty()
            && !s.is(Blocks.BAMBOO)
            && !s.is(Blocks.CACTUS)
            && !s.is(BlockTags.FLOWERS)) {
            break;
         }

         p.move(0, -1, 0);
      }

      return p.getY();
   }

   private static double smooth(double t) {
      t = Math.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static void column(CubeWreck.Job j, int dx, int dz) {
      ServerLevel l = j.level;
      int x = j.x + dx;
      int z = j.z + dz;
      l.getChunk(x >> 4, z >> 4);
      double dist = Math.sqrt(dx * dx + dz * dz);
      double rin = 72.0 * (1.0 + j.wobble(Math.atan2(dz, dx)));
      double r = dist / rin;
      int ground = ground(l, x, z);
      int top = l.getHeight(Types.WORLD_SURFACE, x, z) - 1;
      long h = mix(j.seed, x, 0, z);
      MutableBlockPos p = new MutableBlockPos();
      if (r >= 1.3) {
         scorch(j, x, z, ground, dist, rin, h);
      } else {
         double raise = 5.0 * Math.exp(-Math.pow((r - 1.0) / 0.16, 2.0));
         double bowl = r < 1.0 ? j.ground - 14.0 * (1.0 - r * r) : j.ground;
         double t = r < 0.8
            ? bowl + raise
            : (r < 1.0 ? (1.0 - smooth((r - 0.8) / 0.2)) * (bowl + raise) + smooth((r - 0.8) / 0.2) * (ground + raise) : ground + raise);
         int target = Math.max(P.getMinY(l) + 4, (int)Math.round(t) + (r < 1.1 && (h & 7L) == 0L ? ((h >> 3 & 1L) == 0L ? 1 : -1) : 0));

         for (int y = Math.min(target, ground) + 1; y <= Math.max(top, ground); y++) {
            if (y > target) {
               set(j, p.set(x, y, z), AIR);
            }
         }

         for (int y = ground + 1; y <= target - 3; y++) {
            set(j, p.set(x, y, z), fill(mix(j.seed, x, y, z)));
         }

         for (int k = 0; k < 3; k++) {
            int y = target - k;
            set(j, p.set(x, y, z), surface(r, dist, k, mix(j.seed, x, y, z)));
         }
      }
   }

   private static void scorch(CubeWreck.Job j, int x, int z, int ground, double dist, double rin, long h) {
      double near = 1.0 - (dist - 1.3 * rin) / (130.0 - 1.3 * rin);
      if (!(near <= 0.0)) {
         double chance = 0.85 * Math.pow(near, 1.3);
         if (!((h & 1023L) / 1024.0 >= chance)) {
            ServerLevel l = j.level;
            MutableBlockPos p = new MutableBlockPos(x, ground, z);
            BlockState s = l.getBlockState(p);
            if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.GRAVEL)) {
               int roll = (int)((h >>> 10) % 100L);
               set(
                  j,
                  p,
                  roll < 55
                     ? Blocks.COARSE_DIRT.defaultBlockState()
                     : (roll < 85 ? Blocks.GRAVEL.defaultBlockState() : (roll < 95 ? Blocks.TUFF.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState()))
               );
               BlockPos above = p.above();
               BlockState a = l.getBlockState(above);
               if (!a.isAir() && a.canBeReplaced() && a.getFluidState().isEmpty()) {
                  set(j, above, AIR);
               }

               if (roll < (int)(14.0 * near)) {
                  set(j, above, roll % 2 == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
               }
            }
         }
      }
   }

   private static BlockState surface(double r, double dist, int k, long h) {
      int roll = (int)((h >>> 8) % 100L);
      if (r < 0.85) {
         if (k == 0 && dist < 58.0 && roll < (dist < 50.0 ? 16 : 7)) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
         } else if (roll < 30) {
            return Blocks.COARSE_DIRT.defaultBlockState();
         } else if (roll < 50) {
            return Blocks.GRAVEL.defaultBlockState();
         } else if (roll < 64) {
            return Blocks.TUFF.defaultBlockState();
         } else if (roll < 78) {
            return Blocks.BLACKSTONE.defaultBlockState();
         } else {
            return roll < 86 ? Blocks.BASALT.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState();
         }
      } else if (roll < 40) {
         return Blocks.COARSE_DIRT.defaultBlockState();
      } else if (roll < 60) {
         return Blocks.GRAVEL.defaultBlockState();
      } else if (roll < 75) {
         return Blocks.DIRT.defaultBlockState();
      } else if (roll < 83) {
         return Blocks.ROOTED_DIRT.defaultBlockState();
      } else {
         return roll < 91 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
      }
   }

   private static BlockState fill(long h) {
      int roll = (int)((h >>> 8) % 100L);
      return roll < 50
         ? Blocks.STONE.defaultBlockState()
         : (roll < 75 ? Blocks.DIRT.defaultBlockState() : (roll < 87 ? Blocks.TUFF.defaultBlockState() : Blocks.GRAVEL.defaultBlockState()));
   }

   private static double[] rot(int axis, double a) {
      double c = Math.cos(a);
      double s = Math.sin(a);

      return switch (axis) {
         case 0 -> new double[]{1.0, 0.0, 0.0, 0.0, c, -s, 0.0, s, c};
         case 1 -> new double[]{c, 0.0, s, 0.0, 1.0, 0.0, -s, 0.0, c};
         default -> new double[]{c, -s, 0.0, s, c, 0.0, 0.0, 0.0, 1.0};
      };
   }

   private static double[] mul(double[] a, double[] b) {
      double[] m = new double[9];

      for (int i = 0; i < 3; i++) {
         for (int k = 0; k < 3; k++) {
            m[i * 3 + k] = a[i * 3] * b[k] + a[i * 3 + 1] * b[3 + k] + a[i * 3 + 2] * b[6 + k];
         }
      }

      return m;
   }

   static CubeWreck.Plan plan(long seed, BlockPos center) {
      CubeLayout layout = new CubeLayout(seed);
      Random r = new Random(seed ^ 24301L);
      double yaw = r.nextDouble() * Math.PI * 2.0;
      double tilt = Math.toRadians(18.0 + r.nextDouble() * 14.0) * (r.nextBoolean() ? 1 : -1);
      double roll = Math.toRadians(5.0 + r.nextDouble() * 9.0) * (r.nextBoolean() ? 1 : -1);
      double[] m = mul(rot(1, yaw), mul(rot(2, roll), rot(0, tilt)));
      int half = 39;
      int size = 79;
      int pad = 4;
      int dim = size + 2 * pad;
      ArrayList<BlockState> palette = new ArrayList();
      palette.add(AIR);
      HashMap<BlockState, Short> ids = new HashMap();
      ids.put(AIR, (short)0);
      short[] dense = new short[dim * dim * dim];
      HashSet<BlockPos> seals = new HashSet();

      for (List<BlockPos> s : layout.seals) {
         seals.addAll(s);
      }

      ArrayList<Entry<BlockPos, BlockState>> special = new ArrayList();

      for (Entry<BlockPos, BlockState> e : layout.blocks().entrySet()) {
         BlockPos p = (BlockPos)e.getKey();
         BlockState s = (BlockState)e.getValue();
         if (!seals.contains(p) && !s.is(Blocks.LEVER)) {
            if (!s.is(Blocks.CHEST) && !s.is(OxygenTanks.STATION)) {
               int ix = p.getX() + pad;
               int iy = p.getY() + pad;
               int iz = p.getZ() + pad;
               if (ix >= 0 && iy >= 0 && iz >= 0 && ix < dim && iy < dim && iz < dim) {
                  dense[(ix * dim + iy) * dim + iz] = (Short)ids.computeIfAbsent(s, k -> {
                     palette.add(k);
                     return (short)(palette.size() - 1);
                  });
               }
            } else {
               special.add(e);
            }
         }
      }

      ArrayList<CubeWreck.Breach> breaches = new ArrayList();
      double[] best = null;
      double bestY = -1.0E9;

      for (int c = 0; c < 8; c++) {
         double sx = (c & 1) == 0 ? -half : half;
         double sy = (c & 2) == 0 ? -half : half;
         double sz = (c & 4) == 0 ? -half : half;
         double ty = m[3] * sx + m[4] * sy + m[5] * sz;
         if (ty > bestY) {
            bestY = ty;
            best = new double[]{sx, sy, sz};
         }
      }

      breaches.add(new CubeWreck.Breach(best[0], best[1], best[2], 17.0 + r.nextDouble() * 4.0));

      for (int tries = 0; tries < 400 && breaches.size() < 6; tries++) {
         int face = r.nextInt(6);
         double u = (r.nextDouble() * 2.0 - 1.0) * (half - 6);
         double v = (r.nextDouble() * 2.0 - 1.0) * (half - 6);
         double w = (face & 1) == 0 ? -half : half;
         double sx = face / 2 == 0 ? w : u;
         double sy = face / 2 == 1 ? w : (face / 2 == 0 ? u : v);
         double sz = face / 2 == 2 ? w : v;
         double ty = m[3] * sx + m[4] * sy + m[5] * sz;
         if (!(ty < 14.0)) {
            boolean apart = true;

            for (CubeWreck.Breach b : breaches) {
               if (Math.pow(b.x - sx, 2.0) + Math.pow(b.y - sy, 2.0) + Math.pow(b.z - sz, 2.0) < Math.pow(b.radius + 10.0, 2.0)) {
                  apart = false;
               }
            }

            if (apart) {
               breaches.add(new CubeWreck.Breach(sx, sy, sz, 6.0 + r.nextDouble() * 5.0));
            }
         }
      }

      Set<Block> hullish = Set.of(
         CubeBlocks.HULL,
         CubeBlocks.HULL_PLATE,
         CubeBlocks.HULL_VENT,
         CubeBlocks.HULL_SEAM,
         CubeBlocks.GREEBLE,
         CubeBlocks.PANEL,
         CubeBlocks.PANEL_TRIM,
         CubeBlocks.FRAME,
         CubeBlocks.MACHINE
      );
      long[] outPos = new long[65536];
      short[] outState = new short[65536];
      int n = 0;
      BlockState burnt = CubeBlocks.HULL_BURNT.defaultBlockState();
      BlockState dead = CubeBlocks.LIGHT_DEAD.defaultBlockState();
      short burntId = (Short)ids.computeIfAbsent(burnt, k -> {
         palette.add(k);
         return (short)(palette.size() - 1);
      });
      short deadId = (Short)ids.computeIfAbsent(dead, k -> {
         palette.add(k);
         return (short)(palette.size() - 1);
      });

      for (int tx = -75; tx <= 75; tx++) {
         for (int tz = -75; tz <= 75; tz++) {
            for (int ty = -75; ty <= 75; ty++) {
               double sx = m[0] * tx + m[3] * ty + m[6] * tz;
               double sy = m[1] * tx + m[4] * ty + m[7] * tz;
               double sz = m[2] * tx + m[5] * ty + m[8] * tz;
               int ix = (int)Math.round(sx + half);
               int iy = (int)Math.round(sy + half);
               int iz = (int)Math.round(sz + half);
               if (ix >= -pad && iy >= -pad && iz >= -pad && ix < size + pad && iy < size + pad && iz < size + pad) {
                  short v = dense[((ix + pad) * dim + iy + pad) * dim + iz + pad];
                  boolean in = CubeLayout.inside(ix, iy, iz);
                  if (v != 0 || in) {
                     double near = 1.0E9;
                     CubeWreck.Breach hit = null;

                     for (CubeWreck.Breach b : breaches) {
                        double d = Math.sqrt(Math.pow(sx - b.x, 2.0) + Math.pow(sy - b.y, 2.0) + Math.pow(sz - b.z, 2.0));
                        double rr = b.radius * (0.8 + 0.4 * noise(seed, sx / 4.0, sy / 4.0, sz / 4.0));
                        if (d < rr) {
                           hit = b;
                           break;
                        }

                        near = Math.min(near, d - rr);
                     }

                     short out = v;
                     if (hit != null) {
                        out = 0;
                     } else if (v != 0) {
                        BlockState s = (BlockState)palette.get(v);
                        long h = mix(seed, ix, iy, iz);
                        double chance = (h & 1023L) / 1024.0;
                        boolean shell = ix <= 0 || iy <= 0 || iz <= 0 || ix >= size - 1 || iy >= size - 1 || iz >= size - 1;
                        if (shell && noise(seed + 1L, sx / 6.0, sy / 6.0, sz / 6.0) > 0.81) {
                           out = 0;
                        } else if (!shell && noise(seed + 2L, sx / 8.0, sy / 8.0, sz / 8.0) > 0.8) {
                           out = 0;
                        } else if (s.is(CubeBlocks.LIGHT)) {
                           out = chance < 0.72 ? deadId : v;
                        } else if (s.is(CubeBlocks.GLASS)) {
                           out = chance < (near < 3.0 ? 1.0 : 0.3) ? 0 : v;
                        } else if (hullish.contains(s.getBlock())) {
                           boolean scorched = near < 4.0 && chance < 0.75
                              || shell && noise(seed + 3L, sx / 10.0, sy / 10.0, sz / 10.0) > 0.64
                              || shell && ty < 8 && chance < 0.5
                              || !shell && near < 4.0 && chance < 0.5;
                           if (scorched) {
                              out = burntId;
                           }
                        }
                     }

                     if (out != 0 || in) {
                        if (n == outPos.length) {
                           outPos = Arrays.copyOf(outPos, n * 2);
                           outState = Arrays.copyOf(outState, n * 2);
                        }

                        outPos[n] = BlockPos.asLong(center.getX() + tx, center.getY() + ty, center.getZ() + tz);
                        outState[n] = out;
                        n++;
                     }
                  }
               }
            }
         }
      }

      ArrayList<BlockPos> chests = new ArrayList();

      for (Entry<BlockPos, BlockState> e : special) {
         double sx = ((BlockPos)e.getKey()).getX() - half;
         double sy = ((BlockPos)e.getKey()).getY() - half;
         double sz = ((BlockPos)e.getKey()).getZ() - half;
         boolean gone = false;

         for (CubeWreck.Breach b : breaches) {
            if (Math.pow(sx - b.x, 2.0) + Math.pow(sy - b.y, 2.0) + Math.pow(sz - b.z, 2.0) < b.radius * b.radius) {
               gone = true;
            }
         }

         if (!gone) {
            BlockPos at = center.offset(
               (int)Math.round(m[0] * sx + m[1] * sy + m[2] * sz),
               (int)Math.round(m[3] * sx + m[4] * sy + m[5] * sz),
               (int)Math.round(m[6] * sx + m[7] * sy + m[8] * sz)
            );
            if (n == outPos.length) {
               outPos = Arrays.copyOf(outPos, n * 2);
               outState = Arrays.copyOf(outState, n * 2);
            }

            outPos[n] = at.asLong();
            outState[n] = (Short)ids.computeIfAbsent((BlockState)e.getValue(), k -> {
               palette.add(k);
               return (short)(palette.size() - 1);
            });
            n++;
            if (((BlockState)e.getValue()).is(Blocks.CHEST)) {
               chests.add(at);
            }
         }
      }

      return new CubeWreck.Plan(Arrays.copyOf(outPos, n), Arrays.copyOf(outState, n), (BlockState[])palette.toArray(BlockState[]::new), chests);
   }

   private static void decor(CubeWreck.Job j, CubeWreck.Plan plan) {
      ServerLevel l = j.level;
      Random r = j.r;
      BlockState[] pieces = new BlockState[]{
         CubeBlocks.HULL.defaultBlockState(),
         CubeBlocks.HULL_PLATE.defaultBlockState(),
         CubeBlocks.HULL_BURNT.defaultBlockState(),
         CubeBlocks.HULL_BURNT.defaultBlockState(),
         CubeBlocks.HULL_VENT.defaultBlockState(),
         CubeBlocks.FRAME.defaultBlockState(),
         CubeBlocks.GREEBLE.defaultBlockState(),
         CubeBlocks.HULL_SEAM.defaultBlockState()
      };

      for (int i = 0; i < 48; i++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double d = i < 6 ? 72.0 * (0.85 + r.nextDouble() * 0.4) : 48.0 + Math.pow(r.nextDouble(), 1.6) * 75.0;
         int x = j.x + (int)Math.round(Math.cos(a) * d);
         int z = j.z + (int)Math.round(Math.sin(a) * d);
         BlockPos top = topOf(l, x, z);
         if (!isCube(l.getBlockState(top))) {
            int s = i < 6 ? 3 + r.nextInt(3) : 1 + r.nextInt(i < 20 ? 3 : 2);

            for (int dx = -s; dx <= s; dx++) {
               for (int dy = -s; dy <= s; dy++) {
                  for (int dz = -s; dz <= s; dz++) {
                     double e = (double)(dx * dx) / (s * s) + dy * dy / (s * s * 0.5) + (double)(dz * dz) / (s * s);
                     if (e <= 1.0 + (r.nextDouble() - 0.5) * 0.5) {
                        set(
                           j,
                           top.offset(dx, dy, dz),
                           dy >= 0 && r.nextInt(9) == 0
                              ? (BlockState)CubeBlocks.CONDUIT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.values()[r.nextInt(3)])
                              : pieces[r.nextInt(pieces.length)]
                        );
                     }
                  }
               }
            }
         }
      }

      for (int i = 0; i < 14; i++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double d = 46.0 + r.nextDouble() * 8.0;
         int x = j.x + (int)Math.round(Math.cos(a) * d);
         int z = j.z + (int)Math.round(Math.sin(a) * d);

         for (int k = 0; k < 4; k++) {
            BlockPos top = topOf(l, x + r.nextInt(3) - 1, z + r.nextInt(3) - 1);
            BlockState s = l.getBlockState(top);
            if (!isCube(s) && P.isSolidRender(s)) {
               set(j, top, Blocks.NETHERRACK.defaultBlockState());
               if (l.getBlockState(top.above()).isAir()) {
                  set(j, top.above(), Blocks.FIRE.defaultBlockState());
               }
            }
         }
      }

      BlockState smoke = (BlockState)Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true);
      int i = 0;

      for (int placed = 0; i < 60 && placed < 11; i++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double d = placed < 5 ? r.nextDouble() * 30.0 : 42.0 + r.nextDouble() * 16.0;
         BlockPos top = topOf(l, j.x + (int)Math.round(Math.cos(a) * d), j.z + (int)Math.round(Math.sin(a) * d));
         if (P.isSolidRender(l.getBlockState(top)) && l.getBlockState(top.above()).isAir()) {
            set(j, top.above(), smoke);
            placed++;
         }
      }

      for (int ix = 0; ix < plan.chests.size(); ix++) {
         CubeWorld.fill(l, (BlockPos)plan.chests.get(ix), l.getRandom(), ix % 3 == 0);
      }
   }

   private static BlockPos topOf(ServerLevel l, int x, int z) {
      l.getChunk(x >> 4, z >> 4);
      return new BlockPos(x, l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
   }

   private static boolean isCube(BlockState s) {
      return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("cube_");
   }

   private static void set(CubeWreck.Job j, BlockPos p, BlockState s) {
      ServerLevel l = j.level;
      if (p.getY() >= P.getMinY(l) + 2 && p.getY() <= P.getMaxY(l)) {
         BlockState old = l.getBlockState(p);
         if (old != s && !old.is(Blocks.BEDROCK)) {
            long key = p.asLong();
            if (!j.before.containsKey(key)) {
               j.before.put(key, j.id(old));
               BlockEntity be = l.getBlockEntity(p);
               if (be != null) {
                  j.entities.put(key, be.saveWithFullMetadata(l.registryAccess()));
               }
            }

            if (old.hasBlockEntity()) {
               if (l.getBlockEntity(p) instanceof Container c) {
                  c.clearContent();
               }

               l.removeBlockEntity(p);
            }

            l.setBlock(p, s, 2);
         }
      }
   }

   private static Path folder(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/cubo-caido");
   }

   private static Path latest(MinecraftServer server) {
      try {
         Stream<Path> files = Files.list(folder(server));

         Path var2;
         try {
            var2 = (Path)files.filter(f -> f.getFileName().toString().endsWith(".nbt")).max(Comparator.comparing(f -> f.getFileName().toString())).orElse(null);
         } catch (Throwable var5) {
            if (files != null) {
               try {
                  files.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (files != null) {
            files.close();
         }

         return var2;
      } catch (Exception e) {
         return null;
      }
   }

   private static void save(CubeWreck.Job j) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Version", 1);
      tag.putIntArray("At", new int[]{j.x, j.ground, j.z});
      ListTag list = new ListTag();

      for (BlockState s : j.palette) {
         list.add(NbtUtils.writeBlockState(s));
      }

      tag.put("Palette", list);
      long[] pos = new long[j.before.size()];
      int[] state = new int[pos.length];
      int i = 0;

      for (ObjectIterator entities = j.before.long2IntEntrySet().iterator(); entities.hasNext(); i++) {
         it.unimi.dsi.fastutil.longs.Long2IntMap.Entry e = (it.unimi.dsi.fastutil.longs.Long2IntMap.Entry)entities.next();
         pos[i] = e.getLongKey();
         state[i] = e.getIntValue();
      }

      tag.putLongArray("Pos", pos);
      tag.putIntArray("States", state);
      ListTag entities = new ListTag();

      for (Entry<Long, CompoundTag> e : j.entities.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", (Long)e.getKey());
         t.put("Data", (Tag)e.getValue());
         entities.add(t);
      }

      tag.put("Entities", entities);
      Path file = folder(j.level.getServer()).resolve(String.format("%013d_%d_%d.nbt", new Object[]{System.currentTimeMillis(), j.x, j.z}));

      try {
         Files.createDirectories(file.getParent(), new FileAttribute[0]);
         Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
         NbtIo.writeCompressed(tag, tmp);

         try {
            Files.move(tmp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, new CopyOption[0]);
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo guardar la copia del terreno", e);
      }
   }

   private static CubeWreck.Undo read(ServerLevel level, Path file) throws Exception {
      CompoundTag d = NbtIo.readCompressed(file, NbtAccounter.create(268435456L));
      if (P.getIntOr(d, "Version", 0) != 1) {
         throw new IllegalStateException("versión desconocida");
      }

      ListTag entries = P.getListOrEmpty(d, "Palette");
      BlockState[] palette = new BlockState[entries.size()];
      int n = 0;

      for (Tag entry : entries) {
         if (!(entry instanceof CompoundTag t)) {
            throw new IllegalStateException("paleta inválida");
         }

         palette[n++] = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), t);
      }

      long[] pos = (long[])d.getLongArray("Pos").orElseThrow();
      int[] state = (int[])d.getIntArray("States").orElseThrow();
      if (pos.length != state.length) {
         throw new IllegalStateException("copia incompleta");
      }

      for (int s : state) {
         if (s < 0 || s >= palette.length) {
            throw new IllegalStateException("índice inválido");
         }
      }

      HashMap<Long, CompoundTag> entities = new HashMap();

      for (Tag e : P.getListOrEmpty(d, "Entities")) {
         if (e instanceof CompoundTag t) {
            entities.put(P.getLongOr(t, "Pos", 0L), P.getCompoundOrEmpty(t, "Data"));
         }
      }

      int[] at = (int[])d.getIntArray("At").orElseThrow();
      return new CubeWreck.Undo(level, file, pos, state, palette, entities, new ChunkPos(at[0] >> 4, at[2] >> 4));
   }

   private static void undoStep(CubeWreck.Undo u, int ops) {
      ServerLevel l = u.level;
      MutableBlockPos p = new MutableBlockPos();
      int n = 0;

      while (u.index < u.pos.length && n++ < ops) {
         long key = u.pos[u.index];
         BlockState target = u.palette[u.state[u.index]];
         u.index++;
         p.set(BlockPos.getX(key), BlockPos.getY(key), BlockPos.getZ(key));
         l.getChunk(p.getX() >> 4, p.getZ() >> 4);
         BlockState now = l.getBlockState(p);
         if (now.hasBlockEntity()) {
            if (l.getBlockEntity(p) instanceof Container c) {
               c.clearContent();
            }

            l.removeBlockEntity(p);
         }

         l.setBlock(p, target, 2);
         CompoundTag data = (CompoundTag)u.entities.get(key);
         if (data != null) {
            BlockEntity restored = BlockEntity.loadStatic(p.immutable(), target, data, l.registryAccess());
            if (restored != null) {
               l.setBlockEntity(restored);
               restored.setChanged();
            }
         }
      }

      if (u.index >= u.pos.length) {
         P.removeTicketWithRadius(l.getChunkSource(), TICKET, u.chunk, 10);
         undo = null;
         AABB box = new AABB(
            u.chunk.getMiddleBlockX() - 130,
            P.getMinY(l),
            u.chunk.getMiddleBlockZ() - 130,
            u.chunk.getMiddleBlockX() + 130,
            P.getMaxY(l),
            u.chunk.getMiddleBlockZ() + 130
         );

         for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, box)) {
            e.discard();
         }

         try {
            Files.deleteIfExists(u.file);
         } catch (Exception var11) {
         }
      }
   }

   static long mix(long seed, int x, int y, int z) {
      long v = seed ^ x * 73856093L ^ y * 19349663L ^ z * 83492791L;
      v ^= v >>> 33;
      v *= -49064778989728563L;
      v ^= v >>> 33;
      v *= -4265267296055464877L;
      v ^= v >>> 33;
      return v & Long.MAX_VALUE;
   }

   private static double lattice(long seed, int x, int y, int z) {
      return (mix(seed, x, y, z) & 16777215L) / 1.6777215E7;
   }

   static double noise(long seed, double x, double y, double z) {
      int x0 = (int)Math.floor(x);
      int y0 = (int)Math.floor(y);
      int z0 = (int)Math.floor(z);
      double fx = smooth(x - x0);
      double fy = smooth(y - y0);
      double fz = smooth(z - z0);
      double v = 0.0;

      for (int i = 0; i < 8; i++) {
         int a = i & 1;
         int b = i >> 1 & 1;
         int c = i >> 2 & 1;
         v += lattice(seed, x0 + a, y0 + b, z0 + c) * (a == 1 ? fx : 1.0 - fx) * (b == 1 ? fy : 1.0 - fy) * (c == 1 ? fz : 1.0 - fz);
      }

      return v;
   }

   private CubeWreck() {
   }

   private record Breach(double x, double y, double z, double radius) {
   }

   private static final class Job {
      final ServerLevel level;
      final int x;
      final int z;
      final int ground;
      final long seed;
      final Random r;
      final CommandSourceStack source;
      final double[] wobble = new double[8];
      final CompletableFuture<CubeWreck.Plan> plan;
      final Long2IntOpenHashMap before = new Long2IntOpenHashMap();
      final List<BlockState> palette = new ArrayList();
      final Map<BlockState, Integer> ids = new HashMap();
      final Map<Long, CompoundTag> entities = new HashMap();
      CubeWreck.Phase phase = CubeWreck.Phase.CRATER;
      int index;
      CubeWreck.Result result;

      Job(ServerLevel level, int x, int z, int ground, long seed, CommandSourceStack source) {
         this.level = level;
         this.x = x;
         this.z = z;
         this.ground = ground;
         this.seed = seed;
         this.source = source;
         this.r = new Random(seed);

         for (int k = 0; k < 4; k++) {
            this.wobble[k * 2] = this.r.nextDouble() * Math.PI * 2.0;
            this.wobble[k * 2 + 1] = (0.05 - k * 0.01) * (0.6 + this.r.nextDouble() * 0.8);
         }

         BlockPos center = this.center();
         this.plan = CompletableFuture.supplyAsync(() -> CubeWreck.plan(seed, center), Util.backgroundExecutor());
      }

      BlockPos center() {
         return new BlockPos(this.x, this.ground - 8, this.z);
      }

      ChunkPos chunk() {
         return new ChunkPos(this.x >> 4, this.z >> 4);
      }

      double wobble(double angle) {
         double w = 0.0;

         for (int k = 0; k < 4; k++) {
            w += Math.sin((k + 2) * angle + this.wobble[k * 2]) * this.wobble[k * 2 + 1];
         }

         return w;
      }

      int id(BlockState s) {
         return (Integer)this.ids.computeIfAbsent(s, k -> {
            this.palette.add(k);
            return this.palette.size() - 1;
         });
      }
   }

   private enum Phase {
      CRATER,
      CUBE,
      DECOR;
   }

   private record Plan(long[] pos, short[] state, BlockState[] palette, List<BlockPos> chests) {
   }

   public record Result(BlockPos center, int ground, List<BlockPos> chests, int changed) {
   }

   private static final class Undo {
      final ServerLevel level;
      final Path file;
      final long[] pos;
      final int[] state;
      final BlockState[] palette;
      final Map<Long, CompoundTag> entities;
      final ChunkPos chunk;
      int index;

      Undo(ServerLevel level, Path file, long[] pos, int[] state, BlockState[] palette, Map<Long, CompoundTag> entities, ChunkPos chunk) {
         this.level = level;
         this.file = file;
         this.pos = pos;
         this.state = state;
         this.palette = palette;
         this.entities = entities;
         this.chunk = chunk;
      }
   }
}
