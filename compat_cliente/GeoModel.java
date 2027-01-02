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
public abstract class GeoModel<T extends software.bernie.geckolib.animatable.GeoAnimatable> extends software.bernie.geckolib.model.GeoModel<T> { GeoRenderState actual; GeoRenderState estado() { return actual == null ? new EntityRenderState() : actual; } public abstract ResourceLocation getModelResource(GeoRenderState s); public abstract ResourceLocation getTextureResource(GeoRenderState s); @Override public ResourceLocation getModelResource(T a) { return completa(getModelResource(estado()), "geo/", ".geo.json"); } static ResourceLocation completa(ResourceLocation r, String a, String b) { return r == null || r.getPath().startsWith(a) ? r : r.withPath(a + r.getPath() + b); } @Override public software.bernie.geckolib.animation.Animation getAnimation(T a, String n) { ResourceLocation r = completa(getAnimationResource(a), "animations/", ".animation.json"); var b = software.bernie.geckolib.cache.GeckoLibCache.getBakedAnimations().get(r); return b == null ? null : b.getAnimation(n); } @Override public ResourceLocation getTextureResource(T a) { return getTextureResource(estado()); }
    @Override @SuppressWarnings({"unchecked", "rawtypes"}) public void handleAnimations(T a, long id, software.bernie.geckolib.animation.AnimationState<T> e, float p) { if (actual != null) actual.datos().forEach((k, v) -> ((software.bernie.geckolib.animation.AnimationState) e).setData((software.bernie.geckolib.constant.dataticket.DataTicket) k, v)); super.handleAnimations(a, id, e, p); } }
