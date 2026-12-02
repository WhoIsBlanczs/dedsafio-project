package net.ruleta.client.fx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

/**
 * Lo que en 1.21.1 era un ShaderInstance de los efectos: guarda los valores de los uniforms (que en 26.3 van todos en el
 * bloque std140 FxParams, ver tools_guia/fxshaders.py) y las texturas, con los mismos nombres que antes.
 */
public final class FxShader {
   private static final Map<String, FxShader> CACHE = new HashMap<>();
   private static final FxShader.Uniform NADA = new FxShader.Uniform(null, -1, 0);

   final String nombre;
   final Identifier id;
   final String[] texturas;
   private final Map<String, FxShader.Uniform> uniforms = new LinkedHashMap<>();
   final float[] valores;
   final int bytes;
   final Map<String, Textura> enlazadas = new HashMap<>();
   private final FxShader.Uniform modelView;
   private final FxShader.Uniform proyeccion;

   private FxShader(String nombre) {
      this.nombre = nombre;
      this.id = Identifier.fromNamespaceAndPath("ruleta", "core/fx/" + nombre);
      this.texturas = FxLayouts.TEXTURAS.get(nombre);
      int off = 0;
      for (String d : FxLayouts.UNIFORMS.get(nombre)) {
         String[] p = d.split(" ");
         int tam;
         int alin;
         switch (p[0]) {
            case "float" -> { tam = 4; alin = 4; }
            case "vec2" -> { tam = 8; alin = 8; }
            case "vec3" -> { tam = 12; alin = 16; }
            case "vec4" -> { tam = 16; alin = 16; }
            case "mat4" -> { tam = 64; alin = 16; }
            default -> throw new IllegalStateException("tipo de uniform " + p[0]);
         }
         off = (off + alin - 1) / alin * alin;
         this.uniforms.put(p[1], new FxShader.Uniform(this, off / 4, tam / 4));
         off += tam;
      }
      this.bytes = Math.max(16, (off + 15) / 16 * 16);
      this.valores = new float[this.bytes / 4];
      this.modelView = this.uniforms.getOrDefault("ModelViewMat", NADA);
      this.proyeccion = this.uniforms.getOrDefault("ProjMat", NADA);
   }

   /** El shader convertido con ese nombre (assets/ruleta/shaders/core/fx/nombre.vsh/.fsh). */
   public static FxShader de(String nombre) {
      return CACHE.computeIfAbsent(nombre, FxShader::new);
   }

   public FxShader.Uniform safeGetUniform(String nombre) {
      return this.uniforms.getOrDefault(nombre, NADA);
   }

   public FxShader.Uniform getUniform(String nombre) {
      return this.uniforms.get(nombre);
   }

   /** Textura para un sampler: un FxTarget (su color), una textura del juego (Identifier) o una vista ya hecha. */
   public void setSampler(String nombre, Object textura) {
      if (textura == null) {
         this.enlazadas.remove(nombre);
      } else if (textura instanceof FxTarget t) {
         this.enlazadas.put(nombre, new Textura(t.colorView(), lineal()));
      } else if (textura instanceof GpuTextureView v) {
         this.enlazadas.put(nombre, new Textura(v, lineal()));
      } else if (textura instanceof Textura t) {
         this.enlazadas.put(nombre, t);
      } else if (textura instanceof Identifier i) {
         AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(i);
         this.enlazadas.put(nombre, new Textura(tex.getTextureView(), tex.getSampler()));
      } else {
         throw new IllegalArgumentException("textura " + textura);
      }
   }

   public static GpuSampler lineal() {
      return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
   }

   public static GpuSampler cercano() {
      return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
   }

   ByteBuffer empaquetar(Matrix4fc mv, Matrix4fc proy) {
      this.modelView.set(mv);
      this.proyeccion.set(proy);
      ByteBuffer b = ByteBuffer.allocateDirect(this.bytes).order(ByteOrder.nativeOrder());
      for (float v : this.valores) {
         b.putFloat(v);
      }
      b.flip();
      return b;
   }

   public record Textura(GpuTextureView vista, GpuSampler muestreo) {
   }

   public static final class Uniform {
      private final FxShader sh;
      private final int i;
      private final int n;

      Uniform(FxShader sh, int i, int n) {
         this.sh = sh;
         this.i = i;
         this.n = n;
      }

      private void poner(int k, float v) {
         if (this.sh != null && k < this.n) {
            this.sh.valores[this.i + k] = v;
         }
      }

      public void set(float a) {
         this.poner(0, a);
      }

      public void set(int a) {
         this.poner(0, a);
      }

      public void set(float a, float b) {
         this.poner(0, a);
         this.poner(1, b);
      }

      public void set(float a, float b, float c) {
         this.poner(0, a);
         this.poner(1, b);
         this.poner(2, c);
      }

      public void set(float a, float b, float c, float d) {
         this.poner(0, a);
         this.poner(1, b);
         this.poner(2, c);
         this.poner(3, d);
      }

      public void set(Matrix4fc m) {
         if (this.sh != null && this.n == 16) {
            m.get(this.sh.valores, this.i);
         }
      }

      public void set(Matrix4f m) {
         this.set((Matrix4fc)m);
      }
   }
}
