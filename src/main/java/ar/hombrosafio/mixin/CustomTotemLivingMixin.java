package ar.hombrosafio.mixin;

import ar.hombrosafio.ChatPresentation;
import ar.hombrosafio.CustomTotems;
import ar.hombrosafio.limbo.LimboHearts;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class CustomTotemLivingMixin {
   @Unique
   private ItemStack hs$totem = ItemStack.EMPTY;

   @WrapOperation(
      method = "checkTotemDeathProtection",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
   )
   private boolean hs$custom(ItemStack stack, Item totem, Operation<Boolean> original) {
      if (!CustomTotems.protects(stack)) {
         return false;
      }

      this.hs$totem = stack.copy();
      return true;
   }

   @ModifyExpressionValue(
      method = "checkTotemDeathProtection",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"
      )
   )
   private ItemStack hs$inventoryEon(ItemStack held) {
      if ((Object)this instanceof ServerPlayer player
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

   @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
   private void hs$afterTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
      if ((Boolean)cir.getReturnValue()) {
         ItemStack consumed = this.hs$totem;
         LivingEntity entity = (LivingEntity)(Object)this;
         if (entity instanceof ServerPlayer player) {
            if (consumed.is(CustomTotems.LIMBO)) {
               LimboHearts.totem(player);
            }

            ChatPresentation.totemConsumed(player, consumed);
         }

         if (!entity.level().isClientSide() && consumed.is(CustomTotems.YUNQUE)) {
            CustomTotems.repairEquippedItems(entity);
         }
      }

      this.hs$totem = ItemStack.EMPTY;
   }

   @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
   private void hs$preserveNewPotion(MobEffectInstance incoming, Entity source, CallbackInfoReturnable<Boolean> cir) {
      if ((Object)this instanceof ServerPlayer player
         && incoming.is(MobEffects.NIGHT_VISION)
         && !CustomTotems.isLimboVision(incoming)
         && CustomTotems.isLimboVision(player.getEffect(MobEffects.NIGHT_VISION))) {
         player.removeEffect(MobEffects.NIGHT_VISION);
      }
   }
}
