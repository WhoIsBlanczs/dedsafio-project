package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.gleba.nonato.NonatoBoss.Attack;
import ar.hombrosafio.space.Spaceflight;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;

public final class Nonato {
   public static EntityType<NonatoBoss> BOSS;
   public static EntityType<NonatoPlacenta> PLACENTA;
   public static EntityType<NonatoHazard> HAZARD;
   public static EntityType<NonatoEgg> EGG;
   public static Block GATE;
   public static Item KEY;
   public static Item TROPHY;
   public static final Map<Attack, Item> CONTROLS = new EnumMap(Attack.class);

   private Nonato() {
   }

   private static Item item(String name, Properties properties) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
   }

   public static void register() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("nonato"));
      BOSS = (EntityType<NonatoBoss>)P.build(Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         Builder.of(NonatoBoss::new, MobCategory.MONSTER).sized(18.0F, 26.0F).clientTrackingRange(16).fireImmune(), key)
      );
      FabricDefaultAttributeRegistry.register(
         BOSS, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40000.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
      ResourceKey<EntityType<?>> placenta = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("nonato_placenta"));
      PLACENTA = (EntityType<NonatoPlacenta>)P.build(Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         placenta,
         Builder.of(NonatoPlacenta::new, MobCategory.MONSTER).sized(3.0F, 2.4F).clientTrackingRange(10), placenta)
      );
      FabricDefaultAttributeRegistry.register(
         PLACENTA, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 300.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
      ResourceKey<EntityType<?>> hazard = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("nonato_hazard"));
      HAZARD = (EntityType<NonatoHazard>)P.build(Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         hazard,
         Builder.of(NonatoHazard::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(16).updateInterval(20).noSave(), hazard)
      );
      ResourceKey<EntityType<?>> egg = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("nonato_egg"));
      EGG = (EntityType<NonatoEgg>)P.build(Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         egg,
         Builder.of(NonatoEgg::new, MobCategory.MISC).sized(3.4F, 3.6F).clientTrackingRange(12).updateInterval(20).noSave(), egg)
      );
      PayloadTypeRegistry.playS2C().register(NonatoCuePayload.TYPE, NonatoCuePayload.CODEC);
      NonatoBoss.registerBars();
      ResourceKey<Block> gate = ResourceKey.create(Registries.BLOCK, Spaceflight.id("nonato_gate"));
      GATE = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         gate,
         new Block(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               
               .strength(-1.0F, 3600000.0F)
               .noLootTable()
               .pushReaction(PushReaction.BLOCK)
               .sound(SoundType.SLIME_BLOCK)
               .isValidSpawn(Blocks::never)
               .lightLevel(s -> 6)
         )
      );
      KEY = item("nonato_key", new Properties().stacksTo(1).rarity(Rarity.EPIC));
      TROPHY = item("nonato_cord", new Properties().stacksTo(1).rarity(Rarity.EPIC));

      for (Attack attack : Attack.values()) {
         ResourceKey<Item> id = ResourceKey.create(Registries.ITEM, Spaceflight.id("nonato_control_" + attack.id));
         CONTROLS.put(attack, (Item)Registry.register(BuiltInRegistries.ITEM, id, new Nonato.ControlItem(new Properties().stacksTo(1), attack)));
      }

      NonatoWorld.register();
   }

   private static final class ControlItem extends Item {
      private final Attack attack;

      ControlItem(Properties properties, Attack attack) {
         super(properties);
         this.attack = attack;
      }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(level, player, hand), player, hand);
   }

   public InteractionResult use26(Level level, Player player, InteractionHand hand) {
         if (player instanceof ServerPlayer p) {
            if (!ModeratorAccess.isAdmin(p)) {
               P.sendOverlayMessage(p, Component.literal("Solo un administrador puede controlar al Nonato."));
               return InteractionResult.FAIL;
            } else {
               List<NonatoBoss> bosses = level.getEntitiesOfClass(NonatoBoss.class, p.getBoundingBox().inflate(120.0), b -> b.isAlive());
               if (bosses.isEmpty()) {
                  P.sendOverlayMessage(p, Component.literal("No hay un Nonato a menos de 120 bloques."));
                  return InteractionResult.FAIL;
               } else {
                  ((NonatoBoss)bosses.getFirst()).perform(this.attack);
                  P.sendOverlayMessage(p, Component.literal("Nonato: " + this.attack.label));
                  return InteractionResult.SUCCESS;
               }
            }
         } else {
            return InteractionResult.SUCCESS;
         }
      }
   }
}
