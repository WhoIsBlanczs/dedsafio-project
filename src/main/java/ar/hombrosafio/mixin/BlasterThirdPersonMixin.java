package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.space.PhoraBlaster;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
public abstract class BlasterThirdPersonMixin {
   @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
   private static void blaster$twoHandedStance(AbstractClientPlayer who, InteractionHand hand, CallbackInfoReturnable<ArmPose> cir) {
      ItemStack stack = who.getItemInHand(hand);
      if (PhoraBlaster.isWeapon(stack)) {
         cir.setReturnValue(PhoraBlaster.magazine(stack).reloading() ? ArmPose.CROSSBOW_CHARGE : ArmPose.CROSSBOW_HOLD);
      }
   }
}
