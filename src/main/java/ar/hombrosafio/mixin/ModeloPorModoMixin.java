package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.ClienteArranque;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armas y tridente: un modelo plano en el inventario y otro en la mano, como en la 26.x. */
//CLIENTE
@Mixin(ItemRenderer.class)
public abstract class ModeloPorModoMixin {
   @Unique
   private static LivingEntity hs$quien;
   @Unique
   private static ItemStack hs$pila;
   @Unique
   private static ItemDisplayContext hs$modo;

   @Inject(
      method = "renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
      at = @At("HEAD")
   )
   private void hs$quien(LivingEntity who, ItemStack s, ItemDisplayContext c, boolean left, PoseStack p, MultiBufferSource b, Level l, int i, int j, int k, CallbackInfo ci) {
      hs$quien = who;
   }

   @Inject(
      method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
      at = @At("HEAD")
   )
   private void hs$modo(ItemStack s, ItemDisplayContext c, boolean left, PoseStack p, MultiBufferSource b, int i, int j, BakedModel m, CallbackInfo ci) {
      hs$pila = s;
      hs$modo = c;
   }

   @ModifyVariable(
      method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"),
      argsOnly = true
   )
   private BakedModel hs$modelo(BakedModel original) {
      BakedModel m = hs$pila == null || hs$pila.isEmpty() ? null : ClienteArranque.modelo(hs$pila, hs$modo, hs$quien);
      return m == null ? original : m;
   }
}
