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
public final class RenderTypes { public static RenderType entityCutout(ResourceLocation r) { return RenderType.entityCutoutNoCull(r); } public static RenderType entityTranslucent(ResourceLocation r) { return RenderType.entityTranslucent(r); } public static RenderType entityTranslucentEmissive(ResourceLocation r) { return RenderType.entityTranslucentEmissive(r); } public static RenderType eyes(ResourceLocation r) { return RenderType.eyes(r); } public static RenderType entitySolidGlint(ResourceLocation r) { return RenderType.entitySolid(r); } public static RenderType waterMask() { return RenderType.waterMask(); } public static RenderType entityGlint() { return RenderType.entityGlint(); } }
