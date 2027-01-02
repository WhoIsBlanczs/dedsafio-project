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
public class GeoArmorRenderer<T extends Item & software.bernie.geckolib.animatable.GeoItem, S> extends software.bernie.geckolib.renderer.GeoArmorRenderer<T> { public enum ArmorSegment { HEAD, CHEST, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG, LEFT_FOOT, RIGHT_FOOT } @SuppressWarnings("unchecked") public GeoArmorRenderer(software.bernie.geckolib.model.GeoModel<?> m) { super((software.bernie.geckolib.model.GeoModel<T>) m); } @SuppressWarnings({"unchecked", "rawtypes"}) protected void withRenderLayer(software.bernie.geckolib.renderer.layer.GeoRenderLayer<?> l) { addRenderLayer((software.bernie.geckolib.renderer.layer.GeoRenderLayer) l); }
    public List<ArmorSegment> getSegmentsForSlot(S s, EquipmentSlot e) { return null; } @Override protected void applyBoneVisibilityBySlot(EquipmentSlot e) { List<ArmorSegment> l = getSegmentsForSlot(null, e); if (l == null) { super.applyBoneVisibilityBySlot(e); return; } setAllBonesVisible(false); for (ArmorSegment a : l) switch (a) { case HEAD -> setBoneVisible(head, true); case CHEST -> setBoneVisible(body, true); case LEFT_ARM -> setBoneVisible(leftArm, true); case RIGHT_ARM -> setBoneVisible(rightArm, true); case LEFT_LEG -> setBoneVisible(leftLeg, true); case RIGHT_LEG -> setBoneVisible(rightLeg, true); case LEFT_FOOT -> setBoneVisible(leftBoot, true); case RIGHT_FOOT -> setBoneVisible(rightBoot, true); } } }
