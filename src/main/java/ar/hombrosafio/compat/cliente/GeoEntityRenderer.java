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
public class GeoEntityRenderer<T extends Entity & software.bernie.geckolib.animatable.GeoAnimatable, S extends EntityRenderState> extends software.bernie.geckolib.renderer.GeoEntityRenderer<T> { protected S estado; @SuppressWarnings("unchecked") public GeoEntityRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context c, software.bernie.geckolib.model.GeoModel<?> m) { super(c, (software.bernie.geckolib.model.GeoModel<T>) m); } protected void withRenderLayer(software.bernie.geckolib.renderer.layer.GeoRenderLayer<?> l) { addRenderLayer((software.bernie.geckolib.renderer.layer.GeoRenderLayer) l); }
    public void addRenderData(T e, Void o, S s, float p) { } protected void applyRotations(RenderPassInfo<S> r, PoseStack p, float esc) { base = true; } private boolean base; public void scaleModelForRender(RenderPassInfo<S> r, float a, float b) { ancho = a; alto = b; } private float ancho, alto; protected float getDeathMaxRotation(GeoRenderState s) { return 90; } protected Component getNameTag(T e) { return e.getDisplayName(); }
    @SuppressWarnings("unchecked") @Override public void render(T e, float yaw, float p, PoseStack q, MultiBufferSource b, int luz) { S s = (S) (e instanceof LivingEntity ? new LivingEntityRenderState() : new EntityRenderState()); EntityRenderer.base(e, s, p); if (e instanceof LivingEntity l) MobRenderer.vivo(l, (LivingEntityRenderState) s, p); s.lightCoords = luz; s.yaw = yaw; estado = s; addRenderData(e, null, s, p); if (getGeoModel() instanceof GeoModel<?> m) m.actual = s; super.render(e, yaw, p, q, b, luz); }
    @Override protected void applyRotations(T e, PoseStack q, float edad, float giro, float p, float esc) { base = false; applyRotations(new RenderPassInfo<>(estado, q, p), q, esc); if (base) super.applyRotations(e, q, edad, giro, p, esc); }
    @Override public void scaleModelForRender(float a, float b, PoseStack q, T e, software.bernie.geckolib.cache.object.BakedGeoModel m, boolean re, float p, int l, int o) { if (estado == null) { super.scaleModelForRender(a, b, q, e, m, re, p, l, o); return; } scaleModelForRender(new RenderPassInfo<>(estado, q, p), a, b); super.scaleModelForRender(ancho, alto, q, e, m, re, p, l, o); }
    @Override protected float getDeathMaxRotation(T e) { return getDeathMaxRotation(estado); } @Override protected void renderNameTag(T e, Component c, PoseStack q, MultiBufferSource b, int l, float p) { super.renderNameTag(e, getNameTag(e), q, b, l, p); } }
