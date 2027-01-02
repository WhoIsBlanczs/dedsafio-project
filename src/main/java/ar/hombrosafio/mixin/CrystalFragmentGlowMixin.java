package ar.hombrosafio.mixin;

import ar.hombrosafio.crystal.CrystalEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class CrystalFragmentGlowMixin {
   @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
   private void hs$fragmentColor(CallbackInfoReturnable<Integer> result) {
      if ((Object)this instanceof ItemEntity item && item.getTeam() == null) {
         int rgb = CrystalEvent.fragmentGlow(item.getItem());
         if (rgb != -1) {
            result.setReturnValue(rgb);
         }
      }
   }
}
