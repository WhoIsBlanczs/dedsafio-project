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
public final class LightmapRenderState { public boolean needsUpdate = true; public float blockFactor = 1, skyFactor = 1; public Vector3f skyLightColor = new Vector3f(1), ambientColor = new Vector3f(); }
