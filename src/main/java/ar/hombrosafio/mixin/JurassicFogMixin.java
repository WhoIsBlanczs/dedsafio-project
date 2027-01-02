package ar.hombrosafio.mixin;

import ar.hombrosafio.crystal.CrystalClient;
import ar.hombrosafio.jurasico.JurassicWorld;
import ar.hombrosafio.jurasico.client.QueenArenaAtmosphere;
import ar.hombrosafio.limbo.client.LimboAtmosphere;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class JurassicFogMixin {
   @Unique
   private static final AtmosphericFogEnvironment JURASSIC_ATMOSPHERE = new AtmosphericFogEnvironment();

   @Inject(method = "setupFog", at = @At("RETURN"))
   private void queenGrottoFog(Camera camera, int distance, DeltaTracker delta, float brightness, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
      LimboAtmosphere.apply((FogData)cir.getReturnValue(), camera, level, distance);
      QueenArenaAtmosphere.apply((FogData)cir.getReturnValue(), camera, level, distance);
   }

   @Inject(method = "computeFogColor", at = @At("RETURN"))
   private void jurassicForestHaze(Camera camera, float partial, ClientLevel level, int distance, float darken, Vector4f dest, CallbackInfo ci) {
      if (!LimboAtmosphere.color(dest, camera, level)) {
         if (camera.getFluidInCamera() == FogType.NONE) {
            CrystalClient.fog(level, dest);
         }

         if (level.dimension().equals(JurassicWorld.DIMENSION)
            && camera.getFluidInCamera() == FogType.NONE
            && camera.entity() instanceof LivingEntity e
            && !e.hasEffect(MobEffects.DARKNESS)
            && !e.hasEffect(MobEffects.BLINDNESS)) {
            Vector3fc color = JURASSIC_ATMOSPHERE.getBaseColor(level, camera, distance, partial);
            Vec3 pos = camera.position();
            double region = (Math.sin(pos.x * 0.0023) + Math.sin(pos.z * 0.0017 + 0.7) + 2.0) / 4.0;
            region = region * region * (3.0 - 2.0 * region);
            float blend = (float)Math.clamp(0.15 + region * 0.8 + Math.clamp((pos.y - 90.0) / 200.0, 0.0, 0.15), 0.15, 1.0);
            float r = 0.17F + (color.x() - 0.17F) * blend;
            float g = 0.24F + (color.y() - 0.24F) * blend;
            float b = 0.19F + (color.z() - 0.19F) * blend;
            dest.set(r * (1.0F - darken * 0.3F), g * (1.0F - darken * 0.4F), b * (1.0F - darken * 0.4F), 1.0F);
         }
      }
   }
}
