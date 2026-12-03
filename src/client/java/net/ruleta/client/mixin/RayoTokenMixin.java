package net.ruleta.client.mixin;

import net.ruleta.client.rayo.RayoTokenEstado;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Cuando el token cyan de misión de Micosafío está tirado en el suelo sale un rayito cyan hacia arriba
 * (un haz de faro fino y translúcido), para que se vea de lejos.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class RayoTokenMixin {
   @Unique
   private static final String TOKEN = "hombrosafio:daily_mission_token";
   @Unique
   private static final int CYAN = 0xFF3FE8FF;
   @Unique
   private static final boolean PRUEBA = Boolean.getBoolean("ruleta.capturas");

   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
   private void ruleta$marcarToken(ItemEntity e, ItemEntityRenderState s, float parcial, CallbackInfo ci) {
      String id = BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).toString();
      // en la prueba automática (sin Micosafío) se usa un cristal de prismarina en su lugar
      boolean token = TOKEN.equals(id) || PRUEBA && id.equals("minecraft:prismarine_crystals");
      float tiempo = (float) Math.floorMod(e.level().getGameTime(), 40L) + parcial;
      ((RayoTokenEstado) s).ruleta$rayo(token, tiempo);
   }

   @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
   private void ruleta$rayo(ItemEntityRenderState s, PoseStack pose, SubmitNodeCollector nodos, CameraRenderState camara, CallbackInfo ci) {
      RayoTokenEstado r = (RayoTokenEstado) s;

      if (!r.ruleta$rayo()) {
         return;
      }

      pose.pushPose();
      // el haz del faro se dibuja centrado en (0.5, 0.5): se corre para que salga justo del token
      pose.translate(-0.5F, 0.05F, -0.5F);
      BeaconRenderer.submitBeaconBeam(pose, nodos, BeaconRenderer.BEAM_LOCATION, 1.0F, r.ruleta$tiempoRayo(), 0, 24, CYAN, 0.035F, 0.12F);
      pose.popPose();
   }
}
