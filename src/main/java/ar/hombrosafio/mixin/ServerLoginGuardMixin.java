package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerGamePacketListenerImpl.class, priority = 2000)
public abstract class ServerLoginGuardMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(method = "performUnsignedChatCommand", at = @At("HEAD"), cancellable = true)
   private void hs$unsigned(String input, CallbackInfo ci) {
      if (!AuthManager.getInstance().mayRunCommand(this.player, input)) {
         ci.cancel();
         AuthManager.getInstance().prompt(this.player);
      }
   }

   @Inject(method = "performSignedChatCommand", at = @At("HEAD"), cancellable = true)
   private void hs$signed(ServerboundChatCommandSignedPacket packet, LastSeenMessages seen, CallbackInfo ci) {
      if (!AuthManager.getInstance().mayRunCommand(this.player, packet.command())) {
         ci.cancel();
         AuthManager.getInstance().prompt(this.player);
      }
   }

   @Inject(
      method = {
            "handleSetCreativeModeSlot",
            "handleContainerClick",
            "handleContainerButtonClick",
            "handlePlaceRecipe",
            "handleSetCommandBlock",
            "handleSetCommandMinecart",
            "handleSetStructureBlock",
            "handleSetJigsawBlock",
            "handleJigsawGenerate",
            "handleSetTestBlock",
            "handleTestInstanceBlockAction",
            "handleSetGameRule",
            "handleChangeGameMode",
            "handleChangeDifficulty",
            "handleLockDifficulty",
            "handlePlayerAction",
            "handleUseItemOn",
            "handleUseItem",
            "handleInteract",
            "handleAttack",
            "handlePunch",
            "handlePlayerCommand",
            "handleRenameItem",
            "handleEditBook",
            "handleSignUpdate",
            "handleSetBeaconPacket",
            "handleSelectTrade",
            "handlePlayerAbilities",
            "handlePickItemFromBlock",
            "handlePickItemFromEntity",
            "handleEntityTagQuery",
            "handleBlockEntityTagQuery",
            "handleSpectatorAction",
            "handleContainerSlotStateChanged",
            "handleTeleportToEntityPacket",
            "handleCustomPayload"
      },
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$denyPlayMutationUntilAuthenticated(CallbackInfo ci) {
      if (!AuthManager.getInstance().isAuthenticated(this.player)) {
         ci.cancel();
      }
   }
}
