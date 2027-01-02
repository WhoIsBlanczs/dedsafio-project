package ar.hombrosafio.mixin;

import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemStackTemplate.class)
public abstract class ItemStackTemplateMixin {
   @ModifyConstant(method = "*", constant = @Constant(intValue = 99), require = 1, allow = 1)
   private static int hs$persistHundredChipContainerStacks(int original) {
      return 100;
   }
}
