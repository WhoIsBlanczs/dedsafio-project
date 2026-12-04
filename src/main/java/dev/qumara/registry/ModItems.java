package dev.qumara.registry;

import dev.qumara.QumaraMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item.Properties;

public final class ModItems {
   public static final Item QUMARA_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM, QumaraMod.id("qumara_spawn_egg"), new SpawnEggItem((new Properties()).setId(ResourceKey.create(Registries.ITEM, QumaraMod.id("qumara_spawn_egg"))).spawnEgg(ModEntities.QUMARA))
   );
   public static final Item OFIDIA_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM, QumaraMod.id("ofidia_spawn_egg"), new SpawnEggItem((new Properties()).setId(ResourceKey.create(Registries.ITEM, QumaraMod.id("ofidia_spawn_egg"))).spawnEgg(ModEntities.OFIDIA))
   );

   public static void init() {
      ResourceKey<CreativeModeTab> spawnEggs = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("minecraft", "spawn_eggs"));
      CreativeModeTabEvents.modifyOutputEvent(spawnEggs).register(e -> {
         e.accept(QUMARA_SPAWN_EGG);
         e.accept(OFIDIA_SPAWN_EGG);
      });
   }

   private ModItems() {
   }
}
