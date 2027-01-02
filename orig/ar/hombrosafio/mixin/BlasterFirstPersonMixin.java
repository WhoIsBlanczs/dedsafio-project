package ar.hombrosafio.mixin;

import ar.hombrosafio.space.BlasterClient;
import ar.hombrosafio.space.PhoraBlaster;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class BlasterFirstPersonMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
   private void blaster$renderShooterRig(
      PlayerRenderState playerState,
      FirstPersonHandsAndItemsRenderState handsState,
      float partialTicks,
      float xRot,
      InteractionHand hand,
      float attack,
      ItemStack stack,
      float inverseArmHeight,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      CallbackInfo ci
   ) {
      if (hand == InteractionHand.MAIN_HAND && PhoraBlaster.isWeapon(stack)) {
         BlasterClient.renderFirstPerson(playerState, handsState, partialTicks, inverseArmHeight, pose, collector, light, this.minecraft);
         ci.cancel();
      }
   }
}
