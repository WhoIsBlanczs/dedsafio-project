package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;

public final class GulagData {
   public boolean active;
   public boolean cancelling;
   public String edition = UUID.randomUUID().toString();
   public int rounds;
   public boolean tailTag;
   public boolean publicEvent;
   public boolean collapse;
   public boolean collapseRunning;
   public int collapseWinners;
   public boolean pillars;
   public boolean pillarsRunning;
   public String pillarsMap = "rotacion";
   public int pillarsTotalRounds = 3;
   public int pillarsWinners = 1;
   public int pillarsSeconds = 300;
   public int pillarsKillPoints = 2;
   public int pillarsWinPoints = 5;
   public Set<String> pillarsRoster = new LinkedHashSet();
   public Set<String> pendingRoundEntries = new LinkedHashSet();
   public boolean foundry;
   public boolean foundryRunning;
   public boolean potato;
   public boolean potatoRunning;
   public int potatoWinners;
   public boolean race;
   public boolean raceRunning;
   public int raceWinners = 1;
   public int raceLaps = 3;
   public boolean longRace;
   public boolean longRaceRunning;
   public int longRaceWinners = 1;
   public int longRaceLaps = 2;
   public String longRaceMap = "tierra";
   public boolean deathmatch;
   public boolean deathmatchRunning;
   public int deathmatchWinners = 1;
   public int deathmatchSeconds = 300;
   public int deathmatchGoal = 0;
   public String deathmatchMap = "tierra";
   public boolean buildBattle;
   public boolean buildBattleRunning;
   public int buildBattleRounds = 3;
   public int buildBattleRound;
   public int buildBattleWinners = 1;
   public int buildBattleSeconds = 300;
   public int buildBattleVoteSeconds = 15;
   public String buildBattleTheme = "";
   public int foundryWinners;
   public Set<String> excluded = new LinkedHashSet();
   public Set<String> tailRoster = new LinkedHashSet();
   public Set<String> tailHolders = new LinkedHashSet();
   public boolean tailRunning;
   public int tailRemainingTicks;
   public int tailCount;
   public int tailWinners;
   public Map<String, GulagData.Entrant> entrants = new LinkedHashMap();
   public Map<String, GulagData.ReturnState> returns = new LinkedHashMap();
   public Set<String> winners = new LinkedHashSet();
   public Set<String> pendingRevival = new LinkedHashSet();

   public List<Entry<String, GulagData.Entrant>> ranking() {
      if (this.deathmatch) {
         return this.entrants
            .entrySet()
            .stream()
            .sorted(
               Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().points)
                  .reversed()
                  .thenComparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().deathmatchDeaths)
                  .thenComparing((Entry<String, GulagData.Entrant> e) -> e.getValue().name, String.CASE_INSENSITIVE_ORDER)
                  .thenComparing(Entry::getKey)
            )
            .toList();
      } else {
         return this.pillars
            ? this.entrants
               .entrySet()
               .stream()
               .sorted(
                  Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().points)
                     .reversed()
                     .thenComparing(Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().pillarWins).reversed())
                     .thenComparing(Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().pillarKills).reversed())
                     .thenComparing((Entry<String, GulagData.Entrant> e) -> e.getValue().name, String.CASE_INSENSITIVE_ORDER)
                     .thenComparing(Entry::getKey)
               )
               .toList()
            : this.entrants
               .entrySet()
               .stream()
               .sorted(
                  Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().points)
                     .reversed()
                     .thenComparing(Comparator.comparingInt((Entry<String, GulagData.Entrant> e) -> e.getValue().tailTicks).reversed())
                     .thenComparing((Entry<String, GulagData.Entrant> e) -> e.getValue().name, String.CASE_INSENSITIVE_ORDER)
                     .thenComparing(Entry::getKey)
               )
               .toList();
      }
   }

   public List<String> selectWinners(int count) {
      List<Entry<String, GulagData.Entrant>> eligible = this.ranking().stream().filter(e -> ((GulagData.Entrant)e.getValue()).playedRounds > 0).toList();
      if (count >= 1 && count <= eligible.size()) {
         return eligible.stream().limit(count).map(Entry::getKey).toList();
      } else {
         throw new IllegalArgumentException("La cantidad debe estar entre 1 y " + eligible.size() + " participantes que hayan jugado.");
      }
   }

   public static final class Entrant {
      public String name;
      public int points;
      public int hunterRounds;
      public int playedRounds;
      public int tailTicks;
      public int pillarKills;
      public int pillarWins;
      public int deathmatchKills;
      public int deathmatchDeaths;

      public Entrant(String name) {
         this.name = name;
      }
   }

   public static final class ReturnState {
      public String dimension;
      public String mode;
      public String edition;
      public double x;
      public double y;
      public double z;
      public float yaw;
      public float pitch;
      public float health;
      public float absorption;
      public float saturation;
      public float experienceProgress;
      public int food;
      public int experienceLevel;
      public int totalExperience;
      public int selectedSlot;
      public Double redHeartBonus;
      public List<String> inventory = new ArrayList();
      public List<String> effects = new ArrayList();
   }
}
