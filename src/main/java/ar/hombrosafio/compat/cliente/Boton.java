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
public abstract class Boton extends net.minecraft.client.gui.components.Button { protected Boton(int x, int y, int w, int h, Component c, OnPress p, CreateNarration n) { super(x, y, w, h, c, p, n); }
    @Override protected void renderWidget(GuiGraphics g, int x, int y, float p) { extractContents(new GuiGraphicsExtractor(g), x, y, p); } protected void extractContents(GuiGraphicsExtractor e, int x, int y, float p) { super.renderWidget(e.g, x, y, p); } }
