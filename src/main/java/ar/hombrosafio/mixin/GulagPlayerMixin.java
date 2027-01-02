package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.gulag.Gulag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class GulagPlayerMixin {
   @Inject(method = "canHarmPlayer", at = @At("HEAD"), cancellable = true)
   private void hs$pillarCombat(Player target, CallbackInfoReturnable<Boolean> result) {
      ServerPlayer self = (ServerPlayer)(Object)this;
      if (target instanceof ServerPlayer victim
         && (Gulag.pillarInteractive(self) && Gulag.pillarInteractive(victim) || Gulag.deathmatchInteractive(self) && Gulag.deathmatchInteractive(victim))) {
         result.setReturnValue(true);
      }
   }

   @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
   private void hs$keepEventKit(boolean entireStack, CallbackInfoReturnable<Boolean> ci) {
      if (Gulag.temporaryInventory((ServerPlayer)(Object)this)) {
         ci.setReturnValue(false);
      }
   }

   @Inject(
      method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$keepEventStack(ItemStack stack, boolean around, boolean thrower, CallbackInfoReturnable<ItemEntity> ci) {
      if (Gulag.temporaryInventory((ServerPlayer)(Object)this)) {
         ci.setReturnValue(null);
      }
   }

   @Inject(
      method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$eventTravel(DimensionTransition t, CallbackInfoReturnable<net.minecraft.world.entity.Entity> result) {
      if (Gulag.preventsTravel((ServerPlayer)(Object)this, t.newLevel())) {
         result.setReturnValue(null);
      }
   }

   @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
   private void hs$eventCamera(Entity target, CallbackInfo ci) {
      ServerPlayer p = (ServerPlayer)(Object)this;
      if (target != null && target != p && Gulag.buildPrivacy(p)) {
         ci.cancel();
      } else {
         if (target != null && target != p && Gulag.managed(p) && !Gulag.inMap(target.level())) {
            ci.cancel();
         }
      }
   }
}
