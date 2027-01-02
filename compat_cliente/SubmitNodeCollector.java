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
/** En la 26.x se apuntan dibujos para luego; aqui se dibujan al momento. */
public final class SubmitNodeCollector { public interface CustomGeometryRenderer { void render(PoseStack.Pose p, VertexConsumer v); } public final MultiBufferSource b; public SubmitNodeCollector(MultiBufferSource b) { this.b = b; } public SubmitNodeCollector order(int n) { return this; }
    public void submitCustomGeometry(PoseStack p, RenderType t, CustomGeometryRenderer r) { r.render(p.last(), b.getBuffer(t)); }
    public <S> void submitModel(EntityModel<? super S> m, S s, PoseStack p, RenderType t, int luz, int over, int contorno) { submitModel(m, s, p, t, luz, over, -1, null, contorno); }
    public <S> void submitModel(EntityModel<? super S> m, S s, PoseStack p, RenderType t, int luz, int over, int color, Object sprite, int contorno) { m.setupAnim(s); m.renderToBuffer(p, b.getBuffer(t), luz, over, color); }
    public <S> void submitModel(EntityModel<? super S> m, S s, PoseStack p, RenderType t, int luz, int over, int color, Object sprite, int contorno, Object grieta) { submitModel(m, s, p, t, luz, over, color, sprite, contorno); }
    public void submitModelPart(ModelPart m, PoseStack p, RenderType t, int luz, int over) { m.render(p, b.getBuffer(t), luz, over); }
    public void submitNameTag(PoseStack p, Vec3 a, int dy, Component c, boolean visto, int luz, CameraRenderState k) { if (a == null) return; Minecraft m = Minecraft.getInstance(); p.pushPose(); p.translate(a.x, a.y + 0.5, a.z); p.mulPose(k.orientation); p.scale(0.025F, -0.025F, 0.025F); Matrix4f q = p.last().pose(); int f = (int) (m.options.getBackgroundOpacity(0.25F) * 255F) << 24; float x = -m.font.width(c) / 2F; m.font.drawInBatch(c, x, dy, 553648127, false, q, b, visto ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, f, luz); if (visto) m.font.drawInBatch(c, x, dy, -1, false, q, b, Font.DisplayMode.NORMAL, 0, luz); p.popPose(); }
    public void submitItem(ItemStack s, ItemDisplayContext c, PoseStack p, int luz, int over) { Minecraft m = Minecraft.getInstance(); m.getItemRenderer().renderStatic(s, c, luz, over, p, b, m.level, 0); } }
