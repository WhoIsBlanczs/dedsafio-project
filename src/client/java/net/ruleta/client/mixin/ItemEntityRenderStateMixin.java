package net.ruleta.client.mixin;

import net.ruleta.client.rayo.RayoTokenEstado;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements RayoTokenEstado {
   @Unique
   private boolean ruleta$rayo;
   @Unique
   private float ruleta$tiempo;

   @Override
   public boolean ruleta$rayo() {
      return this.ruleta$rayo;
   }

   @Override
   public void ruleta$rayo(boolean rayo, float tiempo) {
      this.ruleta$rayo = rayo;
      this.ruleta$tiempo = tiempo;
   }

   @Override
   public float ruleta$tiempoRayo() {
      return this.ruleta$tiempo;
   }
}
