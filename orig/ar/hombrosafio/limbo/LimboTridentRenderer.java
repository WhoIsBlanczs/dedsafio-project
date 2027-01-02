package ar.hombrosafio.limbo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;

public final class LimboTridentRenderer extends ThrownTridentRenderer {
   private final TridentModel model;

   public LimboTridentRenderer(Context c) {
      super(c);
      this.model = new TridentModel(c.bakeLayer(ModelLayers.TRIDENT));
   }

   public ThrownTridentRenderState createRenderState() {
      return new LimboTridentRenderer.State();
   }

   public void extractRenderState(ThrownTrident e, ThrownTridentRenderState state, float partial) {
      super.extractRenderState(e, state, partial);
      ((LimboTridentRenderer.State)state).limbo = ((LimboTridentAppearance)e).hs$limboTrident();
   }

   public void submit(ThrownTridentRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
      LimboTridentRenderer.State s = (LimboTridentRenderer.State)state;
      if (!s.limbo) {
         super.submit(state, poses, collector, camera);
      } else {
         poses.pushPose();
         poses.rotateDegrees(Axis.YP, s.yRot - 90.0F);
         poses.rotateDegrees(Axis.ZP, s.xRot + 90.0F);
         if (s.isFoil) {
            collector.submitModel(
               this.model,
               Unit.INSTANCE,
               poses,
               RenderTypes.entitySolidGlint(LimboTridentSpecialRenderer.TEXTURE),
               s.lightCoords,
               OverlayTexture.NO_OVERLAY,
               s.outlineColor
            );
         } else {
            collector.submitModel(
               this.model, Unit.INSTANCE, poses, LimboTridentSpecialRenderer.TEXTURE, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor
            );
         }

         poses.popPose();
      }
   }

   private static final class State extends ThrownTridentRenderState {
      boolean limbo;
   }
}
