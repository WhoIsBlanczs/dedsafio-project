package ar.hombrosafio.juggernaut;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class PiglinJuggernauts implements ModInitializer {
   public static EntityType<PiglinJuggernaut> TYPE;
   public static Item SPAWN_EGG;
   public static Item CINTURON_DORADO;
   public static Item GOLDEN_BELT;
   public static final int CRATER_RADIUS = 5;
   private static final ExplosionDamageCalculator SAFE_METEOR_EXPLOSION = new ExplosionDamageCalculator() {
      public boolean shouldBlockExplode(Explosion explosion, BlockGetter reader, BlockPos pos, BlockState state, float power) {
         return false;
      }

      public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
         return false;
      }
   };

   public void onInitialize() {
      PiglinJuggernautSounds.register();
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("piglin_juggernaut"));
      TYPE = (EntityType<PiglinJuggernaut>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(PiglinJuggernaut::new, MobCategory.MONSTER).sized(1.5F, 3.6F).eyeHeight(2.95F).fireImmune().clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, PiglinJuggernaut.createAttributes());
      ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id("piglin_juggernaut_spawn_egg"));
      SPAWN_EGG = (Item)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)output -> output.accept(SPAWN_EGG));
      ResourceKey<Item> beltKey = ResourceKey.create(Registries.ITEM, id("cinturon_dorado"));
      CINTURON_DORADO = (Item)Registry.register(BuiltInRegistries.ITEM, beltKey, new Item(new Properties().rarity(Rarity.EPIC).fireResistant()));
      GOLDEN_BELT = CINTURON_DORADO;
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)output -> output.accept(CINTURON_DORADO));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)output -> output.accept(CINTURON_DORADO));
      registerCommands();
   }

   private static void registerCommands() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> {
               dispatcher.register(buildSummonNode("juggernaut"));
               dispatcher.register(buildSummonNode("invocar_juggernaut"));
               dispatcher.register(buildSummonNode("piglin_juggernaut"));
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("evento").requires(PiglinJuggernauts::canSummon))
                     .then(buildSummonNode("juggernaut"))
               );
               dispatcher.register(
                  (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                     .then(
                        ((LiteralArgumentBuilder)HombrosafioCommandAccess.admin().then(buildSummonNode("juggernaut")))
                           .then(buildSummonNode("invocar_juggernaut"))
                     )
               );
            }
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildSummonNode(String literal) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        literal
                     )
                     .requires(PiglinJuggernauts::canSummon))
                  .executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), ((CommandSourceStack)ctx.getSource()).getPosition())))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("invocar")
                        .executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), ((CommandSourceStack)ctx.getSource()).getPosition())))
                     .then(
                        Commands.argument("pos", Vec3Argument.vec3())
                           .executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("meteorito")
                     .executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), ((CommandSourceStack)ctx.getSource()).getPosition())))
                  .then(
                     Commands.argument("pos", Vec3Argument.vec3())
                        .executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos")))
                  )
            ))
         .then(
            Commands.argument("pos", Vec3Argument.vec3()).executes(ctx -> executeSummon((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos")))
         );
   }

   private static boolean canSummon(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      if (server == null || !server.isSingleplayer() && AuthManager.requiresAuthentication(server)) {
         return source.getEntity() instanceof ServerPlayer player && player.isCreative()
            ? true
            : P.permissions(source).hasPermission(Permissions.COMMANDS_GAMEMASTER);
      } else {
         return true;
      }
   }

   private static int executeSummon(CommandSourceStack source, Vec3 targetPos) {
      ServerLevel level = source.getLevel();
      PiglinJuggernaut boss = summonMeteorite(level, targetPos);
      if (boss == null) {
         source.sendFailure(Component.literal("No se pudo invocar al Piglin Juggernaut."));
         return 0;
      } else {
         return 1;
      }
   }

   public static PiglinJuggernaut summonMeteorite(ServerLevel level, Vec3 targetPos) {
      BlockPos origin = BlockPos.containing(targetPos);
      int surfaceY = findImpactSurfaceY(level, origin);
      int cx = origin.getX();
      int cz = origin.getZ();
      level.explode(
         null, level.damageSources().explosion(null, null), SAFE_METEOR_EXPLOSION, cx + 0.5, surfaceY + 1.0, cz + 0.5, 4.5F, false, ExplosionInteraction.NONE
      );
      sculptMeteorCrater(level, cx, surfaceY, cz);
      PiglinJuggernaut boss = (PiglinJuggernaut)ar.hombrosafio.compat.P.create(TYPE, level, EntitySpawnReason.COMMAND);
      if (boss == null) {
         return null;
      }

      double spawnX = cx + 0.5;
      double spawnY = surfaceY - 1.0;
      double spawnZ = cz + 0.5;
      boss.setPos(spawnX, spawnY, spawnZ);
      boss.setPersistenceRequired();
      level.addFreshEntity(boss);
      boss.triggerAnim("action", "roar");
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, spawnX, surfaceY + 0.8, spawnZ, 3, 1.2, 0.5, 1.2, 0.0);
      level.sendParticles(ParticleTypes.EXPLOSION, spawnX, surfaceY + 1.0, spawnZ, 18, 2.6, 1.0, 2.6, 0.04);
      level.sendParticles(ParticleTypes.LAVA, spawnX, surfaceY + 0.5, spawnZ, 50, 2.4, 1.0, 2.4, 0.12);
      level.sendParticles(ParticleTypes.FLAME, spawnX, surfaceY + 0.5, spawnZ, 65, 2.6, 1.1, 2.6, 0.08);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spawnX, surfaceY + 0.8, spawnZ, 30, 2.0, 0.9, 2.0, 0.06);
      level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, spawnX, surfaceY + 0.6, spawnZ, 35, 2.4, 1.0, 2.4, 0.03);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, spawnX, surfaceY + 1.0, spawnZ, 30, 2.2, 1.0, 2.2, 0.05);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.75F);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2.0F, 0.85F);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, PiglinJuggernautSounds.SLAM, SoundSource.HOSTILE, 2.0F, 0.88F);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, PiglinJuggernautSounds.ROAR, SoundSource.HOSTILE, 2.0F, 0.92F);
      int announcedY = origin.getY();
      Component announcement = Component.literal(
         "§6§l☄ [Micosafío] §e¡Un meteorito con el §c§lPiglin Juggernaut §ecayó en las coordenadas §f"
            + cx
            + " "
            + announcedY
            + " "
            + cz
            + " §7("
            + cx
            + ", "
            + announcedY
            + ", "
            + cz
            + ")§e!"
      );
      MinecraftServer server = level.getServer();
      if (server != null) {
         server.getPlayerList().broadcastSystemMessage(announcement, false);
      }

      return boss;
   }

   private static int findImpactSurfaceY(ServerLevel level, BlockPos origin) {
      int minAllowed = P.getMinY(level) + 4;
      int maxAllowed = P.getMaxY(level) - 8;
      if (!level.getBlockState(origin.below()).isAir()) {
         return Math.clamp(origin.getY() - 1, minAllowed, maxAllowed);
      }

      for (int dy = 2; dy <= 3; dy++) {
         BlockPos check = origin.below(dy);
         if (check.getY() < minAllowed) {
            break;
         }

         if (!level.getBlockState(check).isAir()) {
            return Math.clamp(check.getY(), minAllowed, maxAllowed);
         }
      }

      return Math.clamp(origin.getY() - 1, minAllowed, maxAllowed);
   }

   private static void sculptMeteorCrater(ServerLevel level, int cx, int surfaceY, int cz) {
      for (int dx = -5; dx <= 5; dx++) {
         for (int dz = -5; dz <= 5; dz++) {
            double dist = Math.hypot(dx, dz);
            if (!(dist > 5.25)) {
               int x = cx + dx;
               int z = cz + dz;
               if (dist <= 2.2) {
                  int floorY = surfaceY - 2;
                  setCraterBlock(level, new BlockPos(x, floorY - 1, z), Blocks.OBSIDIAN.defaultBlockState());
                  setCraterBlock(level, new BlockPos(x, floorY, z), selectInnerCraterFloorBlock(dx, dz));

                  for (int y = floorY + 1; y <= surfaceY + 5; y++) {
                     setCraterBlock(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                  }
               } else if (dist <= 3.8) {
                  int floorY = surfaceY - 1;
                  setCraterBlock(level, new BlockPos(x, floorY - 1, z), Blocks.BLACKSTONE.defaultBlockState());
                  setCraterBlock(level, new BlockPos(x, floorY, z), selectMidCraterWallBlock(dx, dz));

                  for (int y = floorY + 1; y <= surfaceY + 4; y++) {
                     setCraterBlock(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                  }
               } else {
                  setCraterBlock(level, new BlockPos(x, surfaceY - 1, z), Blocks.BLACKSTONE.defaultBlockState());
                  BlockState rimBase = selectRimBlock(dx, dz);
                  setCraterBlock(level, new BlockPos(x, surfaceY, z), rimBase);

                  for (int y = surfaceY + 1; y <= surfaceY + 4; y++) {
                     setCraterBlock(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                  }

                  int hash = Math.abs(dx * 31 + dz * 17);
                  if (dist >= 4.0 && dist <= 4.9 && hash % 3 == 0) {
                     BlockState boulder = hash % 2 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState();
                     setCraterBlock(level, new BlockPos(x, surfaceY + 1, z), boulder);
                  } else if (dist >= 4.0 && hash % 4 == 1) {
                     setCraterBlock(level, new BlockPos(x, surfaceY + 1, z), Blocks.FIRE.defaultBlockState());
                  }
               }
            }
         }
      }
   }

   private static BlockState selectInnerCraterFloorBlock(int dx, int dz) {
      if (dx == 0 && dz == 0) {
         return Blocks.GOLD_BLOCK.defaultBlockState();
      }

      int absSum = Math.abs(dx) + Math.abs(dz);
      if (absSum == 1) {
         return dx != 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState();
      }

      if (absSum == 2 && Math.abs(dx) == 1 && Math.abs(dz) == 1) {
         return (dx + dz) % 2 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.RAW_GOLD_BLOCK.defaultBlockState();
      }

      int idx = Math.floorMod(dx * 7 + dz * 13, 5);

      return switch (idx) {
         case 0 -> Blocks.GOLD_BLOCK.defaultBlockState();
         case 1 -> Blocks.MAGMA_BLOCK.defaultBlockState();
         case 2 -> Blocks.GILDED_BLACKSTONE.defaultBlockState();
         case 3 -> Blocks.RAW_GOLD_BLOCK.defaultBlockState();
         default -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
      };
   }

   private static BlockState selectMidCraterWallBlock(int dx, int dz) {
      int idx = Math.floorMod(dx * 11 + dz * 19, 7);

      return switch (idx) {
         case 0 -> Blocks.MAGMA_BLOCK.defaultBlockState();
         case 1 -> Blocks.GOLD_BLOCK.defaultBlockState();
         case 2 -> Blocks.GILDED_BLACKSTONE.defaultBlockState();
         case 3 -> Blocks.MAGMA_BLOCK.defaultBlockState();
         case 4 -> Blocks.RAW_GOLD_BLOCK.defaultBlockState();
         case 5 -> Blocks.NETHER_GOLD_ORE.defaultBlockState();
         default -> Blocks.BLACKSTONE.defaultBlockState();
      };
   }

   private static BlockState selectRimBlock(int dx, int dz) {
      int idx = Math.floorMod(dx * 23 + dz * 7, 7);

      return switch (idx) {
         case 0 -> Blocks.MAGMA_BLOCK.defaultBlockState();
         case 1 -> Blocks.GILDED_BLACKSTONE.defaultBlockState();
         case 2 -> Blocks.BLACKSTONE.defaultBlockState();
         case 3 -> Blocks.GOLD_BLOCK.defaultBlockState();
         case 4 -> Blocks.OBSIDIAN.defaultBlockState();
         case 5 -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
         default -> Blocks.NETHERRACK.defaultBlockState();
      };
   }

   private static void setCraterBlock(ServerLevel level, BlockPos pos, BlockState state) {
      if (level.isInWorldBounds(pos) && pos.getY() > P.getMinY(level)) {
         BlockState existing = level.getBlockState(pos);
         if (!existing.is(Blocks.BEDROCK)) {
            level.setBlock(pos, state, 3);
         }
      }
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }
}
