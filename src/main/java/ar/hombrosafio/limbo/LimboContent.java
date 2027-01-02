package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ArmorType;
import net.minecraft.world.item.ArmorMaterial;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.gulag.Gulag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class LimboContent {
   public static final Map<String, Item> ITEMS = new LinkedHashMap();
   public static final List<EntityType<LimboGhost>> GHOSTS = new ArrayList();
   public static EntityType<LimboGhost> SOUL;
   public static EntityType<LimboGhost> EYE;
   public static Item SWORD;
   public static Item COLLECTOR;
   public static final float GHOST_RAW = 27.78F;
   public static final float RED_GHOST_RAW = 37.04F;
   public static final ResourceLocation SET_HEALTH = Limbo.id("limbo_set_health");
   public static final float ARMOR_REDUCTION = 0.065F;
   public static final int EXTERIOR_CHANCE = 2;
   public static final int MAZE_CAP = 8;
   public static final int MAZE_CHANCE = 3;

   private static Item item(String n, Function<Properties, Item> factory) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Limbo.id(n));
      Item item = (Item)Registry.register(BuiltInRegistries.ITEM, key, (Item)factory.apply(new Properties()));
      ITEMS.put(n, item);
      return item;
   }

   public static int charge(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data == null ? 0 : Math.clamp(P.getIntOr(data.copyTag(), "LimboSouls", 0), 0, soulsNeeded());
   }

   public static int soulsNeeded() {
      return Settings.ALMAS_POR_RECOLECTOR.getInt();
   }

   public static void charge(ItemStack stack, int value) {
      CustomData old = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      CompoundTag tag = old == null ? new CompoundTag() : old.copyTag();
      if (P.getStringOr(tag, "LimboCollectorId", "").isEmpty()) {
         tag.putString("LimboCollectorId", UUID.randomUUID().toString());
      }

      tag.putInt("LimboSouls", Math.clamp(value, 0, soulsNeeded()));
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      fill(stack, Math.clamp(value, 0, soulsNeeded()));
   }

   private static void fill(ItemStack stack, int souls) {
      stack.set(
         DataComponents.CUSTOM_MODEL_DATA,
         new CustomModelData(List.of((float)Math.round(souls * 100.0F / Math.max(1, soulsNeeded()))), List.of(), List.of(), List.of())
      );
   }

   public static String receipt(ItemStack stack) {
      charge(stack, charge(stack));
      CompoundTag tag = ((CustomData)stack.get(DataComponents.CUSTOM_DATA)).copyTag();
      return P.getStringOr(tag, "LimboCollectorId", "") + ":" + P.getIntOr(tag, "LimboCollectorCycle", 0);
   }

   public static void normalize(ItemStack stack) {
      if (stack.is(COLLECTOR)) {
         String receipt = receipt(stack);
         if (Hombrosafio.instance().limboReceiptUsed(receipt)) {
            CompoundTag tag = ((CustomData)stack.get(DataComponents.CUSTOM_DATA)).copyTag();
            tag.putInt("LimboCollectorCycle", P.getIntOr(tag, "LimboCollectorCycle", 0) + 1);
            tag.putInt("LimboSouls", 0);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            fill(stack, 0);
         }
      }
   }

   public static void earn(ItemStack stack) {
      normalize(stack);
      charge(stack, charge(stack) + 1);
   }

   public static void register() {
      for (String color : List.of("red", "black", "yellow", "white")) {
         item("limbo_essence_" + color, Item::new);
         ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Limbo.id("limbo_ghost_" + color));
         EntityType<LimboGhost> type = (EntityType<LimboGhost>)Registry.register(
            BuiltInRegistries.ENTITY_TYPE, key, P.build(Builder.of(LimboGhost::new, MobCategory.MONSTER).sized(1.1F, 1.5F).clientTrackingRange(12), key)
         );
         GHOSTS.add(type);
         FabricDefaultAttributeRegistry.register(
            type,
            Monster.createMonsterAttributes()
               .add(Attributes.MAX_HEALTH, 32.0)
               .add(Attributes.ATTACK_DAMAGE, color.equals("red") ? 37.04F : 27.78F)
               .add(Attributes.FOLLOW_RANGE, 56.0)
         );
      }

      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Limbo.id("limbo_soul"));
      SOUL = (EntityType<LimboGhost>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, key, P.build(Builder.of(LimboGhost::new, MobCategory.MISC).sized(0.7F, 1.9F).clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(SOUL, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0));
      ResourceKey<EntityType<?>> eyeKey = ResourceKey.create(Registries.ENTITY_TYPE, Limbo.id("limbo_eye"));
      EYE = (EntityType<LimboGhost>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, eyeKey, P.build(Builder.of(LimboGhost::new, MobCategory.MONSTER).sized(2.0F, 2.0F).clientTrackingRange(12), eyeKey)
      );
      FabricDefaultAttributeRegistry.register(EYE, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ATTACK_DAMAGE, 10.0));
      SWORD = item("limbo_sword", p -> new Item(FantasmasMico.descripcion(p.sword(ToolMaterial.NETHERITE, 8.0F, -2.4F).durability(1800))));
      item("limbo_upgrade_template", p -> new Item(p.rarity(Rarity.RARE)));
      item("ceniza", Item::new);

      for (String color : List.of("rojo", "negro", "blanco", "amarillo")) {
         item("polvo_" + color, Item::new);
      }

      item("polvo_fantasmal", p -> new Item(p.rarity(Rarity.RARE)));
      item("alma_perdida", p -> new Item(p.rarity(Rarity.EPIC)));
      item("lingote_espectral", p -> new Item(p.rarity(Rarity.RARE)));
      COLLECTOR = item("limbo_soul_collector", p -> new Item(p.stacksTo(1)) {
         public void appendHoverText(ItemStack s, TooltipContext c, java.util.List<Component> out$, TooltipFlag flag) {
      Consumer<Component> out = out$::add;
            super.appendHoverText(s, c, out$, flag);
            out.accept(Component.literal("Almas: " + LimboContent.charge(s) + "/" + LimboContent.soulsNeeded() + " · equipar en mano secundaria"));
         }
      });
      item(
         "limbo_soda",
         p -> new Item(
            p.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).alwaysEdible().build())
               .component(
                  DataComponents.CONSUMABLE,
                  Consumable.builder()
                     .animation(ItemUseAnimation.DRINK)
                     .hasConsumeParticles(false)
                     .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 2)))
                     .build()
               )
         )
      );
      item(
         "limbo_vision_fruit",
         p -> new Item(
            p.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).alwaysEdible().build())
               .component(
                  DataComponents.CONSUMABLE,
                  Consumable.builder().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0))).build()
               )
         )
      );
      item(
         "limbo_strength_elixir",
         p -> new Item(
            p.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).alwaysEdible().build())
               .component(
                  DataComponents.CONSUMABLE,
                  Consumable.builder()
                     .animation(ItemUseAnimation.DRINK)
                     .hasConsumeParticles(false)
                     .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2)))
                     .build()
               )
         )
      );
      item("limbo_trident_handle", p -> new Item(p.rarity(Rarity.RARE)));
      item("limbo_trident_head", p -> new Item(p.rarity(Rarity.RARE)));
      item(
         "limbo_trident",
         p -> new TridentItem(
            TridentesLimbo.descripcion(
               P.enchantable(p.durability(650).attributes(TridentItem.createAttributes()).component(DataComponents.TOOL, TridentItem.createToolProperties()), 18)
            )
         )
      );
      item(
         "limbo_lantern",
         p -> new Item(p.durability(400).stacksTo(1)) {public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(level, player, hand), player, hand);
   }

   public InteractionResult use26(Level level, Player player, InteractionHand hand) {
               if (player instanceof ServerPlayer px && Limbo.eligible(px)) {
                  ItemStack stack = px.getItemInHand(hand);
                  if (P.isOnCooldown(px.getCooldowns(), stack)) {
                     return InteractionResult.FAIL;
                  }

                  P.addCooldown(px.getCooldowns(), stack, 15);
                  Vec3 direction = px.getLookAngle();
                  Optional<LimboGhost> eye = px.level()
                     .getEntitiesOfClass(
                        LimboGhost.class,
                        px.getBoundingBox().inflate(32.0),
                        g -> g.eye() && p.hasLineOfSight(g) && g.position().add(0.0, 1.0, 0.0).subtract(p.getEyePosition()).normalize().dot(direction) > 0.97
                     )
                     .stream()
                     .min(Comparator.comparingDouble(px::distanceToSqr));
                  eye.ifPresent(g -> g.lightHit(p));

                  for (int n = 1; n < 26; n++) {
                     Vec3 at = px.getEyePosition().add(direction.scale(n));
                     P.sendParticles(px.level(), ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  stack.hurtAndBreak(1, px, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                  return InteractionResult.SUCCESS;
               } else {
                  return InteractionResult.PASS;
               }
            }
         }
      );
      ArmorMaterial mat = new ArmorMaterial(
         160,
         Map.of(ArmorType.HELMET, 6, ArmorType.CHESTPLATE, 12, ArmorType.LEGGINGS, 10, ArmorType.BOOTS, 6),
         22,
         SoundEvents.ARMOR_EQUIP_NETHERITE,
         8.0F,
         0.2F,
         TagKey.create(Registries.ITEM, Limbo.id("repairs_limbo_armor")),
         ResourceKey.create(EquipmentAssets.ROOT_ID, Limbo.id("limbo"))
      );

      for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
         item(
            "limbo_" + type.getName(),
            p -> new Item(
               p.humanoidArmor(mat, type)
                  .attributes(
                     mat.createAttributes(type)
                        .withModifierAdded(
                           Attributes.MAX_HEALTH,
                           new AttributeModifier(Limbo.id("limbo_" + type.getName() + "_health"), 1.0, Operation.ADD_VALUE),
                           EquipmentSlotGroup.bySlot(type.getSlot())
                        )
                  )
            )
         );
      }

      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> ITEMS.values().forEach(out::accept));
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         FantasmasMico.muerte(entity, source);
         if (entity instanceof LimboGhost ghost && !ghost.soul() && !ghost.eye() && ghost.level() instanceof ServerLevel level) {
            P.spawnAtLocation(ghost, level, new ItemStack((ItemLike)ITEMS.get("limbo_essence_" + ghost.color())));
            if (source.getEntity() instanceof ServerPlayer p) {
               ItemStack collector = p.getOffhandItem();
               if (collector.is(COLLECTOR)) {
                  earn(collector);
               }
            }
         }
      });
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)s -> {
               if (s.getTickCount() % 20 == 0) {
                  for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                     for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
                        ItemStack stack = p.getInventory().getItem(slot);
                        if (stack.is(COLLECTOR)) {
                           normalize(stack);
                        }
                     }
                  }

                  for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                     boolean full = LimboAccess.allowed(p) && !Gulag.temporaryInventory(p) && armorCount(p) == 4;
                     AttributeInstance health = p.getAttribute(Attributes.MAX_HEALTH);
                     boolean has = health.getModifier(SET_HEALTH) != null;
                     if (full && !has) {
                        health.addTransientModifier(new AttributeModifier(SET_HEALTH, 2.0, Operation.ADD_VALUE));
                     } else if (!full && has) {
                        health.removeModifier(SET_HEALTH);
                     }
                  }

                  for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                     if (LimboAccess.allowed(p)
                        && (p.getMainHandItem().is((Item)ITEMS.get("limbo_lantern")) || p.getOffhandItem().is((Item)ITEMS.get("limbo_lantern")))) {
                        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
                     }
                  }

                  ServerLevel l = s.getLevel(Limbo.DIMENSION);
                  if (l != null) {
                     for (ServerPlayer p : List.copyOf(l.players())) {
                        if (Limbo.eligible(p) && LimboAccess.allowed(p)) {
                           if (s.getTickCount() % 40 == 0) {
                              trySpawn(p);
                           }

                           if (s.getTickCount() % 100 == 0) {
                              LimboEncounters.trySpawnVindicator(p);
                           }

                           if (s.getTickCount() % 140 == 0) {
                              LimboFlashbang.trySpawn(p);
                           }
                        }
                     }
                  }
               }
            }
         );
   }

   public static int nearbyCap() {
      return Settings.LIMBO_FANTASMAS_CERCA.getInt();
   }

   public static int totalCap() {
      return Settings.LIMBO_FANTASMAS_TOTAL.getInt();
   }

   public static boolean trySpawn(ServerPlayer p) {
      if (Limbo.is(p.level()) && Limbo.eligible(p) && LimboAccess.allowed(p)) {
         ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
         boolean maze = LimboLayout.logicalX(p.blockPosition().getX()) <= 242;
         if (l.getRandom().nextInt(maze ? 3 : 2) != 0) {
            return false;
         }

         int nearby = l.getEntitiesOfClass(LimboGhost.class, p.getBoundingBox().inflate(64.0), gx -> !gx.soul()).size();
         if (nearby >= (maze ? 8 : nearbyCap())) {
            return false;
         }

         int total = 0;

         for (Entity e : l.getAllEntities()) {
            if (e instanceof LimboGhost g && !g.soul()) {
               total++;
            }
         }

         if (total >= totalCap()) {
            return false;
         }

         for (int attempt = 0; attempt < 24; attempt++) {
            double angle = l.getRandom().nextDouble() * Math.PI * 2.0;
            double radius = 10 + l.getRandom().nextInt(17);
            int x = (int)Math.floor(p.getX() + Math.cos(angle) * radius);
            int z = (int)Math.floor(p.getZ() + Math.sin(angle) * radius);
            int y = p.blockPosition().getY() + 1 + l.getRandom().nextInt(3);
            BlockPos pos = new BlockPos(x, y, z);
            if (l.hasChunkAt(pos)) {
               int colorRoll = l.getRandom().nextInt(100);
               EntityType<LimboGhost> type = LimboLayout.logicalX(x) <= 242
                  ? (EntityType)GHOSTS.getFirst()
                  : (EntityType)GHOSTS.get(colorRoll < 60 ? 3 : (colorRoll < 100 ? 0 : (colorRoll < 93 ? 1 : 2)));
               int pack = Math.min(type == GHOSTS.get(3) ? 2 + l.getRandom().nextInt(3) : 1, Math.min(nearbyCap() - nearby, totalCap() - total));
               int spawned = 0;

               for (int member = 0; member < pack * 8 && spawned < pack; member++) {
                  double spread = member < pack * 4 ? 2.0 : 1.2;
                  double ox = member == 0 ? 0.0 : (l.getRandom().nextDouble() * 2.0 - 1.0) * spread;
                  double oz = member == 0 ? 0.0 : (l.getRandom().nextDouble() * 2.0 - 1.0) * spread;
                  double oy = member == 0 ? 0.0 : l.getRandom().nextDouble();
                  BlockPos at = BlockPos.containing(x + 0.5 + ox, y + oy, z + 0.5 + oz);
                  if (l.hasChunkAt(at) && l.getFluidState(at).isEmpty()) {
                     LimboGhost ghost = (LimboGhost)ar.hombrosafio.compat.P.create(type, l, EntitySpawnReason.NATURAL);
                     if (ghost != null) {
                        ghost.setPos(x + 0.5 + ox, y + oy, z + 0.5 + oz);
                        if (!l.noCollision(ghost)) {
                           ghost.discard();
                        } else if (l.addFreshEntity(ghost) && !ghost.isRemoved()) {
                           spawned++;
                        }
                     }
                  }
               }

               if (spawned > 0) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int armorCount(ServerPlayer p) {
      int n = 0;

      for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
         ItemStack stack = p.getItemBySlot(slot);
         if (ITEMS.entrySet()
            .stream()
            .anyMatch(e -> ((String)e.getKey()).startsWith("limbo_") && e.getValue() == stack.getItem() && stack.has(DataComponents.EQUIPPABLE))) {
            n++;
         }
      }

      return n;
   }
}
