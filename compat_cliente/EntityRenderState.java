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
public class EntityRenderState implements GeoRenderState { final Map<Object, Object> datos = new HashMap<>(); public Map<Object, Object> datos() { return datos; }
    public Entity entidad; public EntityType<?> entityType; public double x, y, z, distanceToCameraSq; public float ageInTicks, boundingBoxWidth, boundingBoxHeight, eyeHeight, partialTick, yaw; public boolean isInvisible, isDiscrete, displayFireAnimation; public int lightCoords = 15728880, outlineColor; public Component nameTag; public Vec3 nameTagAttachment; }
