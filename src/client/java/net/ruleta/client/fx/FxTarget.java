package net.ruleta.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Minecraft;

/** Una textura donde dibujar o copiar (lo que antes era un TextureTarget con su id de OpenGL). */
public final class FxTarget {
   private static final int USO = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING
      | GpuTexture.USAGE_RENDER_ATTACHMENT;
   public final String nombre;
   public int width;
   public int height;
   private final GpuFormat formatoColor;
   private final GpuFormat formatoProf;
   private GpuTexture color;
   private GpuTextureView colorView;
   private GpuTexture prof;
   private GpuTextureView profView;

   public FxTarget(String nombre, int ancho, int alto, GpuFormat color, GpuFormat prof) {
      this.nombre = nombre;
      this.formatoColor = color;
      this.formatoProf = prof;
      this.crear(ancho, alto);
   }

   /** Igual que la pantalla principal (mismos formatos), con o sin profundidad. */
   public static FxTarget comoPantalla(String nombre, boolean conProfundidad) {
      RenderTarget p = principal();
      return new FxTarget(nombre, p.width, p.height, p.getColorTexture().getFormat(), conProfundidad ? p.getDepthTexture().getFormat() : null);
   }

   public static FxTarget rgba(String nombre, int ancho, int alto) {
      return new FxTarget(nombre, ancho, alto, principal().getColorTexture().getFormat(), null);
   }

   public static RenderTarget principal() {
      return Minecraft.getInstance().gameRenderer.mainRenderTarget();
   }

   private void crear(int ancho, int alto) {
      GpuDevice d = RenderSystem.getDevice();
      this.width = ancho;
      this.height = alto;
      if (this.formatoColor != null) {
         this.color = d.createTexture(() -> this.nombre + " / color", USO, this.formatoColor, ancho, alto, 1, 1);
         this.colorView = d.createTextureView(this.color);
      }

      if (this.formatoProf != null) {
         this.prof = d.createTexture(() -> this.nombre + " / prof", USO, this.formatoProf, ancho, alto, 1, 1);
         this.profView = d.createTextureView(this.prof);
      }
   }

   public void resize(int ancho, int alto) {
      this.destroyBuffers();
      this.crear(ancho, alto);
   }

   /** Mismo tamaño que la pantalla principal. */
   public void igualarPantalla() {
      RenderTarget p = principal();
      if (p.width != this.width || p.height != this.height) {
         this.resize(p.width, p.height);
      }
   }

   public void destroyBuffers() {
      if (this.colorView != null) {
         this.colorView.close();
         this.colorView = null;
      }

      if (this.color != null) {
         this.color.close();
         this.color = null;
      }

      if (this.profView != null) {
         this.profView.close();
         this.profView = null;
      }

      if (this.prof != null) {
         this.prof.close();
         this.prof = null;
      }
   }

   public GpuTexture color() {
      return this.color;
   }

   public GpuTextureView colorView() {
      return this.colorView;
   }

   public GpuTexture prof() {
      return this.prof;
   }

   public GpuTextureView profView() {
      return this.profView;
   }

   public FxShader.Textura texturaProf() {
      return new FxShader.Textura(this.profView, FxShader.cercano());
   }

   /** Copia el color de la pantalla principal. */
   public void copiarColorDePantalla() {
      RenderTarget p = principal();
      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(p.getColorTexture(), this.color, 0, 0, 0, 0, 0, this.width, this.height);
   }

   public void copiarProfDePantalla() {
      RenderTarget p = principal();
      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(p.getDepthTexture(), this.prof, 0, 0, 0, 0, 0, this.width, this.height);
   }

   /** Devuelve la profundidad guardada a la pantalla principal. */
   public void devolverProfAPantalla() {
      RenderTarget p = principal();
      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(this.prof, p.getDepthTexture(), 0, 0, 0, 0, 0, this.width, this.height);
   }

   /** Copia este color dentro de otro, en (x, y). */
   public void copiarColorA(FxTarget destino, int x, int y) {
      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(this.color, destino.color, 0, x, y, 0, 0, this.width, this.height);
   }

   public void limpiar(float r, float g, float b, float a) {
      RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.color, new org.joml.Vector4f(r, g, b, a));
   }
}
