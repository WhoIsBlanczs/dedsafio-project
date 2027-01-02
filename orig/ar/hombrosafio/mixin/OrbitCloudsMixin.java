package ar.hombrosafio.mixin;

import ar.hombrosafio.RitualClient;
import ar.hombrosafio.missions.MissionPedestalClient;
import ar.hombrosafio.space.OrbitSkyRenderer;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CloudRenderer.class)
public abstract class OrbitCloudsMixin {
   @ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int orbit$clouds(int color) {
      return MissionPedestalClient.tintClouds(RitualClient.tintClouds(OrbitSkyRenderer.tintClouds(color)));
   }
}
