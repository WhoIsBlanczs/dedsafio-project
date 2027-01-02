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
public class AutoGlowingGeoLayer<T extends software.bernie.geckolib.animatable.GeoAnimatable, O, S> extends software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> { @SuppressWarnings("unchecked") public AutoGlowingGeoLayer(software.bernie.geckolib.renderer.GeoRenderer<?> r) { super((software.bernie.geckolib.renderer.GeoRenderer<T>) r); } @SuppressWarnings("unchecked") S estado() { return renderer instanceof GeoEntityRenderer<?, ?> g ? (S) g.estado : null; }
    protected ResourceLocation getTextureResource(S s) { ResourceLocation r = renderer.getTextureLocation(animatable()); return r.withPath(r.getPath().replace(".png", "_glowmask.png")); } private T ahora; T animatable() { return ahora; } protected RenderType getRenderType(S s) { return RenderType.eyes(getTextureResource(s)); }
    @Override public void render(PoseStack p, T a, software.bernie.geckolib.cache.object.BakedGeoModel m, RenderType t, MultiBufferSource b, VertexConsumer v, float f, int l, int o) { ahora = a; RenderType q = getRenderType(estado()); if (q != null) getRenderer().reRender(m, p, b, a, q, b.getBuffer(q), f, 15728640, o, -1); } }
