package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ArmorType;
import net.minecraft.world.item.ArmorMaterial;
import ar.hombrosafio.compat.TooltipDisplay;
import net.minecraft.world.entity.projectile.AbstractArrow;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.PrimitiveBagItem;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.mixin.GlebaArrowAccessor;
import ar.hombrosafio.space.GlebaContent;
import ar.hombrosafio.space.RedPlanetWorld;
import ar.hombrosafio.space.Spaceflight;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class GlebaResources {
   public static final Map<String, Item> ITEMS = new LinkedHashMap();
   public static Item LEGACY_FAT;
   public static Block DARK_WART;
   public static Block LIGHT_WART;
   public static Block LUNG_MEMBRANE;
   public static Block LUNG;
   public static Block DILITHIUM_ORE;
   public static Block TORCH;
   public static Block SPEAKER;
   public static Block CLAWS;
   public static Block EGG;
   private static final Map<GlebaResources.Speaker, Long> SPEAKERS = new HashMap();
   public static final int HEART_XP_COST = 300;

   public static Item item(String name) {
      return (Item)Objects.requireNonNull((Item)ITEMS.get(name), name);
   }

   private static Item add(String name, Function<Properties, Item> factory) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      Item item = (Item)Registry.register(BuiltInRegistries.ITEM, key, (Item)factory.apply(new Properties()));
      ITEMS.put(name, item);
      return item;
   }

   private static Block block(String name, float hardness, Function<net.minecraft.world.level.block.state.BlockBehaviour.Properties, Block> factory) {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id(name));
      Block block = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         (Block)factory.apply(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(hardness).sound(SoundType.SLIME_BLOCK))
      );
      BlockItem item = (BlockItem)add(name, p -> new BlockItem(block, P.useBlockDescriptionPrefix(p)));
      item.registerBlocks(Item.BY_BLOCK, item);
      return block;
   }

   public static void register() {
      DARK_WART = block("gleba_dark_wart", 0.7F, Block::new);
      LIGHT_WART = block("gleba_light_wart", 0.7F, Block::new);
      ITEMS.remove("gleba_dark_wart");
      ITEMS.remove("gleba_light_wart");
      LUNG_MEMBRANE = block("gleba_lung_membrane", 0.8F, Block::new);
      LUNG = block("gleba_lung", 1.0F, Block::new);
      DILITHIUM_ORE = block("dilithium_ore", 2.5F, p -> new Block(p.requiresCorrectToolForDrops()));
      TORCH = block("dilithium_torch", 0.0F, p -> new Block(p.noCollission().noOcclusion().instabreak().lightLevel(s -> 14)));
      SPEAKER = block("gleba_speaker", 2.0F, GlebaResources.SpeakerBlock::new);
      CLAWS = block("gleba_claws", 0.4F, p -> new Block(p.noOcclusion()));
      EGG = block("gleba_organic_egg", 0.4F, GlebaResources.Egg::new);
      ResourceKey<Item> legacyFatKey = ResourceKey.create(Registries.ITEM, Spaceflight.id("liquid_fat"));
      LEGACY_FAT = (Item)Registry.register(BuiltInRegistries.ITEM, legacyFatKey, new Item(new Properties()));

      for (String n : List.of(
         new String[]{
            "glebanoid_fiber",
            "glebanoid_leather",
            "greased_leather",
            "glebanoid_brain",
            "osseous_nautilus_shell",
            "glebanoid_lungs",
            "glebanoid_hair",
            "glebanoid_claws",
            "dilithium",
            "glebanoid_rope",
            "glebanoid_teeth",
            "glebanoid_upgrade_template"
         }
      )) {
         add(n, Item::new);
      }

      add(
         "glebanoid_meat",
         p -> new Item(
            p.food(new Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build())
               .component(
                  DataComponents.CONSUMABLE,
                  Consumable.builder().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0))).build()
               )
         )
      );
      add(
         "amber_apple",
         p -> new Item(
            p.food(new Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible().build())
               .component(
                  DataComponents.CONSUMABLE,
                  Consumable.builder().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0))).build()
               )
         )
      );
      add("glebanoid_bag", p -> new PrimitiveBagItem(p.stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY), 54));
      GlebanoidBagRecipe.register();
      add("glebanoid_heart", p -> new GlebaResources.Heart(p.durability(100).rarity(Rarity.EPIC)));
      add("glebanoid_sword", p -> new Item(p.sword(ToolMaterial.DIAMOND, 7.0F, -2.4F)));
      add("glebanoid_bow", p -> new GlebaResources.OrganicBow(P.enchantable(p.durability(1500), 22).rarity(Rarity.EPIC)));
      ArmorMaterial material = new ArmorMaterial(
         110,
         Map.of(ArmorType.HELMET, 5, ArmorType.CHESTPLATE, 11, ArmorType.LEGGINGS, 9, ArmorType.BOOTS, 5),
         22,
         SoundEvents.ARMOR_EQUIP_LEATHER,
         5.0F,
         0.15F,
         TagKey.create(Registries.ITEM, Spaceflight.id("repairs_glebanoid_armor")),
         ResourceKey.create(EquipmentAssets.ROOT_ID, Spaceflight.id("glebanoid"))
      );

      for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
         String name = "glebanoid_" + type.getName();
         add(
            name,
            p -> new Item(
               p.humanoidArmor(material, type)
                  .attributes(
                     material.createAttributes(type)
                        .withModifierAdded(
                           Attributes.MAX_HEALTH,
                           new AttributeModifier(Spaceflight.id(name + "_health"), 1.0, Operation.ADD_VALUE),
                           EquipmentSlotGroup.bySlot(type.getSlot())
                        )
                  )
            )
         );
      }

      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> ITEMS.values().forEach(out::accept));
      PlayerBlockBreakEvents.AFTER.register((After)(world, player, pos, state, be) -> {
         if (world instanceof ServerLevel level && RedPlanetWorld.is(world) && !player.isCreative()) {
            if (state.is(GlebaContent.BUD) && level.getRandom().nextFloat() < 0.1F) {
               spawn(level, GlebaMobs.WORM, pos);
            }

            if (state.is(GlebaContent.STEM) && level.getRandom().nextFloat() < 0.1F) {
               spawn(level, GlebaMobs.FLYING_PARASITE, pos);
            }

            if (state.is(EGG)) {
               spawn(level, GlebaMobs.TICK, pos);
            }
         }
      });
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)server -> {
               for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                  whiteWater(player);
               }

               if (server.getTickCount() % 20 == 0) {
                  SPEAKERS.entrySet()
                     .removeIf(
                        e -> ((GlebaResources.Speaker)e.getKey()).level().getServer() != server
                           || (Long)e.getValue() < ((GlebaResources.Speaker)e.getKey()).level().getGameTime()
                           || !((GlebaResources.Speaker)e.getKey()).level().getBlockState(((GlebaResources.Speaker)e.getKey()).pos()).is(SPEAKER)
                     );
                  SPEAKERS.keySet().forEach(s -> pulse(s.level(), s.pos()));
               }
            }
         );
   }

   public static boolean regularMob(Entity entity) {
      return entity instanceof BloodNautilus || entity instanceof GlebaHeadcrab || entity instanceof YellowCreeper || entity instanceof GlebaParasite;
   }

   public static Item canonicalItem(Item old) {
      if (LEGACY_FAT != null && old == LEGACY_FAT) {
         return GlebaContent.BUD.asItem();
      } else {
         return (DARK_WART == null || old != DARK_WART.asItem()) && (LIGHT_WART == null || old != LIGHT_WART.asItem()) ? old : GlebaContent.STEM.asItem();
      }
   }

   public static void whiteWater(ServerPlayer player) {
      if (player.isAlive() && !player.isSpectator() && !player.isCreative()) {
         boolean contact = BlockPos.betweenClosedStream(player.getBoundingBox().deflate(0.05))
            .anyMatch(p -> player.level().getFluidState(p).is(GlebaContent.WATER) || player.level().getFluidState(p).is(GlebaContent.FLOWING_WATER));
         if (contact) {
            player.removeEffect(MobEffects.LEVITATION);
            if (player.level().getGameTime() % 10L == 0L) {
               P.hurtServer(player, player.level(), player.damageSources().drown(), 1.0F);
            }
         }
      }
   }

   public static boolean protectedByTorch(ServerLevel level, BlockPos pos) {
      int r = 16;

      for (int cx = pos.getX() - r >> 4; cx <= pos.getX() + r >> 4; cx++) {
         for (int cz = pos.getZ() - r >> 4; cz <= pos.getZ() + r >> 4; cz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk != null) {
               for (LevelChunkSection section : chunk.getSections()) {
                  if (section.maybeHas(s -> s.is(TORCH))) {
                     int sy = P.getMinSectionY(chunk) + Arrays.asList(chunk.getSections()).indexOf(section);
                     if (sy << 4 <= pos.getY() + r && (sy << 4) + 15 >= pos.getY() - r) {
                        for (int x = 0; x < 16; x++) {
                           for (int y = 0; y < 16; y++) {
                              for (int z = 0; z < 16; z++) {
                                 if (section.getBlockState(x, y, z).is(TORCH)
                                    && pos.distSqr(new BlockPos((cx << 4) + x, (sy << 4) + y, (cz << 4) + z)) <= r * r) {
                                    return true;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   public static void spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
      if (type != null && !protectedByTorch(level, pos)) {
         Mob mob = (Mob)ar.hombrosafio.compat.P.create(type, level, EntitySpawnReason.TRIGGERED);
         if (mob != null) {
            mob.setPos(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5);
            level.addFreshEntity(mob);
         }
      }
   }

   private static void pulse(ServerLevel level, BlockPos pos) {
      level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.5F);

      for (Monster mob : level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(12.0), e -> regularMob(e) && e.isAlive())) {
         Vec3 away = mob.position().subtract(Vec3.atCenterOf(pos));
         if (away.lengthSqr() > 0.01) {
            mob.setDeltaMovement(away.normalize().scale(0.7).add(0.0, 0.15, 0.0));
         }

         P.hurtServer(mob, level, level.damageSources().magic(), 2.0F);
      }
   }

   public static int availableXp(Player player) {
      long points = Math.round(player.experienceProgress * player.getXpNeededForNextLevel());

      for (int l = player.experienceLevel - 1; l >= 0 && points < 300L; l--) {
         points += l >= 30 ? 112L + (l - 30L) * 9L : (l >= 15 ? 37L + (l - 15L) * 5L : 7L + l * 2L);
      }

      return (int)Math.min(300L, points);
   }

   private GlebaResources() {
   }

   private static final class Egg extends Block {
      Egg(net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
         super(p.noOcclusion());
      }
   }

   public static final class Heart extends Item {
      Heart(Properties p) {
         super(p);
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(Component.translatable("tooltip.hombrosafio.glebanoid_heart").withStyle(ChatFormatting.GRAY));
      }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level world, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(world, player, hand), player, hand);
   }

   public InteractionResult use26(Level world, Player player, InteractionHand hand) {
         if (player.isSpectator()) {
            return InteractionResult.FAIL;
         } else if (!(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
         } else {
            if (!AuthManager.getInstance().isAuthenticated(server.getUUID())) {
               return InteractionResult.FAIL;
            }

            if (GlebaResources.availableXp(player) < 300) {
               P.sendOverlayMessage(player, Component.translatable("message.hombrosafio.gleba.heart_xp"));
               return InteractionResult.FAIL;
            }

            player.giveExperiencePoints(-300);

            for (Mob mob : server.level()
               .getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8.0), e -> e.isAlive() && e.distanceToSqr(player) <= 64.0)) {
               P.hurtServer(mob, server.level(), player.damageSources().playerAttack(player), 60.0F);
            }

            P.sendParticles(server.level(), ParticleTypes.HEART, player.getX(), player.getY() + 1.0, player.getZ(), 32, 3.0, 1.0, 3.0, 0.1);
            server.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.7F);
            player.getItemInHand(hand).hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            return InteractionResult.SUCCESS;
         }
      }
   }

   public static class OrganicBow extends BowItem {
      public static final int DRAW_TICKS = 12;
      public static final double BASE_DAMAGE = 3.5;

      public OrganicBow(Properties p) {
         super(p);
      }

      public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTime) {
         if (user instanceof Player player && !player.isSpectator()) {
            int duration = this.getUseDuration(stack, user);
            int elapsed = Math.clamp(duration - remainingTime, 0, duration);
            int vanillaTicks = elapsed * 20 / 12;
            return super.releaseUsing(stack, level, user, duration - vanillaTicks);
         } else {
            return false;
         }
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(Component.translatable("tooltip.hombrosafio.glebanoid_bow").withStyle(ChatFormatting.GRAY));
      }

      protected Projectile createProjectile(Level l, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
         Projectile projectile = super.createProjectile(l, shooter, weapon, ammo, false);
         if (projectile instanceof AbstractArrow arrow) {
            arrow.setBaseDamage(3.5);
            ((GlebaArrowAccessor)arrow).hs$setPierceLevel((byte)Math.max(2, arrow.getPierceLevel()));
         }

         return projectile;
      }

      protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float power, float uncertainty, float angle, LivingEntity target) {
         super.shootProjectile(shooter, projectile, index, power * 1.1666666F, uncertainty * 0.5F, angle, target);
      }
   }

   private record Speaker(ServerLevel level, BlockPos pos) {
   }

   private static final class SpeakerBlock extends Block {
      SpeakerBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
         super(p);
      }

      protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
         if (player instanceof ServerPlayer server && AuthManager.getInstance().isAuthenticated(server.getUUID())) {
            GlebaResources.Speaker key = new GlebaResources.Speaker(server.level(), pos.immutable());
            if (GlebaResources.SPEAKERS.remove(key) == null) {
               GlebaResources.SPEAKERS.put(key, world.getGameTime() + 200L);
               GlebaResources.pulse(server.level(), pos);
            }
         }

         return InteractionResult.SUCCESS;
      }
   }
}
