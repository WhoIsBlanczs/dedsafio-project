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
public abstract class RenderLayer<S extends EntityRenderState, M extends EntityModel<? super S>> { final MobRenderer<?, S, M> r; public RenderLayer(MobRenderer<?, S, M> r) { this.r = r; } public M getParentModel() { return r.getModel(); } public abstract void submit(PoseStack p, SubmitNodeCollector n, int luz, S s, float yaw, float pitch); }
