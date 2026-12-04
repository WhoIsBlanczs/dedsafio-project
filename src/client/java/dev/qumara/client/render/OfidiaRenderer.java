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
   public void submit(dev.qumara.client.compat.EstadoEntidad estado, PoseStack ps, net.minecraft.client.renderer.SubmitNodeCollector colector, net.minecraft.client.renderer.state.level.CameraRenderState camara) {
      dev.qumara.client.compat.Grabadora g = new dev.qumara.client.compat.Grabadora(colector);
      OfidiaEntity e = (OfidiaEntity)estado.entidad;
      this.render(e, e.getYRot(), estado.pt, ps, g, estado.lightCoords);
      g.enviar();
   }

   public void render(OfidiaEntity entity, float yaw, float tickDelta, PoseStack matrices, MultiBufferSource consumers, int light) {
      OfidiaPose pose = this.poses.computeIfAbsent(entity, ignored -> new OfidiaPose());
      float time = (entity.tickCount + tickDelta) / 20.0F;
      pose.update(entity.animation(), entity.animationSequence(), time, entity.fury(), entity.airborne());
      this.mesh.skin(pose.matrices, this.skinnedPosition, this.skinnedNormal);
      float bodyYaw = Mth.rotLerp(tickDelta, entity.yBodyRotO, entity.yBodyRot);
      matrices.pushPose();
      matrices.rotate(Axis.YP.rotationDegrees(-bodyYaw));
      matrices.scale(0.15F, 0.15F, 0.15F);
      Pose entry = matrices.last();
      Matrix4f positionMatrix = entry.pose();
      int overlay = net.minecraft.client.renderer.texture.OverlayTexture.pack(0, net.minecraft.client.renderer.texture.OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
      int tintGreen = entity.fury() ? 178 : 255;
      int tintBlue = entity.fury() ? 226 : 255;
      VertexConsumer base = consumers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(OfidiaTextures.ALBEDO));
      this.draw(base, entry, positionMatrix, this.mesh.indices, overlay, light, 255, tintGreen, tintBlue);
      VertexConsumer glow = consumers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(OfidiaTextures.EMISSION));
      this.draw(glow, entry, positionMatrix, this.mesh.indices, OverlayTexture.NO_OVERLAY, 15728880, 255, 255, 255);
      matrices.popPose();
   }

   private void draw(VertexConsumer consumer, Pose entry, Matrix4f positionMatrix, int[] indices, int overlay, int light, int red, int green, int blue) {
      for (int index : indices) {
         int p = index * 3;
         int t = index * 2;
         consumer.addVertex(positionMatrix, this.skinnedPosition[p], this.skinnedPosition[p + 1], this.skinnedPosition[p + 2])
            .setColor(red, green, blue, 255)
            .setUv(this.mesh.uv[t], this.mesh.uv[t + 1])
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(entry, this.skinnedNormal[p], this.skinnedNormal[p + 1], this.skinnedNormal[p + 2]);
      }
   }
}
