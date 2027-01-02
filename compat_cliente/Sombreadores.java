package ar.hombrosafio.compat.cliente;
import java.util.*;
import java.util.function.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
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
/** Carga los shaders propios (assets/.../shaders/core/NOMBRE.json los escribe recursos.py). */
public final class Sombreadores { static final Map<ResourceLocation, ShaderInstance> HECHOS = new HashMap<>(); record Uno(ResourceLocation id, com.mojang.blaze3d.vertex.VertexFormat f) { } static final List<Uno> TODOS = new ArrayList<>();
    static ResourceLocation id(RenderPipeline p) { return p.frag.withPath(p.frag.getPath().substring(p.frag.getPath().lastIndexOf('/') + 1) + (p.def.contains("ADDITIVE") && p.frag.getPath().endsWith("_fx") ? "_additive" : "")); } public static ShaderInstance de(RenderPipeline p) { return HECHOS.get(id(p)); }
    public static void registra() { net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(c -> { VertexFormat S = DefaultVertexFormat.POSITION, T = DefaultVertexFormat.POSITION_TEX_COLOR; uno(c, "dedsafio4remake:rift_sky", S); uno(c, "hombrosafio:ritual_sky", S); uno(c, "hombrosafio:mission_pedestal_sky", S); uno(c, "hombrosafio:orbit_sky", S); uno(c, "hombrosafio:limbo_sky", S); uno(c, "hombrosafio:ritual_fx", T); uno(c, "hombrosafio:ritual_fx_additive", T); uno(c, "hombrosafio:mission_pedestal_fx", T); uno(c, "hombrosafio:mission_pedestal_fx_additive", T); uno(c, "hombrosafio:meteor_trail", T); uno(c, "hombrosafio:tornado_vortex", T); uno(c, "hombrosafio:meteor_core", METEORO); }); }
    public static final VertexFormat METEORO = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("UV0", VertexFormatElement.UV0).add("Color", VertexFormatElement.COLOR).add("Normal", VertexFormatElement.NORMAL).padding(1).build();
    static void uno(net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.RegistrationContext c, String s, VertexFormat f) throws java.io.IOException { ResourceLocation i = ResourceLocation.parse(s); c.register(i, f, x -> HECHOS.put(i, x)); } }
