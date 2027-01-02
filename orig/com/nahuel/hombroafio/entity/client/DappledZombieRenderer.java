package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledZombieEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class DappledZombieRenderer extends GeoEntityRenderer<DappledZombieEntity, LivingEntityRenderState> {
   public DappledZombieRenderer(Context renderManager) {
      super(renderManager, new DappledZombieModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new CustomItemInHandGeoLayer(renderManager, this, "right_arm", "left_arm"));
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledZombieEntity, Void, LivingEntityRenderState>(this) {
         protected Identifier getTextureResource(LivingEntityRenderState state) {
            return Identifier.fromNamespaceAndPath("hombroafio", "textures/entity/dappled_zombie_emissive.png");
         }
      });
   }
}
