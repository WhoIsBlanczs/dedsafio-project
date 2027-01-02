package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.space.PhoraBlaster.Spec;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;

public final class Spaceflight {
   public static LaunchPad PAD;
   public static Item PAD_ITEM;
   public static Item SHIP_ITEM;
   public static Item STEEL_INGOT;
   public static Item STEEL_PLATE;
   public static Item WING;
   public static Item ENGINE;
   public static Item CABIN;
   public static Item WINDSHIELD;
   public static Item TAIL;
   public static Item CONTROL_PANEL;
   public static EntityType<Spaceship> SHIP;
   public static Item BLASTER;
   public static Item SNIPER;
   public static Item PISTOL;
   public static EntityType<CubeDrone> CUBE_DRONE;
   public static EntityType<CubeGunship> CUBE_GUNSHIP;
   public static EntityType<CubeCarrier> CUBE_CARRIER;
   public static EntityType<CubeReactor> CUBE_REACTOR;
   public static EntityType<LaserBolt> LASER_BOLT;
   public static final int WHITE = 15330793;

   public static ResourceLocation id(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", name);
   }

   public static void register() {
      ShipSounds.register();
      ServerTickEvents.END_SERVER_TICK.register(Spaceship::catchUp);
      ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id("launch_pad"));
      PAD = (LaunchPad)Registry.register(
         BuiltInRegistries.BLOCK,
         bk,
         new LaunchPad(
            Properties.of()
               
               .strength(4.0F, 1200.0F)
               .noOcclusion()
               .noLootTable()
               .sound(SoundType.NETHERITE_BLOCK)
               .pushReaction(PushReaction.BLOCK)
         )
      );
      ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id("launch_pad"));
      PAD_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(PAD, new net.minecraft.world.item.Item.Properties().stacksTo(1)));
      ((BlockItem)PAD_ITEM).registerBlocks(Item.BY_BLOCK, PAD_ITEM);
      ResourceKey<EntityType<?>> ek = ResourceKey.create(Registries.ENTITY_TYPE, id("spaceship"));
      SHIP = (EntityType<Spaceship>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         ek,
         P.build(Builder.of(Spaceship::new, MobCategory.MISC).sized(4.9F, 5.5F).clientTrackingRange(16).updateInterval(1).fireImmune(), ek)
      );
      ResourceKey<Item> sk = ResourceKey.create(Registries.ITEM, id("spaceship"));
      SHIP_ITEM = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         sk,
         new SpaceshipItem(
            new net.minecraft.world.item.Item.Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(15330793, true))
         )
      );
      STEEL_INGOT = component("steel_ingot");
      STEEL_PLATE = component("steel_plate");
      WING = component("spaceship_wing");
      ENGINE = component("spaceship_engine");
      CABIN = component("spaceship_cabin");
      WINDSHIELD = component("spaceship_windshield");
      TAIL = component("spaceship_tail");
      CONTROL_PANEL = component("spaceship_control_panel");
      PhoraBlaster.register();
      BLASTER = weapon(PhoraBlaster.SPEC_RIFLE);
      SNIPER = weapon(PhoraBlaster.SPEC_SNIPER);
      PISTOL = weapon(PhoraBlaster.SPEC_PISTOL);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> {
         out.accept(BLASTER);
         out.accept(SNIPER);
         out.accept(PISTOL);
      });
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyEntries)out -> {
         out.accept(PAD_ITEM);
         out.accept(SHIP_ITEM);
      });
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> {
         out.accept(STEEL_INGOT);
         out.accept(STEEL_PLATE);
         out.accept(WING);
         out.accept(ENGINE);
         out.accept(CABIN);
         out.accept(WINDSHIELD);
         out.accept(TAIL);
         out.accept(CONTROL_PANEL);
      });
      ResourceKey<EntityType<?>> dk = ResourceKey.create(Registries.ENTITY_TYPE, id("cube_drone"));
      CUBE_DRONE = (EntityType<CubeDrone>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         dk,
         P.build(Builder.of(CubeDrone::new, MobCategory.MONSTER).sized(2.0F, 0.8F).eyeHeight(0.4F).fireImmune().clientTrackingRange(10).updateInterval(2), dk)
      );
      FabricDefaultAttributeRegistry.register(
         CUBE_DRONE,
         Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 14.0)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.FOLLOW_RANGE, 28.0)
            .add(Attributes.FLYING_SPEED, 0.3)
      );
      ResourceKey<EntityType<?>> gk = ResourceKey.create(Registries.ENTITY_TYPE, id("cube_gunship"));
      CUBE_GUNSHIP = (EntityType<CubeGunship>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         gk,
         P.build(Builder.of(CubeGunship::new, MobCategory.MONSTER).sized(3.6F, 1.2F).eyeHeight(0.6F).fireImmune().clientTrackingRange(12).updateInterval(2), gk)
      );
      FabricDefaultAttributeRegistry.register(
         CUBE_GUNSHIP,
         Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 50.0)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
            .add(Attributes.FOLLOW_RANGE, 34.0)
            .add(Attributes.FLYING_SPEED, 0.25)
      );
      ResourceKey<EntityType<?>> ck = ResourceKey.create(Registries.ENTITY_TYPE, id("cube_carrier"));
      CUBE_CARRIER = (EntityType<CubeCarrier>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         ck,
         P.build(Builder.of(CubeCarrier::new, MobCategory.MONSTER).sized(5.5F, 2.6F).eyeHeight(1.3F).fireImmune().clientTrackingRange(14).updateInterval(2), ck)
      );
      FabricDefaultAttributeRegistry.register(
         CUBE_CARRIER,
         Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 220.0)
            .add(Attributes.ARMOR, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 44.0)
            .add(Attributes.FLYING_SPEED, 0.2)
      );
      ResourceKey<EntityType<?>> rk = ResourceKey.create(Registries.ENTITY_TYPE, id("cube_reactor"));
      CUBE_REACTOR = (EntityType<CubeReactor>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         rk,
         P.build(Builder.of(CubeReactor::new, MobCategory.MISC).sized(6.0F, 6.0F).eyeHeight(3.0F).fireImmune().noSummon().clientTrackingRange(10), rk)
      );
      FabricDefaultAttributeRegistry.register(
         CUBE_REACTOR, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ARMOR, 6.0)
      );
      ResourceKey<EntityType<?>> lk = ResourceKey.create(Registries.ENTITY_TYPE, id("laser_bolt"));
      LASER_BOLT = (EntityType<LaserBolt>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         lk,
         ar.hombrosafio.compat.P.build(Builder.<LaserBolt>of(LaserBolt::new, MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(10).updateInterval(20).noSummon().noSave(), lk)
      );
      PayloadTypeRegistry.playC2S().register(ShipControlPayload.TYPE, ShipControlPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(ShipControlPayload.TYPE, (v, c) -> c.server().execute(() -> {
         ServerPlayer p = c.player();
         if (auth(p) && p.getVehicle() instanceof Spaceship ship && ship.getId() == v.entityId() && ship.getFirstPassenger() == p) {
            ship.control(p, v.held(), v.thrust(), v.boost(), v.yaw(), v.pitch());
         }
      }));
   }

   private static Item component(String name) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new net.minecraft.world.item.Item.Properties()));
   }

   private static Item weapon(Spec spec) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(spec.id()));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new PhoraBlaster(spec, P.repairable(new net.minecraft.world.item.Item.Properties().stacksTo(1).durability(spec.durability()), STEEL_PLATE))
      );
   }

   public static boolean auth(ServerPlayer p) {
      return p.isAlive() && !p.isSpectator() && AuthManager.getInstance().isAuthenticated(p);
   }

   public static ItemStack portable(int color, boolean fuel) {
      return portable(color, fuel ? Spaceship.tripFuel() : 0);
   }

   public static ItemStack portable(int color, int fuel) {
      ItemStack s = new ItemStack(SHIP_ITEM);
      s.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
      if (fuel > 0) {
         CompoundTag n = new CompoundTag();
         n.putInt("Fuel", Math.clamp(fuel, 0, 100));
         n.putInt("FuelVersion", 2);
         s.set(DataComponents.CUSTOM_DATA, CustomData.of(n));
      }

      return s;
   }

   public static ItemStack portable(int color, int fuel, BlockPos returnHome) {
      ItemStack s = portable(color, fuel);
      CustomData data = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
      tag.putLong("ReturnHome", returnHome.asLong());
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return s;
   }

   private Spaceflight() {
   }
}
