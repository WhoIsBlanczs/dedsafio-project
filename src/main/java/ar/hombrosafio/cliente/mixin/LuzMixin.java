package ar.hombrosafio.cliente.mixin;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** El color de luz ambiente de cada dimensión, que la 1.21.1 no sabe leer. */
@Mixin(LightTexture.class)
public abstract class LuzMixin {
    private static final Map<String, Integer> HOMBRO$LUZ = Map.of("hombrosafio:limbo", 0xB8A5D0, "hombrosafio:selva_ancestral", 0x8B9980, "hombrosafio:red_planet", 0xE8C8CA, "hombrosafio:thalassa", 0x0C1646, "hombroafio:jurassic", 0x203020);
    @ModifyArg(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"), index = 2)
    private int hombrosafio$luz(int abgr) {
        var l = Minecraft.getInstance().level; Integer a = l == null ? null : HOMBRO$LUZ.get(l.dimension().location().toString());
        if (a == null) return abgr;
        int r = abgr & 255, g = abgr >> 8 & 255, b = abgr >> 16 & 255, x = a >> 16 & 255, y = a >> 8 & 255, z = a & 255;
        r = Math.max(r, x + r * (255 - x) / 255 / 2); g = Math.max(g, y + g * (255 - y) / 255 / 2); b = Math.max(b, z + b * (255 - z) / 255 / 2);
        return abgr & 0xFF000000 | b << 16 | g << 8 | r;
    }
}
