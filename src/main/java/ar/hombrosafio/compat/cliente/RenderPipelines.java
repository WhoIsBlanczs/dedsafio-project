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
/** Tipos de dibujo que nombra el codigo de la 26.x. */
public final class RenderPipelines { public enum Tipo { GUI, GUI_TEXTURED, ADITIVO } public static final Tipo GUI = Tipo.GUI, GUI_TEXTURED = Tipo.GUI_TEXTURED; public static final RenderPipeline.Snippet MATRICES_FOG_SNIPPET = new RenderPipeline.Snippet(new RenderPipeline()); }
