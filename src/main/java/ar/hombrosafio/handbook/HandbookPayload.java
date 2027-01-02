package ar.hombrosafio.handbook;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.display.RecipeDisplay;

public record HandbookPayload(
   boolean open,
   boolean catalog,
   String today,
   List<HandbookPayload.MissionView> missions,
   List<String> items,
   List<HandbookPayload.RecipeInfo> recipes,
   List<String> visited,
   boolean admin
) implements CustomPacketPayload {
   public static final int MAX_ITEMS = 4096;
   public static final int MAX_RECIPES = 2048;
   public static final int MAX_GOALS = 32;
   public static final int MAX_MISSIONS = 4096;
   public static final Type<HandbookPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "handbook_v4"));
   public static final StreamCodec<RegistryFriendlyByteBuf, HandbookPayload> CODEC = StreamCodec.of(
      (buf, v) -> {
         buf.writeBoolean(v.open);
         buf.writeBoolean(v.catalog);
         buf.writeUtf(v.today, 16);
         buf.writeVarInt(v.missions.size());

         for (HandbookPayload.MissionView mission : v.missions) {
            writeMission(buf, mission);
         }

         if (v.catalog) {
            buf.writeVarInt(v.items.size());

            for (String item : v.items) {
               buf.writeUtf(item, 256);
            }

            buf.writeVarInt(v.recipes.size());

            for (HandbookPayload.RecipeInfo recipe : v.recipes) {
               buf.writeUtf(recipe.id, 256);
               RecipeDisplay.STREAM_CODEC.encode(buf, recipe.display);
               buf.writeVarInt(recipe.inputCount);
               buf.writeVarInt(recipe.amberCount);
            }
         }

         buf.writeVarInt(v.visited.size());

         for (String world : v.visited) {
            buf.writeUtf(world, 32);
         }

         buf.writeBoolean(v.admin);
      },
      buf -> {
         boolean open = buf.readBoolean();
         boolean catalog = buf.readBoolean();
         String today = buf.readUtf(16);
         ArrayList<HandbookPayload.MissionView> missions = new ArrayList();
         int missionCount = boundedCount(buf, 4096);

         for (int i = 0; i < missionCount; i++) {
            missions.add(readMission(buf));
         }

         ArrayList<String> items = new ArrayList();
         ArrayList<HandbookPayload.RecipeInfo> recipes = new ArrayList();
         if (catalog) {
            int count = boundedCount(buf, 4096);

            for (int i = 0; i < count; i++) {
               items.add(buf.readUtf(256));
            }

            count = boundedCount(buf, 2048);

            for (int i = 0; i < count; i++) {
               recipes.add(
                  new HandbookPayload.RecipeInfo(buf.readUtf(256), (RecipeDisplay)RecipeDisplay.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt())
               );
            }
         }

         ArrayList<String> visited = new ArrayList();
         int worlds = boundedCount(buf, 16);

         for (int i = 0; i < worlds; i++) {
            visited.add(buf.readUtf(32));
         }

         return new HandbookPayload(open, catalog, today, missions, items, recipes, visited, buf.readBoolean());
      }
   );

   public HandbookPayload {
      missions = List.copyOf(missions);
      items = List.copyOf(items);
      recipes = List.copyOf(recipes);
      visited = List.copyOf(visited);
   }

   public static HandbookPayload empty() {
      return new HandbookPayload(false, false, "", List.of(), List.of(), List.of(), List.of(), false);
   }

   private static void writeMission(RegistryFriendlyByteBuf buf, HandbookPayload.MissionView v) {
      buf.writeUtf(v.date, 16);
      buf.writeVarInt(v.day);
      buf.writeUtf(v.title, 160);
      buf.writeBoolean(v.active);
      buf.writeVarInt(v.phase);
      buf.writeBoolean(v.knownProgress);
      buf.writeVarInt(v.goals.size());

      for (HandbookPayload.Goal goal : v.goals) {
         buf.writeUtf(goal.kind, 16);
         buf.writeUtf(goal.item, 256);
         buf.writeVarInt(goal.required);
         buf.writeVarInt(goal.progress);
      }

      buf.writeBoolean(v.secondary);
      buf.writeVarLong(v.chips);
   }

   private static HandbookPayload.MissionView readMission(RegistryFriendlyByteBuf buf) {
      String date = buf.readUtf(16);
      int day = buf.readVarInt();
      String title = buf.readUtf(160);
      boolean active = buf.readBoolean();
      int phase = buf.readVarInt();
      boolean known = buf.readBoolean();
      ArrayList<HandbookPayload.Goal> goals = new ArrayList();
      int count = boundedCount(buf, 32);

      for (int i = 0; i < count; i++) {
         goals.add(
            new HandbookPayload.Goal(buf.readUtf(16), buf.readUtf(256), Math.clamp(buf.readVarInt(), 1, 100000), Math.clamp(buf.readVarInt(), 0, 100000))
         );
      }

      boolean secondary = buf.readBoolean();
      long chips = buf.readVarLong();
      return new HandbookPayload.MissionView(date, day, title, active, Math.clamp(phase, 0, 3), known, goals, secondary, chips);
   }

   private static int boundedCount(RegistryFriendlyByteBuf buf, int max) {
      int count = buf.readVarInt();
      if (count >= 0 && count <= max) {
         return count;
      } else {
         throw new IllegalArgumentException("Invalid handbook list length");
      }
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record Goal(String kind, String item, int required, int progress) {
   }

   public record MissionView(
      String date, int day, String title, boolean active, int phase, boolean knownProgress, List<HandbookPayload.Goal> goals, boolean secondary, long chips
   ) {
      public MissionView {
         goals = List.copyOf(goals);
         chips = Math.max(0L, chips);
      }

      public MissionView(String date, int day, String title, boolean active, int phase, boolean knownProgress, List<HandbookPayload.Goal> goals) {
         this(date, day, title, active, phase, knownProgress, goals, false, 0L);
      }
   }

   public record RecipeInfo(String id, RecipeDisplay display, int inputCount, int amberCount) {
      public RecipeInfo(String id, RecipeDisplay display) {
         this(id, display, 0, 0);
      }

      public RecipeInfo(String id, RecipeDisplay display, int inputCount, int amberCount) {
         if (inputCount >= 0 && inputCount <= 4096 && amberCount >= 0 && amberCount <= 4096 && inputCount == 0 == (amberCount == 0)) {
            this.id = id;
            this.display = display;
            this.inputCount = inputCount;
            this.amberCount = amberCount;
         } else {
            throw new IllegalArgumentException("Invalid compression amounts");
         }
      }
   }
}
