package dev.qumara.client.render;

import dev.qumara.QumaraMod;
import dev.qumara.ofidia.OfidiaCameraEntity;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.qumara.client.compat.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public final class OfidiaCameraRenderer extends EntityRenderer<OfidiaCameraEntity, dev.qumara.client.compat.EstadoEntidad> {
   public OfidiaCameraRenderer(Context context) {
      super(context);
   }

   public Identifier getTexture(OfidiaCameraEntity entity) {
      return QumaraMod.id("textures/entity/ofidia_albedo.jpg");
   }

   @Override
   public dev.qumara.client.compat.EstadoEntidad createRenderState() {
      return new dev.qumara.client.compat.EstadoEntidad();
   }

   @Override
   public void extractRenderState(OfidiaCameraEntity entidad, dev.qumara.client.compat.EstadoEntidad estado, float pt) {
      super.extractRenderState(entidad, estado, pt);
      estado.entidad = entidad;
      estado.pt = pt;
   }

   @Override
   public void submit(dev.qumara.client.compat.EstadoEntidad estado, PoseStack ps, net.minecraft.client.renderer.SubmitNodeCollector colector, net.minecraft.client.renderer.state.level.CameraRenderState camara) {
      dev.qumara.client.compat.Grabadora g = new dev.qumara.client.compat.Grabadora(colector);
      OfidiaCameraEntity e = (OfidiaCameraEntity)estado.entidad;
      this.render(e, e.getYRot(), estado.pt, ps, g, estado.lightCoords);
      g.enviar();
   }

   public void render(OfidiaCameraEntity entity, float yaw, float tickDelta, PoseStack matrices, MultiBufferSource consumers, int light) {
   }
}
