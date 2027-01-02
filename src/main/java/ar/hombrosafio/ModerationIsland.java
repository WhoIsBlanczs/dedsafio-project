package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.SavedDataType;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class ModerationIsland {
   public static final int Y = 220;
   private static final int FLOOR = 158;
   private static final int ROOF = 285;
   public static final Codec<ModerationIsland.Data> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.INT.fieldOf("x").forGetter(d -> d.x),
            Codec.INT.fieldOf("z").forGetter(d -> d.z),
            Codec.INT.fieldOf("radius").forGetter(d -> d.radius),
            Codec.INT.fieldOf("cursor").forGetter(d -> d.cursor),
            Codec.LONG.fieldOf("seed").forGetter(d -> d.seed),
            Codec.STRING.fieldOf("phase").forGetter(d -> d.phase),
            Codec.STRING.optionalFieldOf("error", "").forGetter(d -> d.error)
         )
         .apply(i, ModerationIsland.Data::new)
   );
   public static final SavedDataType<ModerationIsland.Data> TYPE = new SavedDataType(
      ResourceLocation.fromNamespaceAndPath("hombrosafio", "moderation_island"), ModerationIsland.Data::new, CODEC, DataFixTypes.LEVEL
   );

   private ModerationIsland() {
   }

   public static ModerationIsland.Data data(MinecraftServer s) {
      return (ModerationIsland.Data)ar.hombrosafio.compat.P.dato(s.overworld().getDataStorage(), TYPE);
   }

   public static boolean mayBuild(Player p, Level level, BlockPos pos) {
      return !level.isClientSide() && level.dimension().equals(Level.OVERWORLD) && level instanceof ServerLevel l && data(l.getServer()).contains(pos)
         ? p instanceof ServerPlayer sp && ModerationTools.allowed(sp) && (data(l.getServer()).ready() || data(l.getServer()).phase.equals("bloqueada"))
         : true;
   }

   public static void register() {
      PlayerBlockBreakEvents.BEFORE.register((Before)(l, p, pos, state, be) -> mayBuild(p, l, pos));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(p, l, hand, hit) -> {
               if (l.isClientSide()) {
                  return InteractionResult.PASS;
               }

               Item item = p.getItemInHand(hand).getItem();
               boolean changes = item instanceof BlockItem
                  || item instanceof BucketItem
                  || item == Items.FLINT_AND_STEEL
                  || item == Items.FIRE_CHARGE
                  || item == Items.BONE_MEAL;
               return (InteractionResult)(!changes || mayBuild(p, l, hit.getBlockPos()) && mayBuild(p, l, hit.getBlockPos().relative(hit.getDirection()))
                  ? InteractionResult.PASS
                  : InteractionResult.FAIL);
            }
         );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         advance(s);
         confine(s);
      });
   }

   public static void start(ServerPlayer p, int radius) {
      require(p);
      if (!p.level().dimension().equals(Level.OVERWORLD)) {
         throw new IllegalStateException("Creá la isla desde el Overworld: se centrará sobre tu posición X/Z, a Y=220.");
      }

      if (radius >= 16 && radius <= 120) {
         ModerationIsland.Data d = data(p.level().getServer());
         if (d.active()) {
            throw new IllegalStateException("Ya hay una isla o una generación pendiente. Usá /mod isla estado.");
         }

         BlockPos pos = p.blockPosition();
         int span = radius + 4;
         if (p.level().getWorldBorder().isWithinBounds(pos.offset(-span, 0, -span)) && p.level().getWorldBorder().isWithinBounds(pos.offset(span, 0, span))) {
            d.x = pos.getX();
            d.z = pos.getZ();
            d.radius = radius;
            d.seed = p.level().getRandom().nextLong();
            d.cursor = 0;
            d.phase = "revisando";
            d.error = "";
            d.setDirty();
            ModerationAudit.action(p.createCommandSourceStack(), "isla crear radio=" + radius + " centro=" + d.x + ",220," + d.z);
            p.sendSystemMessage(Component.literal("Revisando el espacio para la isla flotante. No se reemplazarán construcciones ni terreno existente."));
         } else {
            throw new IllegalStateException("La isla no cabe dentro del borde del mundo.");
         }
      } else {
         throw new IllegalArgumentException("El radio debe estar entre 16 y 120 bloques.");
      }
   }

   private static void require(ServerPlayer p) {
      if (!ModerationTools.allowed(p)) {
         throw new IllegalStateException("Necesitás rango moderador u OP y una sesión iniciada.");
      }
   }

   public static void status(ServerPlayer p) {
      require(p);
      ModerationIsland.Data d = data(p.level().getServer());
      p.sendSystemMessage(
         Component.literal(
            !d.active()
               ? "No hay una isla creada."
               : "Isla: " + d.phase + " · radio " + d.radius + " · centro " + d.x + ", 220, " + d.z + (d.error.isEmpty() ? "" : " · " + d.error)
         )
      );
   }

   public static void go(ServerPlayer p) {
      require(p);
      MinecraftServer s = p.level().getServer();
      ModerationIsland.Data d = data(s);
      if (!d.ready()) {
         throw new IllegalStateException("La isla todavía no está lista.");
      }

      ModerationTravel.teleportStaff(p, s.overworld(), new Vec3(d.x + 0.5, 221.0, d.z + 0.5));
      ModerationAudit.action(p.createCommandSourceStack(), "isla ir");
   }

   public static void release(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      if (state.moderatorIslandConfined) {
         state.moderatorIslandConfined = false;
         Hombrosafio.instance().persist();
      }
   }

   private static void announce(MinecraftServer s, String message) {
      for (ServerPlayer p : s.getPlayerList().getPlayers()) {
         if (ModerationTools.allowed(p)) {
            p.sendSystemMessage(Component.literal(message));
         }
      }
   }

   public static void advance(MinecraftServer s) {
      ModerationIsland.Data d = data(s);
      if (d.phase.equals("revisando") || d.phase.equals("construyendo")) {
         ServerLevel l = s.overworld();
         if (d.phase.equals("revisando")) {
            int minX = Math.floorDiv(d.x - d.radius - 3, 16);
            int minZ = Math.floorDiv(d.z - d.radius - 3, 16);
            int nx = Math.floorDiv(d.x + d.radius + 3, 16) - minX + 1;
            int nz = Math.floorDiv(d.z + d.radius + 3, 16) - minZ + 1;
            if (d.cursor >= nx * nz) {
               d.phase = "construyendo";
               d.cursor = 0;
               d.setDirty();
               announce(s, "Espacio libre: generando la isla por etapas.");
            } else {
               int cx = minX + d.cursor % nx;
               int cz = minZ + d.cursor / nx;
               l.getChunk(cx, cz);
               MutableBlockPos pos = new MutableBlockPos();

               for (int x = cx * 16; x < cx * 16 + 16; x++) {
                  for (int z = cz * 16; z < cz * 16 + 16; z++) {
                     if (d.contains(new BlockPos(x, 220, z))) {
                        for (int y = 158; y <= 285; y++) {
                           if (!l.getBlockState(pos.set(x, y, z)).isAir()) {
                              d.phase = "bloqueada";
                              d.error = "Hay bloques en " + x + ", " + y + ", " + z + ". No se modificó el mundo.";
                              d.setDirty();
                              announce(s, d.error + " Usá /mod isla reintentar cuando el espacio esté libre.");
                              return;
                           }
                        }
                     }
                  }
               }

               d.cursor++;
               d.setDirty();
            }
         } else {
            long end = System.nanoTime() + 6000000L;
            int width = d.width();
            int total = width * width;

            for (int n = 0; n < 16 && d.cursor < total; n++) {
               int dx = d.cursor % width - d.radius - 3;
               int dz = d.cursor / width - d.radius - 3;
               column(l, d, dx, dz);
               d.cursor++;
               if (System.nanoTime() > end) {
                  break;
               }
            }

            d.setDirty();
            if (d.cursor >= total) {
               d.phase = "lista";
               d.setDirty();
               announce(s, "Isla flotante lista. Usá /mod isla ir.");
            }
         }
      }
   }

   public static void cancel(ServerPlayer p) {
      require(p);
      ModerationIsland.Data d = data(p.level().getServer());
      if (!d.phase.equals("bloqueada") && !d.phase.equals("revisando")) {
         throw new IllegalStateException("Solo se puede cancelar la revisión antes de construir la isla.");
      }

      d.phase = "";
      d.cursor = 0;
      d.error = "";
      d.setDirty();
      p.sendSystemMessage(Component.literal("Revisión cancelada. Podés crear la isla en otra ubicación."));
   }

   public static void retry(ServerPlayer p) {
      require(p);
      ModerationIsland.Data d = data(p.level().getServer());
      if (!d.phase.equals("bloqueada")) {
         throw new IllegalStateException("La isla no está bloqueada por la revisión.");
      }

      d.phase = "revisando";
      d.cursor = 0;
      d.error = "";
      d.setDirty();
   }

   public static int surface(ModerationIsland.Data d, int dx, int dz) {
      return dx * dx + dz * dz < 100
         ? 220
         : 220 + (int)Math.round(2.0 * Math.sin((dx + d.seed % 37L) * 0.1) * Math.cos((dz - d.seed % 43L) * 0.09) + Math.sin((dx + dz) * 0.05));
   }

   private static void put(ServerLevel l, MutableBlockPos p, int x, int y, int z, BlockState state) {
      l.setBlock(p.set(x, y, z), state, 18);
   }

   private static void column(ServerLevel l, ModerationIsland.Data d, int dx, int dz) {
      double distance = Math.hypot(dx, dz);
      int x = d.x + dx;
      int z = d.z + dz;
      MutableBlockPos p = new MutableBlockPos();
      if (!(distance > d.radius + 2.5)) {
         if (distance >= d.radius + 1) {
            for (int y = 158; y <= 285; y++) {
               put(l, p, x, y, z, Blocks.BARRIER.defaultBlockState());
            }
         } else {
            put(l, p, x, 158, z, Blocks.BARRIER.defaultBlockState());
            put(l, p, x, 285, z, Blocks.BARRIER.defaultBlockState());
            double angle = Math.atan2(dz, dx);
            double edge = d.radius * (0.96 + 0.025 * Math.sin(angle * 5.0 + d.seed % 11L) + 0.015 * Math.sin(angle * 9.0));
            if (!(distance > edge)) {
               int top = surface(d, dx, dz);
               int depth = 4 + (int)(48.0 * Math.pow(Math.max(0.0, 1.0 - distance / edge), 0.7));

               for (int y = top - depth; y <= top; y++) {
                  long h = mix(d.seed + x * 341873128712L + z * 132897987541L + y * 31L);
                  Block block = y == top
                     ? Blocks.GRASS_BLOCK
                     : (y >= top - 3 ? Blocks.DIRT : ((h & 15L) == 0L ? Blocks.ANDESITE : ((h & 31L) == 1L ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE)));
                  if (y == top && (Math.abs(dx) < 2 || Math.abs(dz) < 2) && distance < edge - 5.0) {
                     block = Blocks.DIRT_PATH;
                  }

                  if (y == top && dx * dx + dz * dz < 25) {
                     block = Blocks.SMOOTH_STONE;
                  }

                  put(l, p, x, y, z, block.defaultBlockState());
               }

               long h = mix(d.seed + x * 73428767L + z * 912931L);
               if (distance > 12.0 && distance < edge - 4.0 && Math.abs(dx) > 3 && Math.abs(dz) > 3) {
                  if (Math.floorMod(h, 59) == 0) {
                     put(l, p, x, top + 1, z, Blocks.DANDELION.defaultBlockState());
                  } else if (Math.floorMod(h, 61) == 0) {
                     put(l, p, x, top + 1, z, Blocks.POPPY.defaultBlockState());
                  } else if (Math.floorMod(h, 11) == 0) {
                     put(l, p, x, top + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
                  } else if (Math.floorMod(h, 113) == 0) {
                     put(l, p, x, top + 1, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                  }
               }

               for (int gx = Math.floorDiv(dx - 3, 24); gx <= Math.floorDiv(dx + 3, 24); gx++) {
                  for (int gz = Math.floorDiv(dz - 3, 24); gz <= Math.floorDiv(dz + 3, 24); gz++) {
                     int tx = gx * 24 + 11;
                     int tz = gz * 24 + 11;
                     if (!(Math.hypot(tx, tz) > d.radius - 12) && !(Math.hypot(tx, tz) < 16.0)) {
                        int a = dx - tx;
                        int b = dz - tz;
                        int ground = surface(d, tx, tz);
                        if (a == 0 && b == 0) {
                           for (int y = ground + 1; y <= ground + 5; y++) {
                              put(l, p, x, y, z, Blocks.OAK_LOG.defaultBlockState());
                           }
                        }

                        for (int layer = 0; layer < 4; layer++) {
                           int r = layer == 3 ? 1 : 2;
                           if (Math.abs(a) <= r
                              && Math.abs(b) <= r
                              && (Math.abs(a) != r || Math.abs(b) != r || layer % 2 != 0)
                              && (a != 0 || b != 0 || layer >= 2)) {
                              put(l, p, x, ground + 4 + layer, z, (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                           }
                        }
                     }
                  }
               }

               if ((dx == 4 || dx == -4) && (dz == 4 || dz == -4)) {
                  put(l, p, x, top + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
                  put(l, p, x, top + 2, z, Blocks.LANTERN.defaultBlockState());
               }
            }
         }
      }
   }

   private static long mix(long x) {
      x = (x ^ x >>> 30) * -4658895280553007687L;
      x = (x ^ x >>> 27) * -7723592293110705685L;
      return x ^ x >>> 31;
   }

   private static void confine(MinecraftServer s) {
      ModerationIsland.Data d = data(s);
      if (d.ready()) {
         boolean dirty = false;

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            PlayerState state = Hombrosafio.instance().getPlayerState(p);
            if (!ModerationTools.allowed(p) && p.isAlive() && !p.isSpectator() && !state.eliminated && !Gulag.managed(p)) {
               if (AuthManager.getInstance().isAuthenticated(p)) {
                  boolean inside = p.level().dimension().equals(Level.OVERWORLD) && d.contains(p.blockPosition());
                  if (inside && !state.moderatorIslandConfined) {
                     state.moderatorIslandConfined = true;
                     dirty = true;
                  }

                  if (state.moderatorIslandConfined && (!inside || p.getY() < 208.0)) {
                     p.stopRiding();
                     P.teleportTo(p, s.overworld(), d.x + 0.5, 221.0, d.z + 0.5, Set.of(), p.getYRot(), 0.0F, true);
                     p.setDeltaMovement(Vec3.ZERO);
                     p.fallDistance = (float)(0.0);
                  }
               }
            } else if (state.moderatorIslandConfined) {
               state.moderatorIslandConfined = false;
               dirty = true;
            }
         }

         if (dirty) {
            Hombrosafio.instance().persist();
         }
      }
   }

   public static final class Data extends ar.hombrosafio.compat.SavedData26 {
      public int x;
      public int z;
      public int radius;
      public int cursor;
      public long seed;
      public String phase = "";
      public String error = "";

      public Data() {
      }

      private Data(int x, int z, int radius, int cursor, long seed, String phase, String error) {
         this.x = x;
         this.z = z;
         this.radius = radius;
         this.cursor = cursor;
         this.seed = seed;
         this.phase = phase;
         this.error = error;
      }

      public boolean active() {
         return !this.phase.isEmpty();
      }

      public boolean ready() {
         return this.phase.equals("lista");
      }

      public int width() {
         return (this.radius + 3) * 2 + 1;
      }

      public boolean contains(BlockPos p) {
         long dx = (long)p.getX() - this.x;
         long dz = (long)p.getZ() - this.z;
         return this.active() && dx * dx + dz * dz <= (long)(this.radius + 3) * (this.radius + 3) && p.getY() >= 158 && p.getY() <= 285;
      }
   }
}
