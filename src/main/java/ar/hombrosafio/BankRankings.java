package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.team.Team;
import ar.hombrosafio.team.TeamManager;
import ar.hombrosafio.team.TeamSafeStorage;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public record BankRankings(List<BankRankings.Row> players, List<BankRankings.Row> teams) implements CustomPacketPayload {
   public static final Type<BankRankings> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "bank_rankings"));
   public static final StreamCodec<RegistryFriendlyByteBuf, BankRankings> CODEC = StreamCodec.of((b, p) -> {
      write(b, p.players);
      write(b, p.teams);
   }, b -> new BankRankings(read(b), read(b)));
   private static final Map<UUID, BankRankings> sent = new HashMap();

   public BankRankings(List<BankRankings.Row> players, List<BankRankings.Row> teams) {
      players = List.copyOf(players);
      teams = List.copyOf(teams);
      if (players.size() <= 5 && teams.size() <= 5) {
         this.players = players;
         this.teams = teams;
      } else {
         throw new IllegalArgumentException("Ranking limit exceeded");
      }
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   private static void write(RegistryFriendlyByteBuf b, List<BankRankings.Row> rows) {
      b.writeVarInt(rows.size());

      for (BankRankings.Row r : rows) {
         b.writeUtf(r.name, 64);
         b.writeVarLong(r.red);
         b.writeVarInt(r.green);
         b.writeVarInt(r.blue);
         b.writeBoolean(r.playerId != null);
         if (r.playerId != null) {
            b.writeUUID(r.playerId);
         }

         b.writeInt(r.color);
      }
   }

   private static List<BankRankings.Row> read(RegistryFriendlyByteBuf b) {
      int n = b.readVarInt();
      if (n >= 0 && n <= 5) {
         ArrayList<BankRankings.Row> rows = new ArrayList();

         for (int i = 0; i < n; i++) {
            rows.add(new BankRankings.Row(b.readUtf(64), b.readVarLong(), b.readVarInt(), b.readVarInt(), b.readBoolean() ? b.readUUID() : null, b.readInt()));
         }

         return rows;
      } else {
         throw new IllegalArgumentException("Invalid ranking size");
      }
   }

   public static List<BankRankings.Row> top(Collection<BankRankings.Row> rows) {
      return rows.stream()
         .filter(r -> r.value().signum() > 0)
         .sorted(
            Comparator.comparing(BankRankings.Row::value)
               .reversed()
               .thenComparing(BankRankings.Row::name, String.CASE_INSENSITIVE_ORDER)
               .thenComparing(BankRankings.Row::name)
         )
         .limit(5L)
         .toList();
   }

   private static BankRankings.Row row(String name, long r, long g, long b) {
      SafeFunds funds = SafeFunds.ofRaw(r, g, b);
      String label = name.replaceAll("[\\p{Cntrl}§]", "");
      if (label.length() > 64) {
         label = label.substring(0, 64);
      }

      return new BankRankings.Row(label, funds.red(), (int)funds.green(), (int)funds.blue());
   }

   public static BankRankings snapshot() {
      Hombrosafio mod = Hombrosafio.instance();
      ArrayList<BankRankings.Row> individuals = new ArrayList();
      ArrayList<BankRankings.Row> groups = new ArrayList();

      for (Entry<UUID, String> account : mod.savedPlayerNames(false).entrySet()) {
         PlayerState p = mod.findPlayerState((UUID)account.getKey());
         BankRankings.Row entry = row((String)account.getValue(), p.safeRed, p.safeGreen, p.safeBlue);
         individuals.add(new BankRankings.Row(entry.name(), entry.red(), entry.green(), entry.blue(), (UUID)account.getKey()));
      }

      for (Team team : TeamManager.getInstance().getAllTeams()) {
         TeamSafeStorage bank = team.getSafe();
         BankRankings.Row entry = row(team.getName(), bank.red, bank.green, bank.blue);
         groups.add(new BankRankings.Row(entry.name(), entry.red(), entry.green(), entry.blue(), null, P.textColor(team.getColor()).getValue()));
      }

      return new BankRankings(top(individuals), top(groups));
   }

   public static void sync(MinecraftServer server) {
      BankRankings packet = snapshot();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (AuthManager.getInstance().isAuthenticated(p) && ServerPlayNetworking.canSend(p, TYPE) && !packet.equals(sent.get(p.getUUID()))) {
            ServerPlayNetworking.send(p, packet);
            sent.put(p.getUUID(), packet);
         }
      }
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> sent.remove(h.player.getUUID()));
      ServerPlayConnectionEvents.JOIN.register((Join)(h, s, server) -> sent.remove(h.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> sent.clear());
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (s.getTickCount() % 40 == 0) {
            sync(s);
         }
      });
   }

   public record Row(String name, long red, int green, int blue, UUID playerId, int color) {
      public Row(String name, long red, int green, int blue, UUID id) {
         this(name, red, green, blue, id, 3745295);
      }

      public Row(String name, long red, int green, int blue) {
         this(name, red, green, blue, null, 3745295);
      }

      public Row(String name, long red, int green, int blue, UUID playerId, int color) {
         if (name != null && name.length() <= 64 && red >= 0L && green >= 0 && green <= 99 && blue >= 0 && blue <= 99) {
            this.name = name;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.playerId = playerId;
            this.color = color;
         } else {
            throw new IllegalArgumentException("Invalid bank ranking row");
         }
      }

      public BigInteger value() {
         return new SafeFunds(this.red, this.green, this.blue).value();
      }
   }
}
