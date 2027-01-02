package ar.hombrosafio.mixin;

import ar.hombrosafio.ChatPresentation;
import ar.hombrosafio.CustomTotems;
import ar.hombrosafio.limbo.LimboHearts;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class CustomTotemLivingMixin {
   @WrapOperation(
      method = "checkTotemDeathProtection",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/component/DeathProtection;applyEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V"
      )
   )
   private void hs$yunqueRepair(DeathProtection protection, ItemStack consumed, LivingEntity entity, Operation<Void> original) {
      original.call(new Object[]{protection, consumed, entity});
      if (entity instanceof ServerPlayer player && consumed.is(CustomTotems.LIMBO)) {
         LimboHearts.totem(player);
      }

      if (entity instanceof ServerPlayer player) {
         ChatPresentation.totemConsumed(player, consumed);
      }

      if (!entity.level().isClientSide() && consumed.is(CustomTotems.YUNQUE)) {
         CustomTotems.repairEquippedItems(entity);
      }
   }

   @ModifyExpressionValue(
      method = "checkTotemDeathProtection",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"
      )
   )
   private ItemStack hs$inventoryEon(ItemStack held) {
      if (!CustomTotems.protects(held)) {
         held = ItemStack.EMPTY;
      }

      if (this instanceof ServerPlayer player
         && !CustomTotems.protects(held)
         && !CustomTotems.protects(player.getMainHandItem())
         && !CustomTotems.protects(player.getOffhandItem())) {
         ItemStack eon = CustomTotems.inventoryEon(player);
         if (eon.isEmpty()) {
            return held;
         }

         CustomTotems.notifyInventoryActivation(player);
         return eon;
      } else {
         return held;
      }
   }

   @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
   private void hs$preserveNewPotion(MobEffectInstance incoming, Entity source, CallbackInfoReturnable<Boolean> cir) {
      if (this instanceof ServerPlayer player
         && incoming.is(MobEffects.NIGHT_VISION)
         && !CustomTotems.isLimboVision(incoming)
         && CustomTotems.isLimboVision(player.getEffect(MobEffects.NIGHT_VISION))) {
         player.removeEffect(MobEffects.NIGHT_VISION);
      }
   }
}
