package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.world.level.GameRules;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;

public final class SulfurProgression {
   public static final String CHECKED = "hs_sulfur_checked";
   public static final String VARIANT = "hs_sulfur";
   public static final String PAID = "hs_sulfur_paid";
   public static final double BLAZE_CHANCE = 0.2;
   public static final double WITHER_CHANCE = 0.15;
   private static final Map<UUID, LivingEntity> TRACKED = new HashMap();
   private static final DustParticleOptions DUST = ar.hombrosafio.compat.P.polvo(15062346, 0.7F);
   public static Block ORE;
   public static Item ORE_ITEM;
   public static Item FRAGMENT;
   public static Item CORE;
   public static Item ALLOY;
   public static Item TEMPLATE;

   private SulfurProgression() {
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   private static Item item(String path) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(path));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties()));
   }

   public static void register() {
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("sulfur_ore"));
      ORE = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new DropExperienceBlock(
            UniformInt.of(2, 5),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               
               .strength(3.0F, 3.0F)
               .sound(SoundType.NETHERRACK)
               .requiresCorrectToolForDrops()
         )
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("sulfur_ore"));
      ORE_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(ORE, P.useBlockDescriptionPrefix(new Properties())));
      FRAGMENT = item("sulfur_fragment");
      CORE = item("sulfur_core");
      ALLOY = item("sulfur_alloy");
      ResourceKey<Item> templateKey = ResourceKey.create(Registries.ITEM, id("sulfur_upgrade_template"));
      TEMPLATE = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         templateKey,
         new SmithingTemplateItem(
            Component.translatable("item.hombrosafio.sulfur_upgrade_template.applies_to"),
            Component.translatable("item.hombrosafio.sulfur_upgrade_template.ingredients"),
            Component.translatable("item.hombrosafio.sulfur_upgrade_template").withStyle(net.minecraft.ChatFormatting.GRAY),
            Component.translatable("item.hombrosafio.sulfur_upgrade_template.base_slot"),
            Component.translatable("item.hombrosafio.sulfur_upgrade_template.addition_slot"),
            List.of(
               ResourceLocation.withDefaultNamespace("container/slot/helmet"),
               ResourceLocation.withDefaultNamespace("container/slot/chestplate"),
               ResourceLocation.withDefaultNamespace("container/slot/leggings"),
               ResourceLocation.withDefaultNamespace("container/slot/boots")
            ),
            List.of(ResourceLocation.withDefaultNamespace("container/slot/ingot"))
         )
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register((ModifyEntries)o -> o.accept(ORE_ITEM));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)o -> {
         o.accept(FRAGMENT);
         o.accept(CORE);
         o.accept(ALLOY);
         o.accept(TEMPLATE);
      });
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof LivingEntity mob && P.entityTags(mob).contains("hs_sulfur")) {
            TRACKED.put(mob.getUUID(), mob);
         }
      });
      ServerEntityEvents.ENTITY_UNLOAD.register((Unload)(entity, level) -> TRACKED.remove(entity.getUUID()));
      ServerLivingEntityEvents.AFTER_DEATH.register(SulfurProgression::reward);
      ServerLifecycleEvents.SERVER_STARTING.register((ServerStarting)s -> TRACKED.clear());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> TRACKED.clear());
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (s.getTickCount() % 20 == 0) {
            for (LivingEntity mob : TRACKED.values()) {
               if (mob.isAlive() && mob.level() instanceof ServerLevel level) {
                  level.sendParticles(DUST, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 2, 0.25, 0.35, 0.25, 0.0);
               }
            }
         }
      });
   }

   static void evaluate(LivingEntity mob, double roll) {
      if (P.entityTags(mob).contains("hs_sulfur")) {
         TRACKED.put(mob.getUUID(), mob);
      } else if (mob.level().dimension().equals(Level.NETHER) && !P.entityTags(mob).contains("hs_sulfur_checked")) {
         boolean blaze = mob.getType() == EntityType.BLAZE;
         boolean skeleton = mob.getType() == EntityType.WITHER_SKELETON;
         if (blaze || skeleton) {
            mob.addTag("hs_sulfur_checked");
            if (!P.entityTags(mob).contains("hs_variante") && !(roll >= (blaze ? 0.2 : 0.15))) {
               mob.addTag("hs_sulfur");
               mob.addTag("hs_evaluado");
               mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(blaze ? 40.0 : 32.0);
               mob.setHealth(mob.getMaxHealth());
               if (skeleton) {
                  mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(mob.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() * 1.15);
               }

               mob.setCustomName(Component.translatable(blaze ? "entity.hombrosafio.sulfur_blaze" : "entity.hombrosafio.sulfur_wither_skeleton"));
               mob.setCustomNameVisible(false);
               TRACKED.put(mob.getUUID(), mob);
            }
         }
      }
   }

   static void reward(LivingEntity mob, DamageSource damage) {
      if (mob.level() instanceof ServerLevel level && P.entityTags(mob).contains("hs_sulfur") && !P.entityTags(mob).contains("hs_sulfur_paid")) {
         if (damage.getEntity() instanceof ServerPlayer || P.getLastHurtByPlayerMemoryTime(mob) > 0 && P.getLastHurtByPlayer(mob) instanceof ServerPlayer) {
            if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
               mob.addTag("hs_sulfur_paid");
               level.addFreshEntity(new ItemEntity(level, mob.getX(), mob.getY() + 0.5, mob.getZ(), new ItemStack(CORE)));
            }
         }
      }
   }
}
