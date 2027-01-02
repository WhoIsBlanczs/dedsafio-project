package ar.hombrosafio.crystal;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Zombie;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.SpawnProtection;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.crystal.CrystalMobs.CrystalMob;
import ar.hombrosafio.crystal.CrystalMobs.Geode;
import ar.hombrosafio.crystal.CrystalMobs.Golem;
import ar.hombrosafio.crystal.CrystalMobs.Nautilus;
import ar.hombrosafio.crystal.CrystalMobs.Wisp;
import ar.hombrosafio.limbo.leviatan.LeviatanBoss;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

public final class CrystalEvent {
   public static final int WISP_HEALTH = 33;
   public static final int GEODE_HEALTH = 46;
   public static final int NAUTILUS_HEALTH = 54;
   public static final int GOLEM_HEALTH = 58;
   public static final float WISP_HIT = 3.0F;
   public static final float NAUTILUS_HIT = 4.0F;
   public static final float GOLEM_HIT = 5.0F;
   public static final float GEODE_BLAST = 20.0F;
   public static final float GOLEM_BLAST = 15.0F;
   public static final int DURATION = 19200;
   public static final int EVERY = 2400;
   public static final int KILLS = 100;
   public static final int RANGE = 3000;
   public static final int BURST = 50;
   public static final int GUARDS = 10;
   public static final int BAR_RANGE = 64;
   public static EntityType<Wisp> WISP;
   public static EntityType<Geode> GEODE;
   public static EntityType<Golem> GOLEM;
   public static EntityType<Nautilus> NAUTILUS;
   public static final Map<CrystalColor, Item> FRAGMENTS = new EnumMap(CrystalColor.class);
   public static EntityType<CrystalGiant> GIANT;
   private static CrystalColor color;
   private static int left;
   private static int untilCrystal;
   private static int untilNext = -1;
   private static int nextId;
   private static final List<CrystalEvent.Giant> giants = new ArrayList();

   private CrystalEvent() {
   }

   public static CrystalColor color() {
      return color;
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      CrystalSounds.register();

      for (CrystalColor c : CrystalColor.values()) {
         ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(c.fragmentItem()));
         FRAGMENTS.put(c, (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().rarity(Rarity.UNCOMMON))));
      }

      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> FRAGMENTS.values().forEach(out::accept));
      WISP = entity("crystal_wisp", Builder.of(Wisp::new, MobCategory.MONSTER).sized(0.7F, 1.2F).eyeHeight(0.6F).fireImmune());
      GEODE = entity("crystal_geode", Builder.of(Geode::new, MobCategory.MONSTER).sized(0.8F, 1.5F).eyeHeight(1.1F));
      GOLEM = entity("crystal_golem", Builder.of(Golem::new, MobCategory.MONSTER).sized(0.8F, 2.2F).eyeHeight(1.9F));
      NAUTILUS = entity("crystal_nautilus", Builder.of(Nautilus::new, MobCategory.MONSTER).sized(1.1F, 1.0F).updateInterval(2));
      FabricDefaultAttributeRegistry.register(
         NAUTILUS,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 54.0)
            .add(Attributes.ATTACK_DAMAGE, limbo(4.0F))
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.FLYING_SPEED, 0.48)
            .add(Attributes.FOLLOW_RANGE, 36.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
      FabricDefaultAttributeRegistry.register(WISP, Vex.createAttributes().add(Attributes.MAX_HEALTH, 33.0).add(Attributes.ATTACK_DAMAGE, limbo(3.0F)));
      FabricDefaultAttributeRegistry.register(GEODE, Creeper.createAttributes().add(Attributes.MAX_HEALTH, 46.0));
      FabricDefaultAttributeRegistry.register(
         GOLEM,
         Zombie.createAttributes().add(Attributes.MAX_HEALTH, 58.0).add(Attributes.ATTACK_DAMAGE, limbo(5.0F)).add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0)
      );
      GIANT = entity("crystal_giant", Builder.of(CrystalGiant::new, MobCategory.MISC).sized(7.0F, 20.0F).noSummon().fireImmune());
      PayloadTypeRegistry.playS2C().register(CrystalEvent.Sky.TYPE, CrystalEvent.Sky.CODEC);
      PayloadTypeRegistry.playS2C().register(CrystalEvent.Listed.TYPE, CrystalEvent.Listed.CODEC);
      ServerLifecycleEvents.SERVER_STARTED.register(CrystalEvent::clearLeftovers);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         if (color != null) {
            end(server, false);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         color = null;
         giants.clear();
         untilNext = -1;
      });
      ServerTickEvents.END_SERVER_TICK.register(CrystalEvent::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> sync(handler.player));
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof CrystalMob mob) {
            died(entity, mob);
         }
      });
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "cristal"
                              )
                              .requires(ModeratorAccess::admin))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("iniciar")
                                    .executes(cx -> say((CommandSourceStack)cx.getSource(), start(((CommandSourceStack)cx.getSource()).getServer(), null))))
                                 .then(
                                    Commands.argument("color", StringArgumentType.word())
                                       .suggests((cx, b) -> {
                                          for (CrystalColor col : CrystalColor.values()) {
                                             b.suggest(col.id);
                                          }

                                          return b.buildFuture();
                                       })
                                       .executes(
                                          cx -> {
                                             CrystalColor col = CrystalColor.byId(StringArgumentType.getString(cx, "color"));
                                             return col == null
                                                ? say((CommandSourceStack)cx.getSource(), "Colores: rosa, naranja, azul, amarillo o verde.")
                                                : say((CommandSourceStack)cx.getSource(), start(((CommandSourceStack)cx.getSource()).getServer(), col));
                                          }
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("terminar")
                              .executes(
                                 cx -> say(
                                    (CommandSourceStack)cx.getSource(),
                                    color == null ? "No hay un evento de cristales activo." : end(((CommandSourceStack)cx.getSource()).getServer(), true)
                                 )
                              )
                        ))
                     .then(
                        Commands.literal("aqui")
                           .executes(cx -> say((CommandSourceStack)cx.getSource(), here(((CommandSourceStack)cx.getSource()).getPlayerOrException())))
                     ))
                  .then(Commands.literal("estado").executes(cx -> say((CommandSourceStack)cx.getSource(), status())))
            )
         );
   }

   private static double limbo(float health) {
      return LeviatanBoss.rawForLimbo(health);
   }

   public static void geodeBlast(ServerLevel level, Entity source, double x, double y, double z, float power) {
      blast(level, source, x, y, z, power, 20.0F);
   }

   public static void golemBlast(ServerLevel level, Entity golem) {
      level.sendParticles(
         ar.hombrosafio.compat.P.polvo(CrystalColor.byOrdinal(((CrystalMob)golem).color()).rgb, 2.0F),
         golem.getX(),
         golem.getY() + 1.0,
         golem.getZ(),
         40,
         0.6,
         1.0,
         0.6,
         0.0
      );
      blast(level, golem, golem.getX(), golem.getY() + 1.0, golem.getZ(), 3.0F, 15.0F);
   }

   private static void blast(ServerLevel level, Entity source, double x, double y, double z, float power, float health) {
      final float scale = (float)(limbo(health) / (14.0F * power + 1.0F));
      var calculator = new ExplosionDamageCalculator() {
         public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return !(entity instanceof CrystalMob) && !(entity instanceof ItemEntity);
         }

         public float getKnockbackMultiplier(Entity entity) {
            return entity instanceof ItemEntity ? 0.0F : 1.0F;
         }

         public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
            return super.getEntityDamageAmount(explosion, entity, exposure) * scale;
         }
      };
      level.explode(source, Explosion.getDefaultDamageSource(level, source), calculator, new Vec3(x, y, z), power, false, ExplosionInteraction.NONE);
   }

   private static <T extends Entity> EntityType<T> entity(String name, Builder<T> builder) {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
      return (EntityType<T>)Registry.register(BuiltInRegistries.ENTITY_TYPE, key, P.build(builder.clientTrackingRange(10), key));
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), true);
      return 1;
   }

   public static String start(MinecraftServer server, CrystalColor chosen) {
      if (color != null) {
         return "Ya hay un evento de cristales activo (" + color.label + ").";
      }

      color = chosen != null ? chosen : CrystalColor.values()[server.overworld().getRandom().nextInt(CrystalColor.values().length)];
      left = 19200;
      untilCrystal = 0;
      broadcast(
         server, Component.literal("✦ Evento de Cristales: Cristal de Magia " + color.label + " ✦").withStyle(s -> s.withColor(color.rgb).withBold(true))
      );
      broadcast(
         server,
         Component.literal(
               "Durante 16 minutos aparece un cristal gigante cada 2 minutos. Derrotá 100 de sus criaturas para romper cada uno: el evento no termina hasta que caiga el último."
            )
            .withStyle(ChatFormatting.GRAY)
      );

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 1.5F, 0.7F);
      }

      syncAll(server);
      return "Evento de cristales iniciado: " + color.label + ".";
   }

   public static String end(MinecraftServer server, boolean announce) {
      CrystalColor was = color;
      color = null;
      restoreAll(server);
      untilNext = gap(server.overworld().getRandom());
      syncAll(server);
      if (announce && was != null) {
         broadcast(server, Component.literal("El evento del Cristal de Magia " + was.label + " terminó.").withStyle(s -> s.withColor(was.rgb)));
      }

      return "Evento de cristales terminado.";
   }

   private static int gap(RandomSource random) {
      int a = Settings.CRISTAL_INTERVALO_MIN.getInt() * 60 * 20;
      int b = Settings.CRISTAL_INTERVALO_MAX.getInt() * 60 * 20;
      int min = Math.min(a, b);
      int max = Math.max(a, b);
      return min + random.nextInt(max - min + 1);
   }

   public static int fragmentGlow(ItemStack stack) {
      for (Entry<CrystalColor, Item> e : FRAGMENTS.entrySet()) {
         if (stack.is((Item)e.getValue())) {
            return ((CrystalColor)e.getKey()).rgb;
         }
      }

      return -1;
   }

   private static void tick(MinecraftServer server) {
      ServerLevel level = server.overworld();
      if (color == null) {
         if (server.getPlayerList().getPlayerCount() != 0) {
            if (!Feature.EVENTO_CRISTALES.on()) {
               untilNext = -1;
            } else {
               if (untilNext < 0) {
                  untilNext = gap(level.getRandom());
               }

               if (--untilNext <= 0) {
                  start(server, null);
               }
            }
         }
      } else {
         if (left > 0) {
            left--;
            if (--untilCrystal <= 0 && left > 600) {
               untilCrystal = 2400;
               rise(level, null);
            }

            if (left == 0 && !giants.isEmpty()) {
               broadcast(
                  server,
                  Component.literal(
                        "✦ Ya no aparecen más cristales. El evento sigue hasta romper "
                           + (giants.size() == 1 ? "el último que queda." : "los " + giants.size() + " que quedan.")
                     )
                     .withStyle(s -> s.withColor(color.rgb))
               );
            }
         }

         if (left <= 0 && giants.isEmpty()) {
            end(server, true);
         } else {
            if (server.getTickCount() % 20 == 0) {
               for (CrystalEvent.Giant g : List.copyOf(giants)) {
                  body(level, g);
                  bar(level, g);
               }
            }

            if (server.getTickCount() % 40 == 0) {
               for (CrystalEvent.Giant g : List.copyOf(giants)) {
                  guard(level, g);
               }
            }
         }
      }
   }

   private static String status() {
      if (color == null) {
         return "Sin evento de cristales. El próximo, en unos " + Math.max(0, untilNext) / 1200 + " minutos.";
      }

      StringBuilder text = new StringBuilder(
         "Cristal "
            + color.label
            + ": "
            + (
               left > 0
                  ? "aparecen cristales por " + left / 1200 + " min " + left / 20 % 60 + " s más"
                  : "ya no aparecen más, termina al romper los que quedan"
            )
            + ". Cristales:"
      );
      if (giants.isEmpty()) {
         text.append(" ninguno todavía.");
      }

      for (CrystalEvent.Giant g : giants) {
         text.append("\n- ").append(g.x).append(", ").append(g.y).append(", ").append(g.z).append(" · ").append(g.kills).append("/").append(100);
      }

      return text.toString();
   }

   private static String here(ServerPlayer p) {
      if (color == null) {
         return "Primero iniciá un evento con /cristal iniciar.";
      } else if (nearSpawn(p.level(), p.getBlockX(), p.getBlockZ())) {
         return "Muy cerca del spawn protegido: ahí no pueden aparecer criaturas.";
      } else if (p.level() instanceof ServerLevel level && level == p.level().getServer().overworld()) {
         CrystalEvent.Giant g = rise(level, p.blockPosition().relative(p.getDirection(), 14));
         return g == null ? "No se pudo colocar el cristal ahí." : "Cristal colocado en " + g.x + ", " + g.y + ", " + g.z + ".";
      } else {
         return "Solo en el Overworld.";
      }
   }

   public static BlockPos riseAt(ServerLevel level, BlockPos at) {
      CrystalEvent.Giant g = color == null ? null : rise(level, at);
      return g == null ? null : g.center();
   }

   public static int standing() {
      return giants.size();
   }

   public static int guardsOf(BlockPos center) {
      for (CrystalEvent.Giant g : giants) {
         if (g.center().equals(center)) {
            return g.guards.size();
         }
      }

      return -1;
   }

   public static Entity bodyOf(ServerLevel level, BlockPos center) {
      for (CrystalEvent.Giant g : giants) {
         if (g.center().equals(center) && g.body != null) {
            return level.getEntity(g.body);
         }
      }

      return null;
   }

   public static int idOf(BlockPos center) {
      for (CrystalEvent.Giant g : giants) {
         if (g.center().equals(center)) {
            return g.id;
         }
      }

      return -1;
   }

   private static CrystalEvent.Giant rise(ServerLevel level, BlockPos at) {
      RandomSource random = level.getRandom();

      for (int attempt = 0; attempt < (at == null ? 24 : 1); attempt++) {
         int x;
         int z;
         if (at != null) {
            x = at.getX();
            z = at.getZ();
         } else {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = Math.sqrt(random.nextDouble()) * 3000.0;
            x = (int)Math.round(Math.cos(angle) * radius);
            z = (int)Math.round(Math.sin(angle) * radius);
            Holder<Biome> biome = level.getUncachedNoiseBiome(x >> 2, 16, z >> 2);
            if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
               continue;
            }
         }

         if (at != null || !nearSpawn(level, x, z)) {
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos ground = new BlockPos(x, y - 1, z);
            if (level.getFluidState(ground).isEmpty() && level.getFluidState(ground.above()).isEmpty()) {
               CrystalEvent.Giant g = new CrystalEvent.Giant();
               g.id = nextId++;
               g.x = x;
               g.y = y;
               g.z = z;
               g.seed = random.nextInt();
               g.lean = 6 + random.nextInt(10);
               g.yaw = random.nextFloat() * 360.0F;
               giants.add(g);
               body(level, g);
               solidify(level, g);
               syncAll(level.getServer());
               level.playSound(null, g.center(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.AMBIENT, 6.0F, 0.5F);
               level.sendParticles(ar.hombrosafio.compat.P.polvo(color.rgb, 2.5F), x + 0.5, y + 8, z + 0.5, 160, 4.0, 8.0, 4.0, 0.0);
               broadcast(
                  level.getServer(),
                  Component.literal("✦ Un Cristal de Magia " + color.label + " gigante emergió en " + x + ", " + y + ", " + z + ".")
                     .withStyle(s -> s.withColor(color.rgb))
               );
               return g;
            }
         }
      }

      return null;
   }

   private static boolean nearSpawn(ServerLevel level, int x, int z) {
      for (int dx = -28; dx <= 28; dx += 14) {
         for (int dz = -28; dz <= 28; dz += 14) {
            if (SpawnProtection.isSpawnArea(level, new BlockPos(x + dx, 64, z + dz))) {
               return true;
            }
         }
      }

      return false;
   }

   private static void solidify(ServerLevel level, CrystalEvent.Giant g) {
      CrystalGiantShape shape = CrystalGiantShape.of(g.seed);
      Quaternionf rotation = CrystalGiantShape.rotation(g.yaw, g.lean);
      ArrayList<Long> placed = new ArrayList();
      BlockState barrier = Blocks.BARRIER.defaultBlockState();
      int reach = (int)Math.ceil(5.52F + 27.0 * Math.sin(Math.toRadians(g.lean))) + 1;

      for (int dx = -reach; dx <= reach; dx++) {
         for (int dz = -reach; dz <= reach; dz++) {
            for (int dy = -6; dy <= 28; dy++) {
               if (shape.contains(rotation, dx, dy + 0.5F, dz)) {
                  BlockPos pos = new BlockPos(g.x + dx, g.y + dy, g.z + dz);
                  if (!level.isOutsideBuildHeight(pos) && level.getBlockState(pos).isAir()) {
                     level.setBlock(pos, barrier, 2);
                     placed.add(pos.asLong());
                  }
               }
            }
         }
      }

      g.solid = placed.stream().mapToLong(Long::longValue).toArray();
      saveSolid(level.getServer());
   }

   private static void saveSolid(MinecraftServer server) {
      Path file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/cristales-solidos.txt");
      StringBuilder text = new StringBuilder();

      for (CrystalEvent.Giant g : giants) {
         for (long packed : g.solid) {
            text.append(packed).append('\n');
         }
      }

      try {
         Files.createDirectories(file.getParent(), new FileAttribute[0]);
         Files.writeString(file, text, new OpenOption[0]);
      } catch (IOException e) {
         throw new IllegalStateException("No se pudo guardar el cuerpo de los cristales", e);
      }
   }

   private static void clearLeftovers(MinecraftServer server) {
      Path file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/cristales-solidos.txt");
      if (Files.exists(file, new LinkOption[0])) {
         try {
            ServerLevel level = server.overworld();
            int cleared = 0;

            for (String line : Files.readAllLines(file)) {
               if (!line.isBlank()) {
                  BlockPos pos = BlockPos.of(Long.parseLong(line.trim()));
                  if (level.getBlockState(pos).is(Blocks.BARRIER)) {
                     level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                     cleared++;
                  }
               }
            }

            Files.delete(file);
            if (cleared > 0) {
               LoggerFactory.getLogger("hombrosafio").info("Cristales: {} barreras de un cristal anterior quitadas", cleared);
            }
         } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("No se pudo limpiar el cuerpo de los cristales", e);
         }
      }
   }

   private static void body(ServerLevel level, CrystalEvent.Giant g) {
      if (level.hasChunkAt(g.center())) {
         Entity e = g.body == null ? null : level.getEntity(g.body);
         if (e == null || !e.isAlive()) {
            CrystalGiant giant = (CrystalGiant)ar.hombrosafio.compat.P.create(GIANT, level, EntitySpawnReason.EVENT);
            if (giant != null) {
               giant.setup(g.id, color, g.seed, g.lean, g.yaw);
               P.snapTo(giant, g.x + 0.5, g.y, g.z + 0.5, g.yaw, 0.0F);
               if (level.addFreshEntity(giant)) {
                  g.body = giant.getUUID();
               }
            }
         }
      }
   }

   public static boolean standing(int id, CrystalGiant body) {
      for (CrystalEvent.Giant g : giants) {
         if (g.id == id) {
            return color != null && body.getUUID().equals(g.body);
         }
      }

      return false;
   }

   private static void restore(ServerLevel level, CrystalEvent.Giant g) {
      for (long packed : g.solid) {
         BlockPos pos = BlockPos.of(packed);
         if (level.getBlockState(pos).is(Blocks.BARRIER)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
         }
      }

      g.solid = new long[0];
      saveSolid(level.getServer());
      if (g.body != null) {
         Entity e = level.getEntity(g.body);
         if (e != null) {
            e.discard();
         }
      }

      if (g.bar != null) {
         g.bar.removeAllPlayers();
      }

      for (UUID uuid : g.guards) {
         Entity e = level.getEntity(uuid);
         if (e != null) {
            e.discard();
         }
      }

      g.guards.clear();
   }

   private static void restoreAll(MinecraftServer server) {
      ServerLevel level = server.overworld();

      for (CrystalEvent.Giant g : List.copyOf(giants)) {
         restore(level, g);
      }

      giants.clear();
   }

   private static void guard(ServerLevel level, CrystalEvent.Giant g) {
      g.guards.removeIf(uuid -> {
         Entity e = level.getEntity(uuid);
         return e == null || !e.isAlive();
      });
      if (g.guards.size() < 10 && fighterNear(level, g)) {
         RandomSource random = level.getRandom();

         for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = 10 + random.nextInt(13);
            int x = g.x + (int)Math.round(Math.cos(angle) * radius);
            int z = g.z + (int)Math.round(Math.sin(angle) * radius);
            if (level.hasChunkAt(new BlockPos(x, g.y, z))) {
               int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
               if (level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty() && Math.abs(y - g.y) <= 16) {
                  int roll = random.nextInt(100);
                  EntityType<? extends Mob> type = roll < 35 ? GOLEM : (roll < 60 ? WISP : (roll < 80 ? GEODE : NAUTILUS));
                  Mob mob = (Mob)ar.hombrosafio.compat.P.create(type, level, EntitySpawnReason.EVENT);
                  if (mob == null) {
                     return;
                  }

                  P.snapTo(mob, x + 0.5, y + (type != WISP && type != NAUTILUS ? 0 : 3), z + 0.5, random.nextFloat() * 360.0F, 0.0F);
                  if (level.noCollision(mob) || type == WISP) {
                     CrystalMob crystal = (CrystalMob)mob;
                     crystal.setColor(color.ordinal());
                     crystal.setCrystal(g.id);
                     mob.setPersistenceRequired();
                     if (mob instanceof Wisp wisp) {
                        wisp.setBoundOrigin(g.center().above(8));
                     }

                     if (level.addFreshEntity(mob)) {
                        g.guards.add(mob.getUUID());
                        level.sendParticles(ar.hombrosafio.compat.P.polvo(color.rgb, 1.5F), mob.getX(), mob.getY() + 1.0, mob.getZ(), 18, 0.4, 0.8, 0.4, 0.0);
                     }

                     return;
                  }

                  mob.discard();
               }
            }
         }
      }
   }

   private static boolean fighterNear(ServerLevel level, CrystalEvent.Giant g) {
      for (ServerPlayer p : level.players()) {
         if (!p.isSpectator() && p.isAlive() && p.distanceToSqr(g.x + 0.5, g.y, g.z + 0.5) < 4096.0) {
            return true;
         }
      }

      return false;
   }

   public static boolean guarding(CrystalMob mob) {
      for (CrystalEvent.Giant g : giants) {
         if (g.id == mob.crystal()) {
            return color != null;
         }
      }

      return false;
   }

   private static void bar(ServerLevel level, CrystalEvent.Giant g) {
      if (g.bar == null) {
         g.bar = new ServerBossEvent(barName(g), color.bar, BossBarOverlay.PROGRESS);
      }

      g.bar.setName(barName(g));
      g.bar.setProgress(Math.clamp((100 - g.kills) / 100.0F, 0.0F, 1.0F));

      for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
         boolean near = p.level() == level && p.distanceToSqr(g.x + 0.5, p.getY(), g.z + 0.5) < 4096.0;
         if (near && !g.bar.getPlayers().contains(p)) {
            g.bar.addPlayer(p);
         } else if (!near && g.bar.getPlayers().contains(p)) {
            g.bar.removePlayer(p);
         }
      }
   }

   private static Component barName(CrystalEvent.Giant g) {
      return Component.translatable("boss.hombrosafio.cristal." + color.id, new Object[]{100 - g.kills});
   }

   private static void died(LivingEntity entity, CrystalMob mob) {
      if (entity.level() instanceof ServerLevel level) {
         CrystalColor var11 = CrystalColor.byOrdinal(mob.color());
         int a = Settings.CRISTAL_FRAGMENTOS_MIN.getInt();
         int b = Settings.CRISTAL_FRAGMENTOS_MAX.getInt();
         int lo = Math.min(a, b);
         int hi = Math.max(a, b);
         int count = lo + level.getRandom().nextInt(hi - lo + 1);
         if (count > 0) {
            level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY() + 0.5, entity.getZ(), new ItemStack((ItemLike)FRAGMENTS.get(var11), count)));
         }

         for (CrystalEvent.Giant g : List.copyOf(giants)) {
            if (g.id == mob.crystal()) {
               g.guards.remove(entity.getUUID());
               if (++g.kills >= 100) {
                  burst(level, g);
               } else {
                  bar(level, g);
               }

               return;
            }
         }
      }
   }

   private static void burst(ServerLevel level, CrystalEvent.Giant g) {
      CrystalColor c = color;
      giants.remove(g);
      restore(level, g);
      syncAll(level.getServer());
      double cx = g.x + 0.5;
      double cy = g.y + 6;
      double cz = g.z + 0.5;
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 3, 2.0, 4.0, 2.0, 0.0);
      level.sendParticles(ar.hombrosafio.compat.P.polvo(c.rgb, 3.0F), cx, cy, cz, 300, 5.0, 8.0, 5.0, 0.0);
      level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 120, 3.0, 6.0, 3.0, 0.25);
      level.playSound(null, g.center(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.7F);
      level.playSound(null, g.center(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 6.0F, 0.5F);
      RandomSource random = level.getRandom();

      for (int i = 0; i < 50; i++) {
         ItemEntity item = new ItemEntity(level, cx, cy, cz, new ItemStack((ItemLike)FRAGMENTS.get(c)));
         double angle = random.nextDouble() * Math.PI * 2.0;
         double speed = 0.25 + random.nextDouble() * 0.45;
         item.setDeltaMovement(Math.cos(angle) * speed, 0.35 + random.nextDouble() * 0.4, Math.sin(angle) * speed);
         item.setPickUpDelay(20);
         item.setGlowingTag(true);
         level.addFreshEntity(item);
      }

      broadcast(
         level.getServer(),
         Component.literal("✦ El Cristal de Magia " + c.label + " de " + g.x + ", " + g.z + " estalló en fragmentos.").withStyle(s -> s.withColor(c.rgb))
      );
   }

   public static CrystalEvent.Listed listed() {
      return new CrystalEvent.Listed(color == null ? -1 : color.ordinal(), color == null ? List.of() : giants.stream().map(CrystalEvent.Giant::center).toList());
   }

   public static void endSpawningForTest() {
      left = 0;
   }

   public static void tickForTest(MinecraftServer server) {
      tick(server);
   }

   private static void sync(ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, CrystalEvent.Sky.TYPE)) {
         ServerPlayNetworking.send(p, new CrystalEvent.Sky(color == null ? -1 : color.rgb));
      }

      if (ServerPlayNetworking.canSend(p, CrystalEvent.Listed.TYPE)) {
         ServerPlayNetworking.send(p, listed());
      }
   }

   private static void syncAll(MinecraftServer server) {
      server.getPlayerList().getPlayers().forEach(CrystalEvent::sync);
   }

   private static void broadcast(MinecraftServer server, Component text) {
      server.getPlayerList().broadcastSystemMessage(text, false);
   }

   static final class Giant {
      int id;
      int x;
      int y;
      int z;
      int kills;
      int seed;
      float lean;
      float yaw;
      UUID body;
      long[] solid = new long[0];
      ServerBossEvent bar;
      Set<UUID> guards = new HashSet();

      BlockPos center() {
         return new BlockPos(this.x, this.y, this.z);
      }
   }

   public record Listed(int color, List<BlockPos> crystals) implements CustomPacketPayload {
      public static final Type<CrystalEvent.Listed> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "crystal_list"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CrystalEvent.Listed> CODEC = StreamCodec.of((b, v) -> {
         b.writeVarInt(v.color);
         b.writeVarInt(v.crystals.size());

         for (BlockPos p : v.crystals) {
            b.writeBlockPos(p);
         }
      }, b -> {
         int color = b.readVarInt();
         int count = b.readVarInt();
         if (count >= 0 && count <= 64) {
            ArrayList<BlockPos> list = new ArrayList();

            for (int i = 0; i < count; i++) {
               list.add(b.readBlockPos());
            }

            return new CrystalEvent.Listed(color, list);
         } else {
            throw new IllegalArgumentException("Invalid crystal list");
         }
      });

      public Listed {
         crystals = List.copyOf(crystals);
      }

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Sky(int rgb) implements CustomPacketPayload {
      public static final Type<CrystalEvent.Sky> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "crystal_sky"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CrystalEvent.Sky> CODEC = StreamCodec.of(
         (b, v) -> b.writeInt(v.rgb), b -> new CrystalEvent.Sky(b.readInt())
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
