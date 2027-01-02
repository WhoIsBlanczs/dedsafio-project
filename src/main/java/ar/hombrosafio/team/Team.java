package ar.hombrosafio.team;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;

public class Team {
   private String id;
   private String name;
   private ChatFormatting color = ChatFormatting.GOLD;
   private UUID leader;
   private Set<UUID> members = new LinkedHashSet();
   private Map<UUID, TeamRank> ranks = new LinkedHashMap();
   private TeamSafeStorage safe = new TeamSafeStorage();
   private long createdAt;

   public Team() {
      this.createdAt = System.currentTimeMillis();
   }

   public Team(String id, String name, ChatFormatting color, UUID leader) {
      this.id = id;
      this.name = name;
      this.color = color != null ? color : ChatFormatting.GOLD;
      this.leader = leader;
      this.members = new LinkedHashSet();
      if (leader != null) {
         this.members.add(leader);
      }

      this.createdAt = System.currentTimeMillis();
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getName() {
      return this.name != null ? this.name : this.id;
   }

   public void setName(String name) {
      this.name = name;
   }

   public ChatFormatting getColor() {
      return this.color != null ? this.color : ChatFormatting.GOLD;
   }

   public void setColor(ChatFormatting color) {
      this.color = color != null ? color : ChatFormatting.GOLD;
   }

   public UUID getLeader() {
      return this.leader;
   }

   public void setLeader(UUID leader) {
      UUID previous = this.leader;
      this.leader = leader;
      if (previous != null && this.getMembers().contains(previous)) {
         this.rankMap().put(previous, TeamRank.CO_LEADER);
      }

      if (leader != null) {
         this.getMembers().add(leader);
         this.rankMap().put(leader, TeamRank.LEADER);
      }
   }

   public Set<UUID> getMembers() {
      if (this.members == null) {
         this.members = new LinkedHashSet();
      }

      return this.members;
   }

   public void setMembers(Set<UUID> members) {
      this.members = (Set<UUID>)(members != null ? members : new LinkedHashSet());
   }

   public long getCreatedAt() {
      return this.createdAt;
   }

   public void setCreatedAt(long createdAt) {
      this.createdAt = createdAt;
   }

   public boolean isLeader(UUID uuid) {
      return this.leader != null && this.leader.equals(uuid);
   }

   public boolean isMember(UUID uuid) {
      return this.getMembers().contains(uuid);
   }

   public boolean addMember(UUID uuid) {
      boolean added = this.getMembers().add(uuid);
      if (added) {
         this.rankMap().put(uuid, TeamRank.MEMBER);
      }

      return added;
   }

   public boolean removeMember(UUID uuid) {
      this.rankMap().remove(uuid);
      return this.getMembers().remove(uuid);
   }

   private Map<UUID, TeamRank> rankMap() {
      if (this.ranks == null) {
         this.ranks = new LinkedHashMap();
      }

      return this.ranks;
   }

   public TeamRank getRank(UUID uuid) {
      if (!this.isMember(uuid)) {
         return null;
      }

      if (this.isLeader(uuid)) {
         return TeamRank.LEADER;
      }

      TeamRank rank = (TeamRank)this.rankMap().get(uuid);
      return rank != null && rank != TeamRank.LEADER ? rank : TeamRank.MEMBER;
   }

   public boolean hasRank(UUID uuid, TeamRank minimum) {
      TeamRank rank = this.getRank(uuid);
      return rank != null && rank.atLeast(minimum);
   }

   public void setRank(UUID uuid, TeamRank rank) {
      if (this.isMember(uuid) && !this.isLeader(uuid) && rank != null && rank != TeamRank.LEADER) {
         this.rankMap().put(uuid, rank);
      } else {
         throw new IllegalArgumentException("Usá transferir para cambiar el líder.");
      }
   }

   public TeamSafeStorage getSafe() {
      if (this.safe == null) {
         this.safe = new TeamSafeStorage();
      }

      return this.safe;
   }

   public void normalizeRanks() {
      if (this.leader != null) {
         this.getMembers().add(this.leader);
      }

      this.rankMap().keySet().retainAll(this.getMembers());

      for (UUID member : this.getMembers()) {
         this.rankMap().put(member, this.getRank(member));
      }
   }

   public UUID nextLeader() {
      return (UUID)this.getMembers().stream().sorted(Comparator.comparingInt((UUID id) -> this.getRank(id).priority).reversed()).findFirst().orElse(null);
   }
}
