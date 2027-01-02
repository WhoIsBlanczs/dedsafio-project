package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.QueenArena;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Explosion.class)
public abstract class QueenArenaExplosionMixin {
   @Shadow
   @Final
   private net.minecraft.world.level.Level level;
   @Shadow
   @Final
   private it.unimi.dsi.fastutil.objects.ObjectArrayList<BlockPos> toBlow;

   @org.spongepowered.asm.mixin.injection.Inject(method = "finalizeExplosion", at = @At("HEAD"))
   private void hs$keepBlocks(boolean particles, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if (this.level instanceof ServerLevel server) {
         this.toBlow.removeIf(p -> QueenArena.protectedAt(server, p));
      }
   }
}
