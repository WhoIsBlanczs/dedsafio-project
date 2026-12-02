package net.ruleta.client.fx;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;

import net.minecraft.resources.Identifier;

/**
 * Dibujo inmediato de los efectos (lo que antes era Tesselator + BufferUploader.drawWithShader): cada draw sube sus vértices
 * y sus uniforms a la memoria temporal de la GPU y lo pinta en su propio render pass sobre la pantalla (o el FxTarget
 * puesto con RS.bindWrite), con un pipeline hecho a medida del estado de RS.
 */
public final class Fx {
   private static final Logger LOG = LoggerFactory.getLogger("ruletafanproject");
   private static final ByteBufferBuilder MEMORIA = new ByteBufferBuilder(786432);
   private static final Map<Clave, RenderPipeline> PIPELINES = new HashMap<>();
   private static final Set<String> FALLADOS = new HashSet<>();
   private static FxTarget vacia;

   private Fx() {
   }

   /** Como Tesselator.getInstance().begin(modo, formato). */
   public static Fx.Malla begin(PrimitiveTopology modo, VertexFormat formato) {
      return new Fx.Malla(new BufferBuilder(MEMORIA, modo, formato));
   }

   /** Como BufferUploader.drawWithShader(malla). */
   public static void draw(MeshData m) {
      if (m == null) {
         return;
      }

      try (m) {
         dibujar(m);
      } catch (RuntimeException e) {
         FxShader sh = RS.shader;
         String n = sh == null ? "?" : sh.nombre;
         if (FALLADOS.add("draw " + n)) {
            LOG.error("Efecto {}: no se pudo dibujar", n, e);
         }
      }
   }

   private static void dibujar(MeshData m) {
      FxShader sh = RS.shader;
      if (sh == null) {
         return;
      }

      MeshData.DrawState ds = m.drawState();
      FxTarget dest = RS.destino;
      RenderTarget principal = FxTarget.principal();
      GpuTextureView color = dest == null ? principal.getColorTextureView() : dest.colorView();
      GpuTextureView prof = dest == null ? principal.getDepthTextureView() : dest.profView();
      GpuFormat formato = dest == null ? principal.getColorTexture().getFormat() : dest.color().getFormat();
      Clave clave = new Clave(
         sh.nombre, ds.format(), ds.primitiveTopology(), RS.mezcla, RS.src, RS.dst, RS.srcA, RS.dstA, RS.profundidad, RS.escribirProf, RS.caras,
         formato, prof != null, RS.mascara
      );
      RenderPipeline p = PIPELINES.computeIfAbsent(clave, Fx::crear);
      CompiledRenderPipeline cp;
      try {
         cp = RenderSystem.getCompiledPipelineNullable(p);
      } catch (RuntimeException e) {
         cp = null;
      }

      if (cp == null) {
         if (FALLADOS.add(sh.nombre)) {
            LOG.error("Efecto {}: el shader no compiló, no se dibuja", sh.nombre);
         }

         return;
      }

      FxShader.Textura[] tex = new FxShader.Textura[sh.texturas.length];
      for (int i = 0; i < tex.length; i++) {
         tex[i] = sh.enlazadas.get(sh.texturas[i]);
         if (tex[i] == null) {
            tex[i] = vacia();
         }
      }

      CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice vertices = enc.transientMemory().uploadGpu(m.vertexBuffer(), 16L, GpuBuffer.USAGE_VERTEX);
      GpuBufferSlice params = enc.transientMemory().uploadGpu(sh.empaquetar(RS.getModelViewStack(), RS.getProjectionMatrix()), 256L, GpuBuffer.USAGE_UNIFORM);
      try (RenderPass pass = prof != null
            ? enc.createRenderPass(() -> "ruleta " + sh.nombre, color, Optional.empty(), prof, OptionalDouble.empty())
            : enc.createRenderPass(() -> "ruleta " + sh.nombre, color, Optional.empty())) {
         pass.setPipeline(cp);
         pass.setUniform("FxParams", params);
         for (int i = 0; i < tex.length; i++) {
            pass.setUniform(sh.texturas[i], tex[i].vista(), tex[i].muestreo());
         }

         pass.setVertexBuffer(0, vertices);
         if (ds.primitiveTopology() == PrimitiveTopology.QUADS) {
            RenderSystem.AutoStorageIndexBuffer idx = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer ib = idx.getBuffer(ds.indexCount());
            pass.setIndexBuffer(ib, idx.type());
            pass.drawIndexed(ds.indexCount(), 1, 0, 0, 0);
         } else {
            pass.draw(ds.vertexCount(), 1, 0, 0);
         }
      }
   }

   private static FxShader.Textura vacia() {
      if (vacia == null) {
         vacia = FxTarget.rgba("ruleta fx vacia", 4, 4);
         vacia.limpiar(0.0F, 0.0F, 0.0F, 0.0F);
      }

      return new FxShader.Textura(vacia.colorView(), FxShader.lineal());
   }

   private static RenderPipeline crear(Clave c) {
      BindGroupLayout.Builder grupo = BindGroupLayout.builder().withUniform("FxParams", UniformType.UNIFORM_BUFFER);
      for (String t : FxShader.de(c.shader()).texturas) {
         grupo.withUniform(t, UniformType.COMBINED_IMAGE_SAMPLER);
      }

      Optional<BlendFunction> mezcla = c.mezcla() ? Optional.of(new BlendFunction(c.src(), c.dst(), c.srcA(), c.dstA())) : Optional.empty();
      RenderPipeline.Builder b = RenderPipeline.builder()
         .withLocation(Identifier.fromNamespaceAndPath("ruleta", "pipeline/fx/" + c.shader() + "/" + Integer.toHexString(c.hashCode())))
         .withVertexShader(FxShader.de(c.shader()).id)
         .withFragmentShader(FxShader.de(c.shader()).id)
         .withBindGroupLayout(grupo.build())
         .withVertexBinding(0, c.formato())
         .withPrimitiveTopology(c.modo())
         .withCull(c.caras())
         .withColorTargetState(new ColorTargetState(mezcla, c.formatoColor(), c.mascara()));
      if (c.conProf()) {
         b.withDepthStencilState(new DepthStencilState(c.prof() ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, c.escribir()));
      } else {
         b.withDepthStencilState(Optional.empty());
      }

      List<VertexFormatElement> el = c.formato().getElements();
      for (int i = 0; i < el.size(); i++) {
         b.withShaderDefine("FX_ATTR_" + el.get(i).name().toUpperCase(java.util.Locale.ROOT), i);
      }

      return b.build();
   }

   /** Un cuadrado a pantalla completa (de -1 a 1) con el shader y el estado de RS, con proyección y vista en identidad. */
   public static void pantalla() {
      Matrix4f proy = new Matrix4f(RS.getProjectionMatrix());
      RS.getModelViewStack().pushMatrix();
      RS.getModelViewStack().identity();
      RS.setProjectionMatrix(new Matrix4f(), null);
      Fx.Malla b = begin(PrimitiveTopology.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR);
      b.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
      b.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
      b.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
      b.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
      draw(b.buildOrThrow());
      RS.getModelViewStack().popMatrix();
      RS.setProjectionMatrix(proy, null);
   }

   private record Clave(
      String shader,
      VertexFormat formato,
      PrimitiveTopology modo,
      boolean mezcla,
      BlendFactor src,
      BlendFactor dst,
      BlendFactor srcA,
      BlendFactor dstA,
      boolean prof,
      boolean escribir,
      boolean caras,
      GpuFormat formatoColor,
      boolean conProf,
      int mascara
   ) {
   }

   /** Lo que antes era el BufferBuilder del Tesselator: mismos métodos, devuelve la malla para dibujarla con Fx.draw. */
   public static final class Malla {
      private final BufferBuilder b;
      private final Vector3f tmp = new Vector3f();

      Malla(BufferBuilder b) {
         this.b = b;
      }

      public Fx.Malla addVertex(float x, float y, float z) {
         this.b.addVertex(x, y, z);
         return this;
      }

      public Fx.Malla addVertex(Matrix4f m, float x, float y, float z) {
         m.transformPosition(x, y, z, this.tmp);
         this.b.addVertex(this.tmp.x, this.tmp.y, this.tmp.z);
         return this;
      }

      public Fx.Malla setColor(float r, float g, float bl, float a) {
         this.b.setColor(
            Math.round(Math.clamp(r, 0.0F, 1.0F) * 255.0F),
            Math.round(Math.clamp(g, 0.0F, 1.0F) * 255.0F),
            Math.round(Math.clamp(bl, 0.0F, 1.0F) * 255.0F),
            Math.round(Math.clamp(a, 0.0F, 1.0F) * 255.0F)
         );
         return this;
      }

      public Fx.Malla setColor(int r, int g, int bl, int a) {
         this.b.setColor(r, g, bl, a);
         return this;
      }

      public Fx.Malla setColor(int argb) {
         this.b.setColor(argb);
         return this;
      }

      public Fx.Malla setUv(float u, float v) {
         this.b.setUv(u, v);
         return this;
      }

      public MeshData buildOrThrow() {
         return this.b.build();
      }

      public MeshData build() {
         return this.b.build();
      }
   }
}
