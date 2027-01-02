package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.client.LimboChestState;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChestRenderState.class)
public abstract class LimboChestStateMixin implements LimboChestState {
   @Unique
   private boolean hs$limbo;

   public boolean hs$limboChest() {
      return this.hs$limbo;
   }

   public void hs$limboChest(boolean value) {
      this.hs$limbo = value;
   }
}
