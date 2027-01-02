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
/** Puente de llamadas de cliente que cambiaron de nombre. */
public final class C { public static void rotateDegrees(PoseStack p, Axis a, float g) { p.mulPose(a.rotationDegrees(g)); } public static void rotate(PoseStack p, Axis a, float g) { p.mulPose(a.rotation(g)); } public static void rotate(PoseStack p, Quaternionfc q) { p.mulPose(new Quaternionf(q)); } public static net.minecraft.client.DeltaTracker getDeltaTracker(Minecraft m) { return m.getTimer(); } public static float getXRot(Entity e, float p) { return e.getViewXRot(p); } public static float getYRot(Entity e, float p) { return e.getViewYRot(p); } public static Matrix4f getViewRotationMatrix(net.minecraft.client.Camera c, Matrix4f m) { return m.identity().rotate(c.rotation().conjugate(new Quaternionf())); } public static boolean isKeyDown(int sdl) { int g = sdl == 228 ? 345 : sdl == 224 ? 341 : sdl == 225 ? 340 : sdl == 229 ? 344 : sdl == 226 ? 342 : sdl == 230 ? 346 : sdl == 44 ? 32 : sdl >= 4 && sdl <= 29 ? sdl + 61 : sdl; return com.mojang.blaze3d.platform.InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), g); } public static void rotateDegrees(PoseStack p, Axis a, double g) { p.mulPose(a.rotationDegrees((float) g)); }
    public static boolean keyPressed(net.minecraft.client.gui.components.events.GuiEventListener l, KeyEvent e) { return l.keyPressed(e.tecla(), e.codigo(), e.mod()); } public static boolean keyReleased(net.minecraft.client.gui.components.events.GuiEventListener l, KeyEvent e) { return l.keyReleased(e.tecla(), e.codigo(), e.mod()); } public static boolean charTyped(net.minecraft.client.gui.components.events.GuiEventListener l, CharacterEvent e) { return l.charTyped((char) e.codepoint(), e.modifiers()); } public static boolean mouseClicked(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e, boolean d) { return l.mouseClicked(e.x(), e.y(), e.button()); } public static boolean mouseReleased(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e) { return l.mouseReleased(e.x(), e.y(), e.button()); } public static boolean mouseDragged(net.minecraft.client.gui.components.events.GuiEventListener l, MouseButtonEvent e, double a, double b) { return l.mouseDragged(e.x(), e.y(), e.button(), a, b); }
    public static boolean matches(net.minecraft.client.KeyMapping k, KeyEvent e) { return k.matches(e.tecla(), e.codigo()); } public static boolean matchesMouse(net.minecraft.client.KeyMapping k, MouseButtonEvent e) { return k.matchesMouse(e.button()); }
    public static net.minecraft.client.Camera mainCamera(GameRenderer g) { return g.getMainCamera(); } public static Vec3 position(net.minecraft.client.Camera c) { return c.getPosition(); } public static float xRot(net.minecraft.client.Camera c) { return c.getXRot(); } public static float yRot(net.minecraft.client.Camera c) { return c.getYRot(); } public static Entity entity(net.minecraft.client.Camera c) { return c.getEntity(); } public static float getFov(net.minecraft.client.Camera c) { return Minecraft.getInstance().options.fov().get(); }
    public static com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget(GameRenderer g) { return Minecraft.getInstance().getMainRenderTarget(); }
    public static void extractRenderState(net.minecraft.client.gui.components.Renderable r, GuiGraphicsExtractor e, int x, int y, float p) { r.render(e.g, x, y, p); }     public static void sinTeclas(net.minecraft.client.player.LocalPlayer p) { sinTeclas(p.input); } public static void sinTeclas(net.minecraft.client.player.Input i) { i.leftImpulse = i.forwardImpulse = 0; i.up = i.down = i.left = i.right = i.jumping = i.shiftKeyDown = false; }
    private static int vuelta(int c) { return c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; } public static int getPixel(com.mojang.blaze3d.platform.NativeImage m, int x, int y) { return vuelta(m.getPixelRGBA(x, y)); } public static void setPixel(com.mojang.blaze3d.platform.NativeImage m, int x, int y, int c) { m.setPixelRGBA(x, y, vuelta(c)); } public static void pixeles(com.mojang.blaze3d.platform.NativeImage m, int[] v) { int w = m.getWidth(); for (int i = 0; i < v.length; i++) m.setPixelRGBA(i % w, i / w, v[i]); } }
