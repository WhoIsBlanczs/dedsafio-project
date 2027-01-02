package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Sanctuary.Data;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

public final class MountainPortal {
   public static MountainPortalBlock BLOCK;
   public static final int CHARGE = 40;
   private static final Map<UUID, MountainPortal.Travel> travelers = new HashMap();

   public static void register() {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("hombrosafio", "mountain_portal"));
      BLOCK = (MountainPortalBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new MountainPortalBlock(Properties.of().noCollission().noOcclusion().noLootTable().strength(-1.0F, 3600000.0F).lightLevel(s -> 12))
      );
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> travelers.clear());
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> travelers.remove(h.player.getUUID()));
   }

   public static BlockPos upper(Data d) {
      return new BlockPos(d.x - 25, d.y + (d.revision >= 8 ? ImportedMountain.get().heartHeight : 162) + 2, d.z - 8);
   }

   public static BlockPos lower(Data d) {
      return new BlockPos(d.x - 8, d.y + d.interiorHeight + 2, d.z + 17);
   }

   public static BlockPos arrival(BlockPos endpoint) {
      return endpoint.offset(0, -1, 4);
   }

   static MountainPortal.Endpoint endpoint(Data d, boolean cima) {
      if (d.portals != null) {
         return cima ? d.portals.cima : d.portals.interior;
      }

      if (d.interiorVersion < 1) {
         return null;
      }

      BlockPos pos = cima ? upper(d) : lower(d);
      BlockPos destination = arrival(pos);
      return new MountainPortal.Endpoint(
         pos.getX(),
         pos.getY(),
         pos.getZ(),
         "north",
         new MountainPortal.Arrival(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5, 180.0F, 0.0F)
      );
   }

   static MountainPortal.Configuration editableConfiguration(Data d) {
      MountainPortal.Configuration config = new MountainPortal.Configuration();
      config.cima = endpoint(d, true);
      config.interior = endpoint(d, false);
      return config;
   }

   static boolean matches(ServerLevel level, MountainPortal.Endpoint endpoint, int column, int row) {
      BlockState state = level.getBlockState(endpoint.tile(column, row));
      return state.is(BLOCK)
         && (Integer)state.getValue(MountainPortalBlock.COLUMN) == column
         && (Integer)state.getValue(MountainPortalBlock.ROW) == row
         && state.getValue(MountainPortalBlock.FACING) == endpoint.direction();
   }

   static boolean complete(ServerLevel level, MountainPortal.Endpoint endpoint) {
      for (int x = 0; x < 3; x++) {
         for (int y = 0; y < 3; y++) {
            if (!level.hasChunkAt(endpoint.tile(x, y)) || !matches(level, endpoint, x, y)) {
               return false;
            }
         }
      }

      return true;
   }

   static void placePanel(ServerLevel level, MountainPortal.Endpoint endpoint) {
      for (int x = 0; x < 3; x++) {
         for (int y = 0; y < 3; y++) {
            level.setBlock(
               endpoint.tile(x, y),
               (BlockState)((BlockState)((BlockState)BLOCK.defaultBlockState().setValue(MountainPortalBlock.COLUMN, x)).setValue(MountainPortalBlock.ROW, y))
                  .setValue(MountainPortalBlock.FACING, endpoint.direction()),
               3
            );
         }
      }
   }

   static void removePanel(ServerLevel level, MountainPortal.Endpoint endpoint) {
      if (endpoint != null) {
         for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
               if (matches(level, endpoint, x, y)) {
                  level.setBlock(endpoint.tile(x, y), Blocks.AIR.defaultBlockState(), 3);
               }
            }
         }
      }
   }

   static AABB plane(BlockPos pos, Direction facing) {
      return facing.getAxis() == Axis.Z
         ? new AABB(pos.getX(), pos.getY(), pos.getZ() + 0.28, pos.getX() + 1, pos.getY() + 1, pos.getZ() + 0.72)
         : new AABB(pos.getX() + 0.28, pos.getY(), pos.getZ(), pos.getX() + 0.72, pos.getY() + 1, pos.getZ() + 1);
   }

   static boolean touching(ServerPlayer p, MountainPortal.Endpoint endpoint) {
      for (int x = 0; x < 3; x++) {
         for (int y = 0; y < 3; y++) {
            if (p.getBoundingBox().intersects(plane(endpoint.tile(x, y), endpoint.direction()))) {
               return true;
            }
         }
      }

      return false;
   }

   static boolean touching(ServerPlayer p, BlockPos endpoint) {
      return p.getBoundingBox()
         .intersects(endpoint.getX() - 1, endpoint.getY(), endpoint.getZ() + 0.28, endpoint.getX() + 2, endpoint.getY() + 3, endpoint.getZ() + 0.72);
   }

   public static void tick(MinecraftServer server, Data d) {
      if (d.ready && !d.interiorBuilding && Feature.PORTALES_MONTANA.on()) {
         ServerLevel level = server.overworld();
         MountainPortal.Endpoint up = endpoint(d, true);
         MountainPortal.Endpoint down = endpoint(d, false);
         if (up != null && down != null) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (p.level() == level && !p.isSpectator() && p.isAlive() && AuthManager.getInstance().isAuthenticated(p)) {
                  boolean atUp = touching(p, up);
                  boolean atDown = touching(p, down);
                  MountainPortal.Endpoint origin = atUp ? up : down;
                  boolean inside = (atUp || atDown) && complete(level, origin);
                  MountainPortal.Travel t = (MountainPortal.Travel)travelers.get(p.getUUID());
                  if (inside || t != null) {
                     if (t == null) {
                        t = new MountainPortal.Travel();
                        travelers.put(p.getUUID(), t);
                     }

                     if (t.cooldown > 0) {
                        t.cooldown--;
                     }

                     if (!inside) {
                        t.charge = 0;
                        t.leave = false;
                        if (t.cooldown == 0) {
                           travelers.remove(p.getUUID());
                        }
                     } else if (!t.leave && t.cooldown <= 0) {
                        if (!origin.pos().equals(t.origin)) {
                           t.origin = origin.pos();
                           t.charge = 0;
                        }

                        if (++t.charge == 1) {
                           level.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.35F, 1.3F);
                        }

                        if (t.charge >= 40) {
                           MountainPortal.Endpoint target = atUp ? down : up;
                           MountainPortal.Arrival dest = target.arrival();

                           for (int x = 0; x < 3; x++) {
                              level.getChunkAt(target.tile(x, 0));
                           }

                           if (dest != null) {
                              level.getChunkAt(dest.blockPos());
                           }

                           if (dest != null && complete(level, target) && safe(level, dest.blockPos())) {
                              t.charge = 0;
                              t.cooldown = 80;
                              t.leave = true;
                              p.stopRiding();
                              P.teleportTo(p, level, dest.x(), dest.y(), dest.z(), Set.of(), dest.yaw(), dest.pitch(), true);
                              p.fallDistance = (float)(0.0);
                              level.playSound(null, dest.blockPos(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55F, 1.15F);
                           } else {
                              t.charge = 0;
                              t.cooldown = 20;
                              t.leave = true;
                              P.sendOverlayMessage(p, 
                                 Component.literal("La salida del portal está incompleta o bloqueada. Revisá el portal y despejá su punto de llegada.")
                              );
                           }
                        }
                     }
                  }
               } else {
                  travelers.remove(p.getUUID());
               }
            }

            travelers.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            if (level.getGameTime() % 8L == 0L) {
               for (MountainPortal.Endpoint endpoint : new MountainPortal.Endpoint[]{up, down}) {
                  BlockPos pos = endpoint.pos();
                  if (complete(level, endpoint)
                     && !server.getPlayerList()
                        .getPlayers()
                        .stream()
                        .noneMatch(px -> px.level() == level && px.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 1024.0)) {
                     level.sendParticles(ar.hombrosafio.compat.P.polvo(6684485, 0.8F), pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 5, 1.2, 1.2, 0.3, 0.0);
                  }
               }
            }
         } else {
            travelers.clear();
         }
      } else {
         travelers.clear();
      }
   }

   static boolean safe(ServerLevel level, BlockPos pos) {
      return level.getWorldBorder().isWithinBounds(pos)
         && pos.getY() > P.getMinY(level)
         && pos.getY() + 1 < P.getMaxY(level)
         && level.getBlockState(pos.below()).isSolid()
         && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
         && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
         && level.getFluidState(pos).isEmpty()
         && level.getFluidState(pos.above()).isEmpty();
   }

   public static void build(ServerLevel level, BlockPos p) {
      for (int x = -4; x <= 4; x++) {
         for (int z = -2; z <= 3; z++) {
            if (x * x + z * z < 19) {
               level.setBlock(p.offset(x, -2, z), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
            }

            if (Math.abs(x) <= 2 && z >= 1) {
               level.setBlock(p.offset(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
            }
         }
      }

      for (int x : new int[]{-3, -2, 2, 3}) {
         for (int y = -1; y <= (Math.abs(x) == 2 ? 4 : 3); y++) {
            level.setBlock(p.offset(x, y, x == -3 ? 1 : 0), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
         }
      }

      for (int x = -2; x <= 2; x++) {
         level.setBlock(p.offset(x, 4 + (x == 0 ? 1 : 0), 0), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
         if (x != 0) {
            level.setBlock(p.offset(x, 5, 0), (BlockState)Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
         }
      }

      for (int x = -1; x <= 1; x++) {
         for (int y = 0; y < 3; y++) {
            level.setBlock(
               p.offset(x, y, 0),
               (BlockState)((BlockState)BLOCK.defaultBlockState().setValue(MountainPortalBlock.COLUMN, x + 1)).setValue(MountainPortalBlock.ROW, y),
               2
            );
         }
      }

      for (int x = -2; x <= 2; x++) {
         level.setBlock(
            p.offset(x, -1, 3), (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2
         );
      }

      for (int x : new int[]{-3, 3}) {
         level.setBlock(p.offset(x, 4, 1), Blocks.LANTERN.defaultBlockState(), 2);
      }
   }

   private MountainPortal() {
   }

   public record Arrival(double x, double y, double z, float yaw, float pitch) {
      public BlockPos blockPos() {
         return BlockPos.containing(this.x, this.y, this.z);
      }
   }

   public static final class Configuration {
      public MountainPortal.Endpoint cima;
      public MountainPortal.Endpoint interior;

      public MountainPortal.Configuration copy() {
         MountainPortal.Configuration copy = new MountainPortal.Configuration();
         copy.cima = this.cima;
         copy.interior = this.interior;
         return copy;
      }
   }

   public record Endpoint(int x, int y, int z, String facing, MountainPortal.Arrival arrival) {
      public BlockPos pos() {
         return new BlockPos(this.x, this.y, this.z);
      }

      public Direction direction() {
         Direction direction = Direction.byName(this.facing);
         return direction != null && direction.getAxis().isHorizontal() ? direction : Direction.NORTH;
      }

      public BlockPos tile(int column, int row) {
         return this.pos().relative(this.direction().getClockWise(), column - 1).above(row);
      }

      public MountainPortal.Endpoint withArrival(MountainPortal.Arrival destination) {
         return new MountainPortal.Endpoint(this.x, this.y, this.z, this.facing, destination);
      }
   }

   private static class Travel {
      int charge;
      int cooldown;
      boolean leave;
      BlockPos origin;
   }
}
