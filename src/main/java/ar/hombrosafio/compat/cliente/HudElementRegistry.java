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
public final class HudElementRegistry { public interface HudElement { void extractRenderState(GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker d); } public static void addLast(ResourceLocation id, HudElement e) { net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, d) -> { g.pose().pushPose(); try { e.extractRenderState(new GuiGraphicsExtractor(g), d); } finally { g.pose().popPose(); } }); } public static void attachElementAfter(ResourceLocation antes, ResourceLocation id, HudElement e) { addLast(id, e); } }
