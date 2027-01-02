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
/** Lo que la 26.x hacia sola con los archivos de objetos: capas transparentes, tintes, arcos y modelos segun la mano. */
public final class ClienteArranque implements net.fabricmc.api.ClientModInitializer { static com.google.gson.JsonObject lee(String n) { try (var s = ClienteArranque.class.getResourceAsStream("/assets/hombrosafio/" + n)) { return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(s, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject(); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }
    public static void pasto(net.minecraft.world.level.block.Block... b) { net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((s, l, p, i) -> l != null && p != null ? net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(l, p) : net.minecraft.world.level.GrassColor.getDefaultColor(), b); }
    record Regla(Map<String, net.minecraft.client.resources.model.ModelResourceLocation> modos, net.minecraft.client.resources.model.ModelResourceLocation quieto, net.minecraft.client.resources.model.ModelResourceLocation usando) { } static final Map<Item, Regla> REGLAS = new HashMap<>();
    static net.minecraft.client.resources.model.ModelResourceLocation ruta(String s) { return new net.minecraft.client.resources.model.ModelResourceLocation(ResourceLocation.parse(s), "fabric_resource"); }
    @Override public void onInitializeClient() { Sombreadores.registra(); var R = net.minecraft.core.registries.BuiltInRegistries.ITEM; var B = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        lee("capas.json").entrySet().forEach(e -> net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(B.get(ResourceLocation.parse(e.getKey())), e.getValue().getAsString().equals("translucido") ? RenderType.translucent() : RenderType.cutout()));
        lee("tintes.json").entrySet().forEach(e -> { var t = e.getValue().getAsJsonArray(); net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((s, i) -> { if (i < 0 || i >= t.size()) return -1; var o = t.get(i).getAsJsonObject(); String k = o.get("type").getAsString(); if (k.endsWith("grass")) return 0xFF000000 | net.minecraft.world.level.GrassColor.getDefaultColor(); if (k.endsWith("dye")) return 0xFF000000 | net.minecraft.world.item.component.DyedItemColor.getOrDefault(s, o.get("default").getAsInt()); return 0xFF000000 | o.get("value").getAsInt(); }, R.get(ResourceLocation.parse(e.getKey()))); });
        for (String s : List.of("magic_bow", "warden_bow", "glebanoid_bow")) { Item i = R.get(ResourceLocation.fromNamespaceAndPath("hombrosafio", s)); net.minecraft.client.renderer.item.ItemProperties.register(i, ResourceLocation.withDefaultNamespace("pull"), (q, l, e, n) -> e == null || e.getUseItem() != q ? 0 : (q.getUseDuration(e) - e.getUseItemRemainingTicks()) / (s.equals("warden_bow") ? 20F : 12F)); net.minecraft.client.renderer.item.ItemProperties.register(i, ResourceLocation.withDefaultNamespace("pulling"), (q, l, e, n) -> e != null && e.isUsingItem() && e.getUseItem() == q ? 1 : 0); }
        List<ResourceLocation> extra = new ArrayList<>(); lee("modos.json").entrySet().forEach(e -> { var o = e.getValue().getAsJsonObject(); Map<String, net.minecraft.client.resources.model.ModelResourceLocation> m = new HashMap<>(); o.getAsJsonObject("modos").entrySet().forEach(z -> { m.put(z.getKey(), ruta(z.getValue().getAsString())); extra.add(ResourceLocation.parse(z.getValue().getAsString())); }); String a = o.get("quieto").getAsString(), b = o.get("usando").getAsString(); extra.add(ResourceLocation.parse(a)); extra.add(ResourceLocation.parse(b)); REGLAS.put(R.get(ResourceLocation.parse(e.getKey())), new Regla(m, ruta(a), ruta(b))); });
        for (var e : lee("sueltos.json").getAsJsonArray("modelos")) extra.add(ResourceLocation.parse(e.getAsString())); net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(c -> c.addModels(extra)); }
    /** Modelo que toca segun donde se ve el objeto; null si no hay regla. */
    public static net.minecraft.client.resources.model.BakedModel modelo(ItemStack s, ItemDisplayContext c, LivingEntity quien) { var g = Minecraft.getInstance().getModelManager(); ResourceLocation propio = s.get(ar.hombrosafio.compat.Componentes.ITEM_MODEL); if (propio != null) return g.getModel(new net.minecraft.client.resources.model.ModelResourceLocation(propio.withPrefix("item/"), "fabric_resource")); Regla r = REGLAS.get(s.getItem()); if (r == null) return null; var m = r.modos.get(c.getSerializedName()); if (m == null) m = quien != null && quien.isUsingItem() && quien.getUseItem() == s ? r.usando : r.quieto; return g.getModel(m); } }
