package ar.hombrosafio.nuclear;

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
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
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

public final class NuclearCreepers implements ModInitializer {
   public static EntityType<NuclearCreeper> TYPE;
   public static Item SPAWN_EGG;
   public static Item ESFERA_RADIACTIVA;
   public static Item RADIOACTIVE_SPHERE;
   public static SimpleParticleType BLAST;
   public static SimpleParticleType CHARGED_BLAST;
   public static SimpleParticleType CLOUD;
   public static final int CRATER_RADIUS = 8;
   private static final ExplosionDamageCalculator SAFE_NUCLEAR_EXPLOSION = new ExplosionDamageCalculator() {
      public boolean shouldBlockExplode(Explosion explosion, BlockGetter reader, BlockPos pos, BlockState state, float power) {
         return false;
      }

      public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
         return false;
      }
   };

   public void onInitialize() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("nuclear_creeper"));
      TYPE = (EntityType<NuclearCreeper>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(NuclearCreeper::new, MobCategory.MONSTER).sized(0.7F, 1.9F).eyeHeight(1.6F).fireImmune().clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, NuclearCreeper.createAttributes());
      ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id("nuclear_creeper_spawn_egg"));
      SPAWN_EGG = (Item)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)output -> output.accept(SPAWN_EGG));
      ResourceKey<Item> sphereKey = ResourceKey.create(Registries.ITEM, id("esfera_radiactiva"));
      ESFERA_RADIACTIVA = (Item)Registry.register(
         BuiltInRegistries.ITEM, sphereKey, new Item(new Properties().rarity(Rarity.EPIC).fireResistant())
      );
      RADIOACTIVE_SPHERE = ESFERA_RADIACTIVA;
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)output -> output.accept(ESFERA_RADIACTIVA));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)output -> output.accept(ESFERA_RADIACTIVA));
      BLAST = (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("nuclear_blast"), FabricParticleTypes.simple(true));
      CHARGED_BLAST = (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("nuclear_blast_charged"), FabricParticleTypes.simple(true));
      CLOUD = (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("nuclear_cloud"), FabricParticleTypes.simple(true));
      registerCommands();
   }

   private static void registerCommands() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> {
               dispatcher.register(buildSummonNode("nuclear"));
               dispatcher.register(buildSummonNode("creeper_nuclear"));
               dispatcher.register(buildSummonNode("invocar_nuclear"));
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("evento").requires(NuclearCreepers::canSummon))
                        .then(buildSummonNode("nuclear")))
                     .then(buildSummonNode("creeper_nuclear"))
               );
               dispatcher.register(
                  (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)HombrosafioCommandAccess.admin().then(buildSummonNode("nuclear")))
                              .then(buildSummonNode("creeper_nuclear")))
                           .then(buildSummonNode("invocar_nuclear"))
                     )
               );
            }
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildSummonNode(String literal) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        literal
                     )
                     .requires(NuclearCreepers::canSummon))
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
               ((LiteralArgumentBuilder)Commands.literal("impacto")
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
      NuclearCreeper creeper = summonNuclearImpact(level, targetPos);
      if (creeper == null) {
         source.sendFailure(Component.literal("No se pudo invocar al Creeper Nuclear."));
         return 0;
      } else {
         return 1;
      }
   }

   public static NuclearCreeper summonNuclearImpact(ServerLevel level, Vec3 targetPos) {
      BlockPos origin = BlockPos.containing(targetPos);
      int surfaceY = findImpactSurfaceY(level, origin);
      int cx = origin.getX();
      int cz = origin.getZ();
      level.explode(
         null, level.damageSources().explosion(null, null), SAFE_NUCLEAR_EXPLOSION, cx + 0.5, surfaceY + 1.0, cz + 0.5, 5.0F, false, ExplosionInteraction.NONE
      );
      sculptNuclearCrater(level, cx, surfaceY, cz);
      NuclearCreeper creeper = (NuclearCreeper)ar.hombrosafio.compat.P.create(TYPE, level, EntitySpawnReason.COMMAND);
      if (creeper == null) {
         return null;
      }

      double spawnX = cx + 0.5;
      double spawnY = surfaceY - 2.0;
      double spawnZ = cz + 0.5;
      creeper.setPos(spawnX, spawnY, spawnZ);
      creeper.setPersistenceRequired();
      level.addFreshEntity(creeper);
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, spawnX, surfaceY + 0.8, spawnZ, 4, 1.5, 0.6, 1.5, 0.0);
      level.sendParticles(CLOUD, spawnX, surfaceY + 1.0, spawnZ, 35, 2.8, 1.2, 2.8, 0.05);
      level.sendParticles(BLAST, spawnX, surfaceY + 0.5, spawnZ, 25, 2.2, 1.0, 2.2, 0.08);
      level.sendParticles(ar.hombrosafio.compat.P.polvo(12910400, 2.2F), spawnX, surfaceY + 0.6, spawnZ, 60, 2.8, 1.2, 2.8, 0.1);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spawnX, surfaceY + 0.5, spawnZ, 40, 2.4, 1.0, 2.4, 0.06);
      level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, spawnX, surfaceY + 0.6, spawnZ, 40, 2.6, 1.0, 2.6, 0.04);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.65F);
      level.playSound(null, spawnX, surfaceY + 0.5, spawnZ, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2.5F, 0.75F);
      int announcedY = origin.getY();
      Component announcement = Component.literal(
         "§a§l☢ [Micosafío] §e¡Un impacto radiactivo con el §2§lCreeper Nuclear §ecayó en las coordenadas §f"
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

      return creeper;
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

   private static void sculptNuclearCrater(ServerLevel level, int cx, int surfaceY, int cz) {
      for (int dx = -8; dx <= 8; dx++) {
         for (int dz = -8; dz <= 8; dz++) {
            double dist = Math.hypot(dx, dz);
            if (!(dist > 8.25)) {
               int x = cx + dx;
               int z = cz + dz;
               int floorY;
               if (dist <= 2.5) {
                  floorY = surfaceY - 3;
               } else if (dist <= 5.0) {
                  floorY = surfaceY - 2;
               } else if (dist <= 7.0) {
                  floorY = surfaceY - 1;
               } else {
                  floorY = surfaceY;
               }

               setCraterBlock(level, new BlockPos(x, floorY - 2, z), Blocks.OBSIDIAN.defaultBlockState());
               setCraterBlock(level, new BlockPos(x, floorY - 1, z), Blocks.OBSIDIAN.defaultBlockState());
               setCraterBlock(level, new BlockPos(x, floorY, z), selectCraterBlock(dx, dz));

               for (int y = floorY + 1; y <= surfaceY + 6; y++) {
                  setCraterBlock(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
               }
            }
         }
      }
   }

   private static BlockState selectCraterBlock(int dx, int dz) {
      int hash = Math.floorMod(dx * 13 + dz * 29, 5);
      return hash < 2 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
   }

   private static void setCraterBlock(ServerLevel level, BlockPos pos, BlockState state) {
      if (level.isInWorldBounds(pos) && pos.getY() > P.getMinY(level)) {
         level.setBlock(pos, state, 3);
      }
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }
}
