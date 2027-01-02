package ar.hombrosafio.cliente.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las distancias de niebla que la 26.3 leía del archivo de la dimensión. */
@Mixin(FogRenderer.class)
public abstract class NieblaMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void hombrosafio$niebla(Camera c, FogRenderer.FogMode m, float lejos, boolean espesa, float t, CallbackInfo ci) {
        String d = c.getEntity().level().dimension().location().toString(); FogType f = c.getFluidInCamera();
        float a, b;
        if (f == FogType.WATER) { a = 0; b = d.equals("hombrosafio:thalassa") ? 28 : d.equals("hombrosafio:red_planet") ? 20 : -1; }
        else if (f == FogType.NONE) { boolean l = d.equals("hombrosafio:limbo"); a = l ? 18 : 28; b = l ? 150 : d.equals("hombrosafio:selva_ancestral") ? 160 : -1; }
        else return;
        if (b < 0) return;
        RenderSystem.setShaderFogStart(Math.min(a, lejos * .5F)); RenderSystem.setShaderFogEnd(Math.min(b, lejos));
    }
}
