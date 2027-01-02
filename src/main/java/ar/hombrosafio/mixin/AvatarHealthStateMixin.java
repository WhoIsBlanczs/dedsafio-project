package ar.hombrosafio.mixin;

import ar.hombrosafio.PlayerHealthRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarHealthStateMixin implements PlayerHealthRenderState {
   @Unique
   private Component hs$health;

   public Component hs$healthLabel() {
      return this.hs$health;
   }

   public void hs$healthLabel(Component label) {
      this.hs$health = label;
   }
}
