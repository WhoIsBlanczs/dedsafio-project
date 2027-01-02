package ar.hombrosafio.gleba.nonato;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

public final class NonatoEggRenderer extends EntityRenderer<NonatoEgg, NonatoEggRenderer.State> {
   public NonatoEggRenderer(Context context) {
      super(context);
      this.shadowRadius = 1.0F;
   }

   public NonatoEggRenderer.State createRenderState() {
      return new NonatoEggRenderer.State();
   }

   public void extractRenderState(NonatoEgg e, NonatoEggRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.age = e.age(partial);
      s.origin = e.origin().subtract(e.getPosition(partial));
   }

   public void submit(NonatoEggRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      p.pushPose();
      if (s.age < 26.0F) {
         float t = s.age / 26.0F;
         Vec3 at = s.origin.lerp(Vec3.ZERO, t).add(0.0, Math.sin(t * Math.PI) * 14.0, 0.0);
         p.translate(at.x, at.y, at.z);
      } else {
         float left = NonatoHazardRenderer.clamp((146.0F - s.age) / 120.0F);
         NonatoHazardRenderer.add(
            n,
            p,
            RenderTypes.eyes(NonatoHazardRenderer.SOLID),
            m -> {
               m.annulus(
                  3.0,
                  3.5,
                  0.0,
                  (Math.PI * 2) * left,
                  48,
                  0.09F,
                  NonatoHazardRenderer.fade(16771488, 1.0F),
                  NonatoHazardRenderer.fade(16771488, 1.0F),
                  1.0F,
                  1.0F,
                  0.0F
               );
               m.annulus(
                  3.05,
                  3.45,
                  (Math.PI * 2) * left,
                  Math.PI * 2,
                  48,
                  0.09F,
                  NonatoHazardRenderer.fade(16726540, 0.5F),
                  NonatoHazardRenderer.fade(16726540, 0.5F),
                  1.0F,
                  1.0F,
                  0.0F
               );
            }
         );
         NonatoHazardRenderer.add(
            n,
            p,
            RenderTypes.eyes(NonatoHazardRenderer.VEINS),
            m -> m.column(0.0, 0.0, 0.8F, 24.0F, NonatoHazardRenderer.fade(16771488, 0.7F), NonatoHazardRenderer.fade(16747036, 0.0F), s.age * 0.03F)
         );
      }

      float urgency = NonatoHazardRenderer.clamp((s.age - 26.0F) / 120.0F);
      float beat = (float)Math.sin(s.age * (0.25F + urgency * 0.7F)) * (0.05F + urgency * 0.07F);
      p.translate(0.0, 1.7, 0.0);
      p.pushPose();
      p.scale(1.7F - beat, 1.8F + beat, 1.7F - beat);
      float kick = (float)Math.sin(s.age * 0.4) * 0.16F;
      p.pushPose();
      p.translate(kick, -0.05F - urgency * 0.1F, kick * 0.5F);
      p.scale(0.46F, 0.62F, 0.46F);
      NonatoHazardRenderer.add(n, p, RenderTypes.entityCutout(NonatoHazardRenderer.FLESH), m -> m.sphere(1.0F, 10, 12, -10473408, s.age * 0.02F));
      p.popPose();
      NonatoHazardRenderer.add(
         n,
         p,
         RenderTypes.entityTranslucent(NonatoHazardRenderer.VEINS),
         m -> m.sphere(1.0F, 14, 18, NonatoHazardRenderer.alpha(15769712, 0.72F), s.age * 0.01F)
      );
      NonatoHazardRenderer.add(
         n,
         p,
         RenderTypes.eyes(NonatoHazardRenderer.VEINS),
         m -> m.sphere(1.01F, 14, 18, NonatoHazardRenderer.fade(16726540, 0.32F + urgency * 0.5F), -s.age * 0.015F)
      );
      p.popPose();
      p.popPose();
      super.submit(s, p, n, camera);
   }

   public static final class State extends EntityRenderState {
      float age;
      Vec3 origin = Vec3.ZERO;
   }
}
