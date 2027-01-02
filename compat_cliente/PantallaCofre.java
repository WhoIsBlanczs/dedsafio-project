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
public abstract class PantallaCofre<T extends net.minecraft.world.inventory.AbstractContainerMenu> extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<T> { protected PantallaCofre(T m, net.minecraft.world.entity.player.Inventory i, Component t) { super(m, i, t); } protected PantallaCofre(T m, net.minecraft.world.entity.player.Inventory i, Component t, int ancho, int alto) { super(m, i, t); imageWidth = ancho; imageHeight = alto; inventoryLabelY = alto - 94; }
    public boolean keyPressed(KeyEvent e) { return super.keyPressed(e.tecla(), e.codigo(), e.mod()); } @Override public boolean keyPressed(int a, int b, int c) { return keyPressed(new KeyEvent(a, b, c)); } public boolean keyReleased(KeyEvent e) { return super.keyReleased(e.tecla(), e.codigo(), e.mod()); } @Override public boolean keyReleased(int a, int b, int c) { return keyReleased(new KeyEvent(a, b, c)); }
    public boolean charTyped(CharacterEvent e) { return super.charTyped((char) e.codepoint(), e.modifiers()); } @Override public boolean charTyped(char a, int b) { return charTyped(new CharacterEvent(a, b)); }
    private static long ultimo; public boolean mouseClicked(MouseButtonEvent e, boolean doble) { return super.mouseClicked(e.x(), e.y(), e.button()); } @Override public boolean mouseClicked(double x, double y, int b) { long t = System.currentTimeMillis(); boolean d = t - ultimo < 250; ultimo = t; return mouseClicked(new MouseButtonEvent(x, y, b), d); } public boolean mouseReleased(MouseButtonEvent e) { return super.mouseReleased(e.x(), e.y(), e.button()); } @Override public boolean mouseReleased(double x, double y, int b) { return mouseReleased(new MouseButtonEvent(x, y, b)); } public boolean mouseDragged(MouseButtonEvent e, double a, double b) { return super.mouseDragged(e.x(), e.y(), e.button(), a, b); } @Override public boolean mouseDragged(double x, double y, int b, double c, double d) { return mouseDragged(new MouseButtonEvent(x, y, b), c, d); }
    @Override public void render(GuiGraphics g, int x, int y, float p) { GuiGraphicsExtractor e = new GuiGraphicsExtractor(g); extractBackground(e, x, y, p); extractRenderState(e, x, y, p); e.termina(); } @Override public void renderBackground(GuiGraphics g, int x, int y, float p) { }
    public void extractBackground(GuiGraphicsExtractor e, int x, int y, float p) { renderTransparentBackground(e.g); } public void extractRenderState(GuiGraphicsExtractor e, int x, int y, float p) { extractContents(e, x, y, p); extractTooltip(e, x, y); } public void extractContents(GuiGraphicsExtractor e, int x, int y, float p) { super.render(e.g, x, y, p); } protected void extractTooltip(GuiGraphicsExtractor e, int x, int y) { renderTooltip(e.g, x, y); }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) { extractLabels(new GuiGraphicsExtractor(g), x, y); } protected void extractLabels(GuiGraphicsExtractor e, int x, int y) { super.renderLabels(e.g, x, y); } @Override protected void renderBg(GuiGraphics g, float p, int x, int y) { }
}
