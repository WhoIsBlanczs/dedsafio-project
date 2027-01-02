package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources.OrganicBow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class GlebanoidBowHandsMixin {
   @ModifyConstant(method = "submitArmWithItem", constant = @Constant(floatValue = 20.0F), require = 1, allow = 1)
   private float hs$organicDrawTime(
      float vanilla,
      PlayerRenderState player,
      FirstPersonHandsAndItemsRenderState state,
      float partialTicks,
      float xRot,
      InteractionHand hand,
      float attack,
      ItemStack stack,
      float inverseArmHeight,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light
   ) {
      return stack.getItem() instanceof OrganicBow ? 12.0F : vanilla;
   }
}
