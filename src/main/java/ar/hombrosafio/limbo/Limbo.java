package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.RefugeBlocks;
import ar.hombrosafio.RefugeGateEntity;
import ar.hombrosafio.Sanctuary;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.limbo.leviatan.Leviatan;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.Vec3;

public final class Limbo {
   public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, id("limbo"));
   public static EntityType<LimboReaper> REAPER;
   public static Block EXIT;
   public static SimpleParticleType MIST;
   private static final Set<UUID> inside = new HashSet();

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static boolean is(Level level) {
      return level.dimension().equals(DIMENSION);
   }

   public static void register() {
      LimboAccess.register();
      SoulStatus.register();
      LimboSoulRelease.register();
      LimboWater.register();
      LimboAsh.register();
      LimboSounds.register();
      MIST = (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("limbo_mist"), FabricParticleTypes.simple(false));
      LimboHearts.register();
      LimboContent.register();
      Leviatan.register();
      LimboLoot.register();
      ResourceKey<Block> exitKey = ResourceKey.create(Registries.BLOCK, id("limbo_exit"));
      EXIT = (Block)Registry.register(
         BuiltInRegistries.BLOCK, exitKey, new Block(Properties.of().strength(-1.0F, 3600000.0F).noCollission().noOcclusion().noLootTable())
      );
      Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("limbo"), LimboChunkGenerator.CODEC);
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("limbo_reaper"));
      REAPER = (EntityType<LimboReaper>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, key, P.build(Builder.of(LimboReaper::new, MobCategory.MISC).sized(0.6F, 1.5F).clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(
         REAPER,
         Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 15.0)
            .add(Attributes.ATTACK_DAMAGE, 0.0)
            .add(Attributes.MOVEMENT_SPEED, 0.34)
            .add(Attributes.FOLLOW_RANGE, 40.0)
      );
      LimboFlashbang.register();
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> inside.clear());
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         if (is(handler.player.level())) {
            inside.add(handler.player.getUUID());
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> inside.remove(handler.player.getUUID()));
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!is(p.level())) {
               inside.remove(p.getUUID());
            } else if (AuthManager.getInstance().isAuthenticated(p) && inside.add(p.getUUID()) && !p.isSpectator()) {
               announce(p);
            }
         }

         ServerLevel level = server.getLevel(DIMENSION);
         if (level != null) {
            LimboData data = LimboData.get(level);

            for (ServerPlayer p : List.copyOf(level.players())) {
               if (AuthManager.getInstance().isAuthenticated(p) && p.isAlive() && !p.isSpectator()) {
                  if (LimboLayout.well(LimboLayout.logicalX(p.blockPosition().getX()), p.blockPosition().getZ()) && p.getY() < 44.0) {
                     leave(p);
                  } else if (p.getX() < 7932.0) {
                     move(p, level, new BlockPos(8192, 65, -251), 0.0F);
                  } else if (!data.open() && LimboLayout.logicalX(p.blockPosition().getX()) > 240) {
                     move(p, level, new BlockPos(8428, 65, -143), 90.0F);
                     P.sendOverlayMessage(p, Component.literal("Las puertas del Limbo siguen cerradas.").withStyle(ChatFormatting.LIGHT_PURPLE));
                  }
               }
            }

            if (server.getTickCount() % 2 == 0 && level.hasChunkAt(new BlockPos(8434, 65, -143))) {
               updateGate(level);
            }
         }
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, p, pos, state, be) -> !is(level) || p.isCreative() || !structural(state.getBlock()));
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, p, pos, state, be) -> {
         if (is(level) && !p.isCreative() && state.getBlock() instanceof ChestBlock) {
            if (p instanceof ServerPlayer sp) {
               P.sendOverlayMessage(sp, Component.literal("Los cofres del Limbo no se pueden romper.").withStyle(ChatFormatting.RED));
            }

            return false;
         } else {
            if (!sealed(level, p, pos)) {
               return true;
            }

            deny(p);
            return false;
         }
      });
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(p, level, hand, hit) -> {
               Item item = p.getItemInHand(hand).getItem();
               if ((item instanceof BlockItem || item instanceof BucketItem) && sealed(level, p, hit.getBlockPos())) {
                  if (p.isSecondaryUseActive()
                     || level.getBlockEntity(hit.getBlockPos()) == null && !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof DoorBlock)) {
                     deny(p);
                     return InteractionResult.FAIL;
                  } else {
                     return InteractionResult.PASS;
                  }
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      UseItemCallback.EVENT.register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(p, level, hand) -> {
         if (is(level) && !p.isCreative() && p.getItemInHand(hand).is(Items.ENDER_PEARL)) {
            if (p instanceof ServerPlayer sp) {
               P.sendOverlayMessage(sp, Component.literal("Las ender pearls no funcionan en el Limbo.").withStyle(ChatFormatting.RED));
            }

            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      }));
      UseItemCallback.EVENT.register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(p, level, hand) -> {
         if (p.getItemInHand(hand).getItem() instanceof BucketItem && sealed(level, p, p.blockPosition())) {
            deny(p);
            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      }));
      PlayerBlockBreakEvents.AFTER
         .register(
            (After)(level, p, pos, state, be) -> {
               if (Feature.LIMBO_CAMAS.on()
                  && Feature.LIMBO.on()
                  && state.getBlock() instanceof BedBlock
                  && level instanceof ServerLevel l
                  && p instanceof ServerPlayer sp
                  && LimboAccess.allowed(sp)) {
                  summonReaper(l, Vec3.atBottomCenterOf(pos));
               }
            }
         );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(
                     HombrosafioCommandAccess.admin()
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "limbo"
                                                   )
                                                   .requires(
                                                      c -> AuthManager.isConsoleSource(c) || c.getEntity() instanceof ServerPlayer p && LimboAccess.allowed(p)
                                                   ))
                                                .then(
                                                   Commands.literal("entrar")
                                                      .executes(c -> enter(((CommandSourceStack)c.getSource()).getPlayerOrException()) ? 1 : 0)
                                                ))
                                             .then(
                                                Commands.literal("salir")
                                                   .executes(c -> leave(((CommandSourceStack)c.getSource()).getPlayerOrException()) ? 1 : 0)
                                             ))
                                          .then(Commands.literal("parca").executes(c -> {
                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                             LimboReaper mob = (LimboReaper)ar.hombrosafio.compat.P.create(REAPER, p.level(), EntitySpawnReason.COMMAND);
                                             if (mob == null) {
                                                return 0;
                                             }

                                             mob.setPos(p.getX() + 3.0, p.getY(), p.getZ());
                                             mob.hunt(p);
                                             p.level().addFreshEntity(mob);
                                             return 1;
                                          })))
                                       .then(Commands.literal("abrir").executes(c -> doors((CommandSourceStack)c.getSource(), true))))
                                    .then(Commands.literal("cerrar").executes(c -> doors((CommandSourceStack)c.getSource(), false))))
                                 .then(Commands.literal("fijar_salida").executes(c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    ServerLevel l = ((CommandSourceStack)c.getSource()).getServer().getLevel(DIMENSION);
                                    if (l == null || p.level() != ((CommandSourceStack)c.getSource()).getServer().overworld()) {
                                       ((CommandSourceStack)c.getSource())
                                          .sendFailure(Component.literal("Usá este comando en el punto seguro de la montaña, en el Overworld."));
                                       return 0;
                                    } else if (!safe((ServerLevel)p.level(), p.blockPosition())) {
                                       ((CommandSourceStack)c.getSource())
                                          .sendFailure(Component.literal("El punto necesita suelo firme y dos bloques libres."));
                                       return 0;
                                    } else {
                                       LimboData.get(l).returnPos(p.blockPosition());
                                       ((CommandSourceStack)c.getSource())
                                          .sendSuccess(() -> Component.literal("Salida del Limbo fijada en la montaña."), false);
                                       return 1;
                                    }
                                 })))
                              .then(
                                 Commands.literal("estado")
                                    .executes(
                                       c -> {
                                          ServerLevel l = ((CommandSourceStack)c.getSource()).getServer().getLevel(DIMENSION);
                                          ((CommandSourceStack)c.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   l == null
                                                      ? "Limbo no disponible."
                                                      : "Limbo: puertas "
                                                         + (LimboData.get(l).open() ? "abiertas" : "cerradas")
                                                         + ". "
                                                         + (
                                                            Feature.LIMBO.on() && Feature.LIMBO_CAMAS.on()
                                                               ? "Romper camas invoca a la Parca."
                                                               : "Romper camas no invoca a la Parca."
                                                         )
                                                         + (Feature.LIMBO.on() ? "" : " El Limbo está cerrado esta temporada.")
                                                ),
                                                false
                                             );
                                          return 1;
                                       }
                                    )
                              )
                        )
                  )
            )
         );
   }

   private static boolean structural(Block b) {
      return b == EXIT
         || b == Blocks.DEEPSLATE
         || b == Blocks.DEEPSLATE_BRICKS
         || b == Blocks.DEEPSLATE_TILES
         || b == Blocks.POLISHED_DEEPSLATE
         || b == Blocks.POLISHED_BLACKSTONE_BRICKS
         || b == Blocks.CHISELED_POLISHED_BLACKSTONE
         || b == Blocks.POLISHED_BLACKSTONE_WALL
         || b == Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS
         || b == ar.hombrosafio.compat.P.CONCRETE.pick(DyeColor.BLACK)
         || b == Blocks.SOUL_LANTERN
         || b == Blocks.CANDLE;
   }

   private static int doors(CommandSourceStack source, boolean open) {
      ServerLevel l = source.getServer().getLevel(DIMENSION);
      if (l == null) {
         return 0;
      }

      LimboData.get(l).open(open);
      if (l.hasChunkAt(new BlockPos(8434, 65, -143))) {
         updateGate(l);
      }

      source.sendSuccess(() -> Component.literal(open ? "Las puertas del Limbo se han abierto." : "Las puertas del Limbo se han cerrado."), true);
      return 1;
   }

   public static BlockPos gateAnchor() {
      return new BlockPos(8434, 65, -134);
   }

   public static void updateGate(ServerLevel level) {
      RefugeBlocks.edit(() -> updateGateInternal(level));
   }

   private static void updateGateInternal(ServerLevel level) {
      BlockPos anchor = gateAnchor();
      if (level.hasChunkAt(anchor)) {
         boolean open = LimboData.get(level).open();
         boolean created = false;
         if (!level.getBlockState(anchor).is(RefugeBlocks.GATE)) {
            level.setBlock(anchor, RefugeBlocks.GATE.defaultBlockState(), 3);
            created = true;
         }

         if (level.getBlockEntity(anchor) instanceof RefugeGateEntity gate) {
            gate.yaw(90.0F);
            if (created) {
               gate.setClosed(!open, false);
            } else if (gate.closed() == open) {
               gate.setClosed(!open, true);
               level.playSound(null, anchor, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 4.0F, 0.45F);
            }

            boolean sealed = !open || gate.closure(0.0F) > 0.015F;

            for (int z = -152; z <= -134; z++) {
               for (int y = 65; y < 108; y++) {
                  BlockPos pos = new BlockPos(anchor.getX(), y, z);
                  if (!pos.equals(anchor)) {
                     int side = z - -143;
                     Block target;
                     if (side >= -8 && side < 8 && y < 83) {
                        target = sealed ? RefugeBlocks.SEAL : Blocks.AIR;
                     } else {
                        target = Math.abs(side) < 8 && y != 83 && y != 84 ? Blocks.DEEPSLATE_TILES : Blocks.CHISELED_POLISHED_BLACKSTONE;
                     }

                     if (Math.abs(side) == 9 && y == 73) {
                        target = Blocks.SOUL_LANTERN;
                     }

                     BlockState state = target.defaultBlockState();
                     if (!level.getBlockState(pos).equals(state)) {
                        level.setBlock(pos, state, 2);
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean sealed(Level level, Player p, BlockPos pos) {
      return is(level) && !p.isCreative() && LimboLayout.logicalX(pos.getX()) < 242;
   }

   private static void deny(Player p) {
      if (p instanceof ServerPlayer sp) {
         P.sendOverlayMessage(sp, Component.literal("No se pueden romper ni poner bloques dentro del laberinto.").withStyle(ChatFormatting.RED));
      }
   }

   public static LimboReaper summonReaper(ServerLevel level, Vec3 at) {
      if (is(level)) {
         return null;
      }

      LimboReaper mob = (LimboReaper)ar.hombrosafio.compat.P.create(REAPER, level, EntitySpawnReason.TRIGGERED);
      if (mob == null) {
         return null;
      }

      mob.setPos(at);
      mob.setPersistenceRequired();
      level.addFreshEntity(mob);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.8, at.z, 30, 0.3, 0.6, 0.3, 0.02);
      mob.playSound(LimboSounds.of("idle"), 1.0F, 0.7F);
      return mob;
   }

   public static boolean enter(ServerPlayer player) {
      if (is(player.level()) || !eligible(player) || !LimboAccess.allowed(player)) {
         return false;
      }

      if (!SeasonGates.open(Feature.LIMBO, player)) {
         SeasonGates.tellClosed(player, Feature.LIMBO);
         return false;
      }

      ServerLevel level = player.level().getServer().getLevel(DIMENSION);
      if (level == null) {
         return false;
      }

      boolean moved = move(player, level, new BlockPos(8192, 65, -251), 0.0F);
      if (moved && inside.add(player.getUUID())) {
         announce(player);
      }

      return moved;
   }

   public static Component entryMessage(ServerPlayer p) {
      return Component.literal("† ")
         .withStyle(ChatFormatting.LIGHT_PURPLE)
         .append(Component.literal(p.getName().getString()).withStyle(ChatFormatting.DARK_PURPLE))
         .append(Component.literal(" ha sido desterrado al Limbo.").withStyle(ChatFormatting.LIGHT_PURPLE));
   }

   private static void announce(ServerPlayer p) {
      p.level().getServer().getPlayerList().broadcastSystemMessage(entryMessage(p), false);
   }

   public static boolean eligible(ServerPlayer p) {
      return p.isAlive()
         && !p.isSpectator()
         && AuthManager.getInstance().isAuthenticated(p)
         && !Gulag.temporaryInventory(p)
         && !p.isPassenger()
         && (Hombrosafio.instance().getPlayerState(p) == null || !Hombrosafio.instance().getPlayerState(p).eliminated);
   }

   public static boolean leave(ServerPlayer player) {
      if (is(player.level()) && eligible(player)) {
         MinecraftServer server = player.level().getServer();
         ServerLevel level = server.overworld();
         LimboData data = LimboData.get((ServerLevel)player.level());
         BlockPos preferred = data.returnPos();
         if (preferred == null) {
            Sanctuary sanctuary = Hombrosafio.instance().getSanctuary();
            if (sanctuary != null && sanctuary.near(level, sanctuary.heart().getX(), sanctuary.heart().getY(), sanctuary.heart().getZ())) {
               preferred = sanctuary.arrival();
            }
         }

         if (preferred == null) {
            P.sendOverlayMessage(player, 
               Component.literal("Falta configurar la salida en la montaña: /micosafio admin limbo fijar_salida").withStyle(ChatFormatting.RED)
            );
            move(player, (ServerLevel)player.level(), new BlockPos(8016, 47, -143), 90.0F);
            return false;
         }

         for (int radius = 0; radius <= 8; radius++) {
            for (int x = -radius; x <= radius; x++) {
               for (int z = -radius; z <= radius; z++) {
                  if (Math.max(Math.abs(x), Math.abs(z)) == radius) {
                     for (int dy : new int[]{0, 1, -1, 2, -2}) {
                        BlockPos p = preferred.offset(x, dy, z);
                        level.getChunkAt(p);
                        if (safe(level, p)) {
                           return move(player, level, p, 180.0F);
                        }
                     }
                  }
               }
            }
         }

         P.sendOverlayMessage(player, Component.literal("La llegada a la montaña está obstruida. Avisale a un administrador.").withStyle(ChatFormatting.RED));
         move(player, (ServerLevel)player.level(), new BlockPos(8016, 47, -143), 90.0F);
         return false;
      } else {
         return false;
      }
   }

   public static boolean safe(ServerLevel level, BlockPos p) {
      return level.getWorldBorder().isWithinBounds(p)
         && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
         && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
         && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
         && level.getFluidState(p).isEmpty()
         && level.getFluidState(p.above()).isEmpty()
         && level.getFluidState(p.below()).isEmpty()
         && !level.getBlockState(p.below()).is(Blocks.MAGMA_BLOCK)
         && !level.getBlockState(p).is(Blocks.FIRE)
         && !level.getBlockState(p).is(Blocks.SOUL_FIRE);
   }

   private static boolean move(ServerPlayer p, ServerLevel level, BlockPos pos, float yaw) {
      p.closeContainer();
      p.setCamera(p);
      P.teleportTo(p, level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), yaw, 0.0F, true);
      boolean moved = p.level() == level && p.position().distanceToSqr(Vec3.atBottomCenterOf(pos)) < 4.0;
      if (moved) {
         p.setDeltaMovement(Vec3.ZERO);
         p.fallDistance = (float)(0.0);
         if (!is(level)) {
            inside.remove(p.getUUID());
         }
      }

      return moved;
   }
}
