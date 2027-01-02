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
public final class RenderTypes26 extends RenderType { private RenderTypes26() { super("", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
    public static RenderType create(String n, RenderSetup s) { RenderPipeline p = s.p; CompositeState.CompositeStateBuilder b = CompositeState.builder().setShaderState(new ShaderStateShard(() -> Sombreadores.de(p))).setCullState(p.culling ? CULL : NO_CULL).setWriteMaskState(p.escribe ? COLOR_DEPTH_WRITE : COLOR_WRITE).setDepthTestState(p.profundidad ? LEQUAL_DEPTH_TEST : NO_DEPTH_TEST); b.setTransparencyState(p.mezcla == null ? NO_TRANSPARENCY : p.mezcla == BlendFunction.ADDITIVE ? SUMA : p.mezcla == BlendFunction.LIGHTNING ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY); return RenderType.create(n, p.formato, VertexFormat.Mode.QUADS, 1536, false, p.mezcla != null, b.createCompositeState(false)); }
    private static final TransparencyStateShard SUMA = new TransparencyStateShard("suma_hombro", () -> { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); com.mojang.blaze3d.systems.RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); }, () -> { com.mojang.blaze3d.systems.RenderSystem.disableBlend(); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); }); }
