package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import net.minecraft.Util;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import ar.hombrosafio.missions.DailyMissionData.RewardContents;
import ar.hombrosafio.missions.MissionGoals.Kind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MissionAdmin {
   public static final int MAX_GOALS = 32;
   private static final Map<UUID, Long> LAST_ACTION = new HashMap();
   private static final Logger LOG = LoggerFactory.getLogger("MissionAdmin");

   private MissionAdmin() {
   }

   public static Mission find(DailyMissionData data, int number) {
      Mission draft = data.draftForNumber(number);
      return draft != null ? draft : data.forNumber(number);
   }

   public static boolean isDraft(DailyMissionData data, Mission m) {
      return data.drafts.containsKey(m.date()) && ((Mission)data.drafts.get(m.date())).id().equals(m.id());
   }

   public static int nextNumber(DailyMissionData data) {
      return Stream.concat(data.drafts.values().stream(), data.missions.values().stream()).mapToInt(Mission::day).max().orElse(0) + 1;
   }

   private static String title(String raw) {
      return raw == null ? "" : raw.trim();
   }

   public static MissionAdmin.Result create(MinecraftServer server, int number, String rawTitle, boolean event) {
      return create(server, number, rawTitle, event, false);
   }

   public static MissionAdmin.Result create(MinecraftServer server, int number, String rawTitle, boolean event, boolean secondary) {
      if (event && secondary) {
         return MissionAdmin.Result.fail("Una misión de evento no puede ser secundaria.");
      }

      DailyMissionData data = DailyMissionData.get(server);
      if (number <= 0) {
         number = nextNumber(data);
      }

      String title = title(rawTitle);
      if (title.isEmpty() || title.length() > 80) {
         return MissionAdmin.Result.fail("El título debe tener entre 1 y 80 caracteres.");
      }

      if (number > 100000) {
         return MissionAdmin.Result.fail("El número de misión debe ser entre 1 y 100000.");
      }

      if (data.forNumber(number) != null || data.draftForNumber(number) != null) {
         return MissionAdmin.Result.fail("Ya existe una misión con ese número. Elegí otro para crear una nueva; sus fichas y premios se conservan.");
      }

      if (data.missions.size() + data.drafts.size() >= 4096) {
         return MissionAdmin.Result.fail("Se alcanzó el límite de misiones.");
      }

      data.putDraft(new Mission(UUID.randomUUID().toString(), DailyMissions.missionKey(number), number, title, List.of(), false, event, secondary, 0L));
      return MissionAdmin.Result.ok(
         (event ? "Misión de evento creada: #" : (secondary ? "Secundaria creada: #" : "Borrador creado: #"))
            + number
            + " · "
            + title
            + "."
            + (secondary ? " Elegí cuántas fichas paga y añadí objetivos." : "")
      );
   }

   public static MissionAdmin.Result addGoal(MinecraftServer server, int number, Kind kind, String target, int count) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission draft = data.draftForNumber(number);
      if (draft == null) {
         return MissionAdmin.Result.fail("Solo se pueden cambiar los objetivos de un borrador. Duplicá la misión para hacer otra versión.");
      }

      if (draft.manual()) {
         return MissionAdmin.Result.fail("Las misiones de evento se otorgan por un admin; no tienen objetivos.");
      }

      String problem = MissionGoals.problem(kind, target, count);
      if (problem != null) {
         return MissionAdmin.Result.fail(problem);
      }

      Requirement goal = new Requirement(MissionGoals.normalize(kind, target), count, kind.id);
      ArrayList<Requirement> goals = new ArrayList(draft.items());
      int same = -1;

      for (int i = 0; i < goals.size(); i++) {
         if (MissionGoals.key((Requirement)goals.get(i)).equals(MissionGoals.key(goal))) {
            same = i;
         }
      }

      if (same >= 0) {
         goals.set(same, goal);
      } else {
         if (goals.size() >= 32) {
            return MissionAdmin.Result.fail("Una misión puede tener hasta 32 objetivos.");
         }

         goals.add(goal);
      }

      data.putDraft(draft.withItems(goals).withActive(false));
      return MissionAdmin.Result.ok((same >= 0 ? "Objetivo actualizado: " : "Objetivo añadido: ") + MissionGoals.label(goal).getString() + " × " + count + ".");
   }

   public static MissionAdmin.Result removeGoal(MinecraftServer server, int number, int index) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission draft = data.draftForNumber(number);
      if (draft == null) {
         return MissionAdmin.Result.fail("Solo se pueden cambiar los objetivos de un borrador.");
      } else if (index >= 0 && index < draft.items().size()) {
         ArrayList<Requirement> goals = new ArrayList(draft.items());
         Requirement removed = (Requirement)goals.remove(index);
         data.putDraft(draft.withItems(goals).withActive(false));
         return MissionAdmin.Result.ok("Objetivo quitado: " + MissionGoals.label(removed).getString() + ".");
      } else {
         return MissionAdmin.Result.fail("Ese objetivo no existe.");
      }
   }

   public static MissionAdmin.Result removeGoal(MinecraftServer server, int number, Kind kind, String target) {
      Mission draft = DailyMissionData.get(server).draftForNumber(number);
      if (draft == null) {
         return MissionAdmin.Result.fail("No existe ese borrador.");
      }

      String key = MissionGoals.key(new Requirement(MissionGoals.normalize(kind, target), 1, kind.id));

      for (int i = 0; i < draft.items().size(); i++) {
         if (MissionGoals.key((Requirement)draft.items().get(i)).equals(key)) {
            return removeGoal(server, number, i);
         }
      }

      return MissionAdmin.Result.fail("Ese borrador no tiene ese objetivo.");
   }

   public static MissionAdmin.Result rename(MinecraftServer server, int number, String rawTitle) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission m = find(data, number);
      String title = title(rawTitle);
      if (m == null) {
         return MissionAdmin.Result.fail("No existe esa misión.");
      }

      if (!title.isEmpty() && title.length() <= 80) {
         Mission renamed = m.withTitle(title);
         if (isDraft(data, m)) {
            data.putDraft(renamed);
         } else {
            data.publish(renamed);
         }

         return MissionAdmin.Result.ok("Misión renombrada: " + title + ".");
      } else {
         return MissionAdmin.Result.fail("El título debe tener entre 1 y 80 caracteres.");
      }
   }

   public static MissionAdmin.Result publish(MinecraftServer server, int number) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission d = data.draftForNumber(number);
      if (d == null) {
         return MissionAdmin.Result.fail(data.forNumber(number) != null ? "Esa misión ya está publicada." : "No existe ese borrador.");
      }

      if (!d.manual() && d.items().isEmpty()) {
         return MissionAdmin.Result.fail("Añadí al menos un objetivo antes de publicar.");
      }

      if (d.secondary()) {
         if (d.chips() <= 0L) {
            return MissionAdmin.Result.fail("Elegí cuántas fichas paga la secundaria antes de publicarla.");
         }
      } else {
         if (data.editors.containsKey(d.id())) {
            return MissionAdmin.Result.fail("Cerrá el editor de premios de esta misión antes de publicarla.");
         }

         if (!data.hasRewards(d.id())) {
            return MissionAdmin.Result.fail("Configurá al menos un premio antes de publicar (botón Premios, con OP y en creativo).");
         }
      }

      if (!data.missions.containsKey(d.date()) && !data.claims.values().stream().anyMatch(claim -> claim.date().equals(d.date()))) {
         Mission mission = d.withActive(true);
         data.publish(mission);

         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(
               Component.literal(
                  mission.secondary()
                     ? "§6Nueva misión secundaria: §f"
                        + mission.title()
                        + "\n§7Paga §6"
                        + AuctionMoney.format(mission.chips())
                        + "§7 directo a tu banco. Mirala en tu guía (M)."
                     : "§bNueva misión: §f" + mission.title() + "\n§7Consultala con /misiones o en tu guía."
               )
            );
            DailyMissions.checkPlayer(player, mission.date());
         }

         return MissionAdmin.Result.ok(
            (mission.secondary() ? "Secundaria publicada: " : "Misión publicada: ") + mission.title() + ". Las demás misiones activas continúan disponibles."
         );
      } else {
         return MissionAdmin.Result.fail("Esta misión ya está publicada o tiene fichas obtenidas. Sus premios se conservan.");
      }
   }

   public static MissionAdmin.Result setChips(MinecraftServer server, int number, long chips) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission m = find(data, number);
      if (m == null) {
         return MissionAdmin.Result.fail("No existe esa misión.");
      }

      if (!m.secondary()) {
         return MissionAdmin.Result.fail("Solo las misiones secundarias pagan fichas; las principales usan su caja de premios.");
      }

      String problem = SecondaryMissions.problem(chips);
      if (problem != null) {
         return MissionAdmin.Result.fail(problem);
      }

      boolean draft = isDraft(data, m);
      Mission changed = m.withChips(chips);
      if (draft) {
         data.putDraft(changed);
      } else {
         data.publish(changed);
      }

      return MissionAdmin.Result.ok(
         "#" + m.day() + " paga " + AuctionMoney.format(chips) + " al banco" + (draft ? "." : " a quienes la completen desde ahora.")
      );
   }

   public static MissionAdmin.Result setActive(MinecraftServer server, int number, boolean active) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission m = data.forNumber(number);
      if (m == null) {
         return MissionAdmin.Result.fail("No existe esa misión publicada. Publicá el borrador primero.");
      }

      data.setActive(m, active);
      if (active) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            DailyMissions.checkPlayer(player, m.date());
         }
      }

      return MissionAdmin.Result.ok(
         (active ? "Misión activada: " : "Misión desactivada: ") + m.title() + ". Las fichas y los premios ya obtenidos se conservan."
      );
   }

   public static MissionAdmin.Result duplicate(MinecraftServer server, int number) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission m = find(data, number);
      if (m == null) {
         return MissionAdmin.Result.fail("No existe esa misión.");
      }

      if (data.missions.size() + data.drafts.size() >= 4096) {
         return MissionAdmin.Result.fail("Se alcanzó el límite de misiones.");
      }

      int next = nextNumber(data);
      String title = m.title().length() > 72 ? m.title().substring(0, 72) : m.title();
      Mission copy = new Mission(
         UUID.randomUUID().toString(), DailyMissions.missionKey(next), next, title + " (copia)", m.items(), false, m.manual(), m.secondary(), m.chips()
      );
      data.putDraft(copy);
      RewardContents prizes = (RewardContents)data.rewardTemplates.get(m.id());
      if (prizes != null) {
         data.putTemplate(copy.id(), prizes.items());
      }

      return MissionAdmin.Result.ok(
         "Borrador #"
            + next
            + " creado con los objetivos"
            + (m.secondary() ? " y las fichas" : (prizes != null ? " y los premios" : ""))
            + " de "
            + m.title()
            + "."
      );
   }

   public static MissionAdmin.Result delete(MinecraftServer server, int number) {
      DailyMissionData data = DailyMissionData.get(server);
      Mission d = data.draftForNumber(number);
      if (d == null) {
         return MissionAdmin.Result.fail(data.forNumber(number) != null ? "Las misiones publicadas no se borran; desactivala." : "No existe ese borrador.");
      }

      if (data.editors.containsKey(d.id())) {
         return MissionAdmin.Result.fail("Cerrá el editor de premios de esta misión antes de borrarla.");
      }

      data.drafts.remove(d.date());
      data.rewardTemplates.remove(d.id());
      data.setDirty();
      return MissionAdmin.Result.ok("Borrador borrado: " + d.title() + ".");
   }

   static void register() {
      PayloadTypeRegistry.playS2C().register(MissionAdmin.Snapshot.TYPE, MissionAdmin.Snapshot.CODEC);
      PayloadTypeRegistry.playC2S().register(MissionAdmin.Action.TYPE, MissionAdmin.Action.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         MissionAdmin.Action.TYPE, (payload, context) -> context.server().execute(() -> handle(context.player(), payload))
      );
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> LAST_ACTION.remove(handler.player.getUUID()));
   }

   public static boolean allowed(ServerPlayer player) {
      return ModeratorAccess.admin(player.createCommandSourceStack());
   }

   public static boolean open(ServerPlayer player, String message) {
      if (allowed(player) && ServerPlayNetworking.canSend(player, MissionAdmin.Snapshot.TYPE)) {
         send(player, true, MissionAdmin.Result.ok(message), 0);
         return true;
      } else {
         return false;
      }
   }

   private static void handle(ServerPlayer player, MissionAdmin.Action a) {
      if (!allowed(player)) {
         LOG.info("{} pidió '{}' en el menú de misiones sin permiso de admin", P.name(player.getGameProfile()), a.action());
      } else {
         long now = Util.getMillis();
         Long last = (Long)LAST_ACTION.put(player.getUUID(), now);
         if (last != null && now - last < 100L && !a.action().equals("refresh")) {
            LOG.info("{}: '{}' rechazada por clics muy seguidos", P.name(player.getGameProfile()), a.action());
            send(player, false, MissionAdmin.Result.fail("Más despacio."), 0);
         } else {
            MinecraftServer server = player.level().getServer();
            int focus = 0;

            MissionAdmin.Result result = switch (a.action()) {
               case "open", "refresh" -> {
                  MissionAdmin.Result var31 = MissionAdmin.Result.ok("");
                  yield var31;
               }
               case "create", "create_event", "create_secondary" -> {
                  DailyMissionData data = DailyMissionData.get(server);
                  int number = a.number() > 0 ? a.number() : nextNumber(data);
                  MissionAdmin.Result r = create(server, number, a.text(), a.action().equals("create_event"), a.action().equals("create_secondary"));
                  if (r.ok()) {
                     focus = number;
                  }

                  MissionAdmin.Result var30 = r;
                  yield var30;
               }
               case "goal_add" -> {
                  MissionAdmin.Result var29 = addGoal(server, a.number(), Kind.of(a.kind()), a.target(), a.count());
                  yield var29;
               }
               case "goal_remove" -> {
                  MissionAdmin.Result var28 = removeGoal(server, a.number(), a.count());
                  yield var28;
               }
               case "rename" -> {
                  MissionAdmin.Result var27 = rename(server, a.number(), a.text());
                  yield var27;
               }
               case "publish" -> {
                  MissionAdmin.Result var26 = publish(server, a.number());
                  yield var26;
               }
               case "activate" -> {
                  MissionAdmin.Result var25 = setActive(server, a.number(), true);
                  yield var25;
               }
               case "deactivate" -> {
                  MissionAdmin.Result var24 = setActive(server, a.number(), false);
                  yield var24;
               }
               case "duplicate" -> {
                  int next = nextNumber(DailyMissionData.get(server));
                  MissionAdmin.Result r = duplicate(server, a.number());
                  if (r.ok()) {
                     focus = next;
                  }

                  MissionAdmin.Result var23 = r;
                  yield var23;
               }
               case "delete" -> {
                  MissionAdmin.Result var22 = delete(server, a.number());
                  yield var22;
               }
               case "chips" -> {
                  long chips;
                  try {
                     chips = SecondaryMissions.parse(a.text());
                  } catch (IllegalArgumentException e) {
                     MissionAdmin.Result var20 = MissionAdmin.Result.fail(e.getMessage());
                     yield var20;
                  }

                  MissionAdmin.Result var21 = setChips(server, a.number(), chips);
                  yield var21;
               }
               case "rewards" -> {
                  Mission m = find(DailyMissionData.get(server), a.number());
                  if (m == null) {
                     MissionAdmin.Result var15 = MissionAdmin.Result.fail("No existe esa misión.");
                     yield var15;
                  } else if (m.secondary()) {
                     MissionAdmin.Result var16 = MissionAdmin.Result.fail("Las secundarias no tienen caja de premios: pagan fichas al banco.");
                     yield var16;
                  } else if (!MissionRewards.canEdit(player)) {
                     MissionAdmin.Result var17 = MissionAdmin.Result.fail("Para editar premios necesitás OP y estar en creativo.");
                     yield var17;
                  } else if (MissionRewards.openEditor(player, null, m.id())) {
                     LoggerFactory.getLogger("MissionAdmin").info("{} abrió los premios de la misión {}", P.name(player.getGameProfile()), m.day());
                     MissionAdmin.Result var18 = null;
                     yield var18;
                  } else {
                     MissionAdmin.Result var19 = MissionAdmin.Result.fail("No se pudo abrir el editor de premios.");
                     yield var19;
                  }
               }
               default -> {
                  MissionAdmin.Result var10 = MissionAdmin.Result.fail("Acción desconocida.");
                  yield var10;
               }
            };
            if (result != null) {
               if (a.action().equals("open")) {
                  LOG.info("{} abrió el menú de misiones", P.name(player.getGameProfile()));
               }

               if (result.ok() && !result.message().isEmpty()) {
                  LOG.info("{}: {} (misión {})", new Object[]{P.name(player.getGameProfile()), a.action(), a.number()});
               } else if (!result.ok()) {
                  LOG.info("{}: '{}' no se pudo: {}", new Object[]{P.name(player.getGameProfile()), a.action(), result.message()});
               }

               send(player, a.action().equals("open"), result, focus);
            }
         }
      }
   }

   private static void send(ServerPlayer player, boolean open, MissionAdmin.Result result, int focus) {
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      HashMap<String, Integer> earned = new HashMap();
      HashMap<String, Integer> submitted = new HashMap();

      for (Claim claim : data.claims.values()) {
         earned.merge(claim.mission(), 1, Integer::sum);
         if (claim.submitted()) {
            submitted.merge(claim.mission(), 1, Integer::sum);
         }
      }

      List<MissionAdmin.Row> rows = Stream.concat(data.drafts.values().stream(), data.missions.values().stream())
         .sorted(Comparator.comparingInt(Mission::day).reversed())
         .map(
            m -> new MissionAdmin.Row(
               m.day(),
               m.title(),
               isDraft(data, m) ? 0 : (m.active() ? 1 : 2),
               m.manual(),
               data.hasRewards(m.id()),
               (Integer)earned.getOrDefault(m.id(), 0),
               (Integer)submitted.getOrDefault(m.id(), 0),
               m.items(),
               m.secondary(),
               m.chips()
            )
         )
         .limit(4096L)
         .toList();
      ServerPlayNetworking.send(player, new MissionAdmin.Snapshot(open, result.message(), result.ok(), MissionRewards.canEdit(player), focus, rows));
   }

   public record Action(String action, int number, String kind, String target, int count, String text) implements CustomPacketPayload {
      public static final Type<MissionAdmin.Action> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "mission_admin_action_v1"));
      public static final StreamCodec<RegistryFriendlyByteBuf, MissionAdmin.Action> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeUtf(v.action, 16);
         buf.writeVarInt(v.number);
         buf.writeUtf(v.kind, 16);
         buf.writeUtf(v.target, 256);
         buf.writeVarInt(v.count);
         buf.writeUtf(v.text, 160);
      }, buf -> new MissionAdmin.Action(buf.readUtf(16), buf.readVarInt(), buf.readUtf(16), buf.readUtf(256), buf.readVarInt(), buf.readUtf(160)));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Result(boolean ok, String message) {
      static MissionAdmin.Result ok(String message) {
         return new MissionAdmin.Result(true, message);
      }

      static MissionAdmin.Result fail(String message) {
         return new MissionAdmin.Result(false, message);
      }
   }

   public record Row(
      int number, String title, int state, boolean event, boolean rewards, int earned, int submitted, List<Requirement> goals, boolean secondary, long chips
   ) {
      public Row {
         goals = List.copyOf(goals);
      }

      public Row(int number, String title, int state, boolean event, boolean rewards, int earned, int submitted, List<Requirement> goals) {
         this(number, title, state, event, rewards, earned, submitted, goals, false, 0L);
      }
   }

   public record Snapshot(boolean open, String message, boolean ok, boolean rewardEditor, int focus, List<MissionAdmin.Row> missions)
      implements CustomPacketPayload {
      public static final Type<MissionAdmin.Snapshot> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "mission_admin_v2"));
      public static final StreamCodec<RegistryFriendlyByteBuf, MissionAdmin.Snapshot> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeBoolean(v.open);
         buf.writeUtf(v.message, 512);
         buf.writeBoolean(v.ok);
         buf.writeBoolean(v.rewardEditor);
         buf.writeVarInt(v.focus);
         buf.writeVarInt(v.missions.size());

         for (MissionAdmin.Row r : v.missions) {
            buf.writeVarInt(r.number);
            buf.writeUtf(r.title, 160);
            buf.writeVarInt(r.state);
            buf.writeBoolean(r.event);
            buf.writeBoolean(r.rewards);
            buf.writeVarInt(r.earned);
            buf.writeVarInt(r.submitted);
            buf.writeVarInt(r.goals.size());

            for (Requirement g : r.goals) {
               buf.writeUtf(g.kind(), 16);
               buf.writeUtf(g.item(), 256);
               buf.writeVarInt(g.count());
            }

            buf.writeBoolean(r.secondary);
            buf.writeVarLong(r.chips);
         }
      }, buf -> {
         boolean open = buf.readBoolean();
         String message = buf.readUtf(512);
         boolean ok = buf.readBoolean();
         boolean editor = buf.readBoolean();
         int focus = buf.readVarInt();
         int count = buf.readVarInt();
         if (count >= 0 && count <= 4096) {
            ArrayList<MissionAdmin.Row> rows = new ArrayList();

            for (int i = 0; i < count; i++) {
               int number = buf.readVarInt();
               String title = buf.readUtf(160);
               int state = Math.clamp(buf.readVarInt(), 0, 2);
               boolean event = buf.readBoolean();
               boolean rewards = buf.readBoolean();
               int earned = buf.readVarInt();
               int submitted = buf.readVarInt();
               int goals = buf.readVarInt();
               if (goals < 0 || goals > 32) {
                  throw new IllegalArgumentException("Invalid goal count");
               }

               ArrayList<Requirement> list = new ArrayList();

               for (int j = 0; j < goals; j++) {
                  String kind = buf.readUtf(16);
                  String item = buf.readUtf(256);
                  list.add(new Requirement(item, Math.clamp(buf.readVarInt(), 1, 100000), kind));
               }

               boolean secondary = buf.readBoolean();
               long chips = Math.max(0L, buf.readVarLong());
               rows.add(new MissionAdmin.Row(number, title, state, event, rewards, earned, submitted, list, secondary, chips));
            }

            return new MissionAdmin.Snapshot(open, message, ok, editor, focus, rows);
         } else {
            throw new IllegalArgumentException("Invalid mission count");
         }
      });

      public Snapshot {
         missions = List.copyOf(missions);
      }

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
