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
public interface BlockEntityRenderer<T extends net.minecraft.world.level.block.entity.BlockEntity, S extends BlockEntityRenderState> extends net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> { S createRenderState(); default void extractRenderState(T e, S s, float p, Vec3 cam, Object grieta) { base(e, s); } static void base(net.minecraft.world.level.block.entity.BlockEntity e, BlockEntityRenderState s) { s.blockPos = e.getBlockPos(); s.blockState = e.getBlockState(); s.blockEntityType = e.getType(); s.lightCoords = e.getLevel() == null ? 15728880 : LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos()); } void submit(S s, PoseStack p, SubmitNodeCollector n, CameraRenderState c);
    @Override default void render(T e, float p, PoseStack q, MultiBufferSource b, int luz, int over) { S s = createRenderState(); extractRenderState(e, s, p, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), null); submit(s, q, new SubmitNodeCollector(b), CameraRenderState.ya()); } }
