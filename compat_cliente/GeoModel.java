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
public abstract class GeoModel<T extends software.bernie.geckolib.animatable.GeoAnimatable> extends software.bernie.geckolib.model.GeoModel<T> { GeoRenderState actual; GeoRenderState estado() { return actual == null ? new EntityRenderState() : actual; } public abstract ResourceLocation getModelResource(GeoRenderState s); public abstract ResourceLocation getTextureResource(GeoRenderState s); @Override public ResourceLocation getModelResource(T a) { return getModelResource(estado()); } @Override public ResourceLocation getTextureResource(T a) { return getTextureResource(estado()); }
    @Override @SuppressWarnings({"unchecked", "rawtypes"}) public void addAdditionalStateData(T a, long id, BiConsumer<software.bernie.geckolib.constant.dataticket.DataTicket<T>, T> c) { estado().datos().forEach((k, v) -> ((BiConsumer) c).accept(k, v)); } }
