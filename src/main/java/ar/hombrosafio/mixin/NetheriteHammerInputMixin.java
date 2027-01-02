package ar.hombrosafio.mixin;

import ar.hombrosafio.NetheriteHammer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class NetheriteHammerInputMixin {
   @Shadow
   private int rightClickDelay;
   @Shadow
   private long clientTickCount;
   @Unique
   private long hs$lastHammerRepairTick = Long.MIN_VALUE;

   @Unique
   private boolean hs$isHammerRepair() {
      Minecraft minecraft = (Minecraft)this;
      Player target = minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player ? player : null;
      return NetheriteHammer.isRepairInteraction(minecraft.player, target);
   }

   @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
   private void hs$oneRepairInputPerTick(CallbackInfo ci) {
      if (this.hs$isHammerRepair()) {
         if (this.hs$lastHammerRepairTick == this.clientTickCount) {
            ci.cancel();
         } else {
            this.hs$lastHammerRepairTick = this.clientTickCount;
         }
      }
   }

   @Inject(method = "startUseItem", at = @At("RETURN"))
   private void hs$noRepairInputDelay(CallbackInfo ci) {
      if (this.hs$isHammerRepair()) {
         this.rightClickDelay = 0;
      }
   }
}
