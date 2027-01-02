package ar.hombrosafio.colossus;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.HombrosafioCommandAccess;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.BlocksAttacks.DamageReduction;
import net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AmberColossi implements ModInitializer {
   public static EntityType<AmberColossus> TYPE;
   public static EntityType<AmberShard> SHARD;
   public static Item EGG;
   public static Item CORE;
   public static Item SHIELD;
   public static final List<String> SOUNDS = List.of(
      new String[]{"idle", "step", "hurt", "death", "emerge", "roar", "charge", "sweep", "stomp", "volley", "fracture", "impact"}
   );
   private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap();

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static SoundEvent sound(String name) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(name), name);
   }

   public void onInitialize() {
      for (String name : SOUNDS) {
         ResourceLocation key = id("colossus." + name);
         EVENTS.put(name, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, key, SoundEvent.createVariableRangeEvent(key)));
      }

      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("amber_colossus"));
      TYPE = (EntityType<AmberColossus>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(AmberColossus::new, MobCategory.MONSTER).sized(2.4F, 3.5F).eyeHeight(2.9F).clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, AmberColossus.attributes());
      ResourceKey<EntityType<?>> shot = ResourceKey.create(Registries.ENTITY_TYPE, id("amber_shard"));
      SHARD = (EntityType<AmberShard>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         shot,
         P.build(Builder.of(AmberShard::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(10).updateInterval(2), shot)
      );
      ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, id("amber_colossus_spawn_egg"));
      EGG = (Item)Registry.register(BuiltInRegistries.ITEM, egg, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ResourceKey<Item> core = ResourceKey.create(Registries.ITEM, id("fossil_core"));
      CORE = (Item)Registry.register(BuiltInRegistries.ITEM, core, new Item(new Properties().rarity(Rarity.EPIC).fireResistant()));
      ResourceKey<Item> shield = ResourceKey.create(Registries.ITEM, id("colossus_shield"));
      SHIELD = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         shield,
         new ShieldItem(
            new Properties()
               
               .durability(336)
               .rarity(Rarity.EPIC)
               .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
               .component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
               .component(DataComponents.BASE_COLOR, DyeColor.ORANGE)
               .equippableUnswappable(EquipmentSlot.OFFHAND)
               .delayedComponent(
                  DataComponents.BLOCKS_ATTACKS,
                  context -> new BlocksAttacks(
                     0.25F,
                     1.0F,
                     List.of(new DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                     new ItemDamageFunction(3.0F, 1.0F, 1.0F),
                     Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                     Optional.of(SoundEvents.SHIELD_BLOCK),
                     Optional.of(SoundEvents.SHIELD_BREAK)
                  )
               )
               .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
         )
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)out -> out.accept(EGG));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> out.accept(CORE));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> out.accept(SHIELD));
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, access, environment) -> {
         dispatcher.register(command("coloso_ambar"));
         dispatcher.register((LiteralArgumentBuilder)HombrosafioCommandAccess.root().then(HombrosafioCommandAccess.admin().then(command("coloso_ambar"))));
      });
   }

   private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(name)
               .requires(s -> P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER)))
            .executes(c -> summon((CommandSourceStack)c.getSource(), defaultPosition((CommandSourceStack)c.getSource()))))
         .then(Commands.argument("pos", Vec3Argument.vec3()).executes(c -> summon((CommandSourceStack)c.getSource(), Vec3Argument.getVec3(c, "pos"))));
   }

   private static Vec3 defaultPosition(CommandSourceStack source) {
      return source.getEntity() == null ? source.getPosition() : source.getPosition().add(Vec3.directionFromRotation(0.0F, source.getRotation().y).scale(6.0));
   }

   private static int summon(CommandSourceStack source, Vec3 pos) {
      ServerLevel level = source.getLevel();
      BlockPos base = BlockPos.containing(pos);
      if (level.hasChunkAt(base)
         && level.getWorldBorder().isWithinBounds(base)
         && !level.isOutsideBuildHeight(base)
         && !level.isOutsideBuildHeight(base.above(4))) {
         AmberColossus boss = (AmberColossus)ar.hombrosafio.compat.P.create(TYPE, level, EntitySpawnReason.COMMAND);
         boss.setPos(pos);
         AABB box = boss.getBoundingBox();

         for (BlockPos p : BlockPos.betweenClosed(
            BlockPos.containing(box.minX, Math.max(pos.y + 0.05, box.minY), box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)
         )) {
            if (level.hasChunkAt(p) && !level.isOutsideBuildHeight(p)) {
               BlockState state = level.getBlockState(p);
               if (!state.isAir() && !(state.getDestroySpeed(level, p) < 0.0F) && !AmberRuins.protectedBlock(level, p, state)) {
                  level.destroyBlock(p, true, boss);
               }
            }
         }

         Map<BlockPos, BlockState> previous = AmberRuins.build(level, base);
         if (previous == null) {
            boss.discard();
            source.sendFailure(Component.literal("El altar necesita una zona cargada de 13 × 5 × 13, sin bloques protegidos ni contenedores."));
            return 0;
         } else if (!level.addFreshEntity(boss)) {
            AmberRuins.restore(level, previous);
            boss.discard();
            return 0;
         } else {
            MutableComponent message = Component.literal(
                  "El Coloso de Ámbar ha despertado en X: "
                     + base.getX()
                     + " Y: "
                     + base.getY()
                     + " Z: "
                     + base.getZ()
                     + " ["
                     + level.dimension().location()
                     + "]."
               )
               .withStyle(ChatFormatting.GOLD);
            level.getServer().getPlayerList().broadcastSystemMessage(message, false);
            level.getServer().sendSystemMessage(message);
            return 1;
         }
      } else {
         source.sendFailure(Component.literal("Elegí una zona cargada dentro del mundo."));
         return 0;
      }
   }
}
