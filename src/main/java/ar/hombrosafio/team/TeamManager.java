package ar.hombrosafio.team;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ChatPresentation;
import ar.hombrosafio.ModeratorAccess;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.chat.numbers.FixedFormat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType;

public final class TeamManager {
   public static final String OBJECTIVE_NAME = "hombro_equipo";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final TeamManager INSTANCE = new TeamManager();
   private static final List<ChatFormatting> COLOR_PALETTE = List.of(
      ChatFormatting.AQUA,
      ChatFormatting.GOLD,
      ChatFormatting.GREEN,
      ChatFormatting.LIGHT_PURPLE,
      ChatFormatting.YELLOW,
      ChatFormatting.BLUE,
      ChatFormatting.RED,
      ChatFormatting.DARK_AQUA,
      ChatFormatting.DARK_GREEN,
      ChatFormatting.DARK_PURPLE
   );
   private MinecraftServer server;
   private Path savePath;
   private final Map<String, Team> teams = new LinkedHashMap();
   private final Map<UUID, String> playerTeams = new ConcurrentHashMap();
   private final Map<UUID, String> lastKnownNames = new ConcurrentHashMap();
   private final Map<UUID, Map<String, Long>> pendingInvites = new ConcurrentHashMap();

   private TeamManager() {
   }

   public static TeamManager getInstance() {
      return INSTANCE;
   }

   public void init(MinecraftServer server, Path savePath) {
      this.server = server;
      this.savePath = savePath;
      this.load();
      this.ensureBelowNameObjective(server.getScoreboard());
      this.refreshAllNametags();
   }

   public synchronized void load() {
      this.teams.clear();
      this.playerTeams.clear();
      this.lastKnownNames.clear();
      this.pendingInvites.clear();
      if (this.savePath != null && Files.exists(this.savePath, new LinkOption[0])) {
         try {
            String json = Files.readString(this.savePath);
            TeamManager.StorageData data = (TeamManager.StorageData)GSON.fromJson(json, TeamManager.StorageData.class);
            this.teams.clear();
            this.playerTeams.clear();
            this.lastKnownNames.clear();
            if (data != null) {
               if (data.teams != null) {
                  for (Team t : data.teams.values()) {
                     t.normalizeRanks();
                     this.teams.put(t.getId().toLowerCase(), t);

                     for (UUID member : t.getMembers()) {
                        this.playerTeams.put(member, t.getId().toLowerCase());
                     }
                  }
               }

               if (data.names != null) {
                  for (Entry<String, String> entry : data.names.entrySet()) {
                     try {
                        this.lastKnownNames.put(UUID.fromString((String)entry.getKey()), (String)entry.getValue());
                     } catch (Exception var7) {
                     }
                  }
               }
            }
         } catch (Exception e) {
            System.err.println("[Micosafio] Error al cargar equipos: " + e.getMessage());
         }
      }
   }

   public synchronized void save() {
      if (this.savePath != null) {
         try {
            TeamManager.StorageData data = new TeamManager.StorageData();
            data.teams = new LinkedHashMap(this.teams);
            Map<String, String> nameMap = new LinkedHashMap();

            for (Entry<UUID, String> entry : this.lastKnownNames.entrySet()) {
               nameMap.put(((UUID)entry.getKey()).toString(), (String)entry.getValue());
            }

            data.names = nameMap;
            if (this.savePath.getParent() != null) {
               Files.createDirectories(this.savePath.getParent(), new FileAttribute[0]);
            }

            Path temp = this.savePath.resolveSibling(this.savePath.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(data), new OpenOption[0]);

            try {
               Files.move(temp, this.savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, this.savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            System.err.println("[Micosafio] Error al guardar equipos: " + e.getMessage());
         }
      }
   }

   public Objective ensureBelowNameObjective(ServerScoreboard scoreboard) {
      if (scoreboard == null) {
         return null;
      }

      Objective obj = scoreboard.getObjective("hombro_equipo");
      if (obj == null) {
         obj = scoreboard.addObjective("hombro_equipo", ObjectiveCriteria.DUMMY, Component.empty(), RenderType.INTEGER, true, BlankFormat.INSTANCE);
      }

      if (scoreboard.getDisplayObjective(DisplaySlot.BELOW_NAME) != obj) {
         scoreboard.setDisplayObjective(DisplaySlot.BELOW_NAME, obj);
      }

      return obj;
   }

   public static String toVanillaTeamId(String teamId) {
      String clean = teamId.toLowerCase().replaceAll("[^a-z0-9]", "");
      if (clean.length() > 8) {
         clean = clean.substring(0, 8);
      }

      String hash = Integer.toHexString(Math.abs(teamId.hashCode()));
      if (hash.length() > 4) {
         hash = hash.substring(0, 4);
      }

      return "t_" + clean + "_" + hash;
   }

   public void updatePlayerNametag(ServerPlayer player) {
      if (this.server != null && player != null) {
         this.lastKnownNames.put(player.getUUID(), player.getName().getString());
         Team team = this.getTeamByPlayer(player.getUUID());
         ServerScoreboard scoreboard = this.server.getScoreboard();
         if (team == null) {
            this.clearPlayerNametag(player);
         } else {
            Objective obj = this.ensureBelowNameObjective(scoreboard);
            if (obj != null) {
               ScoreAccess score = scoreboard.getOrCreatePlayerScore(player, obj);
               score.set(1);
               score.numberFormatOverride(
                  new FixedFormat(Component.literal("[" + team.getName() + "]").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
               );
            }

            String vTeamId = toVanillaTeamId(team.getId());
            PlayerTeam pt = scoreboard.getPlayerTeam(vTeamId);
            if (pt == null) {
               pt = scoreboard.addPlayerTeam(vTeamId);
            }

            pt.setDisplayName(Component.literal(team.getName()).withStyle(s -> s.withColor(P.textColor(team.getColor()))));
            P.setColor(pt, Optional.of(team.getColor()));
            pt.setPlayerPrefix(Component.empty());
            pt.setPlayerSuffix(Component.empty());
            PlayerTeam current = scoreboard.getPlayersTeam(player.getScoreboardName());
            if (current != pt) {
               if (current != null && current.getName().startsWith("t_")) {
                  scoreboard.removePlayerFromTeam(player.getScoreboardName(), current);
               }

               scoreboard.addPlayerToTeam(player.getScoreboardName(), pt);
            }
         }
      }
   }

   public void clearPlayerNametag(ServerPlayer player) {
      if (this.server != null && player != null) {
         ServerScoreboard scoreboard = this.server.getScoreboard();
         Objective obj = scoreboard.getObjective("hombro_equipo");
         if (obj != null) {
            scoreboard.resetSinglePlayerScore(player, obj);
         }

         PlayerTeam pt = scoreboard.getPlayersTeam(player.getScoreboardName());
         if (pt != null && pt.getName().startsWith("t_")) {
            scoreboard.removePlayerFromTeam(player.getScoreboardName(), pt);
         }
      }
   }

   public void refreshAllNametags() {
      if (this.server != null) {
         for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
            this.updatePlayerNametag(player);
         }
      }
   }

   public void onPlayerJoin(ServerPlayer player) {
      this.lastKnownNames.put(player.getUUID(), player.getName().getString());
      this.updatePlayerNametag(player);
   }

   public void onPlayerLeave(ServerPlayer player) {
      this.lastKnownNames.put(player.getUUID(), player.getName().getString());
   }

   public Team getTeamByPlayer(UUID playerUuid) {
      String teamId = (String)this.playerTeams.get(playerUuid);
      return teamId == null ? null : (Team)this.teams.get(teamId);
   }

   public Team getTeam(String nameOrId) {
      if (nameOrId == null) {
         return null;
      }

      String key = nameOrId.trim().toLowerCase();
      Team t = (Team)this.teams.get(key);
      if (t != null) {
         return t;
      }

      for (Team existing : this.teams.values()) {
         if (existing.getName().equalsIgnoreCase(key)) {
            return existing;
         }
      }

      return null;
   }

   public Collection<Team> getAllTeams() {
      return Collections.unmodifiableCollection(this.teams.values());
   }

   public String getPlayerName(UUID uuid) {
      if (this.server != null) {
         ServerPlayer p = this.server.getPlayerList().getPlayer(uuid);
         if (p != null) {
            return p.getName().getString();
         }
      }

      return (String)this.lastKnownNames.getOrDefault(uuid, uuid.toString().substring(0, 8));
   }

   private ChatFormatting nextAvailableColor() {
      int idx = this.teams.size() % COLOR_PALETTE.size();
      return (ChatFormatting)COLOR_PALETTE.get(idx);
   }

   public synchronized Team createTeam(ServerPlayer creator, String name) {
      String cleanName = name.trim();
      if (cleanName.length() < 2 || cleanName.length() > 24) {
         throw new IllegalArgumentException("El nombre del equipo debe tener entre 2 y 24 caracteres.");
      }

      if (!cleanName.matches("^[a-zA-Z0-9_ -]+$")) {
         throw new IllegalArgumentException("El nombre del equipo solo puede contener letras, números, guiones y espacios.");
      }

      if (this.getTeamByPlayer(creator.getUUID()) != null) {
         throw new IllegalStateException("Ya pertenecés a un equipo. Usá /equipo salir para abandonarlo.");
      }

      if (this.getTeam(cleanName) != null) {
         throw new IllegalStateException("Ya existe un equipo con ese nombre.");
      }

      String id = cleanName.toLowerCase().replace(' ', '_');
      ChatFormatting color = this.nextAvailableColor();
      Team team = new Team(id, cleanName, color, creator.getUUID());
      this.teams.put(id, team);
      this.playerTeams.put(creator.getUUID(), id);
      this.lastKnownNames.put(creator.getUUID(), creator.getName().getString());
      this.save();
      this.updatePlayerNametag(creator);
      return team;
   }

   public synchronized void invitePlayer(ServerPlayer inviter, ServerPlayer target) {
      Team team = this.getTeamByPlayer(inviter.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (!team.hasRank(inviter.getUUID(), TeamRank.CO_LEADER)) {
         throw new IllegalStateException("Solo el líder y los colíderes pueden invitar nuevos miembros.");
      }

      if (inviter.getUUID().equals(target.getUUID())) {
         throw new IllegalArgumentException("No podés invitarte a vos mismo.");
      }

      if (this.getTeamByPlayer(target.getUUID()) != null) {
         throw new IllegalStateException(target.getName().getString() + " ya pertenece a un equipo.");
      }

      long expireAt = System.currentTimeMillis() + 120000L;
      ((Map)this.pendingInvites.computeIfAbsent(target.getUUID(), k -> new ConcurrentHashMap())).put(team.getId(), expireAt);
      inviter.sendSystemMessage(
         Component.literal("Invitación enviada a ")
            .withStyle(ChatFormatting.GREEN)
            .append(Component.literal(target.getName().getString()).withStyle(ChatFormatting.YELLOW))
            .append(Component.literal(" para unirse a [").withStyle(ChatFormatting.GREEN))
            .append(Component.literal(team.getName()).withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
            .append(Component.literal("].").withStyle(ChatFormatting.GREEN))
      );
      MutableComponent inviteBox = Component.literal("\n")
         .append(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n").withStyle(ChatFormatting.GOLD))
         .append(Component.literal("✉ INVITACIÓN DE EQUIPO\n").withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD}))
         .append(Component.literal(inviter.getName().getString()).withStyle(new ChatFormatting[]{ChatFormatting.WHITE, ChatFormatting.BOLD}))
         .append(Component.literal(" te ha invitado a unirte al equipo ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal("[" + team.getName() + "]").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
         .append(Component.literal(".\n\n").withStyle(ChatFormatting.GRAY));
      MutableComponent acceptBtn = Component.literal("[✔ ACEPTAR]")
         .withStyle(
            s -> s.withColor(ChatFormatting.GREEN)
               .withBold(true)
               .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/equipo aceptar " + team.getName()))
               .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Hacé clic para unirte a " + team.getName())))
         );
      MutableComponent rejectBtn = Component.literal("  [✖ RECHAZAR]")
         .withStyle(
            s -> s.withColor(ChatFormatting.RED)
               .withBold(true)
               .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/equipo rechazar " + team.getName()))
               .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Hacé clic para rechazar")))
         );
      inviteBox.append(acceptBtn).append(rejectBtn).append(Component.literal("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n").withStyle(ChatFormatting.GOLD));
      target.sendSystemMessage(inviteBox);
   }

   public synchronized Team acceptInvite(ServerPlayer player, String optionalTeamName) {
      if (this.getTeamByPlayer(player.getUUID()) != null) {
         throw new IllegalStateException("Ya pertenecés a un equipo. Usá /equipo salir primero.");
      }

      Map<String, Long> invites = (Map<String, Long>)this.pendingInvites.get(player.getUUID());
      if (invites != null && !invites.isEmpty()) {
         long now = System.currentTimeMillis();
         invites.entrySet().removeIf(e -> (Long)e.getValue() < now);
         if (invites.isEmpty()) {
            throw new IllegalStateException("Las invitaciones que recibiste han expirado.");
         }

         Team selected = null;
         if (optionalTeamName != null && !optionalTeamName.isBlank()) {
            Team match = this.getTeam(optionalTeamName);
            if (match == null || !invites.containsKey(match.getId())) {
               throw new IllegalStateException("No tenés una invitación válida de ese equipo.");
            }

            selected = match;
         } else {
            String firstId = (String)invites.keySet().iterator().next();
            selected = (Team)this.teams.get(firstId);
         }

         if (selected == null) {
            throw new IllegalStateException("El equipo ya no existe.");
         }

         invites.remove(selected.getId());
         selected.addMember(player.getUUID());
         this.playerTeams.put(player.getUUID(), selected.getId());
         this.lastKnownNames.put(player.getUUID(), player.getName().getString());
         this.save();
         this.updatePlayerNametag(player);
         this.broadcastToTeam(
            selected,
            Component.literal("¡")
               .withStyle(ChatFormatting.GREEN)
               .append(Component.literal(player.getName().getString()).withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD}))
               .append(Component.literal(" se ha unido al equipo!").withStyle(ChatFormatting.GREEN))
         );
         return selected;
      } else {
         throw new IllegalStateException("No tenés ninguna invitación pendiente.");
      }
   }

   public synchronized void rejectInvite(ServerPlayer player, String optionalTeamName) {
      Map<String, Long> invites = (Map<String, Long>)this.pendingInvites.get(player.getUUID());
      if (invites != null && !invites.isEmpty()) {
         if (optionalTeamName != null && !optionalTeamName.isBlank()) {
            Team t = this.getTeam(optionalTeamName);
            if (t != null) {
               invites.remove(t.getId());
            }
         } else {
            invites.clear();
         }

         player.sendSystemMessage(Component.literal("Invitación rechazada.").withStyle(ChatFormatting.YELLOW));
      } else {
         throw new IllegalStateException("No tenés invitaciones pendientes.");
      }
   }

   public synchronized void leaveTeam(ServerPlayer player) {
      Team team = this.getTeamByPlayer(player.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (team.getMembers().size() == 1 && !team.getSafe().isEmpty()) {
         throw new IllegalStateException("Vaciá la safe del equipo antes de salir como último miembro.");
      }

      team.removeMember(player.getUUID());
      this.playerTeams.remove(player.getUUID());
      this.clearPlayerNametag(player);
      if (team.getMembers().isEmpty()) {
         this.disbandTeamInternal(team);
         player.sendSystemMessage(
            Component.literal("Abandonaste el equipo. Como no quedaban más miembros, el equipo ha sido disuelto.").withStyle(ChatFormatting.YELLOW)
         );
      } else {
         if (team.isLeader(player.getUUID())) {
            UUID newLeader = team.nextLeader();
            team.setLeader(newLeader);
            this.broadcastToTeam(
               team,
               Component.literal(this.getPlayerName(newLeader))
                  .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
                  .append(Component.literal(" es ahora el nuevo líder del equipo.").withStyle(ChatFormatting.YELLOW))
            );
         }

         this.broadcastToTeam(
            team,
            Component.literal(player.getName().getString())
               .withStyle(ChatFormatting.YELLOW)
               .append(Component.literal(" ha salido del equipo.").withStyle(ChatFormatting.RED))
         );
         this.save();
         player.sendSystemMessage(
            Component.literal("Has salido del equipo ")
               .withStyle(ChatFormatting.YELLOW)
               .append(Component.literal("[" + team.getName() + "]").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
               .append(Component.literal(".").withStyle(ChatFormatting.YELLOW))
         );
      }
   }

   public synchronized void kickMember(ServerPlayer leader, UUID targetUuid) {
      Team team = this.getTeamByPlayer(leader.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (!team.hasRank(leader.getUUID(), TeamRank.CO_LEADER)) {
         throw new IllegalStateException("Solo el líder y los colíderes pueden expulsar miembros.");
      }

      if (leader.getUUID().equals(targetUuid)) {
         throw new IllegalArgumentException("No podés expulsarte a vos mismo. Usá /equipo salir.");
      }

      if (!team.isMember(targetUuid)) {
         throw new IllegalStateException("Ese jugador no es parte de tu equipo.");
      }

      if (team.getRank(targetUuid).priority >= team.getRank(leader.getUUID()).priority) {
         throw new IllegalStateException("No podés expulsar a alguien de igual o mayor rango.");
      }

      String targetName = this.getPlayerName(targetUuid);
      team.removeMember(targetUuid);
      this.playerTeams.remove(targetUuid);
      if (this.server != null) {
         ServerPlayer onlineTarget = this.server.getPlayerList().getPlayer(targetUuid);
         if (onlineTarget != null) {
            this.clearPlayerNametag(onlineTarget);
            onlineTarget.sendSystemMessage(
               Component.literal("Fuiste expulsado del equipo ")
                  .withStyle(ChatFormatting.RED)
                  .append(Component.literal("[" + team.getName() + "]").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
                  .append(Component.literal(".").withStyle(ChatFormatting.RED))
            );
         }
      }

      this.broadcastToTeam(
         team,
         Component.literal(targetName).withStyle(ChatFormatting.YELLOW).append(Component.literal(" fue expulsado del equipo.").withStyle(ChatFormatting.RED))
      );
      this.save();
   }

   public synchronized void disbandTeam(ServerPlayer leader) {
      Team team = this.getTeamByPlayer(leader.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (!team.isLeader(leader.getUUID())) {
         throw new IllegalStateException("Solo el líder puede disolver el equipo.");
      }

      if (!team.getSafe().isEmpty()) {
         throw new IllegalStateException("Vaciá la safe del equipo antes de disolverlo.");
      }

      this.disbandTeamInternal(team);
      leader.sendSystemMessage(Component.literal("El equipo ha sido disuelto exitosamente.").withStyle(ChatFormatting.GREEN));
   }

   private void disbandTeamInternal(Team team) {
      this.broadcastToTeam(
         team,
         Component.literal("El equipo ")
            .withStyle(ChatFormatting.RED)
            .append(Component.literal("[" + team.getName() + "]").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
            .append(Component.literal(" ha sido disuelto.").withStyle(ChatFormatting.RED))
      );

      for (UUID member : team.getMembers()) {
         this.playerTeams.remove(member);
         if (this.server != null) {
            ServerPlayer online = this.server.getPlayerList().getPlayer(member);
            if (online != null) {
               this.clearPlayerNametag(online);
            }
         }
      }

      if (this.server != null) {
         String vTeamId = toVanillaTeamId(team.getId());
         ServerScoreboard sb = this.server.getScoreboard();
         PlayerTeam pt = sb.getPlayerTeam(vTeamId);
         if (pt != null) {
            sb.removePlayerTeam(pt);
         }
      }

      this.teams.remove(team.getId());
      this.save();
   }

   public synchronized void transferLeader(ServerPlayer leader, UUID newLeaderUuid) {
      Team team = this.getTeamByPlayer(leader.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (!team.isLeader(leader.getUUID())) {
         throw new IllegalStateException("Solo el líder actual puede transferir el liderazgo.");
      }

      if (!team.isMember(newLeaderUuid)) {
         throw new IllegalStateException("El jugador debe ser miembro de tu equipo.");
      }

      if (leader.getUUID().equals(newLeaderUuid)) {
         throw new IllegalArgumentException("Ya sos el líder.");
      }

      team.setLeader(newLeaderUuid);
      this.save();
      this.broadcastToTeam(
         team,
         Component.literal(this.getPlayerName(newLeaderUuid))
            .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
            .append(Component.literal(" es ahora el nuevo líder del equipo!").withStyle(ChatFormatting.YELLOW))
      );
   }

   public synchronized void setMemberRank(ServerPlayer actor, UUID target, TeamRank rank) {
      Team team = this.getTeamByPlayer(actor.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      TeamRank own = team.getRank(actor.getUUID());
      if (!own.atLeast(TeamRank.CO_LEADER)) {
         throw new IllegalStateException("Solo el líder y los colíderes pueden asignar rangos.");
      }

      if (!team.isMember(target)) {
         throw new IllegalArgumentException("El jugador no está en tu equipo.");
      }

      if (!actor.getUUID().equals(target) && team.getRank(target).priority < own.priority && rank != null && rank.priority < own.priority) {
         team.setRank(target, rank);
         this.save();
         this.broadcastToTeam(team, Component.literal(this.getPlayerName(target) + " ahora es " + rank.label + ".").withStyle(ChatFormatting.YELLOW));
      } else {
         throw new IllegalArgumentException("Solo podés asignar rangos inferiores al tuyo a miembros de menor rango. Para el líder, usá transferir.");
      }
   }

   public synchronized void setTeamColor(ServerPlayer leader, ChatFormatting newColor) {
      Team team = this.getTeamByPlayer(leader.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo.");
      }

      if (!team.isLeader(leader.getUUID())) {
         throw new IllegalStateException("Solo el líder puede cambiar el color del equipo.");
      }

      team.setColor(newColor);
      this.save();
      if (this.server != null) {
         for (UUID member : team.getMembers()) {
            ServerPlayer p = this.server.getPlayerList().getPlayer(member);
            if (p != null) {
               this.updatePlayerNametag(p);
            }
         }
      }

      this.broadcastToTeam(
         team,
         Component.literal("El color del equipo ha cambiado a ")
            .withStyle(ChatFormatting.GREEN)
            .append(Component.literal(newColor.name().toLowerCase()).withStyle(s -> s.withColor(P.textColor(newColor)).withBold(true)))
            .append(Component.literal(".").withStyle(ChatFormatting.GREEN))
      );
   }

   public void sendTeamChat(ServerPlayer sender, String message) {
      if (!ModeratorAccess.allowChat(sender)) {
         throw new IllegalStateException("Estás silenciado.");
      }

      Team team = this.getTeamByPlayer(sender.getUUID());
      if (team == null) {
         throw new IllegalStateException("No pertenecés a ningún equipo para usar el chat de equipo.");
      }

      MutableComponent chat = Component.literal("[" + team.getName() + "] ")
         .withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true))
         .append(ChatPresentation.plainPlayerName(sender))
         .append(Component.literal(" » ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(message).withStyle(ChatFormatting.WHITE));
      if (this.server != null) {
         for (UUID member : team.getMembers()) {
            ServerPlayer p = this.server.getPlayerList().getPlayer(member);
            if (p != null) {
               p.sendSystemMessage(chat);
            }
         }
      }
   }

   public void broadcastToTeam(Team team, Component message) {
      if (this.server != null && team != null) {
         for (UUID member : team.getMembers()) {
            ServerPlayer p = this.server.getPlayerList().getPlayer(member);
            if (p != null) {
               p.sendSystemMessage(message);
            }
         }
      }
   }

   public static class StorageData {
      public Map<String, Team> teams = new LinkedHashMap();
      public Map<String, String> names = new LinkedHashMap();
   }
}
