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
public class AvatarRenderState extends HumanoidRenderState { public int id; public net.minecraft.client.resources.PlayerSkin skin; public boolean isSpectator, showHat = true, showJacket = true, showLeftPants = true, showRightPants = true, showLeftSleeve = true, showRightSleeve = true, showCape, showExtraEars; }
