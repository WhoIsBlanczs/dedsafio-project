package ar.hombrosafio.gulag;

import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AdminAuctionMessages;
import ar.hombrosafio.auction.AdminAuctions;
import ar.hombrosafio.auction.AuctionHouse;
import ar.hombrosafio.auction.AuctionStore;
import ar.hombrosafio.auction.AuctionStore.State;
import ar.hombrosafio.auth.AuthManager;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class GulagBets {
   public static final long MAX_POOL = 1000000000000L;

   private GulagBets() {
   }

   public static void validate(GulagBets.Pool p) {
      if (p.edition != null
         && p.candidates != null
         && p.bets != null
         && p.payouts != null
         && p.winners != null
         && Set.of("open", "locked", "settled", "refunded").contains(p.status)
         && p.total >= 0L
         && p.total <= 1000000000000L) {
         UUID.fromString(p.edition);
         long total = 0L;

         for (String id : p.candidates.keySet()) {
            UUID.fromString(id);
         }

         Iterator var5 = p.bets.iterator();

         while (true) {
            if (!var5.hasNext()) {
               if (total != p.total) {
                  throw new IllegalArgumentException("Invalid gulag pool balance");
               }

               if (p.closed() && p.payouts.values().stream().mapToLong(Long::longValue).sum() != p.total) {
                  throw new IllegalArgumentException("Incomplete gulag payout");
               }

               for (Entry<String, Long> e : p.payouts.entrySet()) {
                  UUID.fromString((String)e.getKey());
                  if ((Long)e.getValue() < 0L) {
                     throw new IllegalArgumentException("Negative payout");
                  }
               }

               return;
            }

            GulagBets.Bet bet = (GulagBets.Bet)var5.next();
            UUID.fromString(bet.player());
            UUID.fromString(bet.target());
            if (bet.amount() < 1L || bet.amount() > 1000000000L || !p.candidates.containsKey(bet.target())) {
               break;
            }

            bet.player();
            if (false) {
               break;
            }

            total = Math.addExact(total, bet.amount());
         }

         throw new IllegalArgumentException("Invalid gulag bet");
      } else {
         throw new IllegalArgumentException("Invalid gulag betting ledger");
      }
   }

   public static GulagBets.Pool pool(MinecraftServer s) {
      return AuctionHouse.forServer(s).state().gulagPool;
   }

   private static Map<String, String> roster() {
      LinkedHashMap<String, String> result = new LinkedHashMap();
      Gulag.data().entrants.forEach((id, e) -> result.put(id, e.name));
      return result;
   }

   public static void open(MinecraftServer s) {
      AuctionStore db = AuctionHouse.forServer(s);
      GulagBets.Pool old = db.state().gulagPool;
      if (old != null && Objects.equals(old.edition, Gulag.data().edition)) {
         if (!old.open()) {
            throw new IllegalStateException("Las apuestas de esta edición ya están cerradas; prepará otra edición.");
         }

         updateRoster(s);
      } else {
         if (old != null && !old.closed()) {
            throw new IllegalStateException("Primero cancelá o terminá el pozo anterior.");
         }

         State next = db.state().copy();
         next.gulagPool = new GulagBets.Pool();
         next.gulagPool.edition = Gulag.data().edition;
         next.gulagPool.candidates = roster();
         db.change(next);
      }
   }

   private static GulagBets.Pool require(MinecraftServer s) {
      GulagBets.Pool p = pool(s);
      if (p != null && Objects.equals(p.edition, Gulag.data().edition)) {
         return p;
      } else {
         throw new IllegalStateException("No hay un pozo de apuestas para este gulag.");
      }
   }

   private static SafeFunds bank(UUID id) {
      PlayerState account = Hombrosafio.instance().findPlayerState(id);
      if (account == null) {
         throw new IllegalStateException("No se encontró el cajero de una apuesta; se conservó el pozo.");
      } else {
         return SafeFunds.ofRaw(account.safeRed, account.safeGreen, account.safeBlue);
      }
   }

   private static void commit(MinecraftServer s, AuctionStore db, State next, Map<String, Long> credits) {
      if (credits.isEmpty()) {
         db.change(next);
      } else {
         LinkedHashMap<UUID, SafeFunds> balances = new LinkedHashMap();
         credits.forEach((id, amount) -> {
            UUID uuid = UUID.fromString(id);
            balances.put(uuid, bank(uuid).credit(1L, amount));
         });
         db.settleBank((UUID)balances.keySet().iterator().next(), balances, next);
         sync(s, balances.keySet());
      }
   }

   private static void sync(MinecraftServer s, Collection<UUID> ids) {
      for (UUID id : ids) {
         ServerPlayer online = s.getPlayerList().getPlayer(id);
         if (online != null && AuthManager.getInstance().isAuthenticated(online)) {
            SafeManager.sync(online);
         }
      }
   }

   public static void updateRoster(MinecraftServer s, Map<String, String> candidates, boolean lock) {
      GulagBets.Pool p = require(s);
      if (!p.open()) {
         throw new IllegalStateException("Las apuestas y la lista ya están cerradas para esta partida.");
      }

      changeRoster(s, candidates, lock);
   }

   public static void refreshParticipants(MinecraftServer s) {
      GulagBets.Pool p = require(s);
      if (!p.closed()) {
         changeRoster(s, roster(), !p.open());
      }
   }

   private static void changeRoster(MinecraftServer s, Map<String, String> candidates, boolean lock) {
      AuctionStore db = AuctionHouse.forServer(s);
      State next = db.state().copy();
      GulagBets.Pool n = next.gulagPool;
      LinkedHashMap<String, Long> credits = new LinkedHashMap();
      n.bets.removeIf(b -> {
         b.player();
         boolean refund = false || !candidates.containsKey(b.target());
         if (refund) {
            credits.merge(b.player(), b.amount(), Math::addExact);
            n.total = n.total - b.amount();
         }

         return refund;
      });
      n.candidates = new LinkedHashMap(candidates);
      if (lock) {
         n.status = "locked";
      }

      commit(s, db, next, credits);
      if (!credits.isEmpty()) {
         broadcast(s, header().append(Component.literal("Se devolvieron las apuestas afectadas por los cambios de participantes.").withColor(16777215)));
      }
   }

   public static void updateRoster(MinecraftServer s) {
      updateRoster(s, roster(), false);
   }

   public static void bet(ServerPlayer player, String target, long amount) {
      MinecraftServer s = player.level().getServer();
      GulagData data = Gulag.data();
      if (!AuthManager.getInstance().isAuthenticated(player)) {
         throw new IllegalArgumentException("Tenés que iniciar sesión con /login antes de apostar.");
      }

      if (!data.active) {
         throw new IllegalArgumentException("No hay un gulag abierto para apostar.");
      }

      if (!Gulag.supportsBets()) {
         throw new IllegalArgumentException("Las apuestas están disponibles en Atrapa la cola y Piso en caída.");
      }

      player.getUUID().toString();
      if (false) {
         throw new IllegalArgumentException("Estás inscripto como participante: solo pueden apostar quienes no juegan.");
      }

      if (true) {
         player.level();
         if (true && true) {
            GulagBets.Pool p = require(s);
            if (!p.open()) {
               throw new IllegalArgumentException("Las apuestas se cierran al empezar la partida.");
            }

            String candidate = (String)p.candidates
               .entrySet()
               .stream()
               .filter(e -> ((String)e.getValue()).equalsIgnoreCase(target))
               .map(Entry::getKey)
               .findFirst()
               .orElseThrow(() -> new IllegalArgumentException("Ese jugador no está inscripto en el gulag."));
            if (amount >= 1L && amount <= 1000000000L && amount <= 1000000000000L - p.total) {
               if (p.bets.size() < 10000 && p.bets.stream().filter(b -> b.player().equals(player.getUUID().toString())).count() < 100L) {
                  UUID var10000 = player.getUUID();
                  ApuestasGulag.antes(player, amount);
                  SafeFunds balance = bank(var10000);
                  long reserved = AdminAuctions.reserved(s, player.getUUID());
                  if (balance.value().subtract(BigInteger.valueOf(reserved)).compareTo(BigInteger.valueOf(amount)) < 0) {
                     throw new IllegalArgumentException(
                        "No tenés tantas deditas en el cajero personal. Guardalas en el cajero antes de que abra el gulag (1 verde = 100 azules, 1 roja = 10.000)."
                     );
                  }

                  AuctionStore db = AuctionHouse.forServer(s);
                  State next = db.state().copy();
                  next.gulagPool.bets.add(new GulagBets.Bet(player.getUUID().toString(), player.getName().getString(), candidate, amount));
                  next.gulagPool.total += amount;
                  db.settleBank(player.getUUID(), Map.of(player.getUUID(), balance.debit(1L, amount)), next);
                  sync(s, List.of(player.getUUID()));
                  broadcast(
                     s,
                     header()
                        .append(Component.literal(player.getName().getString()).withColor(5635925))
                        .append(Component.literal(" apostó ").withColor(16777215))
                        .append(AdminAuctionMessages.money(amount))
                        .append(Component.literal(" por " + (String)p.candidates.get(candidate) + ".").withColor(16777215))
                  );
                  return;
               }

               throw new IllegalArgumentException("Se alcanzó el límite de apuestas para esta partida.");
            }

            throw new IllegalArgumentException("Cantidad de fichas fuera del límite.");
         }
      }

      throw new IllegalArgumentException("Tenés que estar como espectador dentro del gulag para apostar.");
   }

   public static Map<String, Long> payouts(GulagBets.Pool pool, Set<String> winners) {
      TreeMap<String, Long> stakes = new TreeMap();

      for (GulagBets.Bet b : pool.bets) {
         if (winners.contains(b.target())) {
            stakes.merge(b.player(), b.amount(), Math::addExact);
         }
      }

      if (stakes.isEmpty()) {
         return refunds(pool);
      }

      long eligible = stakes.values().stream().mapToLong(Long::longValue).sum();
      LinkedHashMap<String, Long> result = new LinkedHashMap();
      HashMap<String, BigInteger> remainders = new HashMap();
      long distributed = 0L;

      for (Entry<String, Long> e : stakes.entrySet()) {
         BigInteger[] parts = BigInteger.valueOf(pool.total).multiply(BigInteger.valueOf((Long)e.getValue())).divideAndRemainder(BigInteger.valueOf(eligible));
         long value = parts[0].longValueExact();
         result.put((String)e.getKey(), value);
         remainders.put((String)e.getKey(), parts[1]);
         distributed += value;
      }

      List<String> order = stakes.keySet().stream().sorted(Comparator.comparing((String k) -> remainders.get(k)).reversed().thenComparing(k -> k)).toList();

      for (int i = 0; i < pool.total - distributed; i++) {
         result.merge((String)order.get(i), 1L, Math::addExact);
      }

      return result;
   }

   private static Map<String, Long> refunds(GulagBets.Pool p) {
      LinkedHashMap<String, Long> result = new LinkedHashMap();
      p.bets.forEach(b -> result.merge(b.player(), b.amount(), Math::addExact));
      return result;
   }

   public static void settle(MinecraftServer s, Set<String> winners, boolean cancel) {
      AuctionStore db = AuctionHouse.forServer(s);
      GulagBets.Pool pool = db.state().gulagPool;
      if (pool != null && pool.edition.equals(Gulag.data().edition) && !pool.closed()) {
         boolean noWinningBets = pool.bets.stream().noneMatch(b -> winners.contains(b.target()));
         Map<String, Long> payments = cancel ? refunds(pool) : payouts(pool, winners);
         State next = db.state().copy();
         GulagBets.Pool n = next.gulagPool;
         n.status = !cancel && !noWinningBets ? "settled" : "refunded";
         n.winners = new LinkedHashSet(winners);
         n.payouts = payments;
         next.gulagHistory.add(new GulagBets.Result(n.edition, n.status, n.total, n.winners, n.payouts));

         while (next.gulagHistory.size() > 100) {
            next.gulagHistory.removeFirst();
         }

         commit(s, db, next, payments);
         if (pool.total > 0L) {
            broadcast(
               s,
               header()
                  .append(
                     Component.literal(
                           n.status.equals("refunded")
                              ? "Apuestas devueltas al cajero. Pozo: "
                              : "Pozo repartido y depositado en los cajeros de los apostadores ganadores: "
                        )
                        .withColor(16777215)
                  )
                  .append(AdminAuctionMessages.money(pool.total))
            );
         }
      }
   }

   public static Component info(ServerPlayer player) {
      GulagBets.Pool p = require(player.level().getServer());
      long mine = p.bets.stream().filter(b -> b.player().equals(player.getUUID().toString())).mapToLong(GulagBets.Bet::amount).sum();
      return header()
         .append(Component.literal(p.open() ? "Abiertas · Pozo: " : "Cerradas · Pozo: ").withColor(16777215))
         .append(AdminAuctionMessages.money(p.total))
         .append(Component.literal(" · Apostaste: ").withColor(16777215))
         .append(AdminAuctionMessages.money(mine));
   }

   private static MutableComponent header() {
      return Component.literal("[Apuestas] ").withColor(5636095);
   }

   private static void broadcast(MinecraftServer s, Component message) {
      s.getPlayerList().broadcastSystemMessage(message, false);
      s.sendSystemMessage(message);
   }

   public record Bet(String player, String name, String target, long amount) {
   }

   public static final class Pool {
      public String edition;
      public String status = "open";
      public Map<String, String> candidates = new LinkedHashMap();
      public List<GulagBets.Bet> bets = new ArrayList();
      public long total;
      public Map<String, Long> payouts = new LinkedHashMap();
      public Set<String> winners = new LinkedHashSet();

      public boolean open() {
         return "open".equals(this.status);
      }

      public boolean closed() {
         return "settled".equals(this.status) || "refunded".equals(this.status);
      }
   }

   public record Result(String edition, String outcome, long total, Set<String> winners, Map<String, Long> payouts) {
   }
}
