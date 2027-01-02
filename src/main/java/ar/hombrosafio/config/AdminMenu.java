package ar.hombrosafio.config;

import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.config.SeasonConfig.Change;
import ar.hombrosafio.config.SeasonConfig.Origin;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class AdminMenu {
   public static MenuType<AdminConfigMenu> MENU;
   public static final int HISTORY_SHOWN = 60;

   private AdminMenu() {
   }

   public static void register() {
      MENU = (MenuType<AdminConfigMenu>)Registry.register(
         BuiltInRegistries.MENU,
         ResourceLocation.fromNamespaceAndPath("hombrosafio", "admin_config"),
         new ExtendedScreenHandlerType<AdminConfigMenu, AdminMenu.Snapshot>(AdminConfigMenu::new, AdminMenu.Snapshot.CODEC)
      );
      PayloadTypeRegistry.playS2C().register(AdminMenu.SyncPayload.TYPE, AdminMenu.SyncPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(AdminMenu.ActionPayload.TYPE, AdminMenu.ActionPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         AdminMenu.ActionPayload.TYPE, (payload, context) -> context.server().execute(() -> handle(context.player(), payload))
      );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(
                     HombrosafioCommandAccess.admin()
                        .then(Commands.literal("menu").executes(c -> open(((CommandSourceStack)c.getSource()).getPlayerOrException()) ? 1 : 0))
                  )
            )
         );
      SeasonConfig.onAnyChange(server -> {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof AdminConfigMenu m) {
               push(p, m);
            }
         }
      });
   }

   public static AdminMenu.Snapshot snapshot() {
      LinkedHashMap<String, Boolean> features = new LinkedHashMap();

      for (Feature f : Feature.values()) {
         features.put(f.id, f.on());
      }

      LinkedHashMap<String, Double> settings = new LinkedHashMap();

      for (Setting s : Settings.all()) {
         settings.put(s.key, s.get());
      }

      List<Change> history = SeasonConfig.history();
      if (history.size() > 60) {
         history = history.subList(history.size() - 60, history.size());
      }

      return new AdminMenu.Snapshot(SeasonConfig.origin() == Origin.NUEVA, features, settings, history);
   }

   public static boolean open(ServerPlayer player) {
      if (!ModeratorAccess.isAdmin(player)) {
         return false;
      }

      player.closeContainer();
      final AdminMenu.Snapshot opening = snapshot();
      return player.openMenu(new ExtendedScreenHandlerFactory<AdminMenu.Snapshot>() {
         public AdminMenu.Snapshot getScreenOpeningData(ServerPlayer viewer) {
            return opening;
         }

         public Component getDisplayName() {
            return Component.literal("Menú de admin · Temporada");
         }

         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
            return new AdminConfigMenu(id, inventory, opening);
         }
      }).isPresent();
   }

   private static void push(ServerPlayer player, AdminConfigMenu menu) {
      AdminMenu.Snapshot next = snapshot();
      menu.receive(next);
      ServerPlayNetworking.send(player, new AdminMenu.SyncPayload(menu.containerId, next));
   }

   public static void handle(ServerPlayer player, AdminMenu.ActionPayload payload) {
      if (player.containerMenu instanceof AdminConfigMenu menu && menu.containerId == payload.containerId() && menu.stillValid(player)) {
         CommandSourceStack source = player.createCommandSourceStack();

         try {
            switch (payload.action()) {
               case 0:
                  Feature feature = (Feature)Feature.byId(payload.key()).orElse(null);
                  if (feature == null) {
                     return;
                  }

                  boolean on = payload.value() != 0.0;
                  if (SeasonConfig.set(source, feature, on) && on && payload.announce()) {
                     announce(player.level().getServer(), feature);
                  }
                  break;
               case 1:
               case 2:
                  Setting setting = (Setting)Settings.byKey(payload.key()).orElse(null);
                  if (setting == null) {
                     return;
                  }

                  double value = payload.action() == 2 ? setting.defaultValue : payload.value();
                  if (!Double.isFinite(value)) {
                     return;
                  }

                  SeasonConfig.set(source, setting, value);
                  break;
               case 3:
                  if (payload.key().equals("nueva")) {
                     SeasonConfig.preset(source, Origin.NUEVA);
                  } else {
                     if (!payload.key().equals("anterior")) {
                        return;
                     }

                     SeasonConfig.preset(source, Origin.ANTERIOR);
                  }
                  break;
               default:
                  return;
            }
         } catch (RuntimeException e) {
            player.sendSystemMessage(Component.literal(e.getMessage() == null ? "No se pudo aplicar el cambio." : e.getMessage()).withStyle(ChatFormatting.RED));
         }

         if (player.containerMenu == menu) {
            push(player, menu);
         }
      }
   }

   static void announce(MinecraftServer server, Feature feature) {
      server.getPlayerList()
         .broadcastSystemMessage(
            Component.literal("¡Se desbloqueó: " + feature.title + "!").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}), false
         );

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
         p.connection
            .send(
               new ClientboundSetTitleTextPacket(
                  Component.literal("¡Nuevo desbloqueo!").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
               )
            );
         p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(feature.title).withStyle(ChatFormatting.YELLOW)));
         p.connection
            .send(
               new ClientboundSoundPacket(
                  BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE),
                  SoundSource.MASTER,
                  p.getX(),
                  p.getY(),
                  p.getZ(),
                  1.0F,
                  1.0F,
                  p.getRandom().nextLong()
               )
            );
      }
   }

   public record ActionPayload(int containerId, int action, String key, double value, boolean announce) implements CustomPacketPayload {
      public static final int FEATURE = 0;
      public static final int SETTING = 1;
      public static final int RESET = 2;
      public static final int PRESET = 3;
      public static final Type<AdminMenu.ActionPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "admin_config_action"));
      public static final StreamCodec<RegistryFriendlyByteBuf, AdminMenu.ActionPayload> CODEC = StreamCodec.of((b, v) -> {
         b.writeVarInt(v.containerId());
         b.writeVarInt(v.action());
         b.writeUtf(v.key(), 64);
         b.writeDouble(v.value());
         b.writeBoolean(v.announce());
      }, b -> new AdminMenu.ActionPayload(b.readVarInt(), b.readVarInt(), b.readUtf(64), b.readDouble(), b.readBoolean()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Snapshot(boolean newWorld, Map<String, Boolean> features, Map<String, Double> settings, List<Change> history) {
      public static final StreamCodec<RegistryFriendlyByteBuf, AdminMenu.Snapshot> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeBoolean(v.newWorld());
         buf.writeVarInt(v.features().size());
         v.features().forEach((k, on) -> {
            buf.writeUtf(k, 64);
            buf.writeBoolean(on);
         });
         buf.writeVarInt(v.settings().size());
         v.settings().forEach((k, value) -> {
            buf.writeUtf(k, 64);
            buf.writeDouble(value);
         });
         buf.writeVarInt(v.history().size());

         for (Change c : v.history()) {
            buf.writeUtf(c.date(), 32);
            buf.writeUtf(c.actor(), 64);
            buf.writeUtf(c.detail(), 256);
         }
      }, buf -> {
         boolean newWorld = buf.readBoolean();
         int n = bounded(buf.readVarInt(), 512);
         LinkedHashMap<String, Boolean> features = new LinkedHashMap();

         for (int i = 0; i < n; i++) {
            features.put(buf.readUtf(64), buf.readBoolean());
         }

         n = bounded(buf.readVarInt(), 1024);
         LinkedHashMap<String, Double> settings = new LinkedHashMap();

         for (int i = 0; i < n; i++) {
            settings.put(buf.readUtf(64), buf.readDouble());
         }

         n = bounded(buf.readVarInt(), 256);
         ArrayList<Change> history = new ArrayList();

         for (int i = 0; i < n; i++) {
            history.add(new Change(buf.readUtf(32), buf.readUtf(64), buf.readUtf(256)));
         }

         return new AdminMenu.Snapshot(newWorld, features, settings, history);
      });

      public Snapshot {
         features = Map.copyOf(features);
         settings = Map.copyOf(settings);
         history = List.copyOf(history);
      }

      public boolean on(Feature f) {
         return (Boolean)this.features.getOrDefault(f.id, false);
      }

      public double value(Setting s) {
         return (Double)this.settings.getOrDefault(s.key, s.defaultValue);
      }

      private static int bounded(int n, int max) {
         if (n >= 0 && n <= max) {
            return n;
         } else {
            throw new IllegalArgumentException("Invalid size");
         }
      }
   }

   public record SyncPayload(int containerId, AdminMenu.Snapshot snapshot) implements CustomPacketPayload {
      public static final Type<AdminMenu.SyncPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "admin_config_sync"));
      public static final StreamCodec<RegistryFriendlyByteBuf, AdminMenu.SyncPayload> CODEC = StreamCodec.of((b, v) -> {
         b.writeVarInt(v.containerId());
         AdminMenu.Snapshot.CODEC.encode(b, v.snapshot());
      }, b -> new AdminMenu.SyncPayload(b.readVarInt(), (AdminMenu.Snapshot)AdminMenu.Snapshot.CODEC.decode(b)));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
