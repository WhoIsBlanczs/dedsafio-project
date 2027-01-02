package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.gulag.GulagBuildPalette;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GulagBuildCreativeMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(method = "handleTeleportToEntityPacket", at = @At("HEAD"), cancellable = true)
   private void hs$privateBuildPlots(ServerboundTeleportToEntityPacket packet, CallbackInfo ci) {
      if (this.player.level().getServer().isSameThread() && Gulag.buildPrivacy(this.player)) {
         ci.cancel();
      }
   }

   @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
   private void hs$buildMaterials(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
      if (this.player.level().getServer().isSameThread() && Gulag.buildBattleManaged(this.player)) {
         if (!Gulag.buildInteractive(this.player) || packet.slotNum() < 0 || !GulagBuildPalette.allowed(packet.itemStack())) {
            this.player.inventoryMenu.sendAllDataToRemote();
            P.sendOverlayMessage(this.player, Component.literal("Build Battle: elegí bloques de la pestaña Materiales."));
            ci.cancel();
         }
      }
   }
}
