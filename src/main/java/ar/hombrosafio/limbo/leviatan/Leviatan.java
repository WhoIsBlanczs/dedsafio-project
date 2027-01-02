package ar.hombrosafio.limbo.leviatan;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.leviatan.LeviatanBoss.Attack;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class Leviatan {
   public static EntityType<LeviatanBoss> BOSS;
   public static EntityType<LeviatanPart> PART;
   public static EntityType<LeviatanHazard> HAZARD;
   public static EntityType<LeviatanCanoe> CANOE;
   public static Item CANOE_ITEM;
   public static final Map<Attack, Item> CONTROLS = new EnumMap(Attack.class);

   private Leviatan() {
   }

   private static <T extends Entity> EntityType<T> type(String name, Builder<T> builder) {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Limbo.id(name));
      return (EntityType<T>)Registry.register(BuiltInRegistries.ENTITY_TYPE, key, P.build(builder, key));
   }

   public static void register() {
      BOSS = type("leviatan", Builder.of(LeviatanBoss::new, MobCategory.MONSTER).sized(7.0F, 5.5F).clientTrackingRange(20).fireImmune());
      FabricDefaultAttributeRegistry.register(
         BOSS, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40000.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
      PART = type(
         "leviatan_part", Builder.of(LeviatanPart::new, MobCategory.MISC).sized(5.0F, 5.0F).clientTrackingRange(16).updateInterval(2).noSave().fireImmune()
      );
      HAZARD = type("leviatan_hazard", Builder.of(LeviatanHazard::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(16).updateInterval(100).noSave());
      CANOE = type("leviatan_canoe", P.noLootTable(Builder.of(LeviatanCanoe::new, MobCategory.MISC)).sized(2.2F, 0.6F).eyeHeight(0.6F).clientTrackingRange(10));
      ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, Limbo.id("leviatan_canoe"));
      CANOE_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, item, new BoatItem(CANOE, new Properties().stacksTo(1).rarity(Rarity.RARE)));

      for (Attack attack : Attack.values()) {
         ResourceKey<Item> id = ResourceKey.create(Registries.ITEM, Limbo.id("leviatan_control_" + attack.id));
         CONTROLS.put(attack, (Item)Registry.register(BuiltInRegistries.ITEM, id, new Leviatan.ControlItem(new Properties().stacksTo(1), attack)));
      }

      LeviatanBoss.registerBars();
      LeviatanWorld.register();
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
               P.sendOverlayMessage(p, Component.literal("Solo un administrador puede controlar a Nyxaroth."));
               return InteractionResult.FAIL;
            } else {
               List<LeviatanBoss> bosses = LeviatanWorld.bosses(p.level().getServer());
               if (bosses.isEmpty()) {
                  P.sendOverlayMessage(p, Component.literal("No hay un Nyxaroth activo."));
                  return InteractionResult.FAIL;
               } else {
                  ((LeviatanBoss)bosses.getFirst()).perform(this.attack);
                  P.sendOverlayMessage(p, Component.literal("Nyxaroth: " + this.attack.label));
                  return InteractionResult.SUCCESS;
               }
            }
         } else {
            return InteractionResult.SUCCESS;
         }
      }
   }
}
