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
/** Descripcion de una tuberia de dibujo con la forma de la 26.x; RenderTypes26 y CuboCielo la convierten. */
public final class RenderPipeline { ResourceLocation id, vert, frag; BlendFunction mezcla; boolean profundidad = true, escribe = true, culling = true; com.mojang.blaze3d.vertex.VertexFormat formato; String def = ""; RenderPipeline() { }
    public static final class Snippet { final RenderPipeline p; Snippet(RenderPipeline p) { this.p = p; } } public static Builder builder(Snippet... s) { Builder b = new Builder(); for (Snippet x : s) b.copia(x.p); return b; }
    public static final class Builder { RenderPipeline p = new RenderPipeline(); void copia(RenderPipeline o) { if (o.vert != null) p.vert = o.vert; if (o.frag != null) p.frag = o.frag; if (o.mezcla != null) p.mezcla = o.mezcla; p.profundidad = o.profundidad; p.escribe = o.escribe; p.culling = o.culling; if (o.formato != null) p.formato = o.formato; p.def += o.def; }
        public Builder withLocation(ResourceLocation i) { p.id = i; return this; } public Builder withVertexShader(ResourceLocation i) { p.vert = i; return this; } public Builder withFragmentShader(ResourceLocation i) { p.frag = i; return this; } public Builder withColorTargetState(ColorTargetState c) { p.mezcla = c.m(); return this; } public Builder withDepthStencilState(DepthStencilState d) { p.profundidad = d.c() != CompareOp.ALWAYS; p.escribe = d.e(); return this; } public Builder withCull(boolean b) { p.culling = b; return this; } public Builder withVertexBinding(int n, com.mojang.blaze3d.vertex.VertexFormat f) { p.formato = f; return this; } public Builder withPrimitiveTopology(PrimitiveTopology t) { return this; } public Builder withBindGroupLayout(Object o) { return this; } public Builder withShaderDefine(String s) { p.def += "|" + s; return this; } public Builder withSampler(String s) { return this; } public Snippet buildSnippet() { return new Snippet(p); } public RenderPipeline build() { return p; } } }
