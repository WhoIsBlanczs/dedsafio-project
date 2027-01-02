package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.auth.AuthManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerAuthMixin {
   @Inject(method = "permissions", at = @At("RETURN"), cancellable = true)
   private void hs$noOperatorPermissionsBeforeLogin(CallbackInfoReturnable<PermissionSet> cir) {
      ServerPlayer player = (ServerPlayer)(Object)this;
      if (!AuthManager.getInstance().isAuthenticated(player)) {
         cir.setReturnValue(PermissionSet.NO_PERMISSIONS);
      }
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void hs$breatheWhileLoggingIn(CallbackInfo ci) {
      ServerPlayer player = (ServerPlayer)(Object)this;
      if (!AuthManager.getInstance().isAuthenticated(player) && player.getAirSupply() < player.getMaxAirSupply()) {
         player.setAirSupply(player.getMaxAirSupply());
      }
   }

   @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
   private void hs$onDrop(boolean entireStack, CallbackInfo ci) {
      ServerPlayer player = (ServerPlayer)(Object)this;
      if (!player.level().isClientSide() && !AuthManager.getInstance().isAuthenticated(player.getUUID())) {
         ci.cancel();
      }
   }

   @Inject(
      method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$onDropStack(ItemStack stack, boolean dropAround, Prediction prediction, CallbackInfoReturnable<ItemEntity> cir) {
      ServerPlayer player = (ServerPlayer)(Object)this;
      if (!player.level().isClientSide() && !AuthManager.getInstance().isAuthenticated(player.getUUID())) {
         cir.setReturnValue(null);
      }
   }
}
