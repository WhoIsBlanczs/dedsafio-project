package ar.hombrosafio.compat.cliente;
import java.util.*;
import java.util.function.*;
import org.joml.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
/** Junta todo lo que el mod hace con el cielo, la niebla, las nubes y la luz. */
public final class Ambiente { private static boolean roto; private static LightmapRenderState L;
    public static void cielo() { if (roto) return; try { ar.hombrosafio.space.OrbitSkyRenderer.renderSky(); ar.hombrosafio.RitualClient.renderSky(); ar.hombrosafio.missions.MissionPedestalClient.renderSky(); com.alvaro842.remake.client.RiftSkyRenderer.renderSky(); } catch (RuntimeException | LinkageError e) { roto = true; System.err.println("[Micosafio] Cielo apagado: " + e); e.printStackTrace(); } }
    public static int nubes(Vec3 c) { int k = 0xFF000000 | (int) (c.x * 255) << 16 | (int) (c.y * 255) << 8 | (int) (c.z * 255); return com.alvaro842.remake.client.RiftSkyRenderer.tintClouds(ar.hombrosafio.missions.MissionPedestalClient.tintClouds(ar.hombrosafio.RitualClient.tintClouds(ar.hombrosafio.space.OrbitSkyRenderer.tintClouds(k)))); }
    private static String dim() { var l = Minecraft.getInstance().level; return l == null ? "" : l.dimension().location().toString(); }
    private static void tintes(FogData d, net.minecraft.client.Camera c, float p) { com.alvaro842.remake.client.RiftSkyRenderer.tintFog(d, c, p); ar.hombrosafio.space.OrbitSkyRenderer.tintFog(d); ar.hombrosafio.RitualClient.tintFog(d); ar.hombrosafio.missions.MissionPedestalClient.tintFog(d); }
    public static void niebla(net.minecraft.client.Camera c, float lejos) { var l = Minecraft.getInstance().level; if (l == null || !(c.getEntity() != null)) return; String d = dim(); var f = c.getFluidInCamera(); var W = net.minecraft.world.level.material.FogType.WATER; var N = net.minecraft.world.level.material.FogType.NONE; float a = com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(), b = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        if (f == W && (d.equals("hombrosafio:thalassa") || d.equals("hombrosafio:red_planet"))) { a = 0; b = d.endsWith("thalassa") ? 28 : 20; } else if (f == N && (d.equals("hombrosafio:limbo") || d.equals("hombrosafio:selva_ancestral"))) { a = d.endsWith("limbo") ? 18 : 28; b = d.endsWith("limbo") ? 150 : 160; } b = java.lang.Math.min(b, java.lang.Math.max(b, lejos)); 
        FogData q = new FogData(); q.environmentalStart = q.renderDistanceStart = a; q.environmentalEnd = q.renderDistanceEnd = b; int ch = Minecraft.getInstance().options.getEffectiveRenderDistance(); ar.hombrosafio.limbo.client.LimboAtmosphere.apply(q, c, l, ch); ar.hombrosafio.jurasico.client.QueenArenaAtmosphere.apply(q, c, l, ch); tintes(q, c, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        boolean e = q.environmentalEnd < q.renderDistanceEnd; com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(e ? q.environmentalStart : q.renderDistanceStart); com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(e ? q.environmentalEnd : q.renderDistanceEnd); }
    public static Vector4f colorNiebla(net.minecraft.client.Camera c, float p, net.minecraft.client.multiplayer.ClientLevel l, int ch, float osc, float r, float g, float b) { FogData q = new FogData(); q.color.set(r, g, b, 1); var N = net.minecraft.world.level.material.FogType.NONE; if (!ar.hombrosafio.limbo.client.LimboAtmosphere.color(q.color, c, l)) { if (c.getFluidInCamera() == N) ar.hombrosafio.crystal.CrystalClient.fog(l, q.color);
            if (l.dimension().equals(ar.hombrosafio.jurasico.JurassicWorld.DIMENSION) && c.getFluidInCamera() == N && c.getEntity() instanceof LivingEntity e && !e.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS) && !e.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)) { Vec3 v = c.getPosition(); double z = (java.lang.Math.sin(v.x * 0.0023) + java.lang.Math.sin(v.z * 0.0017 + 0.7) + 2.0) / 4.0; z = z * z * (3.0 - 2.0 * z); float m = (float) java.lang.Math.clamp(0.15 + z * 0.8 + java.lang.Math.clamp((v.y - 90.0) / 200.0, 0.0, 0.15), 0.15, 1.0); q.color.set((0.17F + (r - 0.17F) * m) * (1 - osc * .3F), (0.24F + (g - 0.24F) * m) * (1 - osc * .4F), (0.19F + (b - 0.19F) * m) * (1 - osc * .4F), 1); } }
        ar.hombrosafio.limbo.client.LimboAtmosphere.apply(q, c, l, ch); ar.hombrosafio.jurasico.client.QueenArenaAtmosphere.apply(q, c, l, ch); tintes(q, c, p); return q.color; }
    private static final java.util.Map<String, Integer> LUZ = java.util.Map.of("hombrosafio:limbo", 0xB8A5D0, "hombrosafio:selva_ancestral", 0x8B9980, "hombrosafio:red_planet", 0xE8C8CA, "hombrosafio:thalassa", 0x0C1646, "hombroafio:jurassic", 0x203020); private static int base; private static boolean plano;
    public static void luzPrepara() { L = new LightmapRenderState(); ar.hombrosafio.crystal.CrystalClient.light(L); ar.hombrosafio.RitualClient.tintLight(L); ar.hombrosafio.missions.MissionPedestalClient.tintLight(L); base = LUZ.getOrDefault(dim(), 0); plano = base == 0 && L.blockFactor == 1 && L.skyLightColor.equals(1, 1, 1) && L.ambientColor.equals(0, 0, 0); }
    public static int luz(int bloque, int cielo, int abgr) { if (plano || L == null) return abgr; float t = bloque + cielo == 0 ? 1 : cielo / (float) (bloque + cielo), r = (abgr & 255) / 255F, g = (abgr >> 8 & 255) / 255F, b = (abgr >> 16 & 255) / 255F; r = r * Mth.lerp(t, L.blockFactor, L.skyLightColor.x) + L.ambientColor.x; g = g * Mth.lerp(t, L.blockFactor, L.skyLightColor.y) + L.ambientColor.y; b = b * Mth.lerp(t, L.blockFactor, L.skyLightColor.z) + L.ambientColor.z;
        if (base != 0) { float x = (base >> 16 & 255) / 255F, y = (base >> 8 & 255) / 255F, z = (base & 255) / 255F; r = java.lang.Math.max(r, x + r * (1 - x) / 2); g = java.lang.Math.max(g, y + g * (1 - y) / 2); b = java.lang.Math.max(b, z + b * (1 - z) / 2); } return abgr & 0xFF000000 | (int) (Mth.clamp(b, 0, 1) * 255) << 16 | (int) (Mth.clamp(g, 0, 1) * 255) << 8 | (int) (Mth.clamp(r, 0, 1) * 255); } }
