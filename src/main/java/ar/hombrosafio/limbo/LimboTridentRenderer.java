package ar.hombrosafio.limbo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.projectile.ThrownTrident;

public final class LimboTridentRenderer extends ThrownTridentRenderer {
   public LimboTridentRenderer(Context c) {
      super(c);
   }

   public ResourceLocation getTextureLocation(ThrownTrident trident) {
      return ((LimboTridentAppearance)trident).hs$limboTrident() ? LimboTridentSpecialRenderer.TEXTURE : super.getTextureLocation(trident);
   }
}
