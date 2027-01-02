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
/** Dibujo de seres vivos con estados, igual que el de Minecraft. */
public abstract class MobRenderer<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends EntityRenderer<T, S> { protected M model; protected final List<RenderLayer<S, M>> layers = new ArrayList<>(); protected MobRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context c, M m, float sombra) { super(c); model = m; shadowRadius = sombra; }
    public M getModel() { return model; } protected boolean addLayer(RenderLayer<S, M> l) { return layers.add(l); } public abstract ResourceLocation getTextureLocation(S s); @Override public ResourceLocation getTextureLocation(T e) { return getTextureLocation(createRenderState(e, 1)); } protected void scale(S s, PoseStack p) { } protected float getFlipDegrees() { return 90; } protected float getWhiteOverlayProgress(S s) { return 0; } protected boolean isShaking(S s) { return s.isFullyFrozen; } protected int getModelTint(S s) { return -1; }
    @Override public void extractRenderState(T e, S s, float p) { super.extractRenderState(e, s, p); vivo(e, s, p); }
    public static void vivo(LivingEntity e, LivingEntityRenderState s, float p) { float h = Mth.rotLerp(p, e.yHeadRotO, e.yHeadRot); s.bodyRot = Mth.rotLerp(p, e.yBodyRotO, e.yBodyRot); if (e.isPassenger() && e.getVehicle() instanceof LivingEntity v) { float f = Mth.clamp(Mth.wrapDegrees(h - Mth.rotLerp(p, v.yBodyRotO, v.yBodyRot)), -85, 85); s.bodyRot = h - f; if (Math.abs(f) > 50) s.bodyRot += f * .2F; } s.yRot = Mth.wrapDegrees(h - s.bodyRot); s.xRot = Mth.lerp(p, e.xRotO, e.getXRot()); s.isUpsideDown = e.hasCustomName() && ("Dinnerbone".equals(e.getName().getString()) || "Grumm".equals(e.getName().getString())); if (s.isUpsideDown) { s.xRot *= -1; s.yRot *= -1; } if (!e.isPassenger() && e.isAlive()) { s.walkAnimationPos = e.walkAnimation.position(p); s.walkAnimationSpeed = Math.min(1, e.walkAnimation.speed(p)); } s.scale = e.getScale(); s.ageScale = e.getAgeScale(); s.pose = e.getPose(); s.isFullyFrozen = e.isFullyFrozen(); s.isBaby = e.isBaby(); if (s.isBaby) s.walkAnimationPos *= 3; s.isInWater = e.isInWater(); s.hasRedOverlay = e.hurtTime > 0 || e.deathTime > 0; s.isInvisibleToPlayer = s.isInvisible && e.isInvisibleTo(Minecraft.getInstance().player); s.deathTime = e.deathTime > 0 ? e.deathTime + p : 0;
        if (s instanceof HumanoidRenderState h2) { h2.isCrouching = e.isCrouching(); h2.isFallFlying = e.isFallFlying(); h2.isVisuallySwimming = e.isVisuallySwimming(); h2.isPassenger = e.isPassenger(); h2.isUsingItem = e.isUsingItem(); h2.swimAmount = e.getSwimAmount(p); h2.attackTime = e.getAttackAnim(p); h2.mainArm = e.getMainArm(); h2.attackArm = e.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND ? h2.mainArm.getOpposite() : h2.mainArm; h2.headEquipment = e.getItemBySlot(EquipmentSlot.HEAD); h2.chestEquipment = e.getItemBySlot(EquipmentSlot.CHEST); h2.legsEquipment = e.getItemBySlot(EquipmentSlot.LEGS); h2.feetEquipment = e.getItemBySlot(EquipmentSlot.FEET); }
        if (s instanceof ZombieRenderState z && e instanceof Mob m) z.isAggressive = m.isAggressive(); if (s instanceof IllagerRenderState i && e instanceof Mob m) { i.isAggressive = m.isAggressive(); i.isRiding = e.isPassenger(); i.attackAnim = e.getAttackAnim(p); i.ticksUsingItem = e.getTicksUsingItem(); if (e instanceof net.minecraft.world.entity.monster.AbstractIllager q) i.armPose = q.getArmPose(); } if (s instanceof CreeperRenderState c && e instanceof net.minecraft.world.entity.monster.Creeper q) { c.swelling = q.getSwelling(p); c.isPowered = q.isPowered(); } }
    protected void setupRotations(S s, PoseStack p, float giro, float esc) { if (isShaking(s)) giro += (float) (Math.cos(Mth.floor(s.ageInTicks) * 3.25) * Math.PI * .4); if (s.pose != Pose.SLEEPING) p.mulPose(Axis.YP.rotationDegrees(180 - giro)); if (s.deathTime > 0) { float f = Math.min(1, Mth.sqrt((s.deathTime - 1) / 20F * 1.6F)); p.mulPose(Axis.ZP.rotationDegrees(f * getFlipDegrees())); } else if (s.isUpsideDown) { p.translate(0, (s.boundingBoxHeight + .1F) / esc, 0); p.mulPose(Axis.ZP.rotationDegrees(180)); } }
    protected RenderType getRenderType(S s, boolean visible, boolean fantasma, boolean brilla) { ResourceLocation r = getTextureLocation(s); return fantasma ? RenderType.itemEntityTranslucentCull(r) : visible ? model.renderType(r) : brilla ? RenderType.outline(r) : null; }
    @Override public void submit(S s, PoseStack p, SubmitNodeCollector n, CameraRenderState c) { p.pushPose(); p.scale(s.scale, s.scale, s.scale); setupRotations(s, p, s.bodyRot, s.scale); p.scale(-1, -1, 1); scale(s, p); p.translate(0, -1.501F, 0); model.setupAnim(s); boolean v = !s.isInvisible, f = !v && !s.isInvisibleToPlayer; RenderType t = getRenderType(s, v, f, s.outlineColor != 0); if (t != null) { int k = getModelTint(s); if (f) k = (k & 0xFFFFFF) | 0x26000000; model.renderToBuffer(p, n.b.getBuffer(t), s.lightCoords, OverlayTexture.pack(OverlayTexture.u(getWhiteOverlayProgress(s)), OverlayTexture.v(s.hasRedOverlay)), k); } if (!(s.entidad != null && s.entidad.isSpectator())) for (RenderLayer<S, M> l : layers) { l.submit(p, n, s.lightCoords, s, s.yRot, s.xRot); } p.popPose(); }
    @Override protected boolean shouldShowName(T e) { return super.shouldShowName(e) && (e.shouldShowName() || e.hasCustomName() && e == entityRenderDispatcher.crosshairPickEntity); } }
