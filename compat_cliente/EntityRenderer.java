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
public abstract class EntityRenderer<T extends Entity, S extends EntityRenderState> extends net.minecraft.client.renderer.entity.EntityRenderer<T> { protected final net.minecraft.client.gui.Font fuente; S ultimo; protected EntityRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context c) { super(c); fuente = c.getFont(); }
    public abstract S createRenderState(); public S createRenderState(T e, float p) { S s = createRenderState(); extractRenderState(e, s, p); return s; }
    public void extractRenderState(T e, S s, float p) { base(e, s, p); }
    static void base(Entity e, EntityRenderState s, float p) { Minecraft m = Minecraft.getInstance(); s.entidad = e; s.entityType = e.getType(); s.x = Mth.lerp(p, e.xOld, e.getX()); s.y = Mth.lerp(p, e.yOld, e.getY()); s.z = Mth.lerp(p, e.zOld, e.getZ()); s.ageInTicks = e.tickCount + p; s.partialTick = p; s.boundingBoxWidth = e.getBbWidth(); s.boundingBoxHeight = e.getBbHeight(); s.eyeHeight = e.getEyeHeight(); s.isInvisible = e.isInvisible(); s.isDiscrete = e.isDiscrete(); s.distanceToCameraSq = m.getEntityRenderDispatcher().distanceToSqr(e); s.outlineColor = m.shouldEntityAppearGlowing(e) ? e.getTeamColor() : 0; s.nameTagAttachment = e.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, e.getViewYRot(p)); }
    public void submit(S s, PoseStack p, SubmitNodeCollector n, CameraRenderState c) { }
    @Override public void render(T e, float yaw, float p, PoseStack q, MultiBufferSource b, int luz) { S s = createRenderState(e, p); s.lightCoords = luz; s.yaw = yaw; ultimo = s; submit(s, q, new SubmitNodeCollector(b), CameraRenderState.ya()); super.render(e, yaw, p, q, b, luz); }
    @Override public ResourceLocation getTextureLocation(T e) { return net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation(); } protected boolean affectedByCulling(T e) { return true; } protected AABB getBoundingBoxForCulling(T e) { return e.getBoundingBoxForCulling(); } @Override public boolean shouldRender(T e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return !affectedByCulling(e) || super.shouldRender(e, f, x, y, z) || f.isVisible(getBoundingBoxForCulling(e)); }
    protected Component getNameTag(T e) { return e.getDisplayName(); } @Override protected void renderNameTag(T e, Component c, PoseStack p, MultiBufferSource b, int l, float t) { super.renderNameTag(e, getNameTag(e), p, b, l, t); } }
