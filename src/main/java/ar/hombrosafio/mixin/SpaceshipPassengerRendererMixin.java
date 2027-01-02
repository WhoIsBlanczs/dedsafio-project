package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.GlebaDevourer;
import ar.hombrosafio.space.PosturaNave;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

//CLIENTE
@Mixin(net.minecraft.client.renderer.entity.LivingEntityRenderer.class)
public abstract class SpaceshipPassengerRendererMixin {
   @Unique
   private static final String HS$RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

   @WrapOperation(method = HS$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z"))
   private boolean hs$danglingLegs(LivingEntity who, Operation<Boolean> original) {
      return original.call(who) && !(who instanceof Player player && GlebaDevourer.isHeld(player));
   }

   @WrapOperation(method = HS$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
   private void hs$look(net.minecraft.client.model.EntityModel<?> model, Entity e, float pos, float speed, float age, float yaw, float pitch, Operation<Void> original, LivingEntity who, float entityYaw, float partial) {
      float[] v = PosturaNave.cabeza(who, partial, speed, yaw, pitch);
      original.call(model, e, pos, v[0], age, v[1], v[2]);
   }

   @WrapOperation(method = HS$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V"))
   private void hs$recline(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> self, LivingEntity who, PoseStack pose, float age, float body, float partial, float scale, Operation<Void> original) {
      original.call(self, who, pose, age, PosturaNave.cuerpo(who, partial, body), partial, scale);
      PosturaNave.acuesta(who, partial, pose);
   }
}
