package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Drowned;
import ar.hombrosafio.compat.EntitySpawnReason;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.loot.LootTable;

public final class ThalassaContent {
   public static Item PEARL;
   public static Item AQUAMARINE;
   public static Item AQUAMARINE_ORE_ITEM;
   public static Block AQUAMARINE_ORE;
   public static final int PER_DIVER = 3;
   public static final int PLANET_CAP = 40;
   public static final int SPAWN_EVERY = 60;
   public static final int PUNCTURE = 300;
   public static final String HUNTER_TAG = "thalassa_hunter";
   public static final ResourceKey<LootTable> RUIN_LOOT = ResourceKey.create(Registries.LOOT_TABLE, Spaceflight.id("chests/thalassa_ruin"));

   public static void register() {
      PEARL = item("abyssal_pearl", new Properties().rarity(Rarity.UNCOMMON));
      AQUAMARINE = item("aquamarine", new Properties());
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id("aquamarine_ore"));
      AQUAMARINE_ORE = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new DropExperienceBlock(
            UniformInt.of(2, 5),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               
               .strength(3.5F, 3.0F)
               .sound(SoundType.STONE)
               .requiresCorrectToolForDrops()
         )
      );
      ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, Spaceflight.id("aquamarine_ore"));
      AQUAMARINE_ORE_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(AQUAMARINE_ORE, new Properties()));
      ((BlockItem)AQUAMARINE_ORE_ITEM).registerBlocks(Item.BY_BLOCK, AQUAMARINE_ORE_ITEM);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> {
         out.accept(PEARL);
         out.accept(AQUAMARINE);
      });
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register((ModifyEntries)out -> out.accept(AQUAMARINE_ORE_ITEM));
      ServerTickEvents.END_SERVER_TICK.register(ThalassaContent::hunt);
      ServerLivingEntityEvents.AFTER_DAMAGE
         .register(
            (AfterDamage)(entity, source, base, taken, blocked) -> {
               if (taken > 0.0F
                  && entity instanceof ServerPlayer p
                  && ThalassaWorld.is(p.level())
                  && (source.getEntity() instanceof Drowned || source.getEntity() instanceof Guardian)) {
                  puncture(p);
               }
            }
         );
      ServerLivingEntityEvents.AFTER_DEATH
         .register(
            (AfterDeath)(entity, source) -> {
               if (entity instanceof Drowned d
                  && d.level() instanceof ServerLevel l
                  && ThalassaWorld.is(l)
                  && source.getEntity() instanceof ServerPlayer
                  && l.getRandom().nextFloat() < 0.3F) {
                  P.spawnAtLocation(d, l, new ItemStack(PEARL));
               }
            }
         );
   }

   private static Item item(String name, Properties props) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(props));
   }

   public static void puncture(ServerPlayer p) {
      ItemStack tank = OxygenTanks.worn(p);
      if (!tank.isEmpty() && OxygenTanks.oxygen(tank) > 0) {
         tank.setDamageValue(Math.min(tank.getMaxDamage(), tank.getDamageValue() + 300));
         P.sendOverlayMessage(p, Component.literal("¡Te pincharon el tanque! −" + OxygenTanks.seconds(300) + " s de oxígeno").withStyle(ChatFormatting.RED));
         p.level().playSound(null, p.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 0.8F, 1.6F);
      }
   }

   private static void hunt(MinecraftServer server) {
      if (server.getTickCount() % 60 == 0) {
         ServerLevel level = server.getLevel(ThalassaWorld.KEY);
         if (level != null) {
            huntOnce(level);
         }
      }
   }

   public static void huntOnce(ServerLevel level) {
      if (level.getDifficulty() != Difficulty.PEACEFUL) {
         List<ServerPlayer> divers = level.players().stream().filter(px -> !px.isSpectator() && !px.isCreative() && px.isInWater()).toList();
         if (!divers.isEmpty()) {
            int total = 0;

            for (Entity e : level.getAllEntities()) {
               if (P.entityTags(e).contains("thalassa_hunter") && e.isAlive()) {
                  total++;
               }
            }

            for (ServerPlayer p : divers) {
               if (total >= 40) {
                  return;
               }

               int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0), m -> P.entityTags(m).contains("thalassa_hunter")).size();
               if (near < 3 && !(level.getRandom().nextFloat() > 0.45F)) {
                  BlockPos at = spot(level, p);
                  if (at != null) {
                     boolean guardian = at.getY() < 76 && level.getRandom().nextFloat() < 0.3F;
                     Mob mob = guardian
                        ? (Mob)ar.hombrosafio.compat.P.create(EntityType.GUARDIAN, level, EntitySpawnReason.EVENT)
                        : (Mob)ar.hombrosafio.compat.P.create(EntityType.DROWNED, level, EntitySpawnReason.EVENT);
                     if (mob != null) {
                        P.snapTo(mob, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), net.minecraft.world.entity.MobSpawnType.EVENT, null);
                        if (!guardian && level.getRandom().nextFloat() < 0.35F) {
                           mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
                        }

                        mob.addTag("thalassa_hunter");
                        mob.setTarget(p);
                        if (level.addFreshEntity(mob)) {
                           total++;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockPos spot(ServerLevel level, ServerPlayer p) {
      RandomSource r = level.getRandom();

      for (int attempt = 0; attempt < 8; attempt++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double d = 12.0 + r.nextDouble() * 10.0;
         BlockPos pos = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY() - 4.0 + r.nextInt(9), p.getZ() + Math.sin(a) * d);
         if (level.hasChunkAt(pos)
            && pos.getY() < 96
            && level.getFluidState(pos).is(FluidTags.WATER)
            && level.getFluidState(pos.above()).is(FluidTags.WATER)
            && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return pos;
         }
      }

      return null;
   }

   private ThalassaContent() {
   }
}
