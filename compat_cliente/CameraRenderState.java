package ar.hombrosafio.compat.cliente;
import java.util.*;
import java.util.function.*;
import org.joml.*;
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
public class CameraRenderState { public Vec3 pos = Vec3.ZERO; public Quaternionf orientation = new Quaternionf(); public net.minecraft.client.renderer.culling.Frustum cullFrustum; public float xRot, yRot; public static CameraRenderState ya() { CameraRenderState s = new CameraRenderState(); net.minecraft.client.Camera c = Minecraft.getInstance().gameRenderer.getMainCamera(); s.pos = c.getPosition(); s.orientation = new Quaternionf(c.rotation()); s.xRot = c.getXRot(); s.yRot = c.getYRot(); return s; } }
