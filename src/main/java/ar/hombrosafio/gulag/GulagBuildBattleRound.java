package ar.hombrosafio.gulag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class GulagBuildBattleRound {
   public final String theme;
   public final int number;
   public final int buildSeconds;
   public final int voteSeconds;
   public final Map<UUID, Integer> plots = new LinkedHashMap();
   private final List<UUID> order = new ArrayList();
   private final Map<UUID, Integer> votes = new HashMap();
   public GulagBuildBattleRound.Stage stage = GulagBuildBattleRound.Stage.PREPARING;
   public long deadline;
   private int review;

   public GulagBuildBattleRound(String theme, int number, int buildSeconds, int voteSeconds, Collection<UUID> owners) {
      this.theme = theme;
      this.number = number;
      this.buildSeconds = buildSeconds;
      this.voteSeconds = voteSeconds;
      owners.forEach(this::admit);
   }

   public boolean admit(UUID id) {
      if (this.plots.containsKey(id)) {
         return true;
      } else if ((this.stage == GulagBuildBattleRound.Stage.PREPARING || this.stage == GulagBuildBattleRound.Stage.BUILDING) && this.plots.size() < 64) {
         this.plots.put(id, this.plots.size());
         return true;
      } else {
         return false;
      }
   }

   public void start(long now) {
      if (this.stage != GulagBuildBattleRound.Stage.PREPARING) {
         throw new IllegalStateException();
      }

      this.stage = GulagBuildBattleRound.Stage.BUILDING;
      this.deadline = now + this.buildSeconds * 1000000000L;
   }

   public int seconds(long now) {
      return this.deadline == 0L ? 0 : (int)Math.max(0L, (this.deadline - now + 999999999L) / 1000000000L);
   }

   public void review(long now, Random random) {
      if (this.stage != GulagBuildBattleRound.Stage.BUILDING) {
         throw new IllegalStateException();
      }

      this.order.clear();
      this.order.addAll(this.plots.keySet());
      Collections.shuffle(this.order, random);
      this.review = 0;
      this.votes.clear();
      this.stage = GulagBuildBattleRound.Stage.VOTING;
      this.deadline = now + this.voteSeconds * 1000000000L;
   }

   public UUID author() {
      return this.stage == GulagBuildBattleRound.Stage.VOTING ? (UUID)this.order.get(this.review) : null;
   }

   public int plot() {
      return (Integer)this.plots.get(this.author());
   }

   public int reviewIndex() {
      return this.review;
   }

   public int total() {
      return this.order.size();
   }

   public boolean vote(UUID voter, int rating, int number, int index, long now) {
      if (this.stage == GulagBuildBattleRound.Stage.VOTING
         && now < this.deadline
         && number == this.number
         && index == this.review
         && rating >= 1
         && rating <= 5
         && !voter.equals(this.author())) {
         this.votes.put(voter, rating);
         return true;
      } else {
         return false;
      }
   }

   public int rating(UUID voter) {
      return (Integer)this.votes.getOrDefault(voter, 0);
   }

   public int points() {
      return this.votes.values().stream().mapToInt(Integer::intValue).sum();
   }

   public int voteCount() {
      return this.votes.size();
   }

   public boolean next(long now) {
      if (this.stage != GulagBuildBattleRound.Stage.VOTING) {
         throw new IllegalStateException();
      } else {
         this.votes.clear();
         this.review++;
         if (this.review >= this.order.size()) {
            this.stage = GulagBuildBattleRound.Stage.INTERMISSION;
            this.deadline = 0L;
            return false;
         } else {
            this.deadline = now + this.voteSeconds * 1000000000L;
            return true;
         }
      }
   }

   public enum Stage {
      PREPARING,
      BUILDING,
      VOTING,
      INTERMISSION;
   }
}
