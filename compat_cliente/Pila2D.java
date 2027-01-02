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
/** Transformaciones de la interfaz en 2D, como en la 26.x, sobre la pila 3D de la 1.21.1. */
public final class Pila2D { final PoseStack p; Pila2D(PoseStack p) { this.p = p; } public Pila2D pushMatrix() { p.pushPose(); return this; } public Pila2D popMatrix() { p.popPose(); return this; } public Pila2D translate(double x, double y) { p.translate(x, y, 0); return this; } public Pila2D scale(float a, float b) { p.scale(a, b, 1); return this; } public Pila2D scale(float a) { return scale(a, a); } public Pila2D rotate(float r) { p.mulPose(Axis.ZP.rotation(r)); return this; } public Pila2D rotateAbout(float r, float x, float y) { p.translate(x, y, 0); p.mulPose(Axis.ZP.rotation(r)); p.translate(-x, -y, 0); return this; } public PoseStack vieja() { return p; } }
