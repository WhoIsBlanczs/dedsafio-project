package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources;
import net.minecraft.core.Holder;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class GlebaFatStackMixin {
   @Shadow
   @Final
   @Mutable
   private Holder<Item> item;
   @Shadow
   @Final
   @Mutable
   private PatchedDataComponentMap components;

   @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/PatchedDataComponentMap;)V", at = @At("RETURN"))
   private void hs$canonicalGlebaResource(Holder<Item> original, int count, PatchedDataComponentMap originalComponents, CallbackInfo ci) {
      Item canonical = GlebaResources.canonicalItem((Item)this.item.value());
      if (canonical != this.item.value()) {
         this.item = canonical.builtInRegistryHolder();
         this.components = PatchedDataComponentMap.fromPatch(this.item.components(), this.components.asPatch());
      }
   }
}
