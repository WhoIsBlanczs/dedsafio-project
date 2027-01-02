package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.SavedDataType;
import net.minecraft.Util;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents.AllowGameMessage;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RouletteNotices {
   public static final int MAX_NOTICES = 100;
   private static final Logger LOG = LoggerFactory.getLogger("RouletteNotices");
   private static final Map<UUID, Long> LAST_ACTION = new HashMap();

   private RouletteNotices() {
   }

   public static RouletteColor colorOf(String command) {
      for (RouletteColor c : RouletteColor.values()) {
         if (c.command.equals(command)) {
            return c;
         }
      }

      return null;
   }

   public static RouletteNotices.Data data(MinecraftServer server) {
      return (RouletteNotices.Data)ar.hombrosafio.compat.P.dato(server.overworld().getDataStorage(), RouletteNotices.Data.TYPE);
   }

   private static String problem(String color, String title, String description) {
      return colorOf(color) == null ? "Elegí el color de la ruleta." : RouletteAnnouncement.problem(title, description);
   }

   private static String clean(String description) {
      return description == null ? "" : description.replace("\r", "").strip();
   }

   public static RouletteNotices.Result save(MinecraftServer server, String id, String color, String title, String description) {
      String problem = problem(color, title, description);
      if (problem != null) {
         return RouletteNotices.Result.fail(problem);
      }

      RouletteNotices.Data data = data(server);
      RouletteNotices.Notice notice = new RouletteNotices.Notice(
         id != null && !id.isEmpty() ? id : UUID.randomUUID().toString(), color, title.strip(), clean(description)
      );
      if (id != null && !id.isEmpty()) {
         int at = -1;

         for (int i = 0; i < data.notices.size(); i++) {
            if (((RouletteNotices.Notice)data.notices.get(i)).id().equals(id)) {
               at = i;
            }
         }

         if (at < 0) {
            return RouletteNotices.Result.fail("Ese anuncio ya no existe.");
         }

         data.notices.set(at, notice);
      } else {
         if (data.notices.size() >= 100) {
            return RouletteNotices.Result.fail("Se alcanzó el límite de 100 anuncios. Borrá alguno.");
         }

         data.notices.add(notice);
      }

      data.setDirty();
      return new RouletteNotices.Result(
         true, (id != null && !id.isEmpty() ? "Anuncio actualizado: " : "Anuncio guardado: ") + notice.title() + ".", notice.id()
      );
   }

   public static RouletteNotices.Result delete(MinecraftServer server, String id) {
      RouletteNotices.Data data = data(server);
      RouletteNotices.Notice notice = data.find(id);
      if (notice == null) {
         return RouletteNotices.Result.fail("Ese anuncio ya no existe.");
      }

      data.notices.remove(notice);
      data.setDirty();
      return RouletteNotices.Result.ok("Anuncio borrado: " + notice.title() + ".");
   }

   public static RouletteNotices.Result send(MinecraftServer server, String color, String title, String description) {
      String problem = problem(color, title, description);
      if (problem != null) {
         return RouletteNotices.Result.fail(problem);
      }

      String busy = RouletteManager.startNotice(server, colorOf(color), title.strip(), clean(description));
      return busy != null ? RouletteNotices.Result.fail(busy) : RouletteNotices.Result.ok("La ruleta " + color + " está girando; el anuncio sale al terminar.");
   }

   public static RouletteNotices.Result preview(ServerPlayer player, String color, String title, String description) {
      String problem = problem(color, title, description);
      if (problem != null) {
         return RouletteNotices.Result.fail(problem);
      }

      player.sendSystemMessage(RouletteAnnouncement.notice(colorOf(color), title, clean(description)));
      return RouletteNotices.Result.ok("Vista previa enviada solo a tu chat.");
   }

   static void register() {
      PayloadTypeRegistry.playS2C().register(RouletteNotices.Snapshot.TYPE, RouletteNotices.Snapshot.CODEC);
      PayloadTypeRegistry.playC2S().register(RouletteNotices.Action.TYPE, RouletteNotices.Action.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         RouletteNotices.Action.TYPE, (payload, context) -> context.server().execute(() -> handle(context.player(), payload))
      );
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> LAST_ACTION.remove(handler.player.getUUID()));
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(HombrosafioCommandAccess.admin().then(Commands.literal("anuncios").executes(c -> openCommand((CommandSourceStack)c.getSource()))))
            )
         );
      ServerMessageEvents.ALLOW_GAME_MESSAGE.register((AllowGameMessage)(server, message, overlay) -> {
         if (!overlay && RouletteAnnouncement.isConnectionMessage(message)) {
            server.getPlayerList().broadcastSystemMessage(RouletteAnnouncement.connection(message), false);
            return false;
         } else {
            return true;
         }
      });
   }

   public static boolean allowed(ServerPlayer player) {
      return ModeratorAccess.admin(player.createCommandSourceStack());
   }

   private static int openCommand(CommandSourceStack source) {
      if (source.getEntity() instanceof ServerPlayer player) {
         if (!open(player)) {
            source.sendFailure(Component.literal("No se pudo abrir el menú de anuncios (hace falta el mod actualizado)."));
            return 0;
         } else {
            return 1;
         }
      } else {
         source.sendFailure(Component.literal("El menú de anuncios se abre desde el juego."));
         return 0;
      }
   }

   public static boolean open(ServerPlayer player) {
      if (allowed(player) && ServerPlayNetworking.canSend(player, RouletteNotices.Snapshot.TYPE)) {
         P.name(LOG.info("{} abrió el menú de anuncios de ruleta", player.getGameProfile()));
         send(player, true, RouletteNotices.Result.ok(""));
         return true;
      } else {
         return false;
      }
   }

   static void handle(ServerPlayer player, RouletteNotices.Action a) {
      if (!allowed(player)) {
         P.name(LOG.info("{} pidió '{}' en el menú de anuncios sin permiso de admin", player.getGameProfile()), a.action());
      } else {
         long now = Util.getMillis();
         Long last = (Long)LAST_ACTION.put(player.getUUID(), now);
         if (last != null && now - last < 150L && !a.action().equals("refresh")) {
            send(player, false, RouletteNotices.Result.fail("Más despacio."));
         } else {
            MinecraftServer server = player.level().getServer();

            RouletteNotices.Result result = switch (a.action()) {
               case "refresh" -> RouletteNotices.Result.ok("");
               case "save" -> save(server, a.id(), a.color(), a.title(), a.description());
               case "delete" -> delete(server, a.id());
               case "preview" -> preview(player, a.color(), a.title(), a.description());
               case "send" -> send(server, a.color(), a.title(), a.description());
               default -> RouletteNotices.Result.fail("Acción desconocida.");
            };
            if (!result.message().isEmpty()) {
               P.name(LOG.info("{}: {} → {}", new Object[]{player.getGameProfile()), a.action(), result.message()});
            }

            send(player, false, result);
         }
      }
   }

   private static void send(ServerPlayer player, boolean open, RouletteNotices.Result result) {
      ServerPlayNetworking.send(
         player, new RouletteNotices.Snapshot(open, result.message(), result.ok(), result.focus(), data(player.level().getServer()).notices())
      );
   }

   public record Action(String action, String id, String color, String title, String description) implements CustomPacketPayload {
      public static final Type<RouletteNotices.Action> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_notice_action_v1"));
      public static final StreamCodec<RegistryFriendlyByteBuf, RouletteNotices.Action> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeUtf(v.action, 16);
         buf.writeUtf(v.id, 64);
         buf.writeUtf(v.color, 16);
         buf.writeUtf(v.title, 128);
         buf.writeUtf(v.description, 1024);
      }, buf -> new RouletteNotices.Action(buf.readUtf(16), buf.readUtf(64), buf.readUtf(16), buf.readUtf(128), buf.readUtf(1024)));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static final class Data extends ar.hombrosafio.compat.SavedData26 {
      public static final Codec<RouletteNotices.Data> CODEC = RecordCodecBuilder.create(
         i -> i.group(RouletteNotices.Notice.CODEC.listOf().optionalFieldOf("notices", List.of()).forGetter(d -> List.copyOf(d.notices)))
            .apply(i, RouletteNotices.Data::new)
      );
      public static final SavedDataType<RouletteNotices.Data> TYPE = new SavedDataType(
         ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_notices"), RouletteNotices.Data::new, CODEC, DataFixTypes.LEVEL
      );
      final List<RouletteNotices.Notice> notices = new ArrayList();

      public Data() {
      }

      Data(List<RouletteNotices.Notice> saved) {
         this.notices.addAll(saved);
      }

      public List<RouletteNotices.Notice> notices() {
         return List.copyOf(this.notices);
      }

      public RouletteNotices.Notice find(String id) {
         for (RouletteNotices.Notice n : this.notices) {
            if (n.id().equals(id)) {
               return n;
            }
         }

         return null;
      }
   }

   public record Notice(String id, String color, String title, String description) {
      public static final Codec<RouletteNotices.Notice> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.fieldOf("id").forGetter(RouletteNotices.Notice::id),
               Codec.STRING.fieldOf("color").forGetter(RouletteNotices.Notice::color),
               Codec.STRING.fieldOf("title").forGetter(RouletteNotices.Notice::title),
               Codec.STRING.optionalFieldOf("description", "").forGetter(RouletteNotices.Notice::description)
            )
            .apply(i, RouletteNotices.Notice::new)
      );

      public RouletteColor roulette() {
         return RouletteNotices.colorOf(this.color);
      }

      public Component component() {
         return RouletteAnnouncement.notice(this.roulette(), this.title, this.description);
      }
   }

   public record Result(boolean ok, String message, String focus) {
      static RouletteNotices.Result ok(String message) {
         return new RouletteNotices.Result(true, message, "");
      }

      static RouletteNotices.Result fail(String message) {
         return new RouletteNotices.Result(false, message, "");
      }
   }

   public record Snapshot(boolean open, String message, boolean ok, String focus, List<RouletteNotices.Notice> notices) implements CustomPacketPayload {
      public static final Type<RouletteNotices.Snapshot> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_notices_v1"));
      public static final StreamCodec<RegistryFriendlyByteBuf, RouletteNotices.Snapshot> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeBoolean(v.open);
         buf.writeUtf(v.message, 512);
         buf.writeBoolean(v.ok);
         buf.writeUtf(v.focus, 64);
         buf.writeVarInt(v.notices.size());

         for (RouletteNotices.Notice n : v.notices) {
            buf.writeUtf(n.id(), 64);
            buf.writeUtf(n.color(), 16);
            buf.writeUtf(n.title(), 128);
            buf.writeUtf(n.description(), 1024);
         }
      }, buf -> {
         boolean open = buf.readBoolean();
         String message = buf.readUtf(512);
         boolean ok = buf.readBoolean();
         String focus = buf.readUtf(64);
         int count = buf.readVarInt();
         if (count >= 0 && count <= 100) {
            ArrayList<RouletteNotices.Notice> list = new ArrayList();

            for (int i = 0; i < count; i++) {
               list.add(new RouletteNotices.Notice(buf.readUtf(64), buf.readUtf(16), buf.readUtf(128), buf.readUtf(1024)));
            }

            return new RouletteNotices.Snapshot(open, message, ok, focus, list);
         } else {
            throw new IllegalArgumentException("Invalid notice count");
         }
      });

      public Snapshot {
         notices = List.copyOf(notices);
      }

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
