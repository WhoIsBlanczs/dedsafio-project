package com.nahuel.hombroafio.block;

import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import com.nahuel.hombroafio.HombroafioMod;
import java.util.Collections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class JurassicPortalBlock extends Block implements Portal {
   public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
   protected static final VoxelShape X_AXIS_AABB = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
   protected static final VoxelShape Z_AXIS_AABB = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

   public JurassicPortalBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(AXIS, Axis.X));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      switch ((Axis)state.getValue(AXIS)) {
         case Z:
            return Z_AXIS_AABB;
         case X:
         default:
            return X_AXIS_AABB;
      }
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{AXIS});
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public int getPortalTransitionTime(ServerLevel level, Entity entity) {
      return entity instanceof Player player && player.getAbilities().instabuild ? 1 : 20;
   }

   public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
      ResourceKey<Level> targetDim = level.dimension().identifier().getPath().equals("jurassic")
         ? Level.OVERWORLD
         : ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("hombroafio", "jurassic"));
      if (!targetDim.equals(Level.OVERWORLD) && !SeasonGates.open(Feature.JURASICA_VIEJA, entity instanceof Player player ? player : null)) {
         if (entity instanceof Player player) {
            SeasonGates.tellClosed(player, Feature.JURASICA_VIEJA);
         }

         return null;
      } else {
         ServerLevel targetLevel = level.getServer().getLevel(targetDim);
         if (targetLevel == null) {
            return null;
         }

         int targetX = entity.getBlockX();
         int targetZ = entity.getBlockZ();

         try {
            targetLevel.getChunkSource().getChunk(targetX >> 4, targetZ >> 4, ChunkStatus.FULL, true);
         } catch (Exception e) {
            HombroafioMod.LOGGER.error("Failed to generate target chunk for portal teleport", e);
         }

         int maxY = Math.min(targetLevel.getMaxY() - 10, 200);
         int surfaceY = -999;
         int spawnX = targetX;
         int spawnZ = targetZ;

         for (int r = 0; r <= 8 && surfaceY == -999; r += 2) {
            for (int dx = -r; dx <= r && surfaceY == -999; dx += Math.max(1, r)) {
               for (int dz = -r; dz <= r && surfaceY == -999; dz += Math.max(1, r)) {
                  int cx = targetX + dx;
                  int cz = targetZ + dz;

                  for (int y = maxY; y >= 60; y--) {
                     BlockPos checkPos = new BlockPos(cx, y, cz);
                     BlockState bs = targetLevel.getBlockState(checkPos);
                     BlockState above1 = targetLevel.getBlockState(checkPos.above());
                     BlockState above2 = targetLevel.getBlockState(checkPos.above(2));
                     if (!bs.isAir() && !bs.liquid() && !bs.is(Blocks.BEDROCK) && above1.isAir() && above2.isAir()) {
                        surfaceY = y;
                        spawnX = cx;
                        spawnZ = cz;
                        break;
                     }
                  }
               }
            }
         }

         if (surfaceY == -999) {
            surfaceY = 70;
         }

         boolean foundNearbyPortal = false;

         for (int dx = -12; dx <= 12 && !foundNearbyPortal; dx++) {
            for (int dz = -12; dz <= 12 && !foundNearbyPortal; dz++) {
               for (int dy = -10; dy <= 10; dy++) {
                  BlockPos p = new BlockPos(spawnX + dx, surfaceY + dy, spawnZ + dz);
                  if (targetLevel.getBlockState(p).is(ModBlocks.JURASSIC_PORTAL)) {
                     foundNearbyPortal = true;
                     break;
                  }
               }
            }
         }

         if (!foundNearbyPortal) {
            int frameBottomY = surfaceY + 1;

            for (int i = 0; i < 4; i++) {
               for (int zOff = -1; zOff <= 1; zOff++) {
                  targetLevel.setBlock(new BlockPos(spawnX + i, surfaceY, spawnZ + zOff), ModBlocks.ANCIENT_OBSIDIAN.defaultBlockState(), 3);
               }
            }

            for (int i = 0; i < 4; i++) {
               targetLevel.setBlock(new BlockPos(spawnX + i, frameBottomY, spawnZ), ModBlocks.ANCIENT_OBSIDIAN.defaultBlockState(), 3);
               targetLevel.setBlock(new BlockPos(spawnX + i, frameBottomY + 4, spawnZ), ModBlocks.ANCIENT_OBSIDIAN.defaultBlockState(), 3);
            }

            for (int h = 1; h <= 3; h++) {
               targetLevel.setBlock(new BlockPos(spawnX, frameBottomY + h, spawnZ), ModBlocks.ANCIENT_OBSIDIAN.defaultBlockState(), 3);
               targetLevel.setBlock(new BlockPos(spawnX + 3, frameBottomY + h, spawnZ), ModBlocks.ANCIENT_OBSIDIAN.defaultBlockState(), 3);
               BlockState portalState = (BlockState)ModBlocks.JURASSIC_PORTAL.defaultBlockState().setValue(AXIS, Axis.X);
               targetLevel.setBlock(new BlockPos(spawnX + 1, frameBottomY + h, spawnZ), portalState, 3);
               targetLevel.setBlock(new BlockPos(spawnX + 2, frameBottomY + h, spawnZ), portalState, 3);
               targetLevel.setBlock(new BlockPos(spawnX + 1, frameBottomY + h, spawnZ + 1), Blocks.AIR.defaultBlockState(), 3);
               targetLevel.setBlock(new BlockPos(spawnX + 2, frameBottomY + h, spawnZ + 1), Blocks.AIR.defaultBlockState(), 3);
               targetLevel.setBlock(new BlockPos(spawnX + 1, frameBottomY + h, spawnZ - 1), Blocks.AIR.defaultBlockState(), 3);
               targetLevel.setBlock(new BlockPos(spawnX + 2, frameBottomY + h, spawnZ - 1), Blocks.AIR.defaultBlockState(), 3);
            }
         }

         Vec3 destPos = new Vec3(spawnX + 1.5, surfaceY + 2.0, spawnZ + 1.5);
         return new TeleportTransition(targetLevel, destPos, Vec3.ZERO, entity.getYRot(), entity.getXRot(), TeleportTransition.DO_NOTHING);
      }
   }

   protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean flag) {
      if (!level.isClientSide()) {
         if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
            return;
         }

         if (entity instanceof ServerPlayer player) {
            ServerLevel serverLevel = (ServerLevel)level;
            TeleportTransition transition = this.getPortalDestination(serverLevel, entity, pos);
            if (transition != null) {
               player.teleportTo(
                  transition.newLevel(),
                  transition.position().x(),
                  transition.position().y(),
                  transition.position().z(),
                  Collections.emptySet(),
                  transition.yRot(),
                  transition.xRot(),
                  false
               );
               entity.setPortalCooldown(100);
            }
         } else if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
         }
      }
   }
}
