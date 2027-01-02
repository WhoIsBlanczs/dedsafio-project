package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.GlebaResources.OrganicBow;
import ar.hombrosafio.space.BlasterClient;
import ar.hombrosafio.space.PhoraBlaster;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
public abstract class BlasterFirstPersonMixin {
   @Shadow
   private ItemStack mainHandItem;

   @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
   private void blaster$renderShooterRig(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float attack, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
      if (hand == InteractionHand.MAIN_HAND && PhoraBlaster.isWeapon(stack)) {
         BlasterClient.renderFirstPerson(partialTicks, equip, pose, new SubmitNodeCollector(buffers), light, Minecraft.getInstance());
         ci.cancel();
      } else if (hand == InteractionHand.OFF_HAND && PhoraBlaster.isWeapon(player.getMainHandItem())) {
         ci.cancel();
      }
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void blaster$stayRaised(CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         ItemStack now = player.getMainHandItem();
         if (this.mainHandItem != now && this.mainHandItem.getItem() == now.getItem() && PhoraBlaster.isWeapon(now)) {
            this.mainHandItem = now;
         }
      }
   }

   @ModifyConstant(method = "renderArmWithItem", constant = @Constant(floatValue = 20.0F))
   private float hs$organicDrawTime(float vanilla, AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float attack, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light) {
      return stack.getItem() instanceof OrganicBow ? 12.0F : vanilla;
   }
}
