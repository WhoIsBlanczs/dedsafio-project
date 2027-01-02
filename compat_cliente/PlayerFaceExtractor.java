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
public final class PlayerFaceExtractor { public static void extractRenderState(GuiGraphicsExtractor e, net.minecraft.client.resources.PlayerSkin s, int x, int y, int n) { net.minecraft.client.gui.components.PlayerFaceRenderer.draw(e.g, s, x, y, n); } public static void extractRenderState(GuiGraphicsExtractor e, net.minecraft.client.resources.PlayerSkin s, int x, int y, int n, int k) { extractRenderState(e, s, x, y, n); } }
