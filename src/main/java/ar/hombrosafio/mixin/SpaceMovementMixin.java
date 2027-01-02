package ar.hombrosafio.mixin;

import ar.hombrosafio.space.SpaceSuit;
import ar.hombrosafio.space.SpaceWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class SpaceMovementMixin {
   @Shadow
   protected boolean jumping;

   @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
   private void space$float(Vec3 input, CallbackInfo ci) {
      if ((Object)this instanceof Player p && p.level().isClientSide() && SpaceSuit.floating(p)) {
         SpaceSuit.travel(p, input, this.jumping);
         ci.cancel();
      }
   }

   @Inject(method = "checkFallDamage", at = @At("HEAD"), cancellable = true)
   private void space$noFall(double ya, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
      LivingEntity self = (LivingEntity)(Object)this;
      if (SpaceWorld.zeroGravity(self)) {
         self.resetFallDistance();
         ci.cancel();
      }
   }
}
