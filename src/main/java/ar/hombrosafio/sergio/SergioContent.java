package ar.hombrosafio.sergio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auction.AdminAuctions;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ChatMessage;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;

public final class SergioContent implements ModInitializer {
   public static EntityType<SergioEntity> TYPE;
   public static Item SPAWN_EGG;

   public void onInitialize() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("sergio"));
      TYPE = (EntityType<SergioEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(P.noLootTable(Builder.of(SergioEntity::new, MobCategory.MISC).sized(0.35F, 0.8F).eyeHeight(0.68F).clientTrackingRange(10)), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, SergioEntity.createAttributes());
      ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id("sergio_spawn_egg"));
      SPAWN_EGG = (Item)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)output -> output.accept(SPAWN_EGG));
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> {
         String error = SergioConfig.reload();
         if (error != null) {
            SergioAi.LOG.error("No se pudo leer {}: {}", "hombrosafio-sergio.json", error);
         }

         SergioBrain.start(server);
         SergioBrain.refreshVoices();
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> SergioBrain.stop());
      ServerTickEvents.END_SERVER_TICK.register(SergioBrain::tick);
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof SergioEntity s) {
            SergioBrain.LIVE.add(s);
         }
      });
      ServerEntityEvents.ENTITY_UNLOAD.register((Unload)(entity, level) -> {
         if (entity instanceof SergioEntity s) {
            SergioBrain.LIVE.remove(s);
            SergioBrain.forget(s);
         }
      });
      ServerMessageEvents.CHAT_MESSAGE.register((ChatMessage)(message, sender, params) -> SergioBrain.onChat(sender, message.signedContent(), false));
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("sergio")
                           .requires(AdminAuctions::canAdmin))
                        .then(Commands.literal("recargar").executes(c -> reload((CommandSourceStack)c.getSource()))))
                     .then(Commands.literal("estado").executes(c -> status((CommandSourceStack)c.getSource()))))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("voz")
                              .then(Commands.literal("url").then(Commands.argument("url_y_clave", StringArgumentType.greedyString()).executes(c -> {
                                 String[] parts = StringArgumentType.getString(c, "url_y_clave").trim().split("\\s+");
                                 return voice((CommandSourceStack)c.getSource(), parts[0], parts.length > 1 ? parts[1] : null);
                              }))))
                           .then(Commands.literal("apagar").executes(c -> voice((CommandSourceStack)c.getSource(), "", null))))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("solo")
                                 .then(Commands.literal("si").executes(c -> voiceOnly((CommandSourceStack)c.getSource(), true))))
                              .then(Commands.literal("no").executes(c -> voiceOnly((CommandSourceStack)c.getSource(), false)))
                        )
                  )
            )
         );
   }

   private static int reload(CommandSourceStack source) {
      String error = SergioConfig.reload();
      if (error != null) {
         source.sendFailure(Component.literal("No se pudo leer config/hombrosafio-sergio.json: " + error));
         return 0;
      } else {
         source.sendSuccess(() -> Component.literal("Sergio recargado. " + summary()), true);
         return 1;
      }
   }

   private static int voice(CommandSourceStack source, String url, String key) {
      SergioConfig cfg = SergioConfig.get();
      if (!url.isEmpty() && !url.startsWith("https://")) {
         source.sendFailure(Component.literal("La dirección tiene que empezar con https:// (la que imprime el notebook)."));
         return 0;
      }

      cfg.colabUrl = url;
      if (key != null) {
         cfg.colabKey = key;
      }

      if (!url.isEmpty()) {
         cfg.ttsProvider = "colab";
      }

      SergioBrain.refreshVoices();
      String error = SergioConfig.save();
      if (error != null) {
         source.sendFailure(Component.literal("Quedó activo, pero no se pudo guardar el config: " + error));
         return 0;
      } else {
         source.sendSuccess(
            () -> Component.literal(
               url.isEmpty() ? "Voz de Sergio apagada: responde solo por texto." : "Voz de Sergio conectada al notebook de Colab. " + summary()
            ),
            true
         );
         return 1;
      }
   }

   private static int voiceOnly(CommandSourceStack source, boolean on) {
      SergioConfig.get().voiceOnly = on;
      String error = SergioConfig.save();
      source.sendSuccess(
         () -> Component.literal(
            (on ? "Sergio ahora habla solo por voz (si la voz falla, sale como texto)." : "Sergio vuelve a escribir en el chat lo que dice.")
               + (error == null ? "" : " (no se pudo guardar el config: " + error + ")")
         ),
         true
      );
      return 1;
   }

   private static int status(CommandSourceStack source) {
      source.sendSuccess(
         () -> Component.literal(
            summary()
               + " Sergios cargados: "
               + SergioBrain.LIVE.size()
               + "."
               + (SergioBrain.VOICES.isEmpty() ? "" : " Voces: " + String.join(", ", SergioBrain.VOICES) + ".")
         ),
         false
      );
      return 1;
   }

   private static String summary() {
      SergioConfig c = SergioConfig.get();
      return "Gemini: "
         + c.geminiKeys.size()
         + " keys ("
         + c.geminiModel
         + "), Groq: "
         + c.groqKeys.size()
         + " keys. Voz: "
         + (c.hasVoice() ? c.ttsProvider : "sin TTS")
         + ", Voice Chat "
         + (SergioBrain.VOICECHAT ? "instalado" : "no instalado")
         + ".";
   }

   static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }
}
