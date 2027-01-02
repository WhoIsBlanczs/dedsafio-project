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
/** Puente de llamadas de cliente que cambiaron de nombre. */
public final class C { public static void rotateDegrees(PoseStack p, Axis a, float g) { p.mulPose(a.rotationDegrees(g)); } public static void rotate(PoseStack p, Axis a, float g) { p.mulPose(a.rotation(g)); } public static void rotateDegrees(PoseStack p, Axis a, double g) { p.mulPose(a.rotationDegrees((float) g)); }
    public static boolean keyPressed(net.minecraft.client.gui.components.events.GuiEventListener l, KeyEvent e) { return l.keyPressed(e.tecla(), e.codigo(), e.mod()); } public static boolean keyReleased(net.minecraft.client.gui.components.events.GuiEventListener l, KeyEvent e) { return l.keyReleased(e.tecla(), e.codigo(), e.mod()); } public static boolean charTyped(net.minecraft.client.gui.components.events.GuiEventListener l, CharacterEvent e) { return l.charTyped((char) e.codepoint(), e.modifiers()); } public static boolean mouseClicked(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e, boolean d) { return l.mouseClicked(e.x(), e.y(), e.button()); } public static boolean mouseReleased(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e) { return l.mouseReleased(e.x(), e.y(), e.button()); } public static boolean mouseDragged(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e, double a, double b) { return l.mouseDragged(e.x(), e.y(), e.button(), a, b); }
    public static boolean matches(net.minecraft.client.KeyMapping k, KeyEvent e) { return k.matches(e.tecla(), e.codigo()); } public static boolean matchesMouse(net.minecraft.client.KeyMapping k, MouseButtonEvent e) { return k.matchesMouse(e.button()); }
    public static net.minecraft.client.Camera mainCamera(GameRenderer g) { return g.getMainCamera(); } public static Vec3 position(net.minecraft.client.Camera c) { return c.getPosition(); } public static float xRot(net.minecraft.client.Camera c) { return c.getXRot(); } public static float yRot(net.minecraft.client.Camera c) { return c.getYRot(); } public static Entity entity(net.minecraft.client.Camera c) { return c.getEntity(); } public static float getFov(net.minecraft.client.Camera c) { return Minecraft.getInstance().options.fov().get(); }
    public static com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget(GameRenderer g) { return Minecraft.getInstance().getMainRenderTarget(); }
    public static void extractRenderState(net.minecraft.client.gui.components.Renderable r, GuiGraphicsExtractor e, int x, int y, float p) { r.render(e.g, x, y, p); } }
