package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.VineTrapManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class VineTrapActionsMixin {
   @Shadow
   public ServerPlayer player;
   @Shadow
   private boolean clientIsFloating;
   @Shadow
   private int aboveGroundTickCount;

   @Inject(method = "tick", at = @At("HEAD"))
   private void hs$serverOwnsRestrainedPhysics(CallbackInfo ci) {
      if (VineTrapManager.isTrapped(this.player)) {
         this.clientIsFloating = false;
         this.aboveGroundTickCount = 0;
      }
   }

   @Inject(
      method = {
            "handleMovePlayer",
            "handleMoveVehicle",
            "handlePlayerInput",
            "handlePaddleBoat",
            "handlePlayerAction",
            "handleUseItemOn",
            "handleUseItem",
            "handleInteract",
            "handleAttack",
            "handlePunch",
            "handlePlayerCommand",
            "handleSetCarriedItem",
            "handleContainerClick",
            "handleContainerButtonClick",
            "handleSetCreativeModeSlot",
            "handlePlaceRecipe",
            "handleSelectTrade",
            "handlePlayerAbilities",
            "handlePickItemFromBlock",
            "handlePickItemFromEntity",
            "handleContainerSlotStateChanged",
            "handleTeleportToEntityPacket",
            "handleSpectatorAction",
            "handleBundleItemSelectedPacket",
            "performUnsignedChatCommand",
            "performSignedChatCommand",
            "handleChat"
      },
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$restrainVineActions(CallbackInfo ci) {
      if (VineTrapManager.isTrapped(this.player)) {
         ci.cancel();
      }
   }
}
