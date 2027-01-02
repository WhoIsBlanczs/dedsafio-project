package ar.hombrosafio.limbo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.renderer.special.SpecialModelRenderer.BakingContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import org.joml.Vector3fc;

public final class LimboTridentSpecialRenderer implements NoDataSpecialModelRenderer {
   public static final ResourceLocation TEXTURE = Limbo.id("textures/entity/limbo_trident.png");
   private final TridentModel model;

   public LimboTridentSpecialRenderer(TridentModel model) {
      this.model = model;
   }

   public static void register() {
      SpecialModelRenderers.ID_MAPPER.put(Limbo.id("limbo_trident"), LimboTridentSpecialRenderer.Unbaked.MAP_CODEC);
   }

   public void submit(PoseStack poses, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
      if (foil) {
         collector.submitModel(this.model, Unit.INSTANCE, poses, RenderTypes.entitySolidGlint(TEXTURE), light, overlay, outline);
      } else {
         collector.submitModel(this.model, Unit.INSTANCE, poses, TEXTURE, light, overlay, outline);
      }
   }

   public void getExtents(Consumer<Vector3fc> out) {
      this.model.root().getExtentsForGui(new PoseStack(), out);
   }

   public record Unbaked() implements net.minecraft.client.renderer.special.NoDataSpecialModelRenderer.Unbaked {
      public static final MapCodec<LimboTridentSpecialRenderer.Unbaked> MAP_CODEC = MapCodec.unit(new LimboTridentSpecialRenderer.Unbaked());

      public MapCodec<LimboTridentSpecialRenderer.Unbaked> type() {
         return MAP_CODEC;
      }

      public LimboTridentSpecialRenderer bake(BakingContext c) {
         return new LimboTridentSpecialRenderer(new TridentModel(c.entityModelSet().bakeLayer(ModelLayers.TRIDENT)));
      }
   }
}
