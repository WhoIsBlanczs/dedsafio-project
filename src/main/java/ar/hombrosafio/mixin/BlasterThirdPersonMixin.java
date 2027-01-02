package ar.hombrosafio.mixin;

import ar.hombrosafio.space.PhoraBlaster;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public abstract class BlasterThirdPersonMixin {
   @Inject(
      method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void blaster$twoHandedStance(Avatar avatar, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<ArmPose> cir) {
      if (PhoraBlaster.isWeapon(stack)) {
         cir.setReturnValue(PhoraBlaster.magazine(stack).reloading() ? ArmPose.CROSSBOW_CHARGE : ArmPose.CROSSBOW_HOLD);
      }
   }
}
