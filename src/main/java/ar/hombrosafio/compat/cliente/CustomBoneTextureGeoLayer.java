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
public class CustomBoneTextureGeoLayer<T extends software.bernie.geckolib.animatable.GeoAnimatable, O, S> extends software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> { final String hueso; final ResourceLocation tex; @SuppressWarnings("unchecked") public CustomBoneTextureGeoLayer(software.bernie.geckolib.renderer.GeoRenderer<?> r, String h, ResourceLocation t) { super((software.bernie.geckolib.renderer.GeoRenderer<T>) r); hueso = h; tex = t; } protected ResourceLocation getTextureResource(S s) { return tex; } protected RenderType getRenderType(S s, ResourceLocation t) { return RenderType.entityCutoutNoCull(t); }
    @SuppressWarnings("unchecked") @Override public void renderForBone(PoseStack p, T a, software.bernie.geckolib.cache.object.GeoBone h, RenderType t, MultiBufferSource b, VertexConsumer v, float f, int l, int o) { if (!h.getName().equals(hueso)) return; S s = renderer instanceof GeoEntityRenderer<?, ?> g ? (S) g.estado : null; RenderType q = getRenderType(s, getTextureResource(s)); renderer.renderCubesOfBone(p, h, b.getBuffer(q), 15728640, o, -1); if (v != null && t != null) b.getBuffer(t); } }
