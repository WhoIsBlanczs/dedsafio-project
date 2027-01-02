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
public interface GeoRenderState { Map<Object, Object> datos(); default <D> void addGeckolibData(software.bernie.geckolib.constant.dataticket.DataTicket<D> t, D v) { datos().put(t, v); } @SuppressWarnings("unchecked") default <D> D getGeckolibData(software.bernie.geckolib.constant.dataticket.DataTicket<D> t) { return (D) datos().get(t); } default <D> D getOrDefaultGeckolibData(software.bernie.geckolib.constant.dataticket.DataTicket<D> t, D d) { D v = getGeckolibData(t); return v == null ? d : v; } }
