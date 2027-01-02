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
public abstract class EntityModel<S> extends net.minecraft.client.model.Model { protected final ModelPart root; protected EntityModel(ModelPart r) { this(r, RenderTypes::entityCutout); } protected EntityModel(ModelPart r, Function<ResourceLocation, RenderType> t) { super(t); root = r; } public ModelPart root() { return root; } public void setupAnim(S s) { root.getAllParts().forEach(ModelPart::resetPose); } public void resetPose() { root.getAllParts().forEach(ModelPart::resetPose); } @Override public void renderToBuffer(PoseStack p, VertexConsumer v, int a, int b, int c) { root.render(p, v, a, b, c); } }
