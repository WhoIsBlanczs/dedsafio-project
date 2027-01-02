package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.handbook.HandbookWorlds;
import ar.hombrosafio.handbook.HandbookWorlds.World;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

public final class MissionGoals {
   public static final String ANY_MOB = "*";

   private MissionGoals() {
   }

   public static String key(Requirement goal) {
      return goal.kind().equals("item") ? goal.item() : goal.kind() + ":" + goal.item();
   }

   public static String problem(MissionGoals.Kind kind, String target, int count) {
      if (count >= 1 && count <= kind.max) {
         if (!kind.needsTarget()) {
            return null;
         }

         if (kind == MissionGoals.Kind.KILL && "*".equals(target)) {
            return null;
         }

         ResourceLocation id = ResourceLocation.tryParse(target == null ? "" : target);
         if (id == null) {
            return "Ese identificador no es válido.";
         }

         return switch (kind) {
            case ITEM, CRAFT -> {
               Item item = (Item)BuiltInRegistries.ITEM.getOptional(id).orElse(null);
               yield item != null && item != Items.AIR
                  ? (
                     kind != MissionGoals.Kind.ITEM || item != DailyMissions.TOKEN && item != DailyMissions.PEDESTAL_ITEM
                        ? null
                        : "Ese objeto no puede ser un objetivo de misión."
                  )
                  : "Ese objeto no existe.";
            }
            case KILL -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).filter(MissionGoals::killable).isPresent() ? null : "Ese mob no existe.";
            case MINE -> BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b.asItem() != Items.AIR).isPresent() ? null : "Ese bloque no existe.";
            default -> null;
            case VISIT -> worlds().containsKey(id.toString()) ? null : "Ese mundo no existe.";
         };
      } else {
         return kind == MissionGoals.Kind.VISIT ? "Visitar un mundo pide cantidad 1." : "La cantidad debe ser entre 1 y " + kind.max + ".";
      }
   }

   public static boolean killable(EntityType<?> type) {
      return type.getCategory() != MobCategory.MISC;
   }

   public static String normalize(MissionGoals.Kind kind, String target) {
      if (!kind.needsTarget()) {
         return kind == MissionGoals.Kind.FISH ? "minecraft:fish_caught" : "minecraft:animals_bred";
      }

      if (kind == MissionGoals.Kind.KILL && "*".equals(target)) {
         return "*";
      }

      ResourceLocation id = ResourceLocation.tryParse(target);
      return id == null ? target : id.toString();
   }

   public static Map<String, String> worlds() {
      LinkedHashMap<String, String> map = new LinkedHashMap();
      map.put("minecraft:overworld", "la Superficie");
      map.put("minecraft:the_nether", "el Nether");
      map.put("minecraft:the_end", "el End");
      map.put("hombrosafio:space", "el Espacio");

      for (World w : HandbookWorlds.ALL) {
         String var10001 = w.dimension().location().toString();

         map.put(var10001, switch (w.id()) {
            case "selva" -> "la Selva Ancestral";
            case "gleba" -> "Gleba";
            case "limbo" -> "el Limbo";
            case "thalassa" -> "Thalassa";
            default -> w.id();
         });
      }

      return map;
   }

   public static Component label(String kindId, String target) {
      MissionGoals.Kind kind = MissionGoals.Kind.of(kindId);
      Component name = target(kind, target);
      if (kind == MissionGoals.Kind.ITEM) {
         return name;
      } else if (kind == MissionGoals.Kind.FISH) {
         return Component.literal("Pescar");
      } else {
         return kind == MissionGoals.Kind.BREED ? Component.literal("Criar animales") : Component.literal(kind.verb + " ").append(name);
      }
   }

   public static Component label(Requirement goal) {
      return label(goal.kind(), goal.item());
   }

   public static Component target(MissionGoals.Kind kind, String target) {
      ResourceLocation id = ResourceLocation.tryParse(target == null ? "" : target);
      switch (kind) {
         case ITEM:
         case CRAFT:
            Item item = id == null ? null : (Item)BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item != null) {
               return Component.translatable(item.getDescriptionId());
            }
            break;
         case KILL:
            if ("*".equals(target)) {
               return Component.literal("cualquier mob");
            }

            EntityType<?> type = id == null ? null : (EntityType)BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type != null) {
               return type.getDescription();
            }
            break;
         case MINE:
            Block block = id == null ? null : (Block)BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block != null) {
               return block.getName();
            }
         case FISH:
         case BREED:
         default:
            break;
         case VISIT:
            String name = (String)worlds().get(target);
            if (name != null) {
               return Component.literal(name);
            }
      }

      return Component.literal(target == null ? "?" : target);
   }

   public static ItemStack icon(Requirement goal) {
      return icon(goal.kind(), goal.item());
   }

   public static ItemStack icon(String kindId, String target) {
      ResourceLocation id = ResourceLocation.tryParse(target == null ? "" : target);
      ItemStack var10000;
      switch (MissionGoals.Kind.of(kindId)) {
         case ITEM:
         case CRAFT:
            var10000 = id == null ? ItemStack.EMPTY : (ItemStack)BuiltInRegistries.ITEM.getOptional(id).map(Item::getDefaultInstance).orElse(ItemStack.EMPTY);
            break;
         case KILL:
            EntityType<?> type = id == null ? null : (EntityType)BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            var10000 = type == null
               ? new ItemStack(Items.IRON_SWORD)
               : (ItemStack)SpawnEggItem.byId(type).map(h -> new ItemStack((ItemLike)h.value())).orElse(new ItemStack(Items.IRON_SWORD));
            break;
         case MINE:
            Block block = id == null ? null : (Block)BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            var10000 = block != null && block.asItem() != Items.AIR ? new ItemStack(block.asItem()) : new ItemStack(Items.IRON_PICKAXE);
            break;
         case FISH:
            var10000 = new ItemStack(Items.FISHING_ROD);
            break;
         case BREED:
            var10000 = new ItemStack(Items.WHEAT);
            break;
         case VISIT:
            var10000 = new ItemStack;

            var10000./* $VF: Unable to resugar constructor */<init>(switch (target == null ? "" : target) {
               case "minecraft:the_nether" -> Items.NETHERRACK;
               case "minecraft:the_end" -> Items.END_STONE;
               case "minecraft:overworld" -> Items.GRASS_BLOCK;
               case "hombrosafio:space" -> Items.ENDER_EYE;
               default -> Items.FILLED_MAP;
            });
            break;
         default:
            throw new MatchException(null, null);
      }

      return var10000;
   }

   public static ItemStack kindIcon(MissionGoals.Kind kind) {
      return new ItemStack(switch (kind) {
         case ITEM -> Items.CHEST;
         case KILL -> Items.IRON_SWORD;
         case MINE -> Items.IRON_PICKAXE;
         case CRAFT -> Items.CRAFTING_TABLE;
         case FISH -> Items.FISHING_ROD;
         case BREED -> Items.WHEAT;
         case VISIT -> Items.FILLED_MAP;
      });
   }

   public static List<String> suggest(MissionGoals.Kind kind, String query, int limit) {
      String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
      ArrayList<Entry<String, String>> first = new ArrayList();
      ArrayList<String> rest = new ArrayList();
      BiConsumer<String, String> offer = (idx, name) -> {
         String n = name.toLowerCase(Locale.ROOT);
         if (!q.isEmpty() && !n.startsWith(q) && !idx.equals(q)) {
            if ((n.contains(q) || idx.contains(q)) && rest.size() < limit) {
               rest.add(idx);
            }
         } else {
            if (q.isEmpty() && first.size() >= limit) {
               return;
            }

            first.add(Map.entry(idx, n));
         }
      };
      switch (kind) {
         case ITEM:
         case CRAFT:
            for (Item item : BuiltInRegistries.ITEM) {
               if (item != Items.AIR) {
                  offer.accept(BuiltInRegistries.ITEM.getKey(item).toString(), Component.translatable(item.getDescriptionId()).getString());
               }
            }
            break;
         case KILL:
            offer.accept("*", "cualquier mob");

            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
               if (killable(type)) {
                  offer.accept(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), type.getDescription().getString());
               }
            }
            break;
         case MINE:
            for (Block block : BuiltInRegistries.BLOCK) {
               if (block.asItem() != Items.AIR) {
                  offer.accept(BuiltInRegistries.BLOCK.getKey(block).toString(), block.getName().getString());
               }
            }
         case FISH:
         case BREED:
         default:
            break;
         case VISIT:
            worlds().forEach(offer);
      }

      if (!q.isEmpty()) {
         first.sort(Comparator.comparingInt(e -> ((String)P.getValue(e)).length()).thenComparing(Entry::getValue));
      }

      ArrayList<String> all = new ArrayList();

      for (Entry<String, String> e : first) {
         if (all.size() >= limit) {
            break;
         }

         all.add((String)e.getKey());
      }

      for (String id : rest) {
         if (all.size() >= limit) {
            break;
         }

         all.add(id);
      }

      return all;
   }

   public enum Kind {
      ITEM("item", "objeto", "Conseguir", 2304),
      KILL("kill", "matar", "Matar", 100000),
      MINE("mine", "minar", "Minar", 100000),
      CRAFT("craft", "craftear", "Craftear", 100000),
      FISH("fish", "pescar", "Pescar", 100000),
      BREED("breed", "criar", "Criar", 100000),
      VISIT("visit", "visitar", "Visitar", 1);

      public final String id;
      public final String command;
      public final String verb;
      public final int max;

      Kind(String id, String command, String verb, int max) {
         this.id = id;
         this.command = command;
         this.verb = verb;
         this.max = max;
      }

      public boolean needsTarget() {
         return this != FISH && this != BREED;
      }

      public static MissionGoals.Kind of(String id) {
         for (MissionGoals.Kind kind : values()) {
            if (kind.id.equals(id)) {
               return kind;
            }
         }

         return ITEM;
      }
   }
}
