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
public class HumanoidRenderState extends LivingEntityRenderState { public float swimAmount, attackTime, speedValue = 1, elytraRotX, elytraRotY, elytraRotZ; public boolean isCrouching, isFallFlying, isVisuallySwimming, isPassenger, isUsingItem; public HumanoidArm mainArm = HumanoidArm.RIGHT, attackArm = HumanoidArm.RIGHT; public ItemStack headEquipment = ItemStack.EMPTY, chestEquipment = ItemStack.EMPTY, legsEquipment = ItemStack.EMPTY, feetEquipment = ItemStack.EMPTY; }
