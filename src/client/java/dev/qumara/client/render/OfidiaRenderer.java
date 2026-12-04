package dev.qumara.client.render;

import dev.qumara.ofidia.OfidiaEntity;
import dev.qumara.ofidia.OfidiaMesh;
import dev.qumara.ofidia.OfidiaPose;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qumara.client.compat.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import org.joml.Matrix4f;

public final class OfidiaRenderer extends EntityRenderer<OfidiaEntity, dev.qumara.client.compat.EstadoEntidad> {
   private final OfidiaMesh mesh = OfidiaMesh.get();
   private final float[] skinnedPosition = new float[this.mesh.vertexCount * 3];
   private final float[] skinnedNormal = new float[this.mesh.vertexCount * 3];
   private final Map<OfidiaEntity, OfidiaPose> poses = new WeakHashMap<>();

   public OfidiaRenderer(Context context) {
      super(context);
      this.shadowRadius = 12.0F;
   }

   public Identifier getTexture(OfidiaEntity entity) {
      return OfidiaTextures.ALBEDO;
   }

   @Override
   public dev.qumara.client.compat.EstadoEntidad createRenderState() {
      return new dev.qumara.client.compat.EstadoEntidad();
   }

   @Override
   public void extractRenderState(OfidiaEntity entidad, dev.qumara.client.compat.EstadoEntidad estado, float pt) {
      super.extractRenderState(entidad, estado, pt);
      estado.entidad = entidad;
      estado.pt = pt;
   }

   @Override
   public void submit(dev.qumara.client.compat.EstadoEntidad estado, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector colector, net.minecraft.client.renderer.state.level.CameraRenderState camara) {
      OfidiaEntity entity = (OfidiaEntity)estado.entidad;
      float tickDelta = estado.pt;
      int light = estado.lightCoords;
      OfidiaPose pose = this.poses.computeIfAbsent(entity, ignored -> new OfidiaPose());
      float time = (entity.tickCount + tickDelta) / 20.0F;
      pose.update(entity.animation(), entity.animationSequence(), time, entity.fury(), entity.airborne());
      this.mesh.skin(pose.matrices, this.skinnedPosition, this.skinnedNormal);
      // el envío se dibuja más tarde: copia de la malla deformada de este fotograma
      float[] pos = this.skinnedPosition.clone();
      float[] nor = this.skinnedNormal.clone();
      float bodyYaw = Mth.rotLerp(tickDelta, entity.yBodyRotO, entity.yBodyRot);
      matrices.pushPose();
      matrices.rotate(Axis.YP.rotationDegrees(-bodyYaw));
      matrices.scale(0.15F, 0.15F, 0.15F);
      int overlay = net.minecraft.client.renderer.texture.OverlayTexture.pack(0, net.minecraft.client.renderer.texture.OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
      int tintGreen = entity.fury() ? 178 : 255;
      int tintBlue = entity.fury() ? 226 : 255;
      colector.submitCustomGeometry(matrices, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(OfidiaTextures.ALBEDO),
         (entry, vc) -> this.draw(vc, entry, pos, nor, overlay, light, 255, tintGreen, tintBlue));
      colector.submitCustomGeometry(matrices, net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(OfidiaTextures.EMISSION),
         (entry, vc) -> this.draw(vc, entry, pos, nor, OverlayTexture.NO_OVERLAY, 15728880, 255, 255, 255));
      matrices.popPose();
   }

   /** La malla es de triángulos; cada uno va como un cuadrilátero con el último vértice repetido. */
   private void draw(VertexConsumer consumer, Pose entry, float[] pos, float[] nor, int overlay, int light, int red, int green, int blue) {
      Matrix4f m = entry.pose();
      int[] indices = this.mesh.indices;
      for (int i = 0; i + 2 < indices.length; i += 3) {
         for (int c = 0; c < 4; c++) {
            int index = indices[i + Math.min(c, 2)];
            int p = index * 3;
            int t = index * 2;
            consumer.addVertex(m, pos[p], pos[p + 1], pos[p + 2])
               .setColor(red, green, blue, 255)
               .setUv(this.mesh.uv[t], this.mesh.uv[t + 1])
               .setOverlay(overlay)
               .setLight(light)
               .setNormal(entry, nor[p], nor[p + 1], nor[p + 2]);
         }
      }
   }
}
