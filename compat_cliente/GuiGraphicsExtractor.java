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
/** Dibujo de interfaz con los nombres de la 26.x. */
public final class GuiGraphicsExtractor { public final GuiGraphics g; private final Pila2D p;
    public GuiGraphicsExtractor(GuiGraphics g) { this.g = g; p = new Pila2D(g.pose()); }
    public Pila2D pose() { return p; } public int guiWidth() { return g.guiWidth(); } public int guiHeight() { return g.guiHeight(); }
    public void fill(int a, int b, int c, int d, int k) { g.fill(a, b, c, d, k); } public void fill(RenderPipelines.Tipo t, int a, int b, int c, int d, int k) { g.fill(a, b, c, d, k); } public void fillGradient(int a, int b, int c, int d, int k, int q) { g.fillGradient(a, b, c, d, k, q); } public void outline(int x, int y, int w, int h, int k) { g.renderOutline(x, y, w, h, k); } public void horizontalLine(int a, int b, int y, int k) { g.hLine(a, b, y, k); } public void verticalLine(int x, int a, int b, int k) { g.vLine(x, a, b, k); }
    private static boolean nada(int k) { return (k >>> 24) < 4; }
    public void text(Font f, String s, int x, int y, int k) { text(f, s, x, y, k, true); } public void text(Font f, String s, int x, int y, int k, boolean b) { if (s != null && !nada(k)) g.drawString(f, s, x, y, k, b); }
    public void text(Font f, Component s, int x, int y, int k) { text(f, s, x, y, k, true); } public void text(Font f, Component s, int x, int y, int k, boolean b) { if (!nada(k)) g.drawString(f, s, x, y, k, b); }
    public void text(Font f, FormattedCharSequence s, int x, int y, int k) { text(f, s, x, y, k, true); } public void text(Font f, FormattedCharSequence s, int x, int y, int k, boolean b) { if (!nada(k)) g.drawString(f, s, x, y, k, b); }
    public void centeredText(Font f, String s, int x, int y, int k) { text(f, s, x - f.width(s) / 2, y, k); } public void centeredText(Font f, Component s, int x, int y, int k) { text(f, s, x - f.width(s) / 2, y, k); } public void centeredText(Font f, FormattedCharSequence s, int x, int y, int k) { text(f, s, x - f.width(s) / 2, y, k); }
    public void textWithWordWrap(Font f, net.minecraft.network.chat.FormattedText t, int x, int y, int w, int k) { textWithWordWrap(f, t, x, y, w, k, true); } public void textWithWordWrap(Font f, net.minecraft.network.chat.FormattedText t, int x, int y, int w, int k, boolean b) { for (FormattedCharSequence s : f.split(t, w)) { text(f, s, x, y, k, b); y += 9; } }
    public void blit(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, float u, float v, int w, int h, int tw, int th) { blit(t, r, x, y, u, v, w, h, w, h, tw, th, -1); } public void blit(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, float u, float v, int w, int h, int tw, int th, int k) { blit(t, r, x, y, u, v, w, h, w, h, tw, th, k); } public void blit(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, float u, float v, int w, int h, int rw, int rh, int tw, int th) { blit(t, r, x, y, u, v, w, h, rw, rh, tw, th, -1); }
    public void blit(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, float u, float v, int w, int h, int rw, int rh, int tw, int th, int k) { g.flush(); mezcla(t == RenderPipelines.Tipo.ADITIVO); g.setColor((k >> 16 & 255) / 255F, (k >> 8 & 255) / 255F, (k & 255) / 255F, (k >>> 24) / 255F); g.blit(r, x, y, w, h, u, v, rw, rh, tw, th); g.setColor(1, 1, 1, 1); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); com.mojang.blaze3d.systems.RenderSystem.disableBlend(); }
    /** Textura entera entre dos esquinas (x0, y0, x1, y1) con UV. */
    public void blit(ResourceLocation r, int a, int b, int c, int d, float u0, float u1, float v0, float v1) { g.flush(); com.mojang.blaze3d.systems.RenderSystem.enableBlend(); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, r); com.mojang.blaze3d.systems.RenderSystem.setShader(GameRenderer::getPositionTexShader); Matrix4f m = g.pose().last().pose(); BufferBuilder q = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX); q.addVertex(m, a, b, 0).setUv(u0, v0); q.addVertex(m, a, d, 0).setUv(u0, v1); q.addVertex(m, c, d, 0).setUv(u1, v1); q.addVertex(m, c, b, 0).setUv(u1, v0); BufferUploader.drawWithShader(q.buildOrThrow()); com.mojang.blaze3d.systems.RenderSystem.disableBlend(); }
    public void blitSprite(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, int w, int h) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.blitSprite(r, x, y, w, h); } public void blitSprite(RenderPipelines.Tipo t, ResourceLocation r, int x, int y, int w, int h, int k) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.setColor((k >> 16 & 255) / 255F, (k >> 8 & 255) / 255F, (k & 255) / 255F, (k >>> 24) / 255F); g.blitSprite(r, x, y, w, h); g.setColor(1, 1, 1, 1); }
    public void item(ItemStack s, int x, int y) { g.renderItem(s, x, y); } public void fakeItem(ItemStack s, int x, int y) { g.renderFakeItem(s, x, y); } public void itemDecorations(Font f, ItemStack s, int x, int y) { g.renderItemDecorations(f, s, x, y); } public void itemDecorations(Font f, ItemStack s, int x, int y, String t) { g.renderItemDecorations(f, s, x, y, t); }
    public void enableScissor(int a, int b, int c, int d) { Matrix4f m = g.pose().last().pose(); g.enableScissor((int) (a * m.m00() + m.m30()), (int) (b * m.m11() + m.m31()), (int) Math.ceil(c * m.m00() + m.m30()), (int) Math.ceil(d * m.m11() + m.m31())); } public void disableScissor() { g.disableScissor(); } public void nextStratum() { g.flush(); g.pose().translate(0, 0, 200); }
    public void setTooltipForNextFrame(Font f, Component c, int x, int y) { luego(() -> g.renderTooltip(f, c, x, y)); } public void setTooltipForNextFrame(Font f, ItemStack s, int x, int y) { luego(() -> g.renderTooltip(f, s, x, y)); } public void setTooltipForNextFrame(Font f, List<FormattedCharSequence> s, int x, int y) { luego(() -> g.renderTooltip(f, s, x, y)); } public void setComponentTooltipForNextFrame(Font f, List<Component> s, int x, int y) { luego(() -> g.renderComponentTooltip(f, s, x, y)); } public void setTooltipForNextFrame(Font f, List<Component> s, Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> o, int x, int y) { luego(() -> g.renderTooltip(f, s, o, x, y)); }
    private static void mezcla(boolean suma) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); if (suma) com.mojang.blaze3d.systems.RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); else com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); }
    /** Cuadrados sueltos (4 puntos cada uno) con color por punto y textura opcional. */
    public void malla(ResourceLocation r, boolean suma, float[] xy, float[] uv, int[] col, int n) { g.flush(); mezcla(suma); com.mojang.blaze3d.systems.RenderSystem.disableCull(); Matrix4f m = g.pose().last().pose(); BufferBuilder q = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, r == null ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR); for (int i = 0; i < n; i++) { VertexConsumer v = q.addVertex(m, xy[i * 2], xy[i * 2 + 1], 0); if (r != null) v.setUv(uv[i * 2], uv[i * 2 + 1]); v.setColor(col[i]); } if (r == null) com.mojang.blaze3d.systems.RenderSystem.setShader(GameRenderer::getPositionColorShader); else { com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, r); com.mojang.blaze3d.systems.RenderSystem.setShader(GameRenderer::getPositionTexColorShader); } BufferUploader.drawWithShader(q.buildOrThrow()); com.mojang.blaze3d.systems.RenderSystem.enableCull(); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); com.mojang.blaze3d.systems.RenderSystem.disableBlend(); }
    private Runnable globo; private void luego(Runnable r) { globo = r; } public void termina() { if (globo != null) { Runnable r = globo; globo = null; r.run(); } } }
