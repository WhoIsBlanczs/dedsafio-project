package ar.hombrosafio.mixin;

import ar.hombrosafio.config.Feature;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEnchantments.class)
public abstract class NoMendingMixin {
   @Shadow
   @Final
   private Object2IntOpenHashMap<Holder<Enchantment>> enchantments;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void hs$removeMending(Object2IntOpenHashMap<Holder<Enchantment>> entries, boolean tooltip, CallbackInfo ci) {
      if (Feature.SIN_MENDING.on()) {
         this.enchantments.keySet().removeIf(enchantment -> enchantment.is(Enchantments.MENDING));
      }
   }
}
