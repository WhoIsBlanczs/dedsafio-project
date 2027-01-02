package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.SlotMachineBlock.Part;
import ar.hombrosafio.config.Setting;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.gleba.GlebaResources;
import ar.hombrosafio.jurasico.JurassicContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.Unload;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

public final class Casino {
   private static final ResourceLocation MACHINE_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "slot_machine");
   private static final Map<String, Casino.Spin> SPINS = new HashMap();
   private static final float TAU = (float) (Math.PI * 2);
   private static final Item[] SYMBOLS = new Item[]{
      Items.DIAMOND_PICKAXE,
      Items.COOKED_BEEF,
      Items.ENCHANTED_BOOK,
      Items.EXPERIENCE_BOTTLE,
      Items.DIAMOND_CHESTPLATE,
      Items.GOLDEN_CARROT,
      Items.GOLD_INGOT,
      Items.TRIDENT,
      Items.GOLDEN_APPLE
   };
   public static final int RED_HEART_SYMBOL = 9;
   public static final int GOLD_HEART_SYMBOL = 10;
   public static final int NUTRIA_TOTEM_SYMBOL = 11;
   public static final int GLEBANOIDE_TOTEM_SYMBOL = 12;
   public static final int GOLEM_TOTEM_SYMBOL = 13;
   public static final int YUNQUE_TOTEM_SYMBOL = 14;
   public static final int NETHERITE_SCRAP_SYMBOL = 15;
   public static final int PEARL_SYMBOL = 16;
   public static final int DORMANT_SYMBOL = 17;
   public static final int HELMET_SYMBOL = 18;
   public static final int LEGGINGS_SYMBOL = 19;
   public static final int BOOTS_SYMBOL = 20;
   public static final int CHESTPLATE_SYMBOL = 4;
   public static final int NAUTILUS_SHELL_SYMBOL = 21;
   public static final int GLEBA_CHESTPLATE_SYMBOL = 22;
   public static final int GLEBA_HELMET_SYMBOL = 23;
   public static final int GLEBA_LEGGINGS_SYMBOL = 24;
   public static final int GLEBA_BOOTS_SYMBOL = 25;
   public static final int LIMBO_TRIDENT_SYMBOL = 26;
   public static final int PURPLE_HEART_SYMBOL = 27;
   public static final int LIMBO_SWORD_SYMBOL = 28;
   public static final int TOKEN_HOMBRO_SYMBOL = 29;
   public static final int SYMBOL_COUNT = 30;
   private static final int[] ORDINARY = new int[]{0, 1, 2, 3, 5, 6, 7, 8, 16};
   private static final int[] JUNGLE = new int[]{4, 18, 19, 20};
   private static final int[] GLEBA = new int[]{22, 23, 24, 25};
   private static final int REEL_FACES = 13;
   public static final int HEART_ROLL_BOUND = 10000;
   public static final int RED_HEART_ROLLS = 10;
   public static final int GOLD_HEART_ROLLS = 30;
   public static final int PURPLE_HEART_ROLLS = 200;
   public static final int NUTRIA_TOTEM_ROLLS = 50;
   public static final int SPECIAL_TOTEM_ROLLS = 20;
   public static final int NETHERITE_SCRAP_ROLLS = 150;
   public static final int JUNGLE_PAIR_ROLLS = 80;
   public static final int JUNGLE_JACKPOT_ROLLS = 5;
   public static final int GLEBA_PAIR_ROLLS = 60;
   public static final int GLEBA_JACKPOT_ROLLS = 3;
   public static final int NAUTILUS_SHELL_ROLLS = 8;
   public static final int LIMBO_TRIDENT_ROLLS = 5;
   public static final int LIMBO_SWORD_ROLLS = 5;
   public static final int TOKEN_HOMBRO_BOUND = 80000;
   public static SlotMachineBlock MACHINE;
   public static Item MACHINE_ITEM;
   public static BlockEntityType<SlotMachineEntity> ENTITY_TYPE;
   public static Item TOKEN;
   private static final Item[] CHIPS = new Item[ChipTier.values().length];
   private static final Pattern LEGACY_TAG = Pattern.compile("hs_slot_(-?\\d+)_(-?\\d+)_(-?\\d+)");
   private static final Map<Casino.LegacyKey, Casino.LegacyVisual> LEGACY = new HashMap();
   private static final Map<Casino.UpgradeKey, LevelChunk> UPGRADES = new HashMap();

   private Casino() {
   }

   public static void register() {
      if (MACHINE == null) {
         ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, MACHINE_ID);
         ResourceKey<Item> machineKey = ResourceKey.create(Registries.ITEM, MACHINE_ID);
         MACHINE = (SlotMachineBlock)Registry.register(
            BuiltInRegistries.BLOCK,
            blockKey,
            new SlotMachineBlock(Properties.of().strength(3.0F).sound(SoundType.METAL).noOcclusion().noLootTable())
         );
         MACHINE_ITEM = (Item)Registry.register(
            BuiltInRegistries.ITEM, machineKey, new SlotMachineItem(MACHINE, new net.minecraft.world.item.Item.Properties().stacksTo(16))
         );

         for (ChipTier tier : ChipTier.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", tier.path));
            CHIPS[tier.ordinal()] = (Item)Registry.register(
               BuiltInRegistries.ITEM, key, new Item(new net.minecraft.world.item.Item.Properties().stacksTo(100))
            );
         }

         TOKEN = CHIPS[ChipTier.ORANGE.ordinal()];
         ENTITY_TYPE = (BlockEntityType<SlotMachineEntity>)Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, MACHINE_ID, new BlockEntityType(SlotMachineEntity::new, Set.of(MACHINE), null)
         );
         ServerChunkEvents.CHUNK_LOAD.register((Load)(level, chunk) -> queueChunkUpgrade(level, chunk));
         ServerChunkEvents.CHUNK_UNLOAD.register((Unload)(level, chunk) -> UPGRADES.remove(new Casino.UpgradeKey(level, chunk.getPos())));
         ServerEntityEvents.ENTITY_LOAD
            .register(
               (net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load)(entity, level) -> {
                  if (entity instanceof Display display) {
                     for (String label : P.entityTags(display)) {
                        Matcher match = LEGACY_TAG.matcher(label);
                        if (match.matches()) {
                           BlockPos pos;
                           try {
                              pos = new BlockPos(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2)), Integer.parseInt(match.group(3)));
                           } catch (NumberFormatException invalid) {
                              return;
                           }

                           Casino.LegacyVisual legacy = (Casino.LegacyVisual)LEGACY.computeIfAbsent(
                              new Casino.LegacyKey(level, pos), ignored -> new Casino.LegacyVisual()
                           );
                           legacy.entities.add(display);
                           if (display instanceof ItemDisplay item) {
                              for (int reel = 0; reel < 3; reel++) {
                                 if (P.entityTags(display).contains("hs_slot_symbol_" + reel + "_0")) {
                                    for (int symbol = 0; symbol < 30; symbol++) {
                                       if (item.getItemStack().is(symbolItem(symbol))
                                          || symbol == 3 && item.getItemStack().is(Items.POTION)
                                          || symbol == 5 && item.getItemStack().is(Items.CARROT)) {
                                          legacy.symbols[reel] = symbol;
                                          legacy.known[reel] = true;
                                       }
                                    }
                                 }
                              }
                           }

                           return;
                        }
                     }
                  }
               }
            );
         UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (state.is(MACHINE) || state.getBlock() instanceof SlotMachineBlock) {
               ItemStack held = player.getItemInHand(hand);
               if (held.is(TOKEN)) {
                  if (level instanceof ServerLevel server) {
                     play(server, SlotMachineBlock.base(hit.getBlockPos(), state), (Direction)state.getValue(SlotMachineBlock.FACING), player, held);
                  }

                  return InteractionResult.SUCCESS;
               }

               if (tierOf(held) != null) {
                  if (player instanceof ServerPlayer sp) {
                     P.sendOverlayMessage(sp, Component.literal("La tragamonedas solo acepta fichas naranjas. Cambialas con el Cambista."));
                  }

                  return InteractionResult.SUCCESS;
               }

               if (hand == InteractionHand.MAIN_HAND && held.isEmpty()) {
                  if (level instanceof ServerLevel server) {
                     ensureVisuals(server, SlotMachineBlock.base(hit.getBlockPos(), state), (Direction)state.getValue(SlotMachineBlock.FACING));
                     if (player instanceof ServerPlayer sp) {
                        P.sendOverlayMessage(sp, Component.literal("Insertá una ficha naranja para jugar a la tragamonedas."));
                     }
                  }

                  return InteractionResult.SUCCESS;
               }
            }

            return InteractionResult.PASS;
         });
      }
   }

   public static Item chip(ChipTier tier) {
      return CHIPS[tier.ordinal()];
   }

   public static ChipTier tierOf(ItemStack stack) {
      for (ChipTier tier : ChipTier.values()) {
         if (stack.is(CHIPS[tier.ordinal()])) {
            return tier;
         }
      }

      return null;
   }

   public static void clear() {
      SPINS.clear();
      LEGACY.clear();
      UPGRADES.clear();
   }

   public static void refundPending() {
      for (Casino.Spin spin : SPINS.values()) {
         if (spin.level.getBlockState(spin.pos).is(MACHINE)) {
            spin.level.addFreshEntity(new ItemEntity(spin.level, spin.pos.getX() + 0.5, spin.pos.getY() + 0.5, spin.pos.getZ() + 0.5, new ItemStack(TOKEN)));
         }
      }

      SPINS.clear();
   }

   private static String key(ServerLevel level, BlockPos pos) {
      return level.dimension().location() + "@" + pos.asLong();
   }

   private static void migrateLegacyVisuals() {
      if (!LEGACY.isEmpty()) {
         HashMap<Casino.LegacyKey, Casino.LegacyVisual> pending = new HashMap(LEGACY);
         LEGACY.clear();

         for (Entry<Casino.LegacyKey, Casino.LegacyVisual> entry : pending.entrySet()) {
            Casino.LegacyKey key = (Casino.LegacyKey)entry.getKey();
            Casino.LegacyVisual visual = (Casino.LegacyVisual)entry.getValue();
            LevelChunk chunk = key.level.getChunkSource().getChunkNow(key.pos.getX() >> 4, key.pos.getZ() >> 4);
            if (chunk == null) {
               LEGACY.put(key, visual);
            } else {
               BlockState state = chunk.getBlockState(key.pos);
               if (state.is(MACHINE) && state.getValue(SlotMachineBlock.PART) == Part.BASE) {
                  SlotMachineEntity entity = ensureVisuals(key.level, key.pos, (Direction)state.getValue(SlotMachineBlock.FACING));
                  if (entity != null && !SPINS.containsKey(key(key.level, key.pos))) {
                     int[] result = new int[]{entity.symbol(0), entity.symbol(1), entity.symbol(2)};

                     for (int i = 0; i < 3; i++) {
                        if (visual.known[i]) {
                           result[i] = visual.symbols[i];
                        }
                     }

                     entity.restoreSymbols(result);
                  }
               }

               visual.entities.forEach(Entity::discard);
            }
         }
      }
   }

   static void queueChunkUpgrade(ServerLevel level, LevelChunk chunk) {
      UPGRADES.put(new Casino.UpgradeKey(level, chunk.getPos()), chunk);
   }

   private static void upgradeReadyChunks() {
      HashMap<Casino.UpgradeKey, LevelChunk> pending = new HashMap(UPGRADES);
      UPGRADES.clear();

      for (Entry<Casino.UpgradeKey, LevelChunk> entry : pending.entrySet()) {
         Casino.UpgradeKey key = (Casino.UpgradeKey)entry.getKey();
         LevelChunk chunk = key.level.getChunkSource().getChunkNow(key.pos.x, key.pos.z);
         if (chunk == null) {
            UPGRADES.putIfAbsent(key, (LevelChunk)entry.getValue());
         } else if (chunk == entry.getValue()) {
            upgradeChunk(key.level, chunk);
         }
      }
   }

   static void upgradeChunk(ServerLevel level, LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      ChunkPos corner = chunk.getPos();

      for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
         LevelChunkSection section = sections[sectionIndex];
         if (section.maybeHas(statex -> statex.is(MACHINE) && statex.getValue(SlotMachineBlock.PART) == Part.BASE)) {
            int yBase = P.getMinY(level) + sectionIndex * 16;

            for (int x = 0; x < 16; x++) {
               for (int y = 0; y < 16; y++) {
                  for (int z = 0; z < 16; z++) {
                     BlockState state = section.getBlockState(x, y, z);
                     if (state.is(MACHINE) && state.getValue(SlotMachineBlock.PART) == Part.BASE) {
                        BlockPos pos = new BlockPos(corner.getMinBlockX() + x, yBase + y, corner.getMinBlockZ() + z);
                        boolean hadAnchor = chunk.getBlockEntities().containsKey(pos);
                        if (!(chunk.getBlockEntity(pos) instanceof SlotMachineEntity)) {
                           chunk.addAndRegisterBlockEntity(new SlotMachineEntity(pos, state));
                        }

                        if (!hadAnchor) {
                           level.sendBlockUpdated(pos, state, state, 2);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static SlotMachineEntity ensureVisuals(ServerLevel level, BlockPos pos, Direction facing) {
      LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
      if (chunk == null) {
         return null;
      }

      BlockState state = chunk.getBlockState(pos);
      if (state.is(MACHINE) && state.getValue(SlotMachineBlock.PART) == Part.BASE) {
         if (chunk.getBlockEntity(pos) instanceof SlotMachineEntity entity) {
            return entity;
         } else {
            SlotMachineEntity entity = new SlotMachineEntity(pos, state);
            chunk.addAndRegisterBlockEntity(entity);
            level.sendBlockUpdated(pos, state, state, 2);
            return entity;
         }
      } else {
         return null;
      }
   }

   static int normalizeSymbol(int index) {
      int value = Math.floorMod(index, 30);
      return value == 17 ? 6 : value;
   }

   static Item symbolItem(int index) {
      return switch (index) {
         case 4 -> JurassicContent.item("jungle_chestplate");
         default -> SYMBOLS[index];
         case 9 -> HeartItems.RED;
         case 10 -> HeartItems.GOLD;
         case 11 -> CustomTotems.NUTRIA;
         case 12 -> CustomTotems.GLEBANOIDE;
         case 13 -> CustomTotems.HIERON_GOLLEM;
         case 14 -> CustomTotems.YUNQUE;
         case 15 -> Items.NETHERITE_SCRAP;
         case 16 -> Items.ENDER_PEARL;
         case 17 -> Items.GOLD_INGOT;
         case 18 -> JurassicContent.item("jungle_helmet");
         case 19 -> JurassicContent.item("jungle_leggings");
         case 20 -> JurassicContent.item("jungle_boots");
         case 21 -> GlebaResources.item("osseous_nautilus_shell");
         case 22 -> GlebaResources.item("glebanoid_chestplate");
         case 23 -> GlebaResources.item("glebanoid_helmet");
         case 24 -> GlebaResources.item("glebanoid_leggings");
         case 25 -> GlebaResources.item("glebanoid_boots");
         case 26 -> (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "limbo_trident"));
         case 27 -> HeartItems.PURPLE;
         case 28 -> (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "limbo_sword"));
         case 29 -> TOKEN;
      };
   }

   static Item prizeDisplayItem(int symbol, int tier) {
      if (tier <= 0) {
         return symbolItem(symbol);
      }

      return switch (symbol) {
         case 0 -> tier == 3 ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE;
         case 7 -> tier == 3 ? Items.TRIDENT : Items.IRON_INGOT;
         case 8 -> tier == 3 ? Items.ENCHANTED_GOLDEN_APPLE : Items.GOLDEN_APPLE;
         default -> symbolItem(symbol);
      };
   }

   static List<Item> decorativePrizeItems() {
      LinkedHashSet<Item> items = new LinkedHashSet();

      for (int symbol = 0; symbol < 30; symbol++) {
         if (symbol != 17) {
            for (int tier : new int[]{2, 3}) {
               items.add(prizeDisplayItem(symbol, tier));
            }
         }
      }

      return List.copyOf(items);
   }

   static int decorativeSymbol(int reel, int facet, float ticks, int count) {
      int stop = 46 + reel * 20;
      float angle = ticks >= stop ? (float) (Math.PI * 2) * (reel + 2) : reelAngle(ticks, stop);
      int pass = (int)Math.floor((angle + facet * (float) (Math.PI * 2) / 8.0F + Math.PI) / (float) (Math.PI * 2));
      return Math.floorMod(reel * 7 + facet - 1 + pass * 21, count);
   }

   static int[] rareWeights() {
      Setting[] s = new Setting[]{
         Settings.CASINO_CORAZON_ROJO,
         Settings.CASINO_CORAZON_DORADO,
         Settings.CASINO_CORAZON_VIOLETA,
         Settings.CASINO_TOTEM_NUTRIA,
         Settings.CASINO_TOTEM_GLEBANOIDE,
         Settings.CASINO_TOTEM_GOLEM,
         Settings.CASINO_TOTEM_YUNQUE,
         Settings.CASINO_CHATARRA,
         Settings.CASINO_NAUTILO,
         Settings.CASINO_TRIDENTE_LIMBO,
         Settings.CASINO_ESPADA_LIMBO,
         Settings.CASINO_JACKPOT_SELVA,
         Settings.CASINO_PAR_SELVA,
         Settings.CASINO_JACKPOT_GLEBA,
         Settings.CASINO_PAR_GLEBA
      };
      int[] w = new int[s.length];

      for (int i = 0; i < s.length; i++) {
         w[i] = (int)Math.round(s[i].get() * 100.0);
      }

      return w;
   }

   static int[] rollResult(RandomSource random) {
      if (false && random.nextInt(TreasureHour.tokenBound()) == 0) {
         return new int[]{29, 29, 29};
      }

      int[] w = rareWeights();
      int total = 0;

      for (int x : w) {
         total += x;
      }

      int rare = random.nextInt(Math.max(10000, total));
      int symbol;
      if ((rare = rare - w[0]) < 0) {
         symbol = 9;
      } else if ((rare = rare - w[1]) < 0) {
         symbol = 10;
      } else if ((rare = rare - w[2]) < 0) {
         symbol = 27;
      } else if ((rare = rare - w[3]) < 0) {
         symbol = 11;
      } else if ((rare = rare - w[4]) < 0) {
         symbol = 12;
      } else if ((rare = rare - w[5]) < 0) {
         symbol = 13;
      } else if ((rare = rare - w[6]) < 0) {
         symbol = 14;
      } else if ((rare = rare - w[7]) < 0) {
         symbol = 15;
      } else if ((rare = rare - w[8]) < 0) {
         symbol = 21;
      } else if ((rare = rare - w[9]) < 0) {
         symbol = 26;
      } else if ((rare = rare - w[10]) < 0) {
         symbol = 28;
      } else if ((rare = rare - w[11]) < 0) {
         symbol = JUNGLE[random.nextInt(JUNGLE.length)];
      } else {
         if ((rare = rare - w[12]) < 0) {
            int piece = JUNGLE[random.nextInt(JUNGLE.length)];
            int[] result = new int[]{piece, piece, ORDINARY[random.nextInt(ORDINARY.length)]};
            int i = random.nextInt(3);
            int temp = result[2];
            result[2] = result[i];
            result[i] = temp;
            return result;
         }

         if ((rare = rare - w[13]) < 0) {
            symbol = GLEBA[random.nextInt(GLEBA.length)];
         } else {
            if ((rare = rare - w[14]) < 0) {
               int piece = GLEBA[random.nextInt(GLEBA.length)];
               int[] result = new int[]{piece, piece, ORDINARY[random.nextInt(ORDINARY.length)]};
               int i = random.nextInt(3);
               int temp = result[2];
               result[2] = result[i];
               result[i] = temp;
               return result;
            }

            symbol = -1;
         }
      }

      if (symbol == 15) {
         if (random.nextInt(3) == 0) {
            return new int[]{symbol, symbol, symbol};
         }

         int[] result = new int[]{symbol, symbol, ORDINARY[random.nextInt(ORDINARY.length)]};
         int i = random.nextInt(3);
         int temp = result[2];
         result[2] = result[i];
         result[i] = temp;
         return result;
      } else {
         if (symbol >= 0) {
            return new int[]{symbol, symbol, symbol};
         }

         ArrayList<Integer> losing = new ArrayList();

         for (int piece : JUNGLE) {
            losing.add(piece);
         }

         int[] reels = new int[3];

         for (int i = 0; i < 3; i++) {
            int face = random.nextInt(13);
            reels[i] = face < ORDINARY.length ? ORDINARY[face] : (Integer)losing.remove(random.nextInt(losing.size()));
         }

         return reels;
      }
   }

   static float reelAngle(float ticks, int stop) {
      if (ticks >= stop) {
         return 0.0F;
      }

      float progress = Math.max(0.0F, ticks) / stop;
      int revolutions = stop == 46 ? 2 : (stop == 66 ? 3 : 4);
      return (float) (Math.PI * 2) * revolutions * (2.0F * progress - progress * progress);
   }

   public static void play(ServerLevel level, BlockPos pos, Direction facing, Player player, ItemStack token) {
      String key = key(level, pos);
      if (!SPINS.containsKey(key)) {
         if (level.getBlockState(pos).is(MACHINE)) {
            SlotMachineEntity visual = ensureVisuals(level, pos, facing);
            if (visual != null) {
               if (!player.isCreative()) {
                  token.shrink(1);
               }

               int[] result = rollResult(level.getRandom());
               int matched = matchingSymbol(result);
               int tier = matchCount(result);
               ItemStack prize = tier == 0 ? ItemStack.EMPTY : prize(level, matched, tier);
               visual.start(result);
               SPINS.put(key, new Casino.Spin(level, pos, facing, result, prize));
               level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 0.75F, 1.15F);
               level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, 0.75F);
            }
         }
      }
   }

   static int matchCount(int[] symbols) {
      if (symbols[0] == symbols[1] && symbols[1] == symbols[2]) {
         return 3;
      }

      int matched = matchingSymbol(symbols);
      return matched < 0 || matched >= 9 && matched < 15 ? 0 : 2;
   }

   static int matchingSymbol(int[] symbols) {
      if (symbols[0] == symbols[1] || symbols[0] == symbols[2]) {
         return symbols[0];
      } else {
         return symbols[1] == symbols[2] ? symbols[1] : -1;
      }
   }

   static int activeMatchCount(ServerLevel level, BlockPos pos) {
      Casino.Spin spin = (Casino.Spin)SPINS.get(key(level, pos));
      return spin == null ? -1 : matchCount(spin.result);
   }

   static ItemStack prize(ServerLevel level, int symbol, int tier) {
      boolean jackpot = tier == 3;

      return switch (symbol) {
         case 0 -> new ItemStack(jackpot ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE);
         case 1 -> new ItemStack(Items.COOKED_BEEF, jackpot ? 24 : 6);
         case 2 -> enchantedBook(level, jackpot);
         case 3 -> new ItemStack(Items.EXPERIENCE_BOTTLE, jackpot ? 24 : 6);
         case 4, 18, 19, 20, 22, 23, 24, 25 -> jackpot ? enchantedArmor(level, symbol) : new ItemStack(symbolItem(symbol));
         case 5 -> new ItemStack(Items.GOLDEN_CARROT, jackpot ? 32 : 8);
         case 6 -> new ItemStack(Items.GOLD_INGOT, jackpot ? 16 : 4);
         case 7 -> jackpot ? namedFork() : new ItemStack(Items.IRON_INGOT, 6);
         case 8 -> jackpot ? new ItemStack(Items.ENCHANTED_GOLDEN_APPLE) : new ItemStack(Items.GOLDEN_APPLE, 3 + level.getRandom().nextInt(6));
         case 9 -> jackpot ? new ItemStack(HeartItems.RED) : ItemStack.EMPTY;
         case 10 -> jackpot ? new ItemStack(HeartItems.GOLD) : ItemStack.EMPTY;
         case 11, 12, 13, 14, 21, 26, 28, 29 -> jackpot ? new ItemStack(symbolItem(symbol)) : ItemStack.EMPTY;
         case 15 -> new ItemStack(Items.NETHERITE_SCRAP, jackpot ? 4 + level.getRandom().nextInt(2) : 1 + level.getRandom().nextInt(2));
         case 16 -> new ItemStack(Items.ENDER_PEARL, jackpot ? 8 : 2);
         case 17 -> ItemStack.EMPTY;
         case 27 -> jackpot ? new ItemStack(HeartItems.PURPLE, 3 + level.getRandom().nextInt(3)) : ItemStack.EMPTY;
         default -> new ItemStack(jackpot ? Items.ENCHANTED_GOLDEN_APPLE : Items.GOLDEN_APPLE);
      };
   }

   private static ItemStack enchantedArmor(ServerLevel level, int symbol) {
      ItemStack stack = new ItemStack(symbolItem(symbol));
      Registry<Enchantment> registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
      LinkedHashMap<ResourceKey<Enchantment>, Integer> enchantments = new LinkedHashMap();
      enchantments.put(Enchantments.PROTECTION, 4);
      enchantments.put(Enchantments.UNBREAKING, 3);
      enchantments.put(Enchantments.THORNS, 3);
      if (symbol == 18 || symbol == 23) {
         enchantments.put(Enchantments.RESPIRATION, 3);
         enchantments.put(Enchantments.AQUA_AFFINITY, 1);
      }

      if (symbol == 19 || symbol == 24) {
         enchantments.put(Enchantments.SWIFT_SNEAK, 3);
      }

      if (symbol == 20 || symbol == 25) {
         enchantments.put(Enchantments.FEATHER_FALLING, 4);
         enchantments.put(Enchantments.DEPTH_STRIDER, 3);
         enchantments.put(Enchantments.SOUL_SPEED, 3);
      }

      enchantments.forEach((key, value) -> stack.enchant(registry.getHolderOrThrow(key), value));
      return stack;
   }

   private static ItemStack enchantedBook(ServerLevel level, boolean jackpot) {
      List<Reference<Enchantment>> choices = level.registryAccess()
         .lookupOrThrow(Registries.ENCHANTMENT)
         .listElements()
         .filter(enchantmentx -> !enchantmentx.is(Enchantments.MENDING))
         .toList();
      Reference<Enchantment> enchantment = (Reference<Enchantment>)choices.get(level.getRandom().nextInt(choices.size()));
      int bookLevel = Math.clamp(jackpot ? 4L : 2L, ((Enchantment)enchantment.value()).getMinLevel(), ((Enchantment)enchantment.value()).getMaxLevel());
      return net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, bookLevel));
   }

   private static ItemStack namedFork() {
      ItemStack fork = new ItemStack(Items.TRIDENT);
      fork.set(DataComponents.CUSTOM_NAME, Component.literal("Tenedor de Micosafío"));
      return fork;
   }

   static float leverPull(float ticks) {
      if (ticks <= 0.0F || ticks >= 28.0F) {
         return 0.0F;
      }

      if (ticks < 8.0F) {
         float p = ticks / 8.0F;
         return 0.92F * p * p * (3.0F - 2.0F * p);
      }

      if (ticks <= 11.0F) {
         return 0.92F;
      }

      float p = (ticks - 11.0F) / 17.0F;
      return 0.92F * (1.0F - p * p * (3.0F - 2.0F * p));
   }

   public static void tick(MinecraftServer server) {
      upgradeReadyChunks();
      migrateLegacyVisuals();
      ArrayList<String> done = new ArrayList();

      for (Entry<String, Casino.Spin> entry : SPINS.entrySet()) {
         Casino.Spin spin = (Casino.Spin)entry.getValue();
         if (server.getLevel(spin.level.dimension()) == spin.level && spin.level.getBlockState(spin.pos).is(MACHINE)) {
            spin.ticks++;
            update(spin);
            if (spin.ticks >= 100) {
               if (spin.level.getBlockEntity(spin.pos) instanceof SlotMachineEntity visual) {
                  visual.settle();
               }

               deliver(spin);
               done.add((String)entry.getKey());
            }
         } else {
            done.add((String)entry.getKey());
         }
      }

      done.forEach(SPINS::remove);
   }

   private static void update(Casino.Spin spin) {
      int t = spin.ticks;
      if (t >= 4 && t < 46 && t % 2 == 0 || t >= 48 && t < 66 && (t - 48) % 3 == 0 || t >= 68 && t < 86 && (t - 68) % 4 == 0) {
         float vol = 0.48F - 0.1F * Math.min(1.0F, t / 86.0F);
         float pitch = 1.45F + spin.level.getRandom().nextFloat() * 0.2F;
         spin.level.playSound(null, spin.pos, SoundEvents.COPPER_GRATE_STEP, SoundSource.BLOCKS, vol, pitch);
      }

      if (t == 46 || t == 66 || t == 86) {
         float pitch = t == 46 ? 1.05F : (t == 66 ? 1.18F : 1.32F);
         spin.level.playSound(null, spin.pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.78F, pitch);
      }

      if (t >= 92 && t <= 97 && matchCount(spin.result) == 3) {
         switch (t) {
            case 92:
               spin.level.playSound(null, spin.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
               spin.level.playSound(null, spin.pos, SoundEvents.VAULT_EJECT_ITEM, SoundSource.BLOCKS, 0.4F, 1.15F);
               break;
            case 93:
               spin.level.playSound(null, spin.pos, (SoundEvent)SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.BLOCKS, 0.45F, 1.0F);
               break;
            case 94:
               spin.level.playSound(null, spin.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.92F, 1.18F);
               break;
            case 95:
               spin.level.playSound(null, spin.pos, SoundEvents.VAULT_EJECT_ITEM, SoundSource.BLOCKS, 0.38F, 1.3F);
               spin.level.playSound(null, spin.pos, (SoundEvent)SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.BLOCKS, 0.48F, 1.26F);
               break;
            case 96:
               spin.level.playSound(null, spin.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.95F, 1.42F);
               break;
            case 97:
               spin.level.playSound(null, spin.pos, (SoundEvent)SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.BLOCKS, 0.52F, 1.5F);
         }
      }
   }

   private static void deliver(Casino.Spin spin) {
      int tier = matchCount(spin.result);
      if (tier == 0) {
         spin.level.sendParticles(ParticleTypes.SMOKE, spin.pos.getX() + 0.5, spin.pos.getY() + 1.55, spin.pos.getZ() + 0.5, 8, 0.35, 0.12, 0.1, 0.01);
      } else {
         Direction front = spin.facing;
         double x = spin.pos.getX() + 0.5 + front.getStepX() * 0.7;
         double z = spin.pos.getZ() + 0.5 + front.getStepZ() * 0.7;
         ItemEntity drop = new ItemEntity(spin.level, x, spin.pos.getY() + 0.43, z, spin.prize.copy());
         drop.setDeltaMovement(front.getStepX() * 0.12, 0.13, front.getStepZ() * 0.12);
         spin.level.addFreshEntity(drop);
         if (tier == 2) {
            spin.level.playSound(null, spin.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 1.06F);
            spin.level.playSound(null, spin.pos, SoundEvents.VAULT_EJECT_ITEM, SoundSource.BLOCKS, 0.35F, 1.28F);
         }

         if (tier == 3) {
            spin.level
               .sendParticles(ParticleTypes.TOTEM_OF_UNDYING, spin.pos.getX() + 0.5, spin.pos.getY() + 1.65, spin.pos.getZ() + 0.5, 30, 0.5, 0.45, 0.5, 0.12);
         }
      }
   }

   public static void remove(ServerLevel level, BlockPos pos) {
      Casino.Spin active = (Casino.Spin)SPINS.remove(key(level, pos));
      if (active != null) {
         ItemEntity refund = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(TOKEN));
         level.addFreshEntity(refund);
      }
   }

   private record LegacyKey(ServerLevel level, BlockPos pos) {
   }

   private static final class LegacyVisual {
      final Set<Display> entities = Collections.newSetFromMap(new IdentityHashMap());
      final int[] symbols = new int[]{0, 3, 6};
      final boolean[] known = new boolean[3];
   }

   private static final class Spin {
      final ServerLevel level;
      final BlockPos pos;
      final Direction facing;
      final int[] result;
      final ItemStack prize;
      int ticks;

      Spin(ServerLevel level, BlockPos pos, Direction facing, int[] result, ItemStack prize) {
         this.level = level;
         this.pos = pos;
         this.facing = facing;
         this.result = result;
         this.prize = prize;
      }
   }

   private record UpgradeKey(ServerLevel level, ChunkPos pos) {
   }
}
