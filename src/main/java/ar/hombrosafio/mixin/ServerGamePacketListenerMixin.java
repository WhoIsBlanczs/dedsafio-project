package ar.hombrosafio.mixin;

import ar.hombrosafio.Casino;
import ar.hombrosafio.MountainPortal;
import ar.hombrosafio.MountainPortalBlock;
import ar.hombrosafio.PersonalSafeBlock;
import ar.hombrosafio.PinChestBlock;
import ar.hombrosafio.ProtectedChests;
import ar.hombrosafio.SafeBlock;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.SlotMachineBlock;
import ar.hombrosafio.SpawnProtection;
import ar.hombrosafio.TallPedestalBlock;
import ar.hombrosafio.SafeManager.SafeVisualBlock;
import ar.hombrosafio.auth.AuthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMixin {
   @Unique
   private static boolean hs$isInteractiveProtectedBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return SpawnProtection.isSpawnStorage(state)
         || state.getBlock() instanceof TallPedestalBlock
         || state.getBlock() instanceof SlotMachineBlock
         || state.getBlock() instanceof PersonalSafeBlock
         || state.getBlock() instanceof SafeBlock
         || state.getBlock() instanceof SafeVisualBlock
         || state.getBlock() instanceof MountainPortalBlock
         || state.getBlock() instanceof PinChestBlock
         || Casino.MACHINE != null && state.is(Casino.MACHINE)
         || SafeManager.SAFE_BLOCK != null && state.is(SafeManager.SAFE_BLOCK)
         || SafeManager.SAFE_VISUAL_BLOCK != null && state.is(SafeManager.SAFE_VISUAL_BLOCK)
         || MountainPortal.BLOCK != null && state.is(MountainPortal.BLOCK)
         || ProtectedChests.BLOCK != null && state.is(ProtectedChests.BLOCK);
   }

   @Redirect(
      method = "handleUseItemOn",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/MinecraftServer;isUnderSpawnProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z"
      )
   )
   private boolean hs$bypassSpawnProtectionOnUse(MinecraftServer server, ServerLevel level, BlockPos pos, Player player) {
      if (player instanceof ServerPlayer sp && !AuthManager.getInstance().isAuthenticated(sp)) {
         return true;
      } else {
         return hs$isInteractiveProtectedBlock(level, pos) ? false : server.isUnderSpawnProtection(level, pos, player);
      }
   }

   @Redirect(
      method = "handleUseItemOn",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"
      )
   )
   private boolean hs$bypassMayInteractOnUse(ServerLevel level, net.minecraft.world.entity.player.Player entity, BlockPos pos) {
      if (entity instanceof ServerPlayer sp && !AuthManager.getInstance().isAuthenticated(sp)) {
         return false;
      } else {
         return hs$isInteractiveProtectedBlock(level, pos) ? level.getWorldBorder().isWithinBounds(pos) : level.mayInteract(entity, pos);
      }
   }
}
