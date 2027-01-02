package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.DeathVoteRosterPayload.Entry;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.storage.LevelResource;

public final class RedDeathVote {
   public static MenuType<DeathVoteMenu> MENU;
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path file;
   static RedDeathVote.Round round;
   private static int sequence;
   private static int pendingDeaths = 1;
   private static int pendingSeconds = 60;
   private static long lastNanos;
   private static int ticks;

   private RedDeathVote() {
   }

   public static void register() {
      MENU = (MenuType<DeathVoteMenu>)Registry.register(
         BuiltInRegistries.MENU, RedDisasters.id("death_vote"), new MenuType(DeathVoteMenu::new, FeatureFlagSet.of())
      );
      PayloadTypeRegistry.playS2C().register(DeathVoteRosterPayload.TYPE, DeathVoteRosterPayload.CODEC);
      ServerLifecycleEvents.SERVER_STARTED.register(RedDeathVote::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         clock(System.nanoTime());
         save();
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         round = null;
         file = null;
         lastNanos = 0L;
         ticks = 0;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> tick(s, System.nanoTime()));
   }

   static void configure(int deaths, int seconds) {
      pendingDeaths = deaths;
      pendingSeconds = seconds;
   }

   static boolean begin(MinecraftServer server) {
      RedDeathVote.Round r = new RedDeathVote.Round();
      r.token = sequence = sequence % 30000 + 1;
      r.deaths = pendingDeaths;
      r.remainingNanos = pendingSeconds * 1000000000L;

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (AuthManager.getInstance().isAuthenticated(p)) {
            r.roster.add(new Entry(p.getUUID(), p.getName().getString(), eligible(p)));
         }
      }

      r.roster.sort(Comparator.comparing(e -> e.name().toLowerCase(Locale.ROOT)));
      long living = r.roster.stream().filter(Entry::eligible).count();
      if (living >= 2L && r.deaths < living) {
         round = r;
         lastNanos = System.nanoTime();
         ticks = 0;
         save();
         announce(
            server,
            "Votación de muerte: tenés "
               + pendingSeconds
               + " segundos para elegir a otra persona. Morirán los "
               + r.deaths
               + " más votados. Los empates en el último puesto se sortean."
         );

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            open(p);
         }

         return true;
      } else {
         announce(server, "No se inició la votación: hacen falta al menos dos participantes vivos y menos condenados que participantes.");
         return false;
      }
   }

   static boolean eligible(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      return RedDisasters.eligible(p) && state != null && !state.eliminated;
   }

   static boolean active() {
      return round != null && !round.resolved && RouletteRevilMoments.isActive(RouletteRevilMoment.DEATH_VOTE);
   }

   static void clock(long now) {
      if (lastNanos != 0L && active()) {
         round.remainingNanos = Math.max(0L, round.remainingNanos - Math.max(0L, now - lastNanos));
      }

      lastNanos = now;
   }

   static void tick(MinecraftServer s, long now) {
      clock(now);
      ticks++;
      if (!RouletteRevilMoments.isActive(RouletteRevilMoment.DEATH_VOTE) || round != null && !round.resolved) {
         if (active() && round.remainingNanos == 0L) {
            resolve(s);
         } else if (active()) {
            if (ticks % 20 == 0) {
               for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                  if (canVote(p, round) && !(p.containerMenu instanceof DeathVoteMenu)) {
                     open(p);
                  }
               }

               save();
            }
         }
      } else {
         if (round != null) {
            for (UUID id : round.verdicts) {
               Hombrosafio.instance().recordRedDisconnectDeath(id);
            }
         }

         RouletteRevilMoments.finish(s, RouletteRevilMoment.DEATH_VOTE.id);
      }
   }

   static boolean canVote(ServerPlayer p, RedDeathVote.Round r) {
      return active()
         && round == r
         && eligible(p)
         && r.roster.stream().anyMatch(e -> e.id().equals(p.getUUID()) && e.eligible())
         && !r.votes.containsKey(p.getUUID());
   }

   static boolean validChoice(ServerPlayer p, RedDeathVote.Round r, int index) {
      return canVote(p, r)
         && index >= 0
         && index < r.roster.size()
         && ((Entry)r.roster.get(index)).eligible()
         && !((Entry)r.roster.get(index)).id().equals(p.getUUID());
   }

   static void open(ServerPlayer p) {
      if (active() && AuthManager.getInstance().isAuthenticated(p) && ServerPlayNetworking.canSend(p, DeathVoteRosterPayload.TYPE)) {
         RedDeathVote.Round r = round;
         ServerPlayNetworking.send(p, new DeathVoteRosterPayload(r.token, List.copyOf(r.roster)));
         p.closeContainer();
         p.openMenu(new SimpleMenuProvider((id, inv, player) -> new DeathVoteMenu(id, inv, r), Component.literal("Votación de muerte")));
      }
   }

   static boolean cast(ServerPlayer p, RedDeathVote.Round r, int index) {
      clock(System.nanoTime());
      if (r.remainingNanos > 0L && validChoice(p, r, index)) {
         Entry target = (Entry)r.roster.get(index);
         r.votes.put(p.getUUID(), target.id());
         save();
         p.sendSystemMessage(Component.literal("Voto confirmado por " + target.name() + ". No podés cambiarlo.").withStyle(ChatFormatting.RED));
         return true;
      } else {
         return false;
      }
   }

   static int seconds() {
      return active() ? (int)((round.remainingNanos + 999999999L) / 1000000000L) : 0;
   }

   static void resolve(MinecraftServer s) {
      if (active()) {
         RedDeathVote.Round r = round;
         HashMap<UUID, Integer> totals = new HashMap();
         r.votes.values().forEach(id -> totals.merge(id, 1, Integer::sum));
         ArrayList<Entry> ranked = new ArrayList(r.roster.stream().filter(Entry::eligible).toList());
         Collections.shuffle(ranked);
         ranked.sort(Comparator.comparingInt((Entry ex) -> (Integer)totals.getOrDefault(ex.id(), 0)).reversed());

         for (Entry e : ranked.stream().limit(r.deaths).toList()) {
            r.verdicts.add(e.id());
         }

         r.resolved = true;
         save();

         for (Entry e : r.roster) {
            if (r.verdicts.contains(e.id())) {
               announce(s, e.name() + " fue condenado con " + totals.getOrDefault(e.id(), 0) + " voto(s).");
               ServerPlayer p = s.getPlayerList().getPlayer(e.id());
               if (p == null || !AuthManager.getInstance().isAuthenticated(p)) {
                  Hombrosafio.instance().recordRedDisconnectDeath(e.id());
               } else if (eligible(p)) {
                  p.closeContainer();
                  DamageSource cause = new DamageSource(
                     p.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(RedDisasters.damageKey("revil_vote"))
                  );
                  p.getCombatTracker().recordDamage(cause, p.getHealth());
                  p.setHealth(0.0F);
                  p.die(cause);
               }
            }
         }

         if (r.verdicts.isEmpty()) {
            announce(s, "La votación terminó sin votos válidos.");
         }

         RouletteRevilMoments.finish(s, RouletteRevilMoment.DEATH_VOTE.id);
      }
   }

   static void finish(MinecraftServer s) {
      for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) {
         if (p.containerMenu instanceof DeathVoteMenu) {
            p.closeContainer();
         }
      }

      round = null;
      save();
   }

   private static void announce(MinecraftServer s, String text) {
      s.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED), false);
   }

   private static void load(MinecraftServer s) {
      file = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/death-vote.json");
      lastNanos = System.nanoTime();
      round = null;
      ticks = 0;

      try {
         if (Files.exists(file, new LinkOption[0])) {
            round = (RedDeathVote.Round)JSON.fromJson(Files.readString(file), RedDeathVote.Round.class);
            if (round != null) {
               if (round.roster == null
                  || round.votes == null
                  || round.verdicts == null
                  || round.roster.size() > 1024
                  || round.remainingNanos < 0L
                  || round.remainingNanos > 7200000000000L) {
                  throw new IllegalStateException("Invalid saved vote");
               }

               sequence = Math.max(sequence, round.token);
            }
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo cargar la votación", e);
      }

      if (!RouletteRevilMoments.isActive(RouletteRevilMoment.DEATH_VOTE)) {
         round = null;
      }
   }

   private static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, JSON.toJson(round), new OpenOption[0]);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la votación", e);
         }
      }
   }

   static final class Round {
      int token;
      int deaths;
      long remainingNanos;
      boolean resolved;
      List<Entry> roster = new ArrayList();
      Map<UUID, UUID> votes = new LinkedHashMap();
      Set<UUID> verdicts = new LinkedHashSet();
   }
}
