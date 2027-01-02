package ar.hombrosafio.cliente;

import ar.hombrosafio.Contenido;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

public final class Cliente implements ClientModInitializer {
    /** Cielo fijo: el color de la niebla no cambia con la hora. */
    private static final class Cielo extends DimensionSpecialEffects {
        Cielo(float nubes, boolean suelo, SkyType t, boolean nether) { super(nubes, suelo, t, false, nether); }
        @Override public Vec3 getBrightnessDependentFogColor(Vec3 c, float b) { return c; }
        @Override public boolean isFoggyAt(int x, int z) { return false; }
        @Override public float[] getSunriseColor(float a, float b) { return null; }
    }
    @Override public void onInitializeClient() {
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.id("limbo"), new Cielo(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE, true));
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.id("selva_ancestral"), new Cielo(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE, true));
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.id("red_planet"), new Cielo(Float.NaN, false, DimensionSpecialEffects.SkyType.NORMAL, false));
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.id("thalassa"), new Cielo(192.33F, false, DimensionSpecialEffects.SkyType.NORMAL, false));
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.id("space"), new Cielo(Float.NaN, false, DimensionSpecialEffects.SkyType.NORMAL, false));
        DimensionRenderingRegistry.registerDimensionEffects(Contenido.viejo("jurassic"), new DimensionSpecialEffects.OverworldEffects());
        for (String n : new String[]{"pale_crystal_cluster", "resin_leaves", "pod_leaves", "cycad_leaves", "jurassic_fern", "horsetail", "glow_mushroom", "ancestral_flower", "jurassic_vine", "rope", "ancestral_dung", "resin_fruit_crop", "pod_fruit_crop", "melon_crop", "gleba_canopy", "gleba_grass", "gleba_claws", "gleba_organic_egg", "dilithium_torch", "gleba_landing_deck",
            "primitive_sequoia_leaves", "jurassic_palm_leaves", "tree_fern_leaves", "ancestral_araucaria_leaves", "amber_tree_leaves", "giant_cycad_leaves"}) BlockRenderLayerMap.INSTANCE.putBlock(Contenido.bloque(n), RenderType.cutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(Contenido.bloque("gleba_bud"), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(Contenido.bloque("limbo_exit"), RenderType.translucent());
        FluidRenderHandlerRegistry.INSTANCE.register(Contenido.LIMBO.quieta, Contenido.LIMBO.corre, new SimpleFluidRenderHandler(SimpleFluidRenderHandler.WATER_STILL, SimpleFluidRenderHandler.WATER_FLOWING, SimpleFluidRenderHandler.WATER_OVERLAY) {
            @Override public int getFluidColor(net.minecraft.world.level.BlockAndTintGetter v, net.minecraft.core.BlockPos p, net.minecraft.world.level.material.FluidState s) { return v != null && p != null ? BiomeColors.getAverageWaterColor(v, p) : 0x6C258E; }
        });
        FluidRenderHandlerRegistry.INSTANCE.register(Contenido.GLEBA.quieta, Contenido.GLEBA.corre, new SimpleFluidRenderHandler(Contenido.id("block/gleba_water_still"), Contenido.id("block/gleba_water_flow")));
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), Contenido.LIMBO.quieta, Contenido.LIMBO.corre, Contenido.GLEBA.quieta, Contenido.GLEBA.corre);
        if (Boolean.getBoolean("hombro.fotos")) Fotos.arranca();
    }
}
