package ar.hombrosafio.mixin;

import ar.hombrosafio.MagicTemplate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SmithingTransformRecipe.class)
public abstract class MagicArmorNoTrimMixin {
   @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/SmithingRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
   private void hs$noTrimOnMagicArmor(SmithingRecipeInput input, net.minecraft.core.HolderLookup.Provider lookup, CallbackInfoReturnable<ItemStack> result) {
      MagicTemplate.stripTrim((ItemStack)result.getReturnValue());
   }
}
