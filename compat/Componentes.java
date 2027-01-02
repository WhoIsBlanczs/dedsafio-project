package ar.hombrosafio.compat;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
/** Componentes de objeto que la 1.21.1 no trae. */
public final class Componentes { public static final DataComponentType<ResourceLocation> ITEM_MODEL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "item_model"), DataComponentType.<ResourceLocation>builder().persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build()); public static void cargar() {} }
