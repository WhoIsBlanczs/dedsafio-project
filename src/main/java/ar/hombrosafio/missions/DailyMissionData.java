package ar.hombrosafio.missions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class DailyMissionData extends ar.hombrosafio.compat.SavedData26 {
   public static final Codec<DailyMissionData> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.unboundedMap(Codec.STRING, DailyMissionData.Mission.CODEC).optionalFieldOf("missions", Map.of()).forGetter(d -> d.missions),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.Claim.CODEC).optionalFieldOf("claims", Map.of()).forGetter(d -> d.claims),
            DailyMissionData.Mission.CODEC.optionalFieldOf("draft").forGetter(d -> Optional.empty()),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.RewardContents.CODEC)
               .optionalFieldOf("reward_templates", Map.of())
               .forGetter(d -> d.rewardTemplates),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.RewardContents.CODEC).optionalFieldOf("personal_rewards", Map.of()).forGetter(d -> d.rewards),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.ObservedProgress.CODEC).optionalFieldOf("observed_progress", Map.of()).forGetter(d -> d.progress),
            Codec.STRING.optionalFieldOf("current_mission", "").forGetter(d -> ""),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.Mission.CODEC).optionalFieldOf("drafts", Map.of()).forGetter(d -> d.drafts),
            Codec.INT.optionalFieldOf("mission_schema", 0).forGetter(d -> 2),
            Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 1000)).optionalFieldOf("token_rounds", Map.of()).forGetter(d -> d.tokenRounds),
            Codec.unboundedMap(Codec.STRING, DailyMissionData.ObservedProgress.CODEC).optionalFieldOf("stat_baselines", Map.of()).forGetter(d -> d.baselines)
         )
         .apply(i, DailyMissionData::new)
   );
   public static final SavedDataType<DailyMissionData> TYPE = new SavedDataType(
      DailyMissions.id("daily_missions"), DailyMissionData::new, CODEC, DataFixTypes.LEVEL
   );
   public final Map<String, DailyMissionData.Mission> missions;
   public final Map<String, DailyMissionData.Claim> claims;
   public final Map<String, DailyMissionData.Claim> pending = new LinkedHashMap();
   public final Map<String, DailyMissionData.RewardContents> rewardTemplates;
   public final Map<String, DailyMissionData.RewardContents> rewards;
   public final Map<String, DailyMissionData.ObservedProgress> progress;
   final Map<String, UUID> editors = new LinkedHashMap();
   public final Map<String, DailyMissionData.Mission> drafts;
   public final Map<String, Integer> tokenRounds;
   public final Map<String, DailyMissionData.ObservedProgress> baselines;

   public DailyMissionData() {
      this(Map.of(), Map.of(), Optional.empty(), Map.of(), Map.of(), Map.of(), "", Map.of(), 2, Map.of(), Map.of());
   }

   private DailyMissionData(
      Map<String, DailyMissionData.Mission> missions,
      Map<String, DailyMissionData.Claim> claims,
      Optional<DailyMissionData.Mission> draft,
      Map<String, DailyMissionData.RewardContents> rewardTemplates,
      Map<String, DailyMissionData.RewardContents> rewards,
      Map<String, DailyMissionData.ObservedProgress> progress,
      String currentMissionKey,
      Map<String, DailyMissionData.Mission> drafts,
      int schema,
      Map<String, Integer> tokenRounds,
      Map<String, DailyMissionData.ObservedProgress> baselines
   ) {
      this.missions = new LinkedHashMap(missions);
      this.claims = new LinkedHashMap(claims);
      this.rewardTemplates = new LinkedHashMap(rewardTemplates);
      this.rewards = new LinkedHashMap(rewards);
      this.progress = new LinkedHashMap(progress);
      this.drafts = new LinkedHashMap(drafts);
      this.tokenRounds = new LinkedHashMap(tokenRounds);
      this.baselines = new LinkedHashMap(baselines);
      draft.ifPresent(m -> {
         DailyMissionData.Mission imported = m;
         if (this.missions.containsKey(m.date()) || this.missions.values().stream().anyMatch(saved -> saved.day() == m.day())) {
            HashSet<Integer> used = new HashSet();
            this.missions.values().forEach(saved -> used.add(saved.day()));
            this.drafts.values().forEach(saved -> used.add(saved.day()));
            int number = IntStream.rangeClosed(1, 100000).filter(n -> !used.contains(n)).findFirst().orElseThrow();
            imported = new DailyMissionData.Mission(m.id(), DailyMissions.missionKey(number), number, m.title(), m.items(), false);
         }

         this.drafts.putIfAbsent(imported.date(), imported);
      });
      if (schema < 2) {
         String selected = currentMissionKey.isEmpty() ? (String)missions.keySet().stream().max(String::compareTo).orElse("") : currentMissionKey;
         this.missions
            .replaceAll((key, m) -> new DailyMissionData.Mission(m.id(), m.date(), m.day(), m.title(), m.items(), key.equals(selected) && m.active()));
         this.setDirty();
      }

      claims.forEach((key, claim) -> {
         if (!claim.issued()) {
            this.pending.put(key, claim);
         }
      });
   }

   public List<DailyMissionData.Mission> activeMissions() {
      return this.missions.values().stream().filter(DailyMissionData.Mission::active).toList();
   }

   public DailyMissionData.Mission forNumber(int day) {
      return (DailyMissionData.Mission)this.missions
         .values()
         .stream()
         .filter(m -> m.day() == day)
         .max(Comparator.comparing(DailyMissionData.Mission::date))
         .orElse(null);
   }

   public DailyMissionData.Mission draftForNumber(int number) {
      return (DailyMissionData.Mission)this.drafts.values().stream().filter(m -> m.day() == number).findFirst().orElse(null);
   }

   public DailyMissionData.Mission byId(String id) {
      return (DailyMissionData.Mission)Stream.concat(this.drafts.values().stream(), this.missions.values().stream())
         .filter(m -> m.id().equals(id))
         .findFirst()
         .orElse(null);
   }

   public void putDraft(DailyMissionData.Mission mission) {
      this.drafts.put(mission.date(), mission);
      this.setDirty();
   }

   public void publish(DailyMissionData.Mission mission) {
      this.missions.put(mission.date(), mission);
      this.drafts.remove(mission.date());
      this.setDirty();
   }

   public void setActive(DailyMissionData.Mission mission, boolean active) {
      this.missions.put(mission.date(), mission.withActive(active));
      this.setDirty();
   }

   public void putClaim(String key, DailyMissionData.Claim claim) {
      this.claims.put(key, claim);
      if (claim.issued()) {
         this.pending.remove(key);
      } else {
         this.pending.put(key, claim);
      }

      this.setDirty();
   }

   public void observe(String key, DailyMissionData.Mission mission, Map<String, Integer> counts) {
      DailyMissionData.ObservedProgress observed = new DailyMissionData.ObservedProgress(mission.id(), counts);
      if (!observed.equals(this.progress.get(key))) {
         this.progress.put(key, observed);
         this.setDirty();
      }
   }

   public int baseline(String key, DailyMissionData.Mission mission, String goal, int current) {
      DailyMissionData.ObservedProgress saved = (DailyMissionData.ObservedProgress)this.baselines.get(key);
      if (saved != null && saved.mission().equals(mission.id()) && saved.items().containsKey(goal)) {
         return (Integer)saved.items().get(goal);
      }

      LinkedHashMap<String, Integer> values = new LinkedHashMap();
      if (saved != null && saved.mission().equals(mission.id())) {
         values.putAll(saved.items());
      }

      values.put(goal, Math.max(0, current));
      this.baselines.put(key, new DailyMissionData.ObservedProgress(mission.id(), values));
      this.setDirty();
      return Math.max(0, current);
   }

   public boolean hasMission(String id) {
      return this.byId(id) != null;
   }

   public boolean hasRewards(String mission) {
      DailyMissionData.RewardContents template = (DailyMissionData.RewardContents)this.rewardTemplates.get(mission);
      return template != null && !template.isEmpty();
   }

   public void putTemplate(String mission, List<ItemStack> items) {
      this.rewardTemplates.put(mission, new DailyMissionData.RewardContents(items));
      this.setDirty();
   }

   public void putReward(String key, List<ItemStack> items) {
      this.rewards.put(key, new DailyMissionData.RewardContents(items));
      this.setDirty();
   }

   public boolean assignReward(DailyMissionData.Claim claim) {
      String key = key(claim.date(), claim.player());
      if (this.rewards.containsKey(key)) {
         return true;
      }

      if (!this.hasRewards(claim.mission())) {
         return false;
      }

      this.putReward(key, ((DailyMissionData.RewardContents)this.rewardTemplates.get(claim.mission())).items());
      return true;
   }

   public static DailyMissionData get(MinecraftServer server) {
      return (DailyMissionData)ar.hombrosafio.compat.P.dato(server.overworld().getDataStorage(), TYPE);
   }

   public static String key(String date, String player) {
      return date + "/" + player;
   }

   public record Claim(String date, String player, String mission, String ticket, boolean issued, boolean submitted) {
      public static final Codec<DailyMissionData.Claim> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.fieldOf("date").forGetter(DailyMissionData.Claim::date),
               Codec.STRING.fieldOf("player").forGetter(DailyMissionData.Claim::player),
               Codec.STRING.fieldOf("mission").forGetter(DailyMissionData.Claim::mission),
               Codec.STRING.fieldOf("ticket").forGetter(DailyMissionData.Claim::ticket),
               Codec.BOOL.fieldOf("issued").forGetter(DailyMissionData.Claim::issued),
               Codec.BOOL.fieldOf("submitted").forGetter(DailyMissionData.Claim::submitted)
            )
            .apply(i, DailyMissionData.Claim::new)
      );

      DailyMissionData.Claim withIssued() {
         return new DailyMissionData.Claim(this.date, this.player, this.mission, this.ticket, true, this.submitted);
      }

      DailyMissionData.Claim withSubmitted() {
         return new DailyMissionData.Claim(this.date, this.player, this.mission, this.ticket, true, true);
      }
   }

   public record Mission(
      String id, String date, int day, String title, List<DailyMissionData.Requirement> items, boolean active, boolean manual, boolean secondary, long chips
   ) {
      public static final Codec<DailyMissionData.Mission> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.fieldOf("id").forGetter(DailyMissionData.Mission::id),
               Codec.STRING.fieldOf("date").forGetter(DailyMissionData.Mission::date),
               Codec.intRange(1, 100000).fieldOf("day").forGetter(DailyMissionData.Mission::day),
               Codec.STRING.fieldOf("title").forGetter(DailyMissionData.Mission::title),
               DailyMissionData.Requirement.CODEC.listOf().fieldOf("items").forGetter(DailyMissionData.Mission::items),
               Codec.BOOL.fieldOf("active").forGetter(DailyMissionData.Mission::active),
               Codec.BOOL.optionalFieldOf("manual", false).forGetter(DailyMissionData.Mission::manual),
               Codec.BOOL.optionalFieldOf("secondary", false).forGetter(DailyMissionData.Mission::secondary),
               Codec.LONG.optionalFieldOf("chips", 0L).forGetter(DailyMissionData.Mission::chips)
            )
            .apply(i, DailyMissionData.Mission::new)
      );

      public Mission(String id, String date, int day, String title, List<DailyMissionData.Requirement> items, boolean active) {
         this(id, date, day, title, items, active, false);
      }

      public Mission(String id, String date, int day, String title, List<DailyMissionData.Requirement> items, boolean active, boolean manual) {
         this(id, date, day, title, items, active, manual, false, 0L);
      }

      public Mission {
         items = List.copyOf(items);
         chips = Math.max(0L, chips);
      }

      public DailyMissionData.Mission withTitle(String title) {
         return new DailyMissionData.Mission(this.id, this.date, this.day, title, this.items, this.active, this.manual, this.secondary, this.chips);
      }

      public DailyMissionData.Mission withItems(List<DailyMissionData.Requirement> items) {
         return new DailyMissionData.Mission(this.id, this.date, this.day, this.title, items, this.active, this.manual, this.secondary, this.chips);
      }

      public DailyMissionData.Mission withActive(boolean active) {
         return new DailyMissionData.Mission(this.id, this.date, this.day, this.title, this.items, active, this.manual, this.secondary, this.chips);
      }

      public DailyMissionData.Mission withChips(long chips) {
         return new DailyMissionData.Mission(this.id, this.date, this.day, this.title, this.items, this.active, this.manual, this.secondary, chips);
      }
   }

   public record ObservedProgress(String mission, Map<String, Integer> items) {
      public static final Codec<DailyMissionData.ObservedProgress> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.fieldOf("mission").forGetter(DailyMissionData.ObservedProgress::mission),
               Codec.unboundedMap(Codec.STRING, Codec.intRange(0, Integer.MAX_VALUE)).fieldOf("items").forGetter(DailyMissionData.ObservedProgress::items)
            )
            .apply(i, DailyMissionData.ObservedProgress::new)
      );

      public ObservedProgress {
         items = Map.copyOf(items);
      }
   }

   public record Requirement(String item, int count, String kind) {
      public static final Codec<DailyMissionData.Requirement> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.fieldOf("item").forGetter(DailyMissionData.Requirement::item),
               Codec.intRange(1, 100000).fieldOf("count").forGetter(DailyMissionData.Requirement::count),
               Codec.STRING.optionalFieldOf("kind", "item").forGetter(DailyMissionData.Requirement::kind)
            )
            .apply(i, DailyMissionData.Requirement::new)
      );

      public Requirement(String item, int count) {
         this(item, count, "item");
      }
   }

   public record RewardContents(List<ItemStack> items) {
      private static final Codec<List<ItemStack>> SLOTS = ItemStack.OPTIONAL_CODEC
         .listOf()
         .validate(items -> items.size() == 27 ? DataResult.success(items) : DataResult.error(() -> "Expected 27 reward slots"));
      public static final Codec<DailyMissionData.RewardContents> CODEC = SLOTS.xmap(
         DailyMissionData.RewardContents::new, DailyMissionData.RewardContents::items
      );

      public RewardContents {
         if (items.size() != 27) {
            throw new IllegalArgumentException("Expected 27 reward slots");
         }

         items = items.stream().map(ItemStack::copy).toList();
      }

      public boolean isEmpty() {
         return this.items.stream().allMatch(ItemStack::isEmpty);
      }
   }
}
