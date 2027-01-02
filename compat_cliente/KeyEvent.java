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
public record KeyEvent(int tecla, int codigo, int mod) { private static int sdl(int k) { if (k >= 65 && k <= 90) return k - 61; if (k >= 49 && k <= 57) return k - 19; if (k >= 290 && k <= 301) return k - 232; if (k >= 321 && k <= 329) return k - 232; return switch (k) { case 48 -> 39; case 257 -> 40; case 256 -> 41; case 259 -> 42; case 258 -> 43; case 32 -> 44; case 45 -> 45; case 61 -> 46; case 262 -> 79; case 263 -> 80; case 264 -> 81; case 265 -> 82; case 320 -> 98; case 335 -> 88; case 261 -> 76; case 268 -> 74; case 269 -> 77; case 266 -> 75; case 267 -> 78; case 260 -> 73; default -> -k; }; }
    public int key() { return sdl(tecla); } public int input() { return tecla; } public int keycode() { return tecla >= 65 && tecla <= 90 ? tecla + 32 : tecla == 257 ? 13 : tecla == 256 ? 27 : tecla == 259 ? 8 : tecla; } public int scancode() { return codigo; } public int modifiers() { return mod; } public boolean isEscape() { return tecla == 256; } public boolean isConfirmation() { return tecla == 257 || tecla == 335; } public boolean isSelection() { return isConfirmation() || tecla == 32; } public boolean hasShiftDown() { return (mod & 1) != 0; } public boolean hasControlDown() { return (mod & 2) != 0; } }
