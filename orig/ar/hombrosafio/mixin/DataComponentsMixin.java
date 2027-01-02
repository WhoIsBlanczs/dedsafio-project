package ar.hombrosafio.mixin;

import net.minecraft.core.component.DataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(DataComponents.class)
public abstract class DataComponentsMixin {
   @ModifyConstant(method = "*", constant = @Constant(intValue = 99), require = 1, allow = 1)
   private static int hs$widenMaxStackSize(int original) {
      return 100;
   }
}
