package ar.hombrosafio.limbo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Dibuja el tridente del Limbo en la mano. */
public final class LimboTridentSpecialRenderer {
   public static final ResourceLocation TEXTURE = Limbo.id("textures/entity/limbo_trident.png");
   private static TridentModel model;

   public static void register() {
      BuiltinItemRendererRegistry.INSTANCE.register((Item)LimboContent.ITEMS.get("limbo_trident"), (stack, mode, pose, buffers, light, overlay) -> {
         if (model == null) {
            model = new TridentModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.TRIDENT));
         }

         pose.pushPose();
         pose.scale(1.0F, -1.0F, -1.0F);
         VertexConsumer v = ItemRenderer.getFoilBufferDirect(buffers, model.renderType(TEXTURE), false, stack.hasFoil());
         model.renderToBuffer(pose, v, light, overlay);
         pose.popPose();
      });
   }

   private LimboTridentSpecialRenderer() {
   }
}
