package dev.qumara.client.render;

import dev.qumara.QumaraMod;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.model.QumaraMesh;
import dev.qumara.model.QumaraPose;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qumara.client.compat.MultiBufferSource;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import org.joml.Matrix4f;

public class QumaraRenderer extends EntityRenderer<QumaraEntity, dev.qumara.client.compat.EstadoEntidad> {
   private static final Identifier NORMAL = QumaraMod.id("textures/entity/qumara.png");
   private final QumaraMesh mesh = QumaraMesh.get();
   private final float[] skinPos = new float[this.mesh.nv * 3];
   private final float[] skinNrm = new float[this.mesh.nv * 3];
   private final Map<QumaraEntity, QumaraPose> poses = new WeakHashMap<>();

   public QumaraRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 12.0F;
   }

   public Identifier getTexture(QumaraEntity e) {
      return NORMAL;
   }

   @Override
   public dev.qumara.client.compat.EstadoEntidad createRenderState() {
      return new dev.qumara.client.compat.EstadoEntidad();
   }

   @Override
   public void extractRenderState(QumaraEntity entidad, dev.qumara.client.compat.EstadoEntidad estado, float pt) {
      super.extractRenderState(entidad, estado, pt);
      estado.entidad = entidad;
      estado.pt = pt;
   }

   @Override
   public void submit(dev.qumara.client.compat.EstadoEntidad estado, PoseStack ps, net.minecraft.client.renderer.SubmitNodeCollector colector, net.minecraft.client.renderer.state.level.CameraRenderState camara) {
      dev.qumara.client.compat.Grabadora g = new dev.qumara.client.compat.Grabadora(colector);
      QumaraEntity e = (QumaraEntity)estado.entidad;
      this.render(e, e.getYRot(), estado.pt, ps, g, estado.lightCoords);
      g.enviar();
   }

   public void render(QumaraEntity e, float yaw, float tickDelta, PoseStack m, MultiBufferSource vcp, int light) {
      QumaraPose pose = this.poses.computeIfAbsent(e, kx -> new QumaraPose());
      String main = e.mainAnim();
      String tongue = e.tongueAnim();
      boolean attack = !main.startsWith("idle")
         && !main.equals("spawn")
         && !main.equals("death")
         && !main.equals("stun")
         && !main.equals("fury")
         && !main.equals("rage");
      float speed = main.equals("spawn") ? 2.0F : (attack ? (float)e.speed() : 1.0F);
      float tSpeed = !tongue.equals("lengua_atacar") && !tongue.equals("lengua_abanico") && !tongue.equals("lengua_devorar") && !tongue.equals("lengua_veneno")
         ? 1.0F
         : (float)e.speed();
      float now = (e.tickCount + tickDelta) / 20.0F;
      pose.update(main, e.animSeq(), speed, tongue, e.animSeq(), tSpeed, e.hurtSeq(), now);
      this.mesh.skin(pose.mats, this.skinPos, this.skinNrm);
      float bodyYaw = Mth.rotLerp(tickDelta, e.yBodyRotO, e.yBodyRot);
      m.pushPose();
      m.rotate(Axis.YP.rotationDegrees(-bodyYaw));
      float s = 0.24375F;
      m.scale(s, s, s);
      Pose entry = m.last();
      Matrix4f pm = entry.pose();
      VertexConsumer vc = vcp.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(this.getTexture(e)));
      int overlay = net.minecraft.client.renderer.texture.OverlayTexture.pack(0, net.minecraft.client.renderer.texture.OverlayTexture.v(e.hurtTime > 0 || e.deathTime > 0));
      int[] q = this.mesh.quads;
      float[] uv = this.mesh.uv;

      for (int i = 0; i < this.mesh.nq; i++) {
         for (int k = 0; k < 4; k++) {
            int v = q[i * 4 + k];
            vc.addVertex(pm, this.skinPos[v * 3], this.skinPos[v * 3 + 1], this.skinPos[v * 3 + 2])
               .setColor(255, 255, 255, 255)
               .setUv(uv[v * 2], uv[v * 2 + 1])
               .setOverlay(overlay)
               .setLight(light)
               .setNormal(entry, this.skinNrm[v * 3], this.skinNrm[v * 3 + 1], this.skinNrm[v * 3 + 2]);
         }
      }

      m.popPose();
   }
}
