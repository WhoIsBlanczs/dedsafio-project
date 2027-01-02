package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.RespawnData;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.EndAccess;
import ar.hombrosafio.HeartItems;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.GulagBets.Pool;
import ar.hombrosafio.gulag.GulagBuildBattleRound.Stage;
import ar.hombrosafio.gulag.GulagData.Entrant;
import ar.hombrosafio.gulag.GulagData.ReturnState;
import ar.hombrosafio.gulag.GulagDeathmatchRound.Fighter;
import ar.hombrosafio.gulag.GulagDeathmatchRound.KillResult;
import ar.hombrosafio.gulag.GulagPayload.Row;
import ar.hombrosafio.gulag.GulagPillarsArena.Layout;
import ar.hombrosafio.gulag.GulagPillarsRound.Elimination;
import ar.hombrosafio.gulag.GulagRaceRound.Racer;
import ar.hombrosafio.missions.DailyMissions;
import ar.hombrosafio.space.PhoraBlaster;
import ar.hombrosafio.space.Planet;
import ar.hombrosafio.space.SpaceSuit;
import ar.hombrosafio.space.SpaceWorld;
import ar.hombrosafio.space.Spaceflight;
import ar.hombrosafio.space.Spaceship;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Gulag {
   public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, id("gulag"));
   private static final ResourceLocation SCALE = id("gulag_scale");
   private static final ResourceLocation SPEED = id("gulag_speed");
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static MinecraftServer server;
   private static Path file;
   private static GulagData data = new GulagData();
   private static Map<String, Gulag.Arena> arenas = Map.of();
   private static final Set<UUID> hunters = new HashSet();
   private static final Set<UUID> hiders = new HashSet();
   private static final Map<UUID, Long> taunts = new HashMap();
   private static final Map<UUID, Vec3> lastSafe = new HashMap();
   private static final Set<UUID> runners = new LinkedHashSet();
   private static final Set<UUID> tails = new LinkedHashSet();
   private static final Map<UUID, Integer> protectedUntil = new HashMap();
   private static int tailClock;
   private static int floorClock;
   private static int floorCountdown;
   private static final Map<UUID, Vec3> floorStarts = new HashMap();
   private static boolean opening;
   private static GulagFoundryRound foundry;
   private static GulagPotatoRound potato;
   private static GulagRaceRound race;
   private static final Map<UUID, GulagRaceShip> raceShips = new HashMap();
   private static GulagLongRaceRound longRace;
   private static final Map<UUID, Spaceship> longRaceShips = new HashMap();
   private static GulagDeathmatchRound deathmatch;
   private static GulagPillarsRound pillarsRound;
   private static GulagBuildBattleRound buildBattle;
   private static boolean pendingPillarRound;
   private static final ResourceLocation PILLAR_HEALTH = id("gulag_pillar_health");
   private static Gulag.Phase phase = Gulag.Phase.WAITING;
   private static Gulag.Arena arena;
   private static int remaining;
   private static int huntSeconds;
   private static int ticks;
   private static boolean transferring;
   private static final Map<UUID, Integer> transferRetryAfter = new HashMap();
   public static final Map<String, Planet> LONG_RACE_MAPS = new LinkedHashMap(
      Map.of("tierra", Planet.EARTH, "gleba", Planet.GLEBA, "thalassa", Planet.THALASSA)
   );
   private static final int[] RACE_COLORS = new int[]{
      15223370, 4891624, 7000922, 15779386, 11758312, 15764026, 3858640, 15755956, 14737632, 9071178, 4872936, 10545226
   };

   private Gulag() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static GulagData data() {
      return data;
   }

   public static boolean supportsBets() {
      return data.tailTag || data.collapse || data.foundry || data.potato || data.race || data.longRace || data.deathmatch;
   }

   private static void refreshBetRoster() {
      if (data.active && supportsBets()) {
         Pool pool = GulagBets.pool(server);
         if (pool != null && Objects.equals(pool.edition, data.edition) && !pool.closed()) {
            GulagBets.refreshParticipants(server);
         }
      }
   }

   public static boolean inMap(Level world) {
      return DIMENSION.equals(world.dimension()) || (data.longRace || data.deathmatch) && (data.active || opening) && mapKey().equals(world.dimension());
   }

   public static ResourceKey<Level> mapKey() {
      return data.longRace ? SpaceWorld.key(longRacePlanet()) : (data.deathmatch ? SpaceWorld.key(deathmatchPlanet()) : DIMENSION);
   }

   private static ServerLevel mapLevel() {
      return server.getLevel(mapKey());
   }

   public static Planet longRacePlanet() {
      return (Planet)LONG_RACE_MAPS.getOrDefault(data.longRaceMap, Planet.EARTH);
   }

   public static String longRaceMapLabel() {
      return switch (longRacePlanet()) {
         case EARTH -> "sobre la Tierra";
         case GLEBA -> "sobre Gleba";
         case THALASSA -> "sobre Thalassa";
         default -> throw new MatchException(null, null);
      };
   }

   public static String longRaceMap(String name) {
      Planet planet = (Planet)LONG_RACE_MAPS.get(name.toLowerCase(Locale.ROOT));
      if (planet == null) {
         throw new IllegalArgumentException("Mapas: " + String.join(", ", LONG_RACE_MAPS.keySet()) + ".");
      }

      if (data.longRace && !data.active && !opening) {
         if (server.getLevel(SpaceWorld.key(planet)) == null) {
            throw new IllegalArgumentException("El espacio de ese planeta no está cargado.");
         }

         data.longRaceMap = name.toLowerCase(Locale.ROOT);
         GulagLongRaceArena.invalidate();
         save();
         return "Carrera larga en el espacio " + longRaceMapLabel() + ".";
      } else {
         throw new IllegalArgumentException("Elegí el mapa después de /gulag carrera larga nuevo|evento y antes de /gulag abrir.");
      }
   }

   public static Planet deathmatchPlanet() {
      return (Planet)LONG_RACE_MAPS.getOrDefault(data.deathmatchMap, Planet.EARTH);
   }

   public static String deathmatchMapLabel() {
      return switch (deathmatchPlanet()) {
         case EARTH -> "sobre la Tierra";
         case GLEBA -> "sobre Gleba";
         case THALASSA -> "sobre Thalassa";
         default -> throw new MatchException(null, null);
      };
   }

   public static String deathmatchMap(String name) {
      Planet planet = (Planet)LONG_RACE_MAPS.get(name.toLowerCase(Locale.ROOT));
      if (planet == null) {
         throw new IllegalArgumentException("Mapas: " + String.join(", ", LONG_RACE_MAPS.keySet()) + ".");
      }

      if (data.deathmatch && !data.active && !opening) {
         if (server.getLevel(SpaceWorld.key(planet)) == null) {
            throw new IllegalArgumentException("El espacio de ese planeta no está cargado.");
         }

         data.deathmatchMap = name.toLowerCase(Locale.ROOT);
         GulagDeathmatchArena.invalidate();
         save();
         return "Duelo Orbital en el espacio " + deathmatchMapLabel() + ".";
      } else {
         throw new IllegalArgumentException("Elegí el mapa después de /gulag deathmatch nuevo|evento y antes de /gulag abrir.");
      }
   }

   public static boolean temporaryInventory(ServerPlayer p) {
      return data.returns.containsKey(p.getUUID().toString()) || inMap(p.level());
   }

   public static int originalItemCount(ServerPlayer p, Item item) {
      ReturnState r = (ReturnState)data.returns.get(p.getUUID().toString());
      if (r == null) {
         return 0;
      }

      RegistryOps<JsonElement> ops = p.registryAccess().createSerializationContext(JsonOps.INSTANCE);
      int count = 0;

      for (String encoded : r.inventory) {
         ItemStack stack = (ItemStack)ItemStack.OPTIONAL_CODEC.parse(ops, JsonParser.parseString(encoded)).getOrThrow();
         if (stack.is(item)) {
            count += stack.getCount();
         }
      }

      return count;
   }

   public static boolean buildBattleManaged(ServerPlayer p) {
      return data.buildBattle && managed(p);
   }

   public static boolean buildPrivacy(ServerPlayer p) {
      return buildBattleManaged(p)
         && buildBattle != null
         && buildBattle.plots.containsKey(p.getUUID())
         && (buildBattle.stage == Stage.PREPARING || buildBattle.stage == Stage.BUILDING);
   }

   public static boolean buildInteractive(ServerPlayer p) {
      return buildBattleManaged(p)
         && phase == Gulag.Phase.BUILD_BATTLE
         && buildBattle != null
         && buildBattle.stage == Stage.BUILDING
         && buildBattle.plots.containsKey(p.getUUID())
         && authenticated(p)
         && inMap(p.level());
   }

   public static boolean mayPlaceBlock(Player player, Level world, BlockPos pos) {
      if (!inMap(world)) {
         return true;
      } else if (player instanceof ServerPlayer p && buildInteractive(p)) {
         return GulagBuildBattleArena.editable((Integer)buildBattle.plots.get(p.getUUID()), pos)
            && GulagBuildPalette.allowed(p.getMainHandItem())
            && GulagBuildPalette.allowed(p.getOffhandItem());
      } else if (!(player instanceof ServerPlayer p && pillarInteractive(p))) {
         return false;
      } else if (pos.getY() >= 145) {
         P.sendOverlayMessage(p, Component.literal("Límite de construcción: 144."));
         return false;
      } else {
         return GulagPillarsArena.editable(pos);
      }
   }

   public static boolean managed(ServerPlayer p) {
      ReturnState r = (ReturnState)data.returns.get(p.getUUID().toString());
      return data.active && r != null && Objects.equals(r.edition, data.edition);
   }

   public static boolean playing(ServerPlayer p) {
      return managed(p) && inMap(p.level()) && (hunters.contains(p.getUUID()) || hiders.contains(p.getUUID()) || runners.contains(p.getUUID()));
   }

   public static boolean hasTail(ServerPlayer p) {
      return phase == Gulag.Phase.TAILS && tails.contains(p.getUUID());
   }

   public static boolean preventsTravel(ServerPlayer p, ServerLevel target) {
      return !transferring && data.returns.containsKey(p.getUUID().toString()) && !inMap(target);
   }

   public static boolean allowsCommand(ServerPlayer p, String command) {
      if (data.returns.containsKey(p.getUUID().toString()) && !P.permissions(p).hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
         String root = command.stripLeading().replaceFirst("^/", "").split("\\s+", 2)[0];
         return ApuestasGulag.permitido(Set.of("gulag", "login", "register", "msg", "tell", "w"), root);
      } else {
         return true;
      }
   }

   public static void register() {
      GulagBuildPalette.register();
      ResourceKey<EntityType<?>> raceKey = ResourceKey.create(Registries.ENTITY_TYPE, id("gulag_race_ship"));
      GulagRaceShip.TYPE = (EntityType)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         raceKey,
         ar.hombrosafio.compat.P.build(Builder.<GulagRaceShip>of(GulagRaceShip::new, MobCategory.MISC).sized(1.4F, 0.6F).clientTrackingRange(16).updateInterval(1).noSummon(), raceKey)
      );
      PayloadTypeRegistry.playS2C().register(GulagPayload.TYPE, GulagPayload.CODEC);
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(d, r, e) -> GulagCommands.register(d));
      ServerLifecycleEvents.SERVER_STARTED.register(Gulag::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         if (server == s) {
            save();
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         server = null;
         file = null;
         data = new GulagData();
         opening = false;
         transferRetryAfter.clear();
         resetRound();
      });
      ServerTickEvents.END_SERVER_TICK.register(Gulag::tick);
      ServerPlayConnectionEvents.DISCONNECT
         .register(
            (Disconnect)(h, s) -> {
               if (phase == Gulag.Phase.PILLARS) {
                  eliminatePillar(h.player, "se desconectó");
               }

               hiders.remove(h.player.getUUID());
               hunters.remove(h.player.getUUID());
               lastSafe.remove(h.player.getUUID());
               if (phase == Gulag.Phase.FLOORS
                  || phase == Gulag.Phase.FOUNDRY
                  || phase == Gulag.Phase.POTATO
                  || phase == Gulag.Phase.RACE
                  || phase == Gulag.Phase.LONG_RACE
                  || phase == Gulag.Phase.DEATHMATCH) {
                  eliminateFloor(h.player, "se desconectó");
               }

               GulagRaceShip ship = (GulagRaceShip)raceShips.remove(h.player.getUUID());
               if (ship != null) {
                  ship.discard();
               }

               Spaceship longShip = (Spaceship)longRaceShips.remove(h.player.getUUID());
               if (longShip != null) {
                  longShip.discard();
               }

               if (potato != null && potato.holders.remove(h.player.getUUID())) {
                  setPotato(h.player, false);
               }

               if (tails.remove(h.player.getUUID())) {
                  h.player.removeEffect(MobEffects.GLOWING);
                  data.tailHolders.remove(h.player.getUUID().toString());
               }
            }
         );
      AttackEntityCallback.EVENT
         .register(
            (AttackEntityCallback)(p, l, hand, target, hit) -> {
               if (!(!l.isClientSide() && p instanceof ServerPlayer sp) || !inMap(l)) {
                  return InteractionResult.PASS;
               } else {
                  if (phase == Gulag.Phase.PILLARS && pillarInteractive(sp)) {
                     return (InteractionResult)(target instanceof ServerPlayer victim && !pillarInteractive(victim)
                        ? InteractionResult.FAIL
                        : InteractionResult.PASS);
                  }

                  if (target instanceof ServerPlayer victim && hand == InteractionHand.MAIN_HAND) {
                     if (phase == Gulag.Phase.POTATO) {
                        passPotato(sp, victim);
                     } else if (phase == Gulag.Phase.TAILS) {
                        stealTail(sp, victim);
                     } else {
                        capture(sp, victim);
                     }
                  }

                  return InteractionResult.FAIL;
               }
            }
         );
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(e, s, a) -> {
         if (e instanceof ServerPlayer p && managed(p)) {
            if (phase == Gulag.Phase.PILLARS) {
               if (!pillarInteractive(p)) {
                  return false;
               }

               if (s.getEntity() instanceof ServerPlayer attacker) {
                  if (!pillarInteractive(attacker)) {
                     return false;
                  }

                  pillarsRound.hit(p.getUUID(), attacker.getUUID(), System.nanoTime());
               }

               return true;
            } else if (phase == Gulag.Phase.DEATHMATCH) {
               if (!deathmatchInteractive(p) || deathmatch.shielded(p.getUUID())) {
                  return false;
               } else if (!(s.getEntity() instanceof ServerPlayer attacker)) {
                  return false;
               } else if (deathmatchInteractive(attacker) && attacker != p) {
                  deathmatch.dropShield(attacker.getUUID());
                  deathmatch.recordHit(p.getUUID(), attacker.getUUID());
                  return true;
               } else {
                  return false;
               }
            } else {
               if (s.getEntity() instanceof ServerPlayer attacker) {
                  capture(attacker, p);
               }

               return false;
            }
         } else {
            return s.getEntity() instanceof ServerPlayer p && managed(p) ? (pillarInteractive(p) || deathmatchInteractive(p)) && inMap(e.level()) : true;
         }
      });
      ServerLivingEntityEvents.ALLOW_DEATH.register((AllowDeath)(e, s, a) -> {
         if (e instanceof ServerPlayer p && managed(p)) {
            if (phase == Gulag.Phase.PILLARS) {
               eliminatePillar(p, "quedó sin vida");
               p.setHealth(Math.max(1.0F, p.getMaxHealth()));
            } else if (phase == Gulag.Phase.DEATHMATCH) {
               handleDeathmatchKill(p, s);
               p.setHealth(Math.max(1.0F, p.getMaxHealth()));
            }

            return false;
         } else {
            return true;
         }
      });
      PlayerBlockBreakEvents.BEFORE
         .register(
            (Before)(l, p, pos, b, be) -> !inMap(l)
               || p instanceof ServerPlayer sp
                  && (
                     pillarInteractive(sp) && ColiseoGulag.romper(pos)
                        || buildInteractive(sp) && GulagBuildBattleArena.editable((Integer)buildBattle.plots.get(sp.getUUID()), pos)
                  )
         );
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(p, l, h, hit) -> {
               if (!l.isClientSide() && inMap(l)) {
                  if (p instanceof ServerPlayer builder && buildBattleManaged(builder)) {
                     if (buildInteractive(builder) && GulagBuildPalette.allowed(p.getItemInHand(h)) && !p.getItemInHand(h).isEmpty()) {
                        BlockPlaceContext context = new BlockPlaceContext(p, h, p.getItemInHand(h), hit);
                        return (InteractionResult)(mayPlaceBlock(p, l, context.getClickedPos()) ? InteractionResult.PASS : InteractionResult.FAIL);
                     } else {
                        return InteractionResult.FAIL;
                     }
                  } else if (!(p instanceof ServerPlayer sp && pillarInteractive(sp))) {
                     return InteractionResult.FAIL;
                  } else {
                     if (l.getBlockState(hit.getBlockPos()).is(Blocks.ENDER_CHEST)) {
                        return InteractionResult.FAIL;
                     }

                     ItemStack stack = p.getItemInHand(h);
                     BlockPos pos = stack.getItem() instanceof BlockItem
                        ? new BlockPlaceContext(p, h, stack, hit).getClickedPos()
                        : hit.getBlockPos().relative(hit.getDirection());
                     return (InteractionResult)(mayPlaceBlock(p, l, pos) ? InteractionResult.PASS : InteractionResult.FAIL);
                  }
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(p, l, h, e, hit) -> (InteractionResult)(l.isClientSide() || !inMap(l) || p instanceof ServerPlayer sp && pillarInteractive(sp)
               ? InteractionResult.PASS
               : InteractionResult.FAIL)
         );
      UseItemCallback.EVENT
         .register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(p, l, h) -> {
               if (!l.isClientSide() && inMap(l) && p instanceof ServerPlayer sp) {
                  if (buildBattleManaged(sp)) {
                     return (InteractionResult)(buildInteractive(sp) && GulagBuildPalette.allowed(p.getItemInHand(h))
                        ? InteractionResult.PASS
                        : InteractionResult.FAIL);
                  }

                  if (!pillarInteractive(sp) && !deathmatchInteractive(sp)) {
                     if (p.getItemInHand(h).is(Items.FEATHER)) {
                        provoke(sp);
                     }

                     return InteractionResult.FAIL;
                  } else {
                     return InteractionResult.PASS;
                  }
               } else {
                  return InteractionResult.PASS;
               }
            }
         ));
   }

   private static void load(MinecraftServer s) {
      server = s;
      ticks = 0;
      opening = false;
      resetRound();
      file = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/gulag.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            data = (GulagData)JSON.fromJson(Files.readString(file), GulagData.class);
         } else {
            data = new GulagData();
            data.tailTag = true;
         }

         if (data == null || data.entrants == null || data.returns == null || data.pendingRevival == null) {
            throw new IOException("Invalid gulag ledger");
         }

         if (data.excluded == null) {
            data.excluded = new LinkedHashSet();
         }

         if (data.tailRoster == null) {
            data.tailRoster = new LinkedHashSet();
         }

         if (data.pillarsRoster == null) {
            data.pillarsRoster = new LinkedHashSet();
         }

         if (data.pendingRoundEntries == null) {
            data.pendingRoundEntries = new LinkedHashSet();
         }

         if (data.pillarsMap == null) {
            data.pillarsMap = "rotacion";
         }

         if (data.tailHolders == null) {
            data.tailHolders = new LinkedHashSet();
         }

         InputStream input = Gulag.class.getResourceAsStream("/gulag/arenas.json");

         try {
            Type type = (new TypeToken<LinkedHashMap<String, Gulag.Arena>>() {}).getType();
            arenas = (Map<String, Gulag.Arena>)JSON.fromJson(new InputStreamReader((InputStream)Objects.requireNonNull(input), StandardCharsets.UTF_8), type);
         } catch (Throwable var5) {
            if (input != null) {
               try {
                  input.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (input != null) {
            input.close();
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo cargar el gulag; se preservaron sus archivos.", e);
      }

      if (data.active
         && (
            data.buildBattle
               || data.collapse && data.collapseRunning
               || data.foundry && data.foundryRunning
               || data.potato && data.potatoRunning
               || data.race && data.raceRunning
               || data.longRace && data.longRaceRunning
               || data.deathmatch && data.deathmatchRunning
               || data.pillars && data.pillarsRunning
         )
         && data.winners.isEmpty()) {
         data.cancelling = true;
         data.collapseRunning = false;
         data.foundryRunning = false;
         data.potatoRunning = false;
         save();
      }

      if (data.active
         && (data.collapse || data.foundry || data.potato || data.race || data.longRace || data.deathmatch || data.pillars)
         && !data.cancelling
         && data.winners.isEmpty()) {
         opening = true;
      }

      if (data.active && data.tailTag && data.tailRunning && data.winners.isEmpty()) {
         phase = Gulag.Phase.TAILS;
         arena = GulagTailArena.ARENA;
         data.tailRoster.stream().filter(data.entrants::containsKey).map(UUID::fromString).forEach(runners::add);
         data.tailHolders.stream().map(UUID::fromString).filter(runners::contains).forEach(tails::add);
         remaining = (data.tailRemainingTicks + 19) / 20;
      }
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling("gulag.json.tmp");
            byte[] bytes = JSON.toJson(data).getBytes(StandardCharsets.UTF_8);
            FileChannel channel = FileChannel.open(
               temp, new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE}
            );

            try {
               ByteBuffer buffer = ByteBuffer.wrap(bytes);

               while (buffer.hasRemaining()) {
                  channel.write(buffer);
               }

               channel.force(true);
            } catch (Throwable var7) {
               if (channel != null) {
                  try {
                     channel.close();
                  } catch (Throwable var5) {
                     var7.addSuppressed(var5);
                  }
               }

               throw var7;
            }

            if (channel != null) {
               channel.close();
            }

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el gulag", e);
         }
      }
   }

   private static boolean authenticated(ServerPlayer p) {
      return AuthManager.getInstance().isAuthenticated(p);
   }

   private static ReturnState snapshot(ServerPlayer p) {
      ReturnState r = new ReturnState();
      r.edition = data.edition;
      r.dimension = p.level().dimension().location().toString();
      r.mode = p.gameMode.getGameModeForPlayer().getName();
      r.x = p.getX();
      r.y = p.getY();
      r.z = p.getZ();
      r.yaw = p.getYRot();
      r.pitch = p.getXRot();
      r.health = p.getHealth();
      r.absorption = p.getAbsorptionAmount();
      r.food = p.getFoodData().getFoodLevel();
      r.saturation = p.getFoodData().getSaturationLevel();
      AttributeModifier red = p.getAttribute(Attributes.MAX_HEALTH).getModifier(HeartItems.HEALTH_BONUS);
      r.redHeartBonus = red == null ? 0.0 : red.amount();
      r.experienceLevel = p.experienceLevel;
      r.experienceProgress = p.experienceProgress;
      r.totalExperience = p.totalExperience;
      r.selectedSlot = P.getSelectedSlot(p.getInventory());
      RegistryOps<JsonElement> ops = p.registryAccess().createSerializationContext(JsonOps.INSTANCE);

      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         r.inventory.add(((JsonElement)ItemStack.OPTIONAL_CODEC.encodeStart(ops, p.getInventory().getItem(i)).getOrThrow()).toString());
      }

      for (MobEffectInstance effect : p.getActiveEffects()) {
         r.effects.add(((JsonElement)MobEffectInstance.CODEC.encodeStart(ops, effect).getOrThrow()).toString());
      }

      return r;
   }

   private static void enter(ServerPlayer p) {
      String uuid = p.getUUID().toString();
      ReturnState previous = (ReturnState)data.returns.get(uuid);
      if (previous != null && !Objects.equals(previous.edition, data.edition)) {
         restore(p);
      }

      if (!data.returns.containsKey(uuid)) {
         p.closeContainer();
         DailyMissions.observeAll(p);
         ReturnState saved = snapshot(p);
         data.returns.put(uuid, saved);

         try {
            save();
         } catch (RuntimeException e) {
            data.returns.remove(uuid);
            throw e;
         }

         resetTemporary(p);
         p.removeAllEffects();
         p.getInventory().clearContent();
         p.setGameMode(GameType.SPECTATOR);
      }

      Gulag.Arena destination = arena == null ? new Gulag.Arena("lobby", 0.0, 200.0, 0.0, 80, "") : arena;
      teleport(p, mapLevel(), new Vec3(destination.x, destination.y, destination.z));
      if (data.buildBattle && buildBattle != null && buildBattle.stage == Stage.VOTING) {
         showBuildPlot(p);
      }
   }

   private static void teleport(ServerPlayer p, ServerLevel level, Vec3 pos) {
      transferring = true;

      try {
         p.stopRiding();
         p.setCamera(p);
         P.teleportTo(p, level, pos.x, pos.y, pos.z, Set.of(), p.getYRot(), p.getXRot(), true);
         p.setDeltaMovement(Vec3.ZERO);
         p.fallDistance = (float)(0.0);
      } finally {
         transferring = false;
      }
   }

   private static boolean enterSafely(ServerPlayer p) {
      if (ticks < (Integer)transferRetryAfter.getOrDefault(p.getUUID(), 0)) {
         return false;
      }

      try {
         enter(p);
         transferRetryAfter.remove(p.getUUID());
         return true;
      } catch (RuntimeException e) {
         transferRetryAfter.put(p.getUUID(), ticks + 100);
         System.err.println("[Gulag] Traslado pendiente de " + p.getName().getString() + ": " + e.getMessage());
         P.sendOverlayMessage(p, Component.literal("§cNo se pudo guardar tu inventario. Tu traslado al gulag quedó pendiente."));
         return false;
      }
   }

   private static void resetTemporary(ServerPlayer p) {
      for (Holder<Attribute> attr : List.of(Attributes.SCALE, Attributes.MOVEMENT_SPEED)) {
         AttributeInstance value = p.getAttribute(attr);
         if (value != null) {
            value.removeModifier(SCALE);
            value.removeModifier(SPEED);
         }
      }

      AttributeInstance health = p.getAttribute(Attributes.MAX_HEALTH);
      if (health != null) {
         health.removeModifier(PILLAR_HEALTH);
      }

      ReturnState original = (ReturnState)data.returns.get(p.getUUID().toString());
      if (health != null && original != null && original.redHeartBonus != null) {
         health.removeModifier(HeartItems.HEALTH_BONUS);
         if (original.redHeartBonus > 0.0) {
            health.addOrReplacePermanentModifier(new AttributeModifier(HeartItems.HEALTH_BONUS, original.redHeartBonus, Operation.ADD_VALUE));
         }
      }

      p.removeEffect(MobEffects.BLINDNESS);
      p.removeEffect(MobEffects.NIGHT_VISION);
      p.removeEffect(MobEffects.GLOWING);
   }

   private static void restore(ServerPlayer p) {
      String uuid = p.getUUID().toString();
      ReturnState r = (ReturnState)data.returns.get(uuid);
      if (r != null) {
         RegistryOps<JsonElement> ops = p.registryAccess().createSerializationContext(JsonOps.INSTANCE);
         List<ItemStack> items = r.inventory.stream().map(v -> (ItemStack)ItemStack.OPTIONAL_CODEC.parse(ops, JsonParser.parseString(v)).getOrThrow()).toList();
         List<MobEffectInstance> effects = r.effects
            .stream()
            .map(v -> (MobEffectInstance)MobEffectInstance.CODEC.parse(ops, JsonParser.parseString(v)).getOrThrow())
            .toList();
         p.closeContainer();
         resetTemporary(p);
         p.removeAllEffects();
         ServerLevel target = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(r.dimension)));
         if (target == null || EndAccess.blocked(target)) {
            target = server.overworld();
         }

         teleport(p, target, new Vec3(r.x, r.y, r.z));
         p.getInventory().clearContent();

         for (int i = 0; i < Math.min(items.size(), p.getInventory().getContainerSize()); i++) {
            p.getInventory().setItem(i, (ItemStack)items.get(i));
         }

         P.setSelectedSlot(p.getInventory(), r.selectedSlot);
         p.experienceLevel = r.experienceLevel;
         p.experienceProgress = r.experienceProgress;
         p.totalExperience = r.totalExperience;
         effects.forEach(p::addEffect);
         p.setHealth(Math.max(1.0F, Math.min(r.health, p.getMaxHealth())));
         p.setAbsorptionAmount(r.absorption);
         p.getFoodData().setFoodLevel(r.food);
         p.getFoodData().setSaturation(r.saturation);
         boolean dead = Hombrosafio.instance().getPlayerState(p).eliminated;
         p.setGameMode(dead ? GameType.SPECTATOR : GameType.byName(r.mode));
         if (data.pendingRevival.contains(uuid)) {
            RespawnData spawn = P.getRespawnData(server.overworld());
            BlockPos safe = p.adjustSpawnLocation(server.overworld(), spawn.pos());
            teleport(p, server.overworld(), Vec3.atBottomCenterOf(safe));
            Hombrosafio.instance().reviveFromGulag(p);
         }

         server.getPlayerList().save(p);
         data.returns.remove(uuid);
         data.pendingRevival.remove(uuid);
         save();
         p.getInventory().setChanged();
         p.inventoryMenu.broadcastChanges();
         send(p, false);
      }
   }

   public static int enroll(Collection<ServerPlayer> players, boolean add) {
      requireEditableRoster(add);
      int count = 0;

      for (ServerPlayer p : players) {
         String id = p.getUUID().toString();
         if (add) {
            data.excluded.remove(id);
            if (!data.entrants.containsKey(id)) {
               data.entrants.put(id, new Entrant(p.getName().getString()));
               count++;
            }

            queueRoundEntry(id);
         } else {
            data.excluded.add(id);
            data.pendingRoundEntries.remove(id);
            if (data.entrants.remove(id) != null) {
               count++;
            }
         }
      }

      save();
      refreshBetRoster();
      return count;
   }

   public static Set<String> knownNames() {
      TreeSet<String> names = new TreeSet(String.CASE_INSENSITIVE_ORDER);
      names.addAll(Hombrosafio.instance().savedPlayerNames(false).values());
      server.getPlayerList().getPlayers().forEach(p -> names.add(p.getName().getString()));
      return names;
   }

   public static int enrollName(String name, boolean add) {
      requireEditableRoster(add);
      LinkedHashMap<UUID, String> known = new LinkedHashMap(Hombrosafio.instance().savedPlayerNames(false));
      server.getPlayerList().getPlayers().forEach(p -> known.put(p.getUUID(), p.getName().getString()));
      Entry<UUID, String> match = (Entry<UUID, String>)known.entrySet()
         .stream()
         .filter(e -> ((String)e.getValue()).equalsIgnoreCase(name))
         .findFirst()
         .orElseThrow(
            () -> new IllegalArgumentException(
               "No se encontró ese nick entre las cuentas del servidor. Puede estar desconectado, pero debe haber entrado alguna vez."
            )
         );
      String id = ((UUID)match.getKey()).toString();
      boolean changed;
      if (add) {
         data.excluded.remove(id);
         changed = data.entrants.putIfAbsent(id, new Entrant((String)match.getValue())) == null;
         queueRoundEntry(id);
      } else {
         data.excluded.add(id);
         data.pendingRoundEntries.remove(id);
         changed = data.entrants.remove(id) != null;
      }

      save();
      refreshBetRoster();
      return changed ? 1 : 0;
   }

   public static int enrollDead() {
      requireEditableRoster(true);
      int count = 0;

      for (Entry<UUID, String> entry : Hombrosafio.instance().savedPlayerNames(true).entrySet()) {
         String id = ((UUID)entry.getKey()).toString();
         if (!data.excluded.contains(id) && !data.pendingRevival.contains(id) && data.entrants.putIfAbsent(id, new Entrant((String)entry.getValue())) == null) {
            count++;
            queueRoundEntry(id);
         }
      }

      save();
      refreshBetRoster();
      return count;
   }

   public static int enrollOnline() {
      requireEditableRoster(true);
      int count = 0;

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         String id = player.getUUID().toString();
         if (authenticated(player) && !data.excluded.contains(id) && data.entrants.putIfAbsent(id, new Entrant(player.getName().getString())) == null) {
            count++;
            queueRoundEntry(id);
         }
      }

      if (count > 0) {
         save();
         refreshBetRoster();
      }

      return count;
   }

   public static int synchronizeParticipants() {
      return data.publicEvent ? enrollOnline() : enrollDead();
   }

   private static void requireEditableRoster(boolean add) {
      if (!data.winners.isEmpty() || data.cancelling) {
         throw new IllegalArgumentException("La partida está finalizando; prepará otra edición.");
      }

      if (!add && phase != Gulag.Phase.WAITING) {
         throw new IllegalArgumentException("Quitá participantes entre rondas; podés agregar jugadores durante la partida.");
      }
   }

   private static void queueRoundEntry(String id) {
      if (data.active && phase != Gulag.Phase.WAITING) {
         if (!data.pillars) {
            data.pendingRoundEntries.add(id);
         } else {
            ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(id));
            if (p != null && !playing(p)) {
               P.sendOverlayMessage(p, Component.literal(ColiseoGulag.sobre("Inscripto: entrarás en la siguiente ronda de pilares cuando haya lugar.")));
            }
         }
      }
   }

   private static void autoEnrollConnected(ServerPlayer p) {
      String id = p.getUUID().toString();
      if (!data.entrants.containsKey(id) && !data.excluded.contains(id) && !data.pendingRevival.contains(id)) {
         if (data.publicEvent || Hombrosafio.instance().getPlayerState(p).eliminated) {
            data.entrants.put(id, new Entrant(p.getName().getString()));
            queueRoundEntry(id);
            save();
            refreshBetRoster();
         }
      }
   }

   public static int open() {
      if (data.active || opening) {
         throw new IllegalArgumentException("El gulag ya está abierto o se está preparando.");
      }

      if (!data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag nuevo o /gulag evento para preparar otra edición.");
      }

      ServerLevel level = server.getLevel(DIMENSION);
      if (level == null) {
         throw new IllegalArgumentException("La dimensión del gulag no está cargada.");
      }

      if (!data.tailTag
         && !data.collapse
         && !data.foundry
         && !data.potato
         && !data.race
         && !data.longRace
         && !data.deathmatch
         && !data.pillars
         && !data.buildBattle
         && !Files.exists(server.getWorldPath(LevelResource.ROOT).resolve("dimensions/hombrosafio/gulag/imported-map.json"), new LinkOption[0])) {
         throw new IllegalArgumentException("Falta importar el mapa de escondite en la dimensión gulag.");
      }

      if (supportsBets()) {
         synchronizeParticipants();
      }

      if (data.buildBattle) {
         synchronizeParticipants();
      }

      if (data.entrants.size() < 2) {
         throw new IllegalArgumentException("Necesitás al menos dos participantes inscriptos.");
      }

      if (data.buildBattle && !GulagBuildBattleArena.ready(level)) {
         GulagBuildBattleArena.prepare(level);
         opening = true;
         announce("Preparando Build Battle y sus parcelas. Entrarán al terminar.");
         return 1;
      }

      if (data.pillars && !GulagPillarsArena.ready(level)) {
         GulagPillarsArena.prepare(level, Layout.select(data.pillarsMap, 0));
         opening = true;
         announce("Preparando Pilares: " + GulagPillarsArena.layout().label + ". Entrarán cuando termine la construcción.");
         return 1;
      }

      if (data.foundry && !GulagFoundryArena.ready(level)) {
         GulagFoundryArena.prepare(level);
         opening = true;
         announce("Construyendo La fundición por tandas. Los jugadores entrarán cuando esté lista.");
         return 1;
      }

      if (data.potato && !GulagPotatoArena.ready(level)) {
         GulagPotatoArena.prepare(level);
         opening = true;
         announce("Construyendo La Cocina Gigante por tandas. Los jugadores entrarán cuando esté listo.");
         return 1;
      }

      if (data.race && !GulagRaceArena.ready(level)) {
         GulagRaceArena.prepare(level);
         opening = true;
         announce("Construyendo el Circuito orbital por tandas. Los jugadores entrarán cuando esté listo.");
         return 1;
      }

      if (data.longRace && !GulagLongRaceArena.ready(mapLevel())) {
         if (mapLevel() == null) {
            throw new IllegalArgumentException("El espacio de ese planeta no está cargado.");
         }

         GulagLongRaceArena.prepare(mapLevel());
         opening = true;
         announce("Construyendo el Gran Premio Orbital (5,5 km) en el espacio " + longRaceMapLabel() + ". Los jugadores entrarán cuando esté listo.");
         return 1;
      } else if (data.deathmatch && !GulagDeathmatchArena.ready(mapLevel())) {
         if (mapLevel() == null) {
            throw new IllegalArgumentException("El espacio de ese planeta no está cargado.");
         }

         GulagDeathmatchArena.prepare(mapLevel());
         opening = true;
         announce("Construyendo Duelo Orbital (0G) en el espacio " + deathmatchMapLabel() + ". Los jugadores entrarán cuando esté listo.");
         return 1;
      } else if (data.collapse && !GulagFloorArena.ready(level)) {
         GulagFloorArena.prepare(level);
         opening = true;
         announce("Preparando Piso en caída: cinco pisos de 89 × 89. Nadie será trasladado hasta terminar la construcción.");
         return 1;
      } else if (data.tailTag && !GulagTailArena.ready(level)) {
         GulagTailArena.prepare(level);
         opening = true;
         announce("Preparando la arena de atrapa la cola. Se abrirá automáticamente al terminar.");
         return 1;
      } else {
         openReady();
         return 1;
      }
   }

   private static void openReady() {
      if (supportsBets()) {
         Pool pool = GulagBets.pool(server);
         if (data.active
            && (data.collapse || data.foundry || data.potato || data.race || data.longRace || data.deathmatch)
            && pool != null
            && Objects.equals(pool.edition, data.edition)
            && !pool.open()) {
            data.cancelling = true;
            save();
            cancel();
            return;
         }

         GulagBets.open(server);
      }

      arena = data.buildBattle
         ? GulagBuildBattleArena.ARENA
         : (
            data.pillars
               ? ColiseoGulag.arena(GulagPillarsArena.ARENA)
               : (
                  data.foundry
                     ? GulagFoundryArena.ARENA
                     : (
                        data.potato
                           ? GulagPotatoArena.ARENA
                           : (
                              data.race
                                 ? GulagRaceArena.ARENA
                                 : (
                                    data.longRace
                                       ? GulagLongRaceArena.ARENA
                                       : (
                                          data.deathmatch
                                             ? GulagDeathmatchArena.ARENA
                                             : (data.collapse ? GulagFloorArena.ARENA : (data.tailTag ? GulagTailArena.ARENA : null))
                                       )
                                 )
                           )
                     )
               )
         );
      data.active = true;
      save();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (authenticated(p) && p.isAlive()) {
            enterSafely(p);
         }
      }

      announce(
         (data.publicEvent ? "El evento está abierto." : "El gulag está abierto.")
            + " Los inscriptos jugarán al iniciar; el resto puede observar"
            + (supportsBets() ? " y apostar con /gulag apostar <nick> <azules>." : ".")
      );
      sync();
   }

   public static void newEdition() {
      newEdition(false);
   }

   public static void newEdition(boolean publicEvent) {
      if (!data.active && !opening) {
         if (supportsBets()) {
            GulagBets.settle(server, Set.of(), true);
         }

         GulagData next = new GulagData();
         next.tailTag = true;
         next.publicEvent = publicEvent;
         next.returns.putAll(data.returns);
         next.pendingRevival.addAll(data.pendingRevival);
         data = next;
         resetRound();
         synchronizeParticipants();
         save();
      } else {
         throw new IllegalArgumentException("Terminá el evento primero.");
      }
   }

   public static void newFloors(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.collapse = true;
      GulagFloorArena.invalidate();
      save();
   }

   public static void newFoundry(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.foundry = true;
      GulagFoundryArena.invalidate();
      save();
   }

   public static void newBuildBattle(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.buildBattle = true;
      GulagBuildBattleArena.invalidate();
      save();
   }

   public static String buildVoteTime(int seconds) {
      if (data.buildBattle && !data.buildBattleRunning && seconds >= 5 && seconds <= 60) {
         data.buildBattleVoteSeconds = seconds;
         save();
         return "Votación: " + seconds + " segundos por construcción.";
      } else {
         throw new IllegalArgumentException("Configurá entre 5 y 60 segundos por parcela antes de iniciar.");
      }
   }

   private static String buildTheme(String theme) {
      String value = theme.strip();
      if (!value.isEmpty() && value.length() <= 48 && value.indexOf(167) < 0 && !value.chars().anyMatch(Character::isISOControl)) {
         return value;
      } else {
         throw new IllegalArgumentException("Tema: entre 1 y 48 caracteres, sin códigos de formato.");
      }
   }

   public static void startBuildBattle(int rounds, int winners, int seconds, String theme) {
      if (!data.buildBattle || !data.active || phase != Gulag.Phase.WAITING || data.buildBattleRound != 0 || opening) {
         throw new IllegalArgumentException("Usá /gulag buildbattle nuevo|evento y /gulag abrir antes de iniciar.");
      }

      if (rounds >= 1 && rounds <= 20 && winners >= 1 && winners <= 63 && seconds >= 60 && seconds <= 1800) {
         buildTheme(theme);
         data.buildBattleRounds = rounds;
         data.buildBattleWinners = winners;
         data.buildBattleSeconds = seconds;
         beginBuildBattle(theme);
      } else {
         throw new IllegalArgumentException("Rondas: 1–20; ganadores: 1–63; construcción: 1–30 minutos.");
      }
   }

   public static void beginBuildBattle(String theme) {
      if (data.buildBattle
         && data.active
         && !opening
         && data.winners.isEmpty()
         && data.buildBattleRound < data.buildBattleRounds
         && (phase == Gulag.Phase.WAITING || phase == Gulag.Phase.BUILD_BATTLE && buildBattle != null && buildBattle.stage == Stage.INTERMISSION)) {
         String chosen = buildTheme(theme);
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 64 || data.buildBattleWinners >= players.size()) {
            throw new IllegalArgumentException("Entre 2 y 64 constructores conectados; menos ganadores que participantes.");
         }

         if (players.stream().anyMatch(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())) {
            throw new IllegalArgumentException("Esperá a que todos carguen el mapa antes de comenzar.");
         }

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (managed(p)) {
               p.closeContainer();
               p.getInventory().clearContent();
               resetTemporary(p);
               p.setGameMode(GameType.SPECTATOR);
            }
         }

         if (data.buildBattleRound > 0) {
            GulagBuildBattleArena.invalidate();
            GulagBuildBattleArena.prepare(server.getLevel(DIMENSION));
         }

         buildBattle = new GulagBuildBattleRound(
            chosen, ++data.buildBattleRound, data.buildBattleSeconds, data.buildBattleVoteSeconds, players.stream().map(Entity::getUUID).toList()
         );
         runners.clear();
         runners.addAll(buildBattle.plots.keySet());
         phase = Gulag.Phase.BUILD_BATTLE;
         arena = GulagBuildBattleArena.ARENA;
         data.rounds++;
         data.buildBattleRunning = true;
         data.buildBattleTheme = chosen;

         for (ServerPlayer p : players) {
            Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
            e.name = p.getName().getString();
            e.playedRounds++;
         }

         remaining = 0;
         save();
         sync();
         announce(
            "Ronda "
               + data.buildBattleRound
               + "/"
               + data.buildBattleRounds
               + " · Tema: "
               + chosen
               + ". El tiempo comenzará al terminar de preparar las parcelas."
         );
      } else {
         throw new IllegalArgumentException("Esperá a terminar las votaciones de la ronda actual.");
      }
   }

   private static void prepareBuilder(ServerPlayer p) {
      p.closeContainer();
      p.getInventory().clearContent();
      resetTemporary(p);
      p.removeAllEffects();
      p.setGameMode(GameType.CREATIVE);
      p.getAbilities().flying = true;
      p.onUpdateAbilities();
      p.setHealth(p.getMaxHealth());
      p.getFoodData().setFoodLevel(20);
      List<Item> kit = List.of(
         Items.WHITE_CONCRETE,
         Items.RED_CONCRETE,
         Items.BLUE_CONCRETE,
         Items.OAK_PLANKS,
         Items.STONE_BRICKS,
         Items.GLASS,
         Items.WHITE_WOOL,
         Items.OAK_LEAVES,
         Items.SEA_LANTERN
      );

      for (int i = 0; i < kit.size(); i++) {
         p.getInventory().setItem(i, new ItemStack((ItemLike)kit.get(i), 64));
      }

      teleport(p, server.getLevel(DIMENSION), GulagBuildBattleArena.spawn((Integer)buildBattle.plots.get(p.getUUID())));
      p.sendSystemMessage(
         Component.literal(
            "§eTema: "
               + buildBattle.theme
               + " · "
               + data.buildBattleSeconds / 60
               + " min. §fElegí materiales en la pestaña creativa Build Battle. Solo podés construir en tu parcela."
         )
      );
   }

   private static boolean joinBuildBattle(ServerPlayer p) {
      if (buildBattle != null && buildBattle.admit(p.getUUID())) {
         runners.add(p.getUUID());
         Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
         e.playedRounds++;
         data.pendingRoundEntries.remove(p.getUUID().toString());
         if (buildBattle.stage == Stage.BUILDING) {
            prepareBuilder(p);
         }

         save();
         sync();
         p.sendSystemMessage(Component.literal("§eTe incorporaste a Build Battle con el tiempo restante de esta ronda."));
         return true;
      } else {
         return false;
      }
   }

   private static void tickBuilder(ServerPlayer p) {
      if (!p.hasEffect(MobEffects.NIGHT_VISION)) {
         p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
      }

      if (buildInteractive(p)) {
         if (p.gameMode.getGameModeForPlayer() != GameType.CREATIVE) {
            p.setGameMode(GameType.CREATIVE);
         }

         int plot = (Integer)buildBattle.plots.get(p.getUUID());
         if (!GulagBuildBattleArena.buildingBounds(plot, p.position())) {
            teleport(p, server.getLevel(DIMENSION), GulagBuildBattleArena.spawn(plot));
         }

         if (ticks % 20 == 0) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
               if (!GulagBuildPalette.allowed(p.getInventory().getItem(i))) {
                  p.getInventory().setItem(i, ItemStack.EMPTY);
               }
            }

            p.getFoodData().setFoodLevel(20);
            p.clearFire();
         }
      } else {
         if (!p.isSpectator()) {
            p.closeContainer();
            p.getInventory().clearContent();
            p.setGameMode(GameType.SPECTATOR);
         }

         if (buildBattle != null && buildBattle.plots.containsKey(p.getUUID()) && buildBattle.stage == Stage.VOTING) {
            if (!GulagBuildBattleArena.viewingBounds(buildBattle.plot(), p.position())) {
               teleport(p, server.getLevel(DIMENSION), GulagBuildBattleArena.view(buildBattle.plot()));
            }
         } else if (buildPrivacy(p) && !GulagBuildBattleArena.waitingBounds(p.position())) {
            teleport(p, server.getLevel(DIMENSION), new Vec3(GulagBuildBattleArena.ARENA.x(), GulagBuildBattleArena.ARENA.y(), GulagBuildBattleArena.ARENA.z()));
         }
      }
   }

   public static String voteBuildBattle(ServerPlayer p, int rating, int round, int plot) {
      if (authenticated(p)
         && buildBattleManaged(p)
         && inMap(p.level())
         && phase == Gulag.Phase.BUILD_BATTLE
         && buildBattle != null
         && buildBattle.vote(p.getUUID(), rating, round, plot, System.nanoTime())) {
         return "Puntuación guardada: " + rating + "/5. Podés cambiarla hasta terminar esta parcela.";
      } else {
         throw new IllegalArgumentException("Votá del 1 al 5 la construcción actual; no podés votar la tuya ni una parcela que ya terminó.");
      }
   }

   public static String voteBuildBattle(ServerPlayer p, int rating) {
      return voteBuildBattle(p, rating, buildBattle == null ? -1 : buildBattle.number, buildBattle == null ? -1 : buildBattle.reviewIndex());
   }

   private static void showBuildPlot() {
      remaining = buildBattle.voteSeconds;
      GulagBuildBattleArena.reveal(server.getLevel(DIMENSION), buildBattle.plot());

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (authenticated(p) && managed(p)) {
            showBuildPlot(p);
         }
      }

      sync();
   }

   private static void showBuildPlot(ServerPlayer p) {
      p.closeContainer();
      p.getInventory().clearContent();
      p.setGameMode(GameType.SPECTATOR);
      p.setYRot(0.0F);
      p.setXRot(25.0F);
      teleport(p, server.getLevel(DIMENSION), GulagBuildBattleArena.view(buildBattle.plot()));
      MutableComponent text = Component.literal(
         "§eConstrucción " + (buildBattle.reviewIndex() + 1) + "/" + buildBattle.total() + " · Tema: " + buildBattle.theme + "\n§fTu puntuación: "
      );
      if (p.getUUID().equals(buildBattle.author())) {
         text.append(Component.literal("§7Esta es tu construcción; no podés votarte."));
      } else {
         for (int rating = 1; rating <= 5; rating++) {
            int score = rating;
            text.append(
               Component.literal(" [" + rating + "★] ")
                  .withStyle(
                     style -> style.withColor(score < 3 ? ChatFormatting.RED : (score == 3 ? ChatFormatting.YELLOW : ChatFormatting.GREEN))
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/gulag buildbattle votar " + score + " " + buildBattle.number + " " + buildBattle.reviewIndex()))
                  )
            );
         }
      }

      p.sendSystemMessage(text);
   }

   private static void tickBuildBattle(long now) {
      if (buildBattle != null) {
         if (buildBattle.stage == Stage.PREPARING) {
            if (GulagBuildBattleArena.ready(server.getLevel(DIMENSION))) {
               buildBattle.start(now);

               for (UUID id : buildBattle.plots.keySet()) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p != null && authenticated(p)) {
                     prepareBuilder(p);
                  }
               }

               announce("¡A construir! Tema: " + buildBattle.theme + " · " + data.buildBattleSeconds / 60 + " minutos.");
               sync();
            }
         } else if (buildBattle.stage == Stage.BUILDING && now >= buildBattle.deadline) {
            buildBattle.review(now, new Random());
            showBuildPlot();
         } else if (buildBattle.stage == Stage.VOTING && now >= buildBattle.deadline) {
            Entrant entry = (Entrant)data.entrants.get(buildBattle.author().toString());
            int score = buildBattle.points();
            entry.points = (int)Math.min(1000000000L, (long)entry.points + score);
            announce("La construcción " + (buildBattle.reviewIndex() + 1) + " sumó " + score + " puntos con " + buildBattle.voteCount() + " votos.");
            if (buildBattle.next(now)) {
               showBuildPlot();
            } else {
               save();
               if (data.buildBattleRound >= data.buildBattleRounds) {
                  finish(data.buildBattleWinners);
                  return;
               }

               remaining = 0;
               announce("Ronda terminada. Puntos acumulados. El admin elige el próximo tema con /gulag buildbattle ronda <tema>.");
               sync();
            }

            save();
         }

         if (ticks % 20 == 0) {
            remaining = buildBattle.seconds(now);
            sync();
         }
      }
   }

   private static String buildLabel() {
      String var10000;
      if (buildBattle == null) {
         var10000 = "Esperando tema";
      } else {
         switch (buildBattle.stage) {
            case PREPARING:
               var10000 = "Preparando";
               break;
            case BUILDING:
               var10000 = "Construcción";
               break;
            case VOTING:
               var10000 = "Votación " + (buildBattle.reviewIndex() + 1) + "/" + buildBattle.total();
               break;
            case INTERMISSION:
               var10000 = "Esperando tema";
               break;
            default:
               throw new MatchException(null, null);
         }
      }

      return "Build Battle · " + var10000;
   }

   public static Set<String> arenaNames() {
      return arenas.keySet();
   }

   public static void startRound(String arenaName, int hunterCount, int hide, int hunt) {
      if (data.buildBattle) {
         throw new IllegalArgumentException("Usá /gulag buildbattle iniciar o /gulag buildbattle ronda <tema>.");
      }

      if (data.active && phase == Gulag.Phase.WAITING) {
         if (data.pillars) {
            throw new IllegalArgumentException("Usá /gulag pilares iniciar <rondas> <ganadores> [segundos].");
         }

         if (data.foundry) {
            throw new IllegalArgumentException("Usá /gulag fundicion iniciar <ganadores> [segundos].");
         }

         if (data.potato) {
            throw new IllegalArgumentException("Usá /gulag papa iniciar <ganadores> [segundos].");
         }

         if (data.deathmatch) {
            throw new IllegalArgumentException("Usá /gulag deathmatch iniciar <ganadores> [segundos] [objetivo].");
         }

         if (data.collapse) {
            throw new IllegalArgumentException("Esta edición es Piso en caída: /gulag pisos iniciar <segundos> <ganadores>.");
         }

         if (data.tailTag) {
            throw new IllegalArgumentException("Esta edición es atrapa la cola: /gulag iniciar <colas> <segundos> <ganadores>.");
         }

         Gulag.Arena selected = (Gulag.Arena)arenas.get(arenaName);
         if (selected == null) {
            throw new IllegalArgumentException("Arena desconocida.");
         }

         ServerLevel level = server.getLevel(DIMENSION);
         ArrayList<ServerPlayer> players = new ArrayList();

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (data.entrants.containsKey(p.getUUID().toString()) && authenticated(p) && p.isAlive()) {
               players.add(p);
            }
         }

         if (hunterCount < 1 || hunterCount >= players.size()) {
            throw new IllegalArgumentException("Necesitás al menos un cazador y un escondido conectados de la lista.");
         }

         if (hide >= 5 && hide <= 300 && hunt >= 10 && hunt <= 3600) {
            for (ServerPlayer p : players) {
               if (!enterSafely(p)) {
                  throw new IllegalArgumentException("No se pudo guardar el inventario de " + p.getName().getString() + ". La ronda no inició.");
               }
            }

            arena = selected;
            Vec3 arrival = safeArrival(selected);
            resetRound();
            arena = selected;
            Collections.shuffle(players);
            players.sort(Comparator.comparingInt(px -> ((Entrant)data.entrants.get(px.getUUID().toString())).hunterRounds));

            for (int i = 0; i < players.size(); i++) {
               ServerPlayer p = (ServerPlayer)players.get(i);
               enter(p);
               p.closeContainer();
               p.getInventory().clearContent();
               resetTemporary(p);
               p.removeAllEffects();
               Entrant entry = (Entrant)data.entrants.get(p.getUUID().toString());
               entry.name = p.getName().getString();
               entry.playedRounds++;
               p.setGameMode(GameType.ADVENTURE);
               p.setHealth(p.getMaxHealth());
               p.getFoodData().setFoodLevel(20);
               p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, (hide + hunt + 10) * 20, 0, false, false));
               teleport(p, level, arrival);
               lastSafe.put(p.getUUID(), arrival);
               if (i < hunterCount) {
                  hunters.add(p.getUUID());
                  entry.hunterRounds++;
                  p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, hide * 20, 0, false, false));
                  give(p, Items.STICK, "Palo del cazador");
               } else {
                  hiders.add(p.getUUID());
                  give(p, Items.FEATHER, "Provocar · +30 puntos / 15 s");
                  p.getAttribute(Attributes.SCALE).addTransientModifier(new AttributeModifier(SCALE, -0.75, Operation.ADD_MULTIPLIED_TOTAL));
                  p.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(new AttributeModifier(SPEED, -0.4, Operation.ADD_MULTIPLIED_TOTAL));
               }
            }

            data.rounds++;
            phase = Gulag.Phase.HIDING;
            remaining = hide;
            huntSeconds = hunt;
            save();
            announce("Ronda " + data.rounds + " · " + arenaName + ". Tenés " + hide + " segundos para esconderte; después empieza la cacería.");
            sync();
         } else {
            throw new IllegalArgumentException("Ocultarse: 5–300 s; cacería: 10–3600 s.");
         }
      } else {
         throw new IllegalArgumentException("Abrí el gulag y esperá a que termine la ronda anterior.");
      }
   }

   private static Vec3 safeArrival(Gulag.Arena a) {
      ServerLevel world = server.getLevel(DIMENSION);
      int cx = (int)Math.floor(a.x);
      int cz = (int)Math.floor(a.z);
      int cy = (int)Math.floor(a.y);

      for (int radius = 0; radius <= 12; radius++) {
         for (int dy = -6; dy <= 6; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                     BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                     if (P.isSolidRender(world.getBlockState(pos.below())) && world.getBlockState(pos).isAir() && world.getBlockState(pos.above()).isAir()) {
                        return Vec3.atBottomCenterOf(pos);
                     }
                  }
               }
            }
         }
      }

      throw new IllegalArgumentException("No hay un punto seguro cerca del centro de esa arena.");
   }

   public static void startTails(int count, int seconds, int winners) {
      if (data.tailTag && data.active && phase == Gulag.Phase.WAITING && data.winners.isEmpty()) {
         if (data.publicEvent) {
            enrollOnline();
         }

         ArrayList<ServerPlayer> players = (ArrayList<ServerPlayer>)server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .collect(Collectors.toCollection(ArrayList::new));
         if (count >= 1 && count < players.size()) {
            if (seconds >= 10 && seconds <= 7200 && winners >= 1 && winners <= players.size()) {
               ServerLevel level = server.getLevel(DIMENSION);
               List<Vec3> spawns = GulagTailArena.spawns(level);
               LinkedHashMap<String, String> candidates = new LinkedHashMap();
               data.entrants.forEach((id, e) -> candidates.put(id, e.name));

               for (ServerPlayer p : players) {
                  if (!enterSafely(p)) {
                     throw new IllegalArgumentException("No se pudo guardar el inventario de " + p.getName().getString() + ". La ronda no inició.");
                  }
               }

               GulagBets.updateRoster(server, candidates, true);
               resetRound();
               arena = GulagTailArena.ARENA;
               data.tailCount = count;
               data.tailWinners = winners;
               data.tailRemainingTicks = seconds * 20;
               data.tailRunning = true;
               data.tailRoster.clear();
               data.tailHolders.clear();
               data.tailRoster.addAll(data.entrants.keySet());
               data.tailRoster.stream().map(UUID::fromString).forEach(runners::add);
               Collections.shuffle(players);
               Collections.shuffle(spawns);
               phase = Gulag.Phase.TAILS;
               remaining = seconds;
               data.rounds++;

               for (int i = 0; i < players.size(); i++) {
                  ServerPlayer p = (ServerPlayer)players.get(i);
                  Entrant entry = (Entrant)data.entrants.get(p.getUUID().toString());
                  entry.name = p.getName().getString();
                  entry.playedRounds++;
                  enter(p);
                  prepareRunner(p, (Vec3)spawns.get(i % spawns.size()));
                  if (i < count) {
                     setTail(p, true);
                  }
               }

               save();
               sync();
               announce(
                  "¡Atrapa la cola! "
                     + count
                     + (count == 1 ? " cola" : " colas")
                     + " · "
                     + seconds
                     + " s · "
                     + winners
                     + (winners == 1 ? " ganador." : " ganadores.")
                     + " Sumá puntos conservando la cola y robala a quien brilla."
               );
            } else {
               throw new IllegalArgumentException("Duración: 10–7200 segundos; ganadores: 1–" + players.size() + ".");
            }
         } else {
            throw new IllegalArgumentException(
               "Las colas deben ser entre 1 y " + (players.size() - 1) + "; necesitás al menos dos participantes conectados y autenticados."
            );
         }
      } else {
         throw new IllegalArgumentException("Prepará y abrí el nuevo gulag antes de iniciar atrapa la cola.");
      }
   }

   public static void startFoundry(int winners, int seconds) {
      if (!data.foundry || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag fundicion nuevo o evento, y después /gulag abrir.");
      }

      if (!opening && GulagFoundryArena.ready(server.getLevel(DIMENSION))) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 216 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException("Entre 2 y 216 jugadores; menos ganadores que participantes.");
         }

         if (seconds >= 10 && seconds <= 60) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que carguen el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagFoundryArena.ARENA;
            phase = Gulag.Phase.FOUNDRY;
            foundry = new GulagFoundryRound(seconds, new Random());
            data.foundryRunning = true;
            data.foundryWinners = winners;
            data.rounds++;
            remaining = 5;
            List<Vec3> spawns = GulagFoundryArena.spawns();
            Collections.shuffle(spawns);

            for (int i = 0; i < players.size(); i++) {
               ServerPlayer p = (ServerPlayer)players.get(i);
               prepareRunner(p, (Vec3)spawns.get(i));
               runners.add(p.getUUID());
               floorStarts.put(p.getUUID(), p.position());
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
            }

            GulagFoundryArena.paint(foundry.safe, foundry.size(), false, false);
            save();
            sync();
            announce(
               "¡La fundición! Buscá las plataformas verdes. El suelo naranja caerá; las rampas también. Sin golpes ni daño al inventario original. Últimos "
                  + winners
                  + " en pie ganan."
            );
         } else {
            throw new IllegalArgumentException("Cada oleada: entre 10 y 60 segundos para moverse.");
         }
      } else {
         throw new IllegalArgumentException("La arena todavía se está preparando.");
      }
   }

   private static String raceLabel() {
      if (race == null) {
         return "Carrera de naves · Preparados";
      }

      if (race.countdown > 0) {
         return "Carrera de naves · Largada";
      }

      int lap = 0;

      for (Racer r : race.racers.values()) {
         lap = Math.max(lap, race.lap(r));
      }

      return "Carrera de naves · Vuelta " + lap + "/" + race.laps;
   }

   public static void newRace(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.race = true;
      GulagRaceArena.invalidate();
      save();
   }

   public static void startRace(int winners, int laps) {
      if (!data.race || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag carrera nuevo o evento, y después /gulag abrir.");
      }

      if (!opening && GulagRaceArena.ready(server.getLevel(DIMENSION))) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 60 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException("Entre 2 y 60 pilotos; menos ganadores que participantes.");
         }

         if (laps >= 1 && laps <= 10) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que carguen el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagRaceArena.ARENA;
            phase = Gulag.Phase.RACE;
            race = new GulagRaceRound(laps);
            data.raceRunning = true;
            data.raceWinners = winners;
            data.raceLaps = laps;
            data.rounds++;
            remaining = race.secondsLeft();
            ArrayList<ServerPlayer> order = new ArrayList(players);
            Collections.shuffle(order);

            for (int i = 0; i < order.size(); i++) {
               ServerPlayer p = (ServerPlayer)order.get(i);
               Vec3 slot = GulagRaceArena.slot(i);
               prepareRunner(p, slot);
               runners.add(p.getUUID());
               floorStarts.put(p.getUUID(), slot);
               p.setYRot(GulagRaceArena.yawAt(0));
               p.setXRot(0.0F);
               race.racers.put(p.getUUID(), new Racer());
               mountRacer(p, slot, RACE_COLORS[i % RACE_COLORS.length]);
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
            }

            save();
            sync();
            announce(
               "¡Carrera de naves! "
                  + laps
                  + (laps == 1 ? " vuelta" : " vueltas")
                  + " por el Circuito orbital: pasá por los aros en orden (el próximo brilla), los aros verdes te dan turbo. W acelera, S frena, A/D de costado, mirá hacia donde querés ir. Los primeros "
                  + winners
                  + " en llegar ganan."
            );
         } else {
            throw new IllegalArgumentException("Entre 1 y 10 vueltas.");
         }
      } else {
         throw new IllegalArgumentException("El circuito todavía se está preparando.");
      }
   }

   private static void mountRacer(ServerPlayer p, Vec3 at, int color) {
      GulagRaceShip old = (GulagRaceShip)raceShips.remove(p.getUUID());
      if (old != null) {
         old.discard();
      }

      ServerLevel level = server.getLevel(DIMENSION);
      level.getChunk(BlockPos.containing(at));
      GulagRaceShip ship = new GulagRaceShip(level, at, color);
      ship.setYRot(p.getYRot());
      ship.locked(race == null || race.countdown > 0);
      level.addFreshEntity(ship);
      raceShips.put(p.getUUID(), ship);
      P.startRiding(p, ship, true, false);
   }

   private static void respawnRacer(ServerPlayer p, Racer r) {
      int last = Math.floorMod(r.passed - 1, 16);
      Vec3 at = r.passed == 0 ? (Vec3)floorStarts.getOrDefault(p.getUUID(), GulagRaceArena.slot(0)) : GulagRaceArena.gate(last);
      GulagRaceShip ship = (GulagRaceShip)raceShips.get(p.getUUID());
      int color = ship == null ? 14737632 : ship.color();
      teleport(p, server.getLevel(DIMENSION), at);
      p.setYRot(GulagRaceArena.yawAt(r.passed == 0 ? 0 : last));
      mountRacer(p, at, color);
      r.last = at;
      P.sendOverlayMessage(p, Component.literal("§eTe saliste del circuito: volvés al último aro."));
   }

   private static void tickRace() {
      if (race != null) {
         ServerLevel level = server.getLevel(DIMENSION);

         for (UUID id : List.copyOf(runners)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !authenticated(p)) {
               runners.remove(id);
               floorStarts.remove(id);
               GulagRaceShip s = (GulagRaceShip)raceShips.remove(id);
               if (s != null) {
                  s.discard();
               }
            } else if (p.isSpectator()) {
               eliminateFloor(p, "saliste de la carrera");
               GulagRaceShip s = (GulagRaceShip)raceShips.remove(id);
               if (s != null) {
                  s.discard();
               }
            } else {
               Racer r = (Racer)race.racers.get(id);
               GulagRaceShip ship = (GulagRaceShip)raceShips.get(id);
               if (ship != null && !ship.isRemoved()) {
                  if (p.getVehicle() != ship) {
                     P.startRiding(p, ship, true, false);
                  } else if (race.countdown <= 0) {
                     Vec3 at = ship.position();
                     if (GulagRaceArena.outside(at)) {
                        respawnRacer(p, r);
                     } else {
                        int gate = GulagRaceRound.nextGate(r);
                        if (race.advance(r, at)) {
                           level.playSound(null, ship.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.4F);
                           if (GulagRaceArena.BOOSTS.contains(gate)) {
                              ship.boost(40);
                              level.playSound(null, ship.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.2F);
                           }

                           if (r.finished()) {
                              ship.locked(true);
                              announce(
                                 p.getName().getString() + " llegó " + r.place + "°" + (race.finishers == 1 ? ". Quedan 45 segundos para el resto." : ".")
                              );
                              P.sendOverlayMessage(p, Component.literal("§a¡Llegaste " + r.place + "°!"));
                           } else if (gate == 0 && r.passed > 1) {
                              P.sendOverlayMessage(p, Component.literal("§bVuelta " + race.lap(r) + "/" + race.laps));
                           }
                        }

                        if (!r.finished() && race.clock % 8 == 0) {
                           int next = GulagRaceRound.nextGate(r);
                           Vec3 c = GulagRaceArena.gate(next);
                           Vec3 n = GulagRaceArena.gateNormal(next);
                           Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                           Vec3 v = u.cross(n).normalize();

                           for (int a = 0; a < 360; a += 30) {
                              double rad = Math.toRadians(a + race.clock * 3);
                              Vec3 pt = c.add(u.scale(Math.cos(rad) * 5.2)).add(v.scale(Math.sin(rad) * 5.2));
                              P.sendParticles(level, p, ParticleTypes.END_ROD, true, true, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
                           }
                        }

                        Entrant e = (Entrant)data.entrants.get(id.toString());
                        e.points = r.finished() ? 100000 - r.place : r.passed;
                        e.tailTicks = r.finished()
                           ? -r.finishTick
                           : (int)Math.round(100000.0 - at.distanceTo(GulagRaceArena.gate(GulagRaceRound.nextGate(r))) * 10.0);
                     }
                  }
               } else {
                  mountRacer(p, r.last != null ? r.last : (Vec3)floorStarts.getOrDefault(id, GulagRaceArena.slot(0)), RACE_COLORS[0]);
               }
            }
         }

         if (runners.isEmpty()) {
            announce("No quedaron pilotos: se cancela sin ganadores y se devuelven las apuestas.");
            cancel();
         } else if (race.countdown <= 0) {
            race.clock++;
            int running = 0;

            for (UUID id : runners) {
               Racer r = (Racer)race.racers.get(id);
               if (r != null && !r.finished()) {
                  running++;
               }
            }

            if (race.over(running)) {
               List<String> standing = data.ranking()
                  .stream()
                  .filter(x -> runners.contains(UUID.fromString((String)x.getKey())))
                  .limit(data.raceWinners)
                  .map(Entry::getKey)
                  .toList();
               data.winners.addAll(standing);
               finish(standing.size());
            } else {
               remaining = race.secondsLeft();
               if (ticks % 20 == 0) {
                  sync();
               }

               if (ticks % 100 == 0) {
                  save();
               }
            }
         } else {
            for (UUID id : runners) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p == null || !P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
                  return;
               }
            }

            if (--race.countdown % 20 == 0) {
               if (race.countdown != 0) {
                  announce("Largada en " + race.countdown / 20 + "…");
               } else {
                  for (GulagRaceShip ship : raceShips.values()) {
                     ship.locked(false);
                  }

                  announce("¡YA!");
               }

               sync();
            }

            remaining = race.secondsLeft();
         }
      }
   }

   private static String longRaceLabel() {
      if (longRace == null) {
         return "Carrera larga · Preparados";
      }

      if (longRace.countdown > 0) {
         return "Carrera larga · Largada";
      }

      int lap = 0;

      for (ar.hombrosafio.gulag.GulagLongRaceRound.Racer r : longRace.racers.values()) {
         lap = Math.max(lap, longRace.lap(r));
      }

      return "Carrera larga · Vuelta " + lap + "/" + longRace.laps;
   }

   private static String longRaceRole(ServerPlayer p) {
      if (longRace != null && runners.contains(p.getUUID())) {
         ar.hombrosafio.gulag.GulagLongRaceRound.Racer r = (ar.hombrosafio.gulag.GulagLongRaceRound.Racer)longRace.racers.get(p.getUUID());
         if (r == null) {
            return "Espectador";
         }

         if (r.finished()) {
            return "Llegaste " + r.place + "° · " + GulagLongRaceRound.time(r.finishTick);
         }

         int place = 1;
         List<Entry<String, Entrant>> ranking = data.ranking();

         for (int i = 0; i < ranking.size(); i++) {
            if (((String)((Entry)ranking.get(i)).getKey()).equals(p.getUUID().toString())) {
               place = i + 1;
               break;
            }
         }

         return "CP " + GulagLongRaceRound.checkpoint(r) + "/30 · V" + longRace.lap(r) + "/" + longRace.laps + " · " + place + "°";
      } else {
         return "Espectador";
      }
   }

   public static void newLongRace(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.longRace = true;
      GulagLongRaceArena.invalidate();
      save();
   }

   public static void startLongRace(int winners, int laps) {
      if (!data.longRace || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag carrera larga nuevo o evento, y después /gulag abrir.");
      }

      if (!opening && GulagLongRaceArena.ready(mapLevel())) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 60 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException("Entre 2 y 60 pilotos; menos ganadores que participantes.");
         }

         if (laps >= 1 && laps <= 5) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que carguen el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagLongRaceArena.ARENA;
            phase = Gulag.Phase.LONG_RACE;
            longRace = new GulagLongRaceRound(laps);
            data.longRaceRunning = true;
            data.longRaceWinners = winners;
            data.longRaceLaps = laps;
            data.rounds++;
            remaining = longRace.secondsLeft();
            ArrayList<ServerPlayer> order = new ArrayList(players);
            Collections.shuffle(order);

            for (int i = 0; i < order.size(); i++) {
               ServerPlayer p = (ServerPlayer)order.get(i);
               Vec3 slot = GulagLongRaceArena.slot(i);
               prepareRunner(p, GulagLongRaceArena.entityPos(slot));
               runners.add(p.getUUID());
               floorStarts.put(p.getUUID(), slot);
               longRace.racers.put(p.getUUID(), new ar.hombrosafio.gulag.GulagLongRaceRound.Racer());
               mountLongRacer(p, slot, RACE_COLORS[i % RACE_COLORS.length], GulagLongRaceArena.yawAt(0));
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
            }

            save();
            sync();
            announce(
               "¡Gran Premio Orbital "
                  + longRaceMapLabel()
                  + "! "
                  + laps
                  + (laps == 1 ? " vuelta" : " vueltas")
                  + " de 5,5 km con las naves del espacio: pasá por los 30 aros en orden (el próximo brilla). Los naranjas recargan el nitro. W acelera, S frena, ESPACIO nitro, mirá hacia donde querés ir. Los primeros "
                  + winners
                  + " en llegar ganan."
            );
         } else {
            throw new IllegalArgumentException("Entre 1 y 5 vueltas.");
         }
      } else {
         throw new IllegalArgumentException("El circuito todavía se está preparando.");
      }
   }

   private static void mountLongRacer(ServerPlayer p, Vec3 centre, int color, float yaw) {
      Spaceship old = (Spaceship)longRaceShips.remove(p.getUUID());
      if (old != null) {
         old.discard();
      }

      ServerLevel level = mapLevel();
      Vec3 pos = GulagLongRaceArena.entityPos(centre);
      level.getChunk(BlockPos.containing(pos));
      Spaceship ship = new Spaceship(Spaceflight.SHIP, level);
      ship.setPos(pos);
      ship.setYRot(yaw);
      ship.yRotO = yaw;
      ship.color(color);
      ship.race(longRace == null || longRace.countdown > 0);
      level.addFreshEntity(ship);
      longRaceShips.put(p.getUUID(), ship);
      p.setYRot(yaw);
      p.setXRot(0.0F);
      P.startRiding(p, ship, true, false);
   }

   private static void respawnLongRacer(ServerPlayer p, ar.hombrosafio.gulag.GulagLongRaceRound.Racer r) {
      int last = Math.floorMod(r.passed - 1, 30);
      Vec3 centre = r.passed == 0 ? (Vec3)floorStarts.getOrDefault(p.getUUID(), GulagLongRaceArena.slot(0)) : GulagLongRaceArena.gate(last);
      Spaceship ship = (Spaceship)longRaceShips.get(p.getUUID());
      int color = ship == null ? RACE_COLORS[0] : ship.color();
      teleport(p, mapLevel(), GulagLongRaceArena.entityPos(centre));
      mountLongRacer(p, centre, color, GulagLongRaceArena.yawAt(r.passed == 0 ? 0 : last));
      r.last = centre;
      P.sendOverlayMessage(p, Component.literal("§eTe alejaste demasiado del circuito: volvés al último aro."));
   }

   private static void tickLongRace() {
      if (longRace != null) {
         ServerLevel level = mapLevel();

         for (UUID id : List.copyOf(runners)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !authenticated(p)) {
               runners.remove(id);
               floorStarts.remove(id);
               Spaceship s = (Spaceship)longRaceShips.remove(id);
               if (s != null) {
                  s.discard();
               }
            } else if (p.isSpectator()) {
               eliminateFloor(p, "saliste de la carrera");
               Spaceship s = (Spaceship)longRaceShips.remove(id);
               if (s != null) {
                  s.discard();
               }
            } else {
               ar.hombrosafio.gulag.GulagLongRaceRound.Racer r = (ar.hombrosafio.gulag.GulagLongRaceRound.Racer)longRace.racers.get(id);
               Spaceship ship = (Spaceship)longRaceShips.get(id);
               if (ship != null && !ship.isRemoved()) {
                  if (p.getVehicle() != ship) {
                     P.startRiding(p, ship, true, false);
                  } else if (longRace.countdown <= 0) {
                     Vec3 at = GulagLongRaceArena.centre(ship.position());
                     int gate = GulagLongRaceRound.nextGate(r);
                     if (!r.finished() && Math.floorMod(ticks + id.hashCode(), 10) == 0 && GulagLongRaceArena.lost(at, gate)) {
                        respawnLongRacer(p, r);
                     } else {
                        if (longRace.advance(r, at)) {
                           level.playSound(null, ship.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.3F);
                           if (GulagLongRaceArena.RECHARGE.contains(gate)) {
                              ship.raceNitroReady();
                              level.playSound(null, ship.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.5F);
                           }

                           if (r.finished()) {
                              ship.race(true);
                              String time = GulagLongRaceRound.time(r.finishTick);
                              announce(
                                 p.getName().getString()
                                    + " llegó "
                                    + r.place
                                    + "° en "
                                    + time
                                    + (longRace.finishers == 1 ? ". Queda un minuto para el resto." : ".")
                              );
                              P.sendOverlayMessage(p, Component.literal("§a¡Llegaste " + r.place + "°! " + time));
                           } else if (gate == 0 && r.passed > 1) {
                              P.sendOverlayMessage(p, 
                                 Component.literal("§bVuelta " + longRace.lap(r) + "/" + longRace.laps + " · " + GulagLongRaceRound.time(longRace.clock))
                              );
                           } else if (gate != 0) {
                              P.sendOverlayMessage(p, 
                                 Component.literal(
                                    "§fCheckpoint "
                                       + GulagLongRaceRound.checkpoint(r)
                                       + "/30"
                                       + (GulagLongRaceArena.RECHARGE.contains(gate) ? " · §6nitro recargado" : "")
                                       + " §7· "
                                       + GulagLongRaceRound.time(longRace.clock)
                                 )
                              );
                           }

                           Entrant eNow = (Entrant)data.entrants.get(id.toString());
                           if (eNow != null) {
                              eNow.points = longRace.points(r);
                           }

                           send(p, data.active);
                        }

                        if (!r.finished() && longRace.clock % 10 == 0) {
                           Vec3 vel = ship.getDeltaMovement();
                           boolean backward = vel.lengthSqr() > 0.04 && GulagLongRaceArena.wrongWay(at, vel, gate)
                              || GulagLongRaceArena.wrongWay(at, p.getLookAngle(), gate);
                           if (backward) {
                              p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 14, 6));
                              p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§c§l⚠ SENTIDO CONTRARIO ⚠")));
                              p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§eDa la vuelta y seguí las flechas")));
                              P.sendOverlayMessage(p, Component.literal("§c§l⚠ ¡SENTIDO CONTRARIO! DA LA VUELTA ⚠"));
                              if (longRace.clock % 20 == 0) {
                                 level.playSound(null, ship.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
                              }
                           }
                        }

                        if (!r.finished() && longRace.clock % 6 == 0) {
                           int next = GulagLongRaceRound.nextGate(r);
                           Vec3 c = GulagLongRaceArena.gate(next);
                           Vec3 n = GulagLongRaceArena.gateNormal(next);
                           Vec3 u = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                           Vec3 v = u.cross(n).normalize();

                           for (int a = 0; a < 360; a += 20) {
                              double rad = Math.toRadians(a + longRace.clock * 2);
                              Vec3 pt = c.add(u.scale(Math.cos(rad) * 13.0)).add(v.scale(Math.sin(rad) * 13.0));
                              P.sendParticles(level, p, ParticleTypes.END_ROD, true, true, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
                           }
                        }

                        Entrant e = (Entrant)data.entrants.get(id.toString());
                        e.points = longRace.points(r);
                        e.tailTicks = r.finished()
                           ? -r.finishTick
                           : (int)Math.round(100000.0 - at.distanceTo(GulagLongRaceArena.gate(GulagLongRaceRound.nextGate(r))) * 10.0);
                     }
                  }
               } else {
                  respawnLongRacer(p, r);
               }
            }
         }

         if (runners.isEmpty()) {
            announce("No quedaron pilotos: se cancela sin ganadores y se devuelven las apuestas.");
            cancel();
         } else if (longRace.countdown <= 0) {
            longRace.clock++;
            int running = 0;

            for (UUID id : runners) {
               ar.hombrosafio.gulag.GulagLongRaceRound.Racer r = (ar.hombrosafio.gulag.GulagLongRaceRound.Racer)longRace.racers.get(id);
               if (r != null && !r.finished()) {
                  running++;
               }
            }

            if (longRace.over(running)) {
               List<String> standing = data.ranking()
                  .stream()
                  .filter(x -> runners.contains(UUID.fromString((String)x.getKey())))
                  .limit(data.longRaceWinners)
                  .map(Entry::getKey)
                  .toList();
               data.winners.addAll(standing);
               finish(standing.size());
            } else {
               remaining = longRace.secondsLeft();
               if (ticks % 20 == 0) {
                  sync();
               }

               if (ticks % 100 == 0) {
                  save();
               }
            }
         } else {
            for (UUID id : runners) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p == null || !P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
                  return;
               }
            }

            if (--longRace.countdown % 20 == 0) {
               if (longRace.countdown != 0) {
                  announce("Largada en " + longRace.countdown / 20 + "…");
               } else {
                  for (Spaceship ship : longRaceShips.values()) {
                     ship.race(false);
                  }

                  announce("¡YA!");
               }

               sync();
            }

            remaining = longRace.secondsLeft();
         }
      }
   }

   public static GulagLongRaceRound longRace() {
      return longRace;
   }

   public static Spaceship longRaceShip(UUID id) {
      return (Spaceship)longRaceShips.get(id);
   }

   public static GulagDeathmatchRound deathmatch() {
      return deathmatch;
   }

   private static String deathmatchLabel() {
      if (deathmatch != null && deathmatch.started()) {
         return deathmatch.goal > 0 ? "Duelo Orbital · Meta " + deathmatch.goal : "Duelo Orbital · " + deathmatchMapLabel();
      } else {
         return "Duelo Orbital · Preparados";
      }
   }

   private static String deathmatchRole(ServerPlayer p) {
      if (deathmatch != null && runners.contains(p.getUUID())) {
         Fighter f = (Fighter)deathmatch.fighters.get(p.getUUID());
         if (f == null) {
            return "Espectador";
         } else {
            return !deathmatch.activeFighter(p.getUUID())
               ? "Reapareciendo…"
               : f.kills + " K · " + f.deaths + " D" + (f.streak >= 3 ? " · Racha " + f.streak : "");
         }
      } else {
         return "Espectador";
      }
   }

   public static boolean deathmatchInteractive(ServerPlayer p) {
      return data.active
         && data.deathmatch
         && phase == Gulag.Phase.DEATHMATCH
         && deathmatch != null
         && deathmatch.started()
         && deathmatch.activeFighter(p.getUUID())
         && managed(p)
         && inMap(p.level());
   }

   public static boolean blocksBlaster(ServerPlayer p) {
      return managed(p) && !pillarInteractive(p) && !deathmatchInteractive(p);
   }

   public static void onDeathmatchShot(ServerPlayer p) {
      if (phase == Gulag.Phase.DEATHMATCH && deathmatch != null) {
         deathmatch.dropShield(p.getUUID());
      }
   }

   public static void newDeathmatch(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.deathmatch = true;
      GulagDeathmatchArena.invalidate();
      save();
   }

   public static void startDeathmatch(int winners, int seconds, int goal) {
      if (!data.deathmatch || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag deathmatch nuevo o evento, y después /gulag abrir.");
      }

      if (opening || !GulagDeathmatchArena.ready(mapLevel())) {
         throw new IllegalArgumentException("La arena orbital todavía se está preparando.");
      }

      if (seconds >= 30 && seconds <= 1800 && goal >= 0 && goal <= 100) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() >= 2 && players.size() <= 60 && winners >= 1 && winners < players.size()) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que carguen el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagDeathmatchArena.ARENA;
            phase = Gulag.Phase.DEATHMATCH;
            deathmatch = new GulagDeathmatchRound(players.stream().map(Entity::getUUID).toList(), seconds, goal);
            data.deathmatchRunning = true;
            data.deathmatchWinners = winners;
            data.deathmatchSeconds = seconds;
            data.deathmatchGoal = goal;
            data.rounds++;
            remaining = deathmatch.secondsLeft();
            ArrayList<Vec3> spawns = new ArrayList(GulagDeathmatchArena.spawns());
            Collections.shuffle(spawns);
            ArrayList<ServerPlayer> order = new ArrayList(players);
            Collections.shuffle(order);

            for (int i = 0; i < order.size(); i++) {
               ServerPlayer p = (ServerPlayer)order.get(i);
               Vec3 spawn = (Vec3)spawns.get(i % spawns.size());
               runners.add(p.getUUID());
               equipDeathmatchFighter(p, spawn, false);
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
               e.deathmatchKills = 0;
               e.deathmatchDeaths = 0;
            }

            save();
            sync();
            announce(
               "¡Duelo Orbital "
                  + deathmatchMapLabel()
                  + "! Gravedad cero: volá con el traje espacial y combatí con Rifle (30), Sniper y Pistola Phora. "
                  + (
                     goal > 0
                        ? "Primero a " + goal + (goal == 1 ? " baja" : " bajas") + " en " + seconds + " s. "
                        : "Mayor cantidad de bajas en " + seconds + " s. "
                  )
                  + "Los primeros "
                  + winners
                  + (winners == 1 ? " puesto gana." : " puestos ganan.")
            );
         } else {
            throw new IllegalArgumentException("Entre 2 y 60 combatientes; menos ganadores que participantes.");
         }
      } else {
         throw new IllegalArgumentException("Duración: 30–1800 segundos; objetivo de bajas: 0–100 (0 = por tiempo).");
      }
   }

   private static void equipDeathmatchFighter(ServerPlayer p, Vec3 spawn, boolean isRespawn) {
      p.setYRot(GulagDeathmatchArena.yawTowardCenter(spawn));
      p.setXRot(0.0F);
      prepareRunner(p, spawn);
      normalizePillarHealth(p, true);
      p.setAbsorptionAmount(0.0F);
      p.invulnerableTime = 0;
      p.setAirSupply(p.getMaxAirSupply());
      p.containerMenu.setCarried(ItemStack.EMPTY);
      p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SpaceSuit.HELMET));
      p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SpaceSuit.CHESTPLATE));
      p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(SpaceSuit.LEGGINGS));
      p.setItemSlot(EquipmentSlot.FEET, new ItemStack(SpaceSuit.BOOTS));
      p.getInventory().setItem(0, new ItemStack(Spaceflight.BLASTER));
      p.getInventory().setItem(1, new ItemStack(Spaceflight.SNIPER));
      p.getInventory().setItem(2, new ItemStack(Spaceflight.PISTOL));
      P.setSelectedSlot(p.getInventory(), 0);
      floorStarts.put(p.getUUID(), spawn);
      if (isRespawn) {
         P.sendOverlayMessage(p, Component.literal("§b¡De vuelta en combate! Escudo 2,5 s"));
      }
   }

   private static Vec3 farthestDeathmatchSpawn(UUID skip) {
      Vec3 best = (Vec3)GulagDeathmatchArena.spawns().getFirst();
      double bestScore = -1.0;

      for (Vec3 cand : GulagDeathmatchArena.spawns()) {
         double minD = Double.MAX_VALUE;

         for (UUID other : runners) {
            if (!other.equals(skip) && deathmatch.activeFighter(other)) {
               ServerPlayer op = server.getPlayerList().getPlayer(other);
               if (op != null) {
                  minD = Math.min(minD, cand.distanceToSqr(op.position()));
               }
            }
         }

         if (minD == Double.MAX_VALUE) {
            return cand;
         }

         if (minD > bestScore) {
            bestScore = minD;
            best = cand;
         }
      }

      return best;
   }

   private static void handleDeathmatchKill(ServerPlayer victim, DamageSource source) {
      if (deathmatch != null) {
         UUID direct = source.getEntity() instanceof ServerPlayer sp ? sp.getUUID() : null;
         KillResult res = deathmatch.recordDeath(victim.getUUID(), direct);
         Entrant ve = (Entrant)data.entrants.get(victim.getUUID().toString());
         if (ve != null) {
            ve.deathmatchDeaths++;
            Fighter vf = (Fighter)deathmatch.fighters.get(victim.getUUID());
            if (vf != null) {
               ve.tailTicks = -vf.deaths;
            }
         }

         victim.closeContainer();
         victim.getInventory().clearContent();
         victim.containerMenu.setCarried(ItemStack.EMPTY);
         resetTemporary(victim);
         victim.setGameMode(GameType.SPECTATOR);
         victim.setHealth(Math.max(1.0F, victim.getMaxHealth()));
         victim.setAbsorptionAmount(0.0F);
         P.sendOverlayMessage(victim, Component.literal("§cEliminado · Reaparecés en 3 s…"));
         if (res.killer() != null) {
            Entrant ke = (Entrant)data.entrants.get(res.killer().toString());
            if (ke != null) {
               ke.points = Math.min(1000000000, res.killerKills());
               ke.deathmatchKills = res.killerKills();
            }

            ServerPlayer killer = server.getPlayerList().getPlayer(res.killer());
            if (killer != null) {
               killer.setHealth(Math.min(killer.getMaxHealth(), killer.getHealth() + 4.0F));
               killer.level().playSound(null, killer.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.4F);
               String msg = killer.getName().getString() + " eliminó a " + victim.getName().getString() + " (" + res.killerKills() + ")";
               if (res.killerStreak() == 3 || res.killerStreak() == 5 || res.killerStreak() == 10) {
                  msg = msg + " · ¡Racha de " + res.killerStreak() + "!";
               }

               announce(msg);
            }
         } else {
            announce(victim.getName().getString() + " quedó fuera de combate.");
         }

         save();
         sync();
      }
   }

   private static void tickDeathmatch() {
      if (deathmatch != null) {
         if (deathmatch.over()) {
            List<String> standing = data.ranking()
               .stream()
               .filter(x -> runners.contains(UUID.fromString((String)x.getKey())))
               .limit(data.deathmatchWinners)
               .map(Entry::getKey)
               .toList();
            data.winners.addAll(standing);
            finish(standing.size());
         } else {
            ServerLevel level = mapLevel();
            if (deathmatch.countdown > 0) {
               for (UUID id : runners) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p != null && authenticated(p)) {
                     Vec3 start = (Vec3)floorStarts.get(id);
                     p.setDeltaMovement(Vec3.ZERO);
                     if (start != null && p.position().distanceToSqr(start) > 0.04 && P.hasClientLoaded(p.connection)) {
                        teleport(p, level, start);
                     }
                  }
               }

               for (UUID id : runners) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p == null || !P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
                     return;
                  }
               }

               if (--deathmatch.countdown % 20 == 0) {
                  if (deathmatch.countdown == 0) {
                     announce("¡FUEGO LIBRE!");
                  } else {
                     announce("Fuego libre en " + deathmatch.countdown / 20 + "…");
                  }

                  sync();
               }

               remaining = deathmatch.secondsLeft();
            } else {
               deathmatch.clock++;

               for (UUID id : List.copyOf(runners)) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p == null || !authenticated(p)) {
                     runners.remove(id);
                     floorStarts.remove(id);
                  } else if (!deathmatch.activeFighter(id)) {
                     if (!p.isSpectator()) {
                        p.setGameMode(GameType.SPECTATOR);
                     }

                     p.fallDistance = (float)(0.0);
                     if (deathmatch.readyToRespawn(id)) {
                        Vec3 spawn = farthestDeathmatchSpawn(id);
                        equipDeathmatchFighter(p, spawn, true);
                        deathmatch.markRespawned(id);
                     }
                  } else if (p.isSpectator()) {
                     eliminateFloor(p, "saliste del duelo");
                  } else {
                     p.fallDistance = (float)(0.0);
                     if (GulagDeathmatchArena.outside(p.position())) {
                        teleport(p, level, GulagDeathmatchArena.clampInside(p.position()));
                        p.setDeltaMovement(GulagDeathmatchArena.center().subtract(p.position()).normalize().scale(0.35));
                        P.sendOverlayMessage(p, Component.literal("§bCampo de contención orbital"));
                     }

                     Fighter f = (Fighter)deathmatch.fighters.get(id);
                     if (f != null && p.getHealth() < p.getMaxHealth() && deathmatch.clock - f.lastHitTick >= 100 && deathmatch.clock - f.lastRegenTick >= 10) {
                        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 1.0F));
                        f.lastRegenTick = deathmatch.clock;
                     }

                     if (deathmatch.clock % 20 == 0) {
                        normalizePillarHealth(p, false);
                        p.setAirSupply(p.getMaxAirSupply());
                        p.getFoodData().setFoodLevel(20);
                        p.clearFire();

                        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                           ItemStack arm = p.getItemBySlot(slot);
                           if (!arm.isEmpty() && arm.isDamageableItem() && arm.getDamageValue() > 0) {
                              arm.setDamageValue(0);
                           }
                        }

                        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                           ItemStack st = p.getInventory().getItem(i);
                           if (PhoraBlaster.isWeapon(st) && st.getDamageValue() > 10) {
                              st.setDamageValue(0);
                           }
                        }
                     }
                  }
               }

               if (runners.size() < 2) {
                  if (runners.isEmpty()) {
                     announce("No quedaron combatientes: se cancela sin ganadores y se devuelven las apuestas.");
                     cancel();
                  } else {
                     List<String> standing = data.ranking()
                        .stream()
                        .filter(x -> runners.contains(UUID.fromString((String)x.getKey())))
                        .limit(Math.min(data.deathmatchWinners, runners.size()))
                        .map(Entry::getKey)
                        .toList();
                     data.winners.addAll(standing);
                     finish(standing.size());
                  }
               } else if (deathmatch.over()) {
                  List<String> standing = data.ranking()
                     .stream()
                     .filter(x -> runners.contains(UUID.fromString((String)x.getKey())))
                     .limit(data.deathmatchWinners)
                     .map(Entry::getKey)
                     .toList();
                  data.winners.addAll(standing);
                  finish(standing.size());
               } else {
                  remaining = deathmatch.secondsLeft();
                  if (ticks % 20 == 0) {
                     sync();
                     if (remaining == 60 || remaining == 30 || remaining == 10 || remaining <= 5 && remaining > 0) {
                        announce(remaining == 1 ? "Queda 1 segundo." : "Quedan " + remaining + " segundos.");
                     }
                  }

                  if (ticks % 100 == 0) {
                     save();
                  }
               }
            }
         }
      }
   }

   private static String potatoLabel() {
      return "Papa Caliente · " + (potato != null && potato.wave != 0 ? (potato.pause > 0 ? "Próxima ronda" : "Ronda " + potato.wave) : "Preparados");
   }

   public static void newPotato(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.potato = true;
      GulagPotatoArena.invalidate();
      save();
   }

   public static void startPotato(int winners, int seconds) {
      if (!data.potato || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag papa nuevo o evento, y después /gulag abrir.");
      }

      if (!opening && GulagPotatoArena.ready(server.getLevel(DIMENSION))) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 216 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException("Entre 2 y 216 jugadores; menos ganadores que participantes.");
         }

         if (seconds >= 15 && seconds <= 60) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection) || px.isChangingDimension())
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que carguen el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagPotatoArena.ARENA;
            phase = Gulag.Phase.POTATO;
            potato = new GulagPotatoRound(seconds);
            data.potatoRunning = true;
            data.potatoWinners = winners;
            data.rounds++;
            remaining = potato.secondsLeft();
            List<Vec3> spawns = GulagPotatoArena.spawns();
            Collections.shuffle(spawns);

            for (int i = 0; i < players.size(); i++) {
               ServerPlayer p = (ServerPlayer)players.get(i);
               prepareRunner(p, (Vec3)spawns.get(i % spawns.size()));
               runners.add(p.getUUID());
               floorStarts.put(p.getUUID(), p.position());
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
            }

            save();
            sync();
            announce(
               "¡Papa Caliente! Si tenés la TNT en la cabeza, pegale a alguien para pasársela. Cuando termina la mecha, quien la tenga explota. Últimos "
                  + winners
                  + " en pie ganan."
            );
         } else {
            throw new IllegalArgumentException("Mecha de la primera ronda: entre 15 y 60 segundos.");
         }
      } else {
         throw new IllegalArgumentException("La arena todavía se está preparando.");
      }
   }

   private static void setPotato(ServerPlayer p, boolean value) {
      if (value) {
         ItemStack token = new ItemStack(Items.TNT);
         token.set(DataComponents.CUSTOM_NAME, Component.literal("Papa caliente · ¡Pasala!"));
         p.setItemSlot(EquipmentSlot.HEAD, token);
         p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, -1, 1, false, false));
         p.addEffect(new MobEffectInstance(MobEffects.GLOWING, -1, 0, false, false));
         P.sendOverlayMessage(p, Component.literal("§c¡Tenés la papa! Pegale a alguien."));
      } else {
         p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
         p.removeEffect(MobEffects.MOVEMENT_SPEED);
         p.removeEffect(MobEffects.GLOWING);
      }
   }

   static boolean inReach(ServerPlayer attacker, ServerPlayer victim) {
      return attacker.level() == victim.level() && P.isWithinEntityInteractionRange(attacker, victim, 1.0);
   }

   public static boolean passPotato(ServerPlayer from, ServerPlayer to) {
      if (phase == Gulag.Phase.POTATO
         && potato != null
         && potato.pause <= 0
         && from != to
         && playing(from)
         && playing(to)
         && authenticated(from)
         && authenticated(to)
         && !from.isSpectator()
         && !to.isSpectator()
         && potato.canPass(from.getUUID(), to.getUUID())
         && inReach(from, to)) {
         potato.holders.remove(from.getUUID());
         potato.receive(to.getUUID());
         setPotato(from, false);
         setPotato(to, true);
         P.sendOverlayMessage(from, Component.literal("§a¡Pasaste la papa!"));
         to.level().playSound(null, to.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1.0F, 1.4F);
         send(from, true);
         send(to, true);
         return true;
      } else {
         return false;
      }
   }

   private static void beginPotatoWave() {
      potato.beginWave();
      ArrayList<UUID> alive = new ArrayList(runners);
      Collections.shuffle(alive);
      int count = GulagPotatoRound.holdersFor(alive.size(), data.potatoWinners);

      for (UUID id : alive) {
         Entrant e = (Entrant)data.entrants.get(id.toString());
         e.points = potato.wave - 1;
         e.tailTicks = potato.clock;
         if (count > 0) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
               potato.receive(id);
               setPotato(p, true);
               count--;
            }
         }
      }

      announce(
         "Ronda "
            + potato.wave
            + ": "
            + potato.holders.size()
            + (potato.holders.size() == 1 ? " papa" : " papas")
            + " · "
            + potato.secondsLeft()
            + " s de mecha."
      );
      sync();
   }

   private static void explodePotatoes() {
      ServerLevel world = server.getLevel(DIMENSION);
      ArrayList<String> names = new ArrayList();

      for (UUID id : List.copyOf(potato.holders)) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null) {
            names.add(p.getName().getString());
            setPotato(p, false);
            world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY() + 1.0, p.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            world.playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4F, 1.0F);
            eliminateFloor(p, "explotaste con la papa");
         }
      }

      potato.holders.clear();
      potato.pause = 60;
      if (!names.isEmpty()) {
         announce("¡BOOM! Explotó " + String.join(", ", names) + ". Quedan " + runners.size() + ".");
      }
   }

   private static void tickPotato() {
      if (potato != null) {
         ServerLevel level = server.getLevel(DIMENSION);
         potato.clock++;

         for (UUID id : List.copyOf(runners)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !authenticated(p)) {
               runners.remove(id);
               floorStarts.remove(id);
               potato.holders.remove(id);
            } else if (p.isSpectator()) {
               potato.holders.remove(id);
               eliminateFloor(p, "saliste de la partida");
            } else {
               if (GulagPotatoArena.outside(p.position())) {
                  Vec3 start = (Vec3)floorStarts.get(id);
                  if (start != null) {
                     teleport(p, level, start);
                  }
               }

               if (potato.clock % 5 == 0) {
                  boolean holder = potato.holders.contains(id);
                  ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
                  if (holder ? !head.is(Items.TNT) : !p.getInventory().isEmpty()) {
                     p.getInventory().clearContent();
                     p.containerMenu.setCarried(ItemStack.EMPTY);
                     if (holder) {
                        setPotato(p, true);
                     }
                  }
               }
            }
         }

         if (runners.isEmpty()) {
            announce("No quedaron jugadores: se cancela sin ganadores y se devuelven las apuestas.");
            cancel();
         } else if (runners.size() <= data.potatoWinners) {
            data.winners.addAll(runners.stream().map(UUID::toString).toList());
            finish(runners.size());
         } else {
            if (potato.pause <= 0) {
               if (potato.holders.isEmpty()) {
                  ArrayList<UUID> alive = new ArrayList(runners);
                  UUID next = (UUID)alive.get(new Random().nextInt(alive.size()));
                  ServerPlayer p = server.getPlayerList().getPlayer(next);
                  if (p != null) {
                     potato.receive(next);
                     setPotato(p, true);
                  }
               }

               if (potato.beep()) {
                  for (UUID id : potato.holders) {
                     ServerPlayer p = server.getPlayerList().getPlayer(id);
                     if (p != null) {
                        level.playSound(
                           null,
                           p.blockPosition(),
                           (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(),
                           SoundSource.PLAYERS,
                           1.0F,
                           2.0F - Math.min(1.0F, potato.fuse / 400.0F)
                        );
                     }
                  }
               }

               if (--potato.fuse <= 0) {
                  explodePotatoes();
                  if (runners.isEmpty()) {
                     announce("No quedaron jugadores: se cancela sin ganadores y se devuelven las apuestas.");
                     cancel();
                     return;
                  }

                  if (runners.size() <= data.potatoWinners) {
                     data.winners.addAll(runners.stream().map(UUID::toString).toList());
                     finish(runners.size());
                     return;
                  }

                  sync();
               }
            } else {
               if (potato.wave == 0) {
                  for (UUID id : runners) {
                     ServerPlayer p = server.getPlayerList().getPlayer(id);
                     if (p == null || !P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
                        return;
                     }
                  }
               }

               if (--potato.pause % 20 == 0 && potato.wave == 0 && potato.pause > 0) {
                  announce("Empieza en " + potato.pause / 20 + "…");
               }

               if (potato.pause == 0) {
                  beginPotatoWave();
               }
            }

            remaining = potato.secondsLeft();
            if (ticks % 20 == 0) {
               sync();
            }

            if (ticks % 100 == 0) {
               save();
            }
         }
      }
   }

   private static String foundryLabel() {
      if (foundry == null) {
         return "Fundición";
      }

      return "Fundición · " + switch (foundry.stage) {
         case COUNTDOWN -> "Preparados";
         case SEEK -> "Buscá verde";
         case WARNING -> "¡El suelo cede!";
         case MELTING -> "Derrumbe";
         case HOLD -> "Resistí";
         case RESTORING -> "Nueva oleada";
         default -> throw new MatchException(null, null);
      } + " · " + foundry.wave;
   }

   private static void tickFoundry(long now) {
      if (foundry != null) {
         ServerLevel level = server.getLevel(DIMENSION);
         GulagFoundryArena.changeTick(level);
         if (foundry.stage == ar.hombrosafio.gulag.GulagFoundryRound.Stage.COUNTDOWN) {
            for (UUID id : runners) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p != null && authenticated(p) && (!P.hasClientLoaded(p.connection) || p.isChangingDimension())) {
                  return;
               }
            }

            if (GulagFoundryArena.idle()) {
               foundry.beginCountdown(now);
            }
         }

         ArrayList<ServerPlayer> fallen = new ArrayList();
         boolean checkSafe = foundry.stage == ar.hombrosafio.gulag.GulagFoundryRound.Stage.HOLD && now >= foundry.deadline;

         for (UUID id : List.copyOf(runners)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && authenticated(p)) {
               if (!p.isSpectator()
                  && !(p.getY() < 80.0)
                  && !GulagFoundryArena.outside(p.position())
                  && (!checkSafe || GulagFoundryArena.safe(p.position(), foundry.safe, foundry.size()))) {
                  if (foundry.started != 0L) {
                     Entrant e = (Entrant)data.entrants.get(id.toString());
                     e.points = (int)Math.min(1000000000L, Math.max(0L, (now - foundry.started) / 1000000000L));
                     e.tailTicks = (int)Math.min(1000000000L, Math.max(0L, (now - foundry.started) / 1000000L));
                  }
               } else {
                  fallen.add(p);
               }
            } else {
               runners.remove(id);
               floorStarts.remove(id);
            }
         }

         for (ServerPlayer p : fallen) {
            eliminateFloor(p, "cayó fuera de las plataformas seguras");
         }

         if (runners.isEmpty()) {
            announce("No quedaron supervivientes: se cancela sin ganadores y se devuelven las apuestas.");
            cancel();
         } else if (runners.size() <= data.foundryWinners) {
            data.winners.addAll(runners.stream().map(UUID::toString).toList());
            finish(runners.size());
         } else {
            if (foundry.advance(now, GulagFoundryArena.idle())) {
               switch (foundry.stage) {
                  case SEEK:
                     announce("¡A moverse! Tenés " + foundry.seekSeconds() + " segundos; los últimos cinco son de aviso.");
                     break;
                  case WARNING:
                     GulagFoundryArena.paint(foundry.safe, foundry.size(), true, false);
                     announce("¡Aviso! El suelo naranja va a desaparecer. Quedate en verde.");
                     break;
                  case MELTING:
                     GulagFoundryArena.paint(foundry.safe, foundry.size(), false, true);
                  case HOLD:
                  default:
                     break;
                  case RESTORING:
                     GulagFoundryArena.paint(foundry.safe, foundry.size(), false, false);
                     announce("Oleada " + foundry.wave + ": " + foundry.padsPerFloor() + " plataformas verdes por altura. El suelo vuelve.");
               }

               sync();
            }

            remaining = foundry.seconds(now);
            if (ticks % 20 == 0) {
               sync();
            }

            if (ticks % 100 == 0) {
               save();
            }
         }
      }
   }

   public static void newPillars(boolean publicEvent) {
      newEdition(publicEvent);
      data.tailTag = false;
      data.pillars = true;
      GulagPillarsArena.invalidate();
      save();
   }

   public static String pillarMap(String name) {
      if (data.pillars && !data.active && !opening) {
         if (!Set.of("vacio", "suelo", "islas", "rotacion").contains(name)) {
            throw new IllegalArgumentException("Mapas: vacio, suelo, islas, rotacion.");
         }

         data.pillarsMap = name;
         GulagPillarsArena.invalidate();
         save();
         return "Mapa de Pilares: " + name;
      } else {
         throw new IllegalArgumentException("Prepará Pilares y elegí el mapa antes de /gulag abrir.");
      }
   }

   public static String pillarPoints(int kill, int win) {
      if (!data.pillars || phase != Gulag.Phase.WAITING || data.pillarsRunning || opening) {
         throw new IllegalArgumentException("Configurá los puntos antes de iniciar.");
      } else if (kill >= 0 && kill <= 1000 && win >= 0 && win <= 1000 && kill + win != 0) {
         data.pillarsKillPoints = kill;
         data.pillarsWinPoints = win;
         save();
         return "Pilares: +" + kill + " por kill y +" + win + " por victoria.";
      } else {
         throw new IllegalArgumentException("Puntos: 0–1000, al menos un premio mayor que cero.");
      }
   }

   public static boolean pillarInteractive(ServerPlayer p) {
      return data.active
         && data.pillars
         && phase == Gulag.Phase.PILLARS
         && pillarsRound != null
         && pillarsRound.started(System.nanoTime())
         && pillarsRound.alive.contains(p.getUUID())
         && managed(p)
         && inMap(p.level());
   }

   public static void startPillars(int rounds, int winners, int seconds) {
      if (!data.pillars
         || !data.active
         || phase != Gulag.Phase.WAITING
         || !data.winners.isEmpty()
         || opening
         || !GulagPillarsArena.ready(server.getLevel(DIMENSION))) {
         throw new IllegalArgumentException("Usá /gulag pilares nuevo|evento, elegí mapa y /gulag abrir; esperá a que carguen.");
      }

      if (rounds >= 1 && rounds <= 20 && seconds >= 30 && seconds <= 1800) {
         synchronizeParticipants();
         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(p -> data.entrants.containsKey(p.getUUID().toString()) && authenticated(p) && p.isAlive())
            .toList();
         if (players.size() < 2 || players.size() > 60 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException(
               "Entre 2 y 60 jugadores conectados; menos ganadores que participantes. Excluí observadores con /gulag participantes quitar <nick>."
            );
         }

         if (players.stream().anyMatch(p -> !managed(p) || !inMap(p.level()) || !P.hasClientLoaded(p.connection) || p.isChangingDimension())) {
            throw new IllegalArgumentException("Esperá a que todos terminen de cargar el mapa.");
         }

         data.pillarsRoster.clear();
         players.forEach(p -> data.pillarsRoster.add(p.getUUID().toString()));
         data.pillarsTotalRounds = rounds;
         data.pillarsWinners = winners;
         data.pillarsSeconds = seconds;
         data.pillarsRunning = true;
         save();
         beginPillarRound(players, System.nanoTime());
      } else {
         throw new IllegalArgumentException("Rondas: 1–20; segundos por ronda: 30–1800.");
      }
   }

   private static void normalizePillarHealth(ServerPlayer p, boolean fill) {
      if (Math.abs(p.getMaxHealth() - 20.0F) > 0.01) {
         AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
         attr.removeModifier(PILLAR_HEALTH);
         double base = p.getMaxHealth();
         attr.addTransientModifier(new AttributeModifier(PILLAR_HEALTH, 20.0 / Math.max(1.0, base) - 1.0, Operation.ADD_MULTIPLIED_TOTAL));
      }

      if (fill) {
         p.setHealth(Math.min(20.0F, p.getMaxHealth()));
      }
   }

   private static void beginPillarRound(List<ServerPlayer> players, long now) {
      ServerLevel world = server.getLevel(DIMENSION);
      GulagPillarsArena.cleanup(world);
      runners.clear();
      floorStarts.clear();
      pillarsRound = new GulagPillarsRound(players.stream().map(Entity::getUUID).toList(), data.pillarsSeconds, now);
      phase = Gulag.Phase.PILLARS;
      pendingPillarRound = false;
      arena = ColiseoGulag.arena(GulagPillarsArena.ARENA);
      data.rounds++;
      List<Vec3> spawns = GulagPillarsArena.spawns();
      Collections.shuffle(spawns);

      for (int i = 0; i < players.size(); i++) {
         ServerPlayer p = (ServerPlayer)players.get(i);
         prepareRunner(p, (Vec3)spawns.get(i));
         p.setGameMode(GameType.SURVIVAL);
         normalizePillarHealth(p, true);
         p.getFoodData().setFoodLevel(18);
         p.getFoodData().setSaturation(0.0F);
         p.setAbsorptionAmount(0.0F);
         p.invulnerableTime = 0;
         runners.add(p.getUUID());
         floorStarts.put(p.getUUID(), p.position());
         ColiseoGulag.kit(p.getInventory(), 0, new ItemStack(Items.IRON_PICKAXE));
         ((Entrant)data.entrants.get(p.getUUID().toString())).playedRounds++;
      }

      remaining = 5;
      save();
      sync();
      announce(
         "Pilares · ronda "
            + data.rounds
            + "/"
            + data.pillarsTotalRounds
            + " · "
            + GulagPillarsArena.layout().label
            + ". Empieza en 5 segundos; un objeto cada 5 s. +"
            + data.pillarsKillPoints
            + " por kill y +"
            + data.pillarsWinPoints
            + " por ganar."
      );
   }

   private static void eliminatePillar(ServerPlayer p, String reason) {
      if (pillarsRound != null) {
         Elimination result = pillarsRound.eliminate(p.getUUID(), System.nanoTime());
         if (result.removed()) {
            runners.remove(p.getUUID());
            floorStarts.remove(p.getUUID());
            if (result.killer() != null) {
               Entrant entry = (Entrant)data.entrants.get(result.killer().toString());
               if (entry != null) {
                  entry.points = (int)Math.min(1000000000L, (long)entry.points + data.pillarsKillPoints);
                  entry.pillarKills++;
                  announce(entry.name + " eliminó a " + p.getName().getString() + " (+" + data.pillarsKillPoints + " pts).");
               }
            }

            p.closeContainer();
            p.getInventory().clearContent();
            resetTemporary(p);
            p.setGameMode(GameType.SPECTATOR);
            p.setHealth(Math.max(1.0F, p.getMaxHealth()));
            p.setAbsorptionAmount(0.0F);
            teleport(p, server.getLevel(DIMENSION), GulagPillarsArena.observer());
            P.sendOverlayMessage(p, Component.literal(ColiseoGulag.sobre("Eliminado: " + reason + ". Volvés a jugar en la siguiente ronda.")));
            save();
         }
      }
   }

   private static void completePillarRound() {
      ColiseoGulag.fin(pillarsRound);
      if (pillarsRound.alive.size() == 1) {
         UUID winner = (UUID)pillarsRound.alive.iterator().next();
         Entrant entry = (Entrant)data.entrants.get(winner.toString());
         entry.points = (int)Math.min(1000000000L, (long)entry.points + data.pillarsWinPoints);
         entry.pillarWins++;
         announce(entry.name + " ganó la ronda (+" + data.pillarsWinPoints + " pts).");
      } else {
         announce("Ronda terminada sin ganador: no se suma el bonus de victoria.");
      }

      pillarsRound = null;
      runners.clear();
      floorStarts.clear();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (managed(p)) {
            p.closeContainer();
            p.getInventory().clearContent();
            resetTemporary(p);
            p.setGameMode(GameType.SPECTATOR);
            teleport(p, server.getLevel(DIMENSION), GulagPillarsArena.observer());
         }
      }

      save();
      if (data.rounds >= data.pillarsTotalRounds) {
         finish(data.pillarsWinners);
      } else {
         GulagPillarsArena.cleanup(server.getLevel(DIMENSION));
         GulagPillarsArena.invalidate();
         GulagPillarsArena.prepare(server.getLevel(DIMENSION), Layout.select(data.pillarsMap, data.rounds));
         pendingPillarRound = true;
         sync();
         announce("Reconstruyendo el siguiente mapa. Los puntos acumulados se conservan.");
      }
   }

   private static void tickPillars(long now) {
      if (pendingPillarRound) {
         if (GulagPillarsArena.ready(server.getLevel(DIMENSION))) {
            synchronizeParticipants();
            List<ServerPlayer> players = data.entrants
               .keySet()
               .stream()
               .map(idx -> server.getPlayerList().getPlayer(UUID.fromString(idx)))
               .filter(p -> p != null && authenticated(p) && p.isAlive() && managed(p) && inMap(p.level()))
               .limit(60L)
               .toList();
            if (!players.stream().anyMatch(p -> !P.hasClientLoaded(p.connection) || p.isChangingDimension())) {
               if (players.size() < 2) {
                  announce("No quedan dos participantes conectados: se cierra la clasificación actual.");
                  finish(data.pillarsWinners);
               } else {
                  data.pillarsRoster.clear();
                  players.forEach(p -> data.pillarsRoster.add(p.getUUID().toString()));
                  beginPillarRound(players, now);
               }
            }
         }
      } else if (pillarsRound != null) {
         for (UUID id : List.copyOf(pillarsRound.alive)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && authenticated(p)) {
               if (p.isSpectator() || !inMap(p.level()) || GulagPillarsArena.outside(p.position())) {
                  eliminatePillar(p, "cayó fuera de la arena");
               }
            } else if (p != null) {
               eliminatePillar(p, "se desconectó");
            } else {
               Elimination result = pillarsRound.eliminate(id, now);
               runners.remove(id);
               if (result.killer() != null) {
                  Entrant entry = (Entrant)data.entrants.get(result.killer().toString());
                  entry.points = (int)Math.min(1000000000L, (long)entry.points + data.pillarsKillPoints);
                  entry.pillarKills++;
                  save();
               }
            }
         }

         remaining = pillarsRound.seconds(now);
         if (pillarsRound.alive.size() <= ColiseoGulag.tope()) {
            completePillarRound();
         } else {
            if (pillarsRound.started(now)) {
               if (now >= pillarsRound.deadline) {
                  completePillarRound();
                  return;
               }

               if (pillarsRound.dropDue(now)) {
                  for (UUID id : pillarsRound.alive) {
                     ServerPlayer p = server.getPlayerList().getPlayer(id);
                     if (p != null) {
                        GulagPillarsLoot.give(p);
                     }
                  }
               }
            }

            if (ticks % 40 == 0) {
               ServerLevel world = server.getLevel(DIMENSION);

               for (ItemEntity entity : world.getEntitiesOfClass(ItemEntity.class, new AABB(9428.0, 72.0, 8148.0, 9517.0, 153.0, 8237.0))) {
                  entity.discard();
               }
            }

            if (ticks % 20 == 0) {
               sync();
            }
         }
      }
   }

   private static String pillarsLabel() {
      if (ColiseoGulag.activo()) {
         return ColiseoGulag.etiqueta();
      } else {
         return pendingPillarRound
            ? "Pilares · preparando mapa"
            : "Pilares · "
               + (GulagPillarsArena.layout() == null ? data.pillarsMap : GulagPillarsArena.layout().label)
               + " · "
               + data.rounds
               + "/"
               + data.pillarsTotalRounds;
      }
   }

   public static void startFloors(int seconds, int winners) {
      if (!data.collapse || !data.active || phase != Gulag.Phase.WAITING || !data.winners.isEmpty()) {
         throw new IllegalArgumentException("Usá /gulag pisos nuevo o evento, y después /gulag abrir.");
      }

      if (!opening && GulagFloorArena.ready(server.getLevel(DIMENSION))) {
         if (data.publicEvent) {
            enrollOnline();
         } else {
            enrollDead();
         }

         List<ServerPlayer> players = server.getPlayerList()
            .getPlayers()
            .stream()
            .filter(px -> data.entrants.containsKey(px.getUUID().toString()) && authenticated(px) && px.isAlive())
            .toList();
         if (players.size() < 2 || winners < 1 || winners >= players.size()) {
            throw new IllegalArgumentException("Necesitás dos participantes como mínimo y menos ganadores que participantes conectados.");
         }

         if (seconds >= 30 && seconds <= 1800) {
            List<String> missing = players.stream()
               .filter(px -> !managed(px) || !inMap(px.level()) || !P.hasClientLoaded(px.connection))
               .map(px -> px.getName().getString())
               .toList();
            if (!missing.isEmpty()) {
               throw new IllegalArgumentException("Esperá a que todos terminen de cargar el mapa: " + String.join(", ", missing));
            }

            LinkedHashMap<String, String> candidates = new LinkedHashMap();
            players.forEach(px -> candidates.put(px.getUUID().toString(), px.getName().getString()));
            GulagBets.updateRoster(server, candidates, true);
            resetRound();
            arena = GulagFloorArena.ARENA;
            phase = Gulag.Phase.FLOORS;
            remaining = seconds;
            floorCountdown = 100;
            data.collapseWinners = winners;
            data.collapseRunning = true;
            data.rounds++;
            List<Vec3> spawns = GulagFloorArena.spawns();
            Collections.shuffle(spawns);

            for (int i = 0; i < players.size(); i++) {
               ServerPlayer p = (ServerPlayer)players.get(i);
               prepareRunner(p, (Vec3)spawns.get(i % spawns.size()));
               runners.add(p.getUUID());
               floorStarts.put(p.getUUID(), p.position());
               Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
               e.playedRounds++;
               e.points = 0;
               e.tailTicks = 0;
            }

            save();
            sync();
            announce(
               "¡Piso en caída! "
                  + players.size()
                  + " participantes · "
                  + winners
                  + (winners == 1 ? " ganador." : " ganadores.")
                  + " Empieza en 5 segundos; los bloques amarillos desaparecen en 0,7 s. ¡Seguí moviéndote!"
            );
         } else {
            throw new IllegalArgumentException("Duración máxima: entre 30 y 1800 segundos.");
         }
      } else {
         throw new IllegalArgumentException("La arena todavía se está preparando.");
      }
   }

   private static void eliminateFloor(ServerPlayer p, String reason) {
      if (runners.remove(p.getUUID())) {
         floorStarts.remove(p.getUUID());
         p.setGameMode(GameType.SPECTATOR);
         P.sendOverlayMessage(p, Component.literal("Eliminado: " + reason + ". Podés observar hasta que termine la partida."));
      }
   }

   private static void tickFloors() {
      ServerLevel level = server.getLevel(DIMENSION);
      if (floorCountdown > 0) {
         for (UUID id : runners) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !authenticated(p) || !P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
               return;
            }
         }

         if (--floorCountdown % 20 == 0) {
            announce(floorCountdown == 0 ? "¡YA!" : "Empieza en " + floorCountdown / 20 + "…");
            sync();
         }
      } else {
         floorClock++;

         for (UUID id : List.copyOf(runners)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !authenticated(p)) {
               runners.remove(id);
               floorStarts.remove(id);
            } else if (!p.isSpectator() && !(p.getY() < 77.0) && !GulagFloorArena.outside(p.position())) {
               Entrant e = (Entrant)data.entrants.get(id.toString());
               e.points = floorClock / 20;
               e.tailTicks = floorClock;
               if (p.onGround()) {
                  for (double dx : new double[]{-0.28, 0.28}) {
                     for (double dz : new double[]{-0.28, 0.28}) {
                        GulagFloorArena.trigger(level, BlockPos.containing(p.getX() + dx, p.getY() - 0.05, p.getZ() + dz), floorClock);
                     }
                  }
               }
            } else {
               eliminateFloor(p, "cayó fuera de los cinco pisos");
            }
         }

         GulagFloorArena.collapseTick(level, floorClock);
         if (runners.size() <= data.collapseWinners) {
            finish(data.collapseWinners);
         } else {
            if (floorClock % 20 == 0) {
               if (--remaining <= 0) {
                  for (UUID id : runners) {
                     ServerPlayer p = server.getPlayerList().getPlayer(id);
                     if (p != null) {
                        ((Entrant)data.entrants.get(id.toString())).tailTicks = floorClock + Math.max(0, Math.min(60, (int)p.getY() - 80));
                     }
                  }

                  finish(data.collapseWinners);
                  return;
               }

               sync();
               if (floorClock % 100 == 0) {
                  save();
               }
            }
         }
      }
   }

   private static void prepareRunner(ServerPlayer p, Vec3 spawn) {
      p.closeContainer();
      p.getInventory().clearContent();
      resetTemporary(p);
      p.removeAllEffects();
      p.setGameMode(GameType.ADVENTURE);
      p.setHealth(p.getMaxHealth());
      p.getFoodData().setFoodLevel(20);
      p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
      teleport(p, mapLevel(), spawn);
      lastSafe.put(p.getUUID(), spawn);
   }

   private static boolean joinCurrentRound(ServerPlayer p) {
      String id = p.getUUID().toString();
      if (!data.pendingRoundEntries.contains(id) || data.pillars || phase == Gulag.Phase.WAITING || !data.entrants.containsKey(id)) {
         return false;
      }

      if (playing(p)) {
         data.pendingRoundEntries.remove(id);
         save();
         return true;
      }

      if (!P.hasClientLoaded(p.connection) || p.isChangingDimension()) {
         return false;
      }

      if (data.buildBattle) {
         return joinBuildBattle(p);
      }

      ServerLevel level = server.getLevel(DIMENSION);
      Vec3 spawn;
      switch (phase) {
         case HIDING:
         case HUNTING:
            spawn = safeArrival(arena);
            break;
         case TAILS: {
            List<Vec3> points = GulagTailArena.spawns(level);
            spawn = (Vec3)points.get(level.getRandom().nextInt(points.size()));
            break;
         }
         case FLOORS:
            spawn = (Vec3)IntStream.range(0, 5)
               .boxed()
               .flatMap(floor -> GulagFloorArena.spawns().stream().map(pos -> pos.add(0.0, -floor * 10, 0.0)))
               .filter(pos -> GulagFloorArena.stable(BlockPos.containing(pos).below()) && safeRoundSpawn(level, pos))
               .filter(
                  pos -> server.getPlayerList()
                     .getPlayers()
                     .stream()
                     .noneMatch(other -> other != p && playing(other) && other.position().distanceToSqr(pos) < 2.0)
               )
               .findFirst()
               .orElse(null);
            if (spawn == null) {
               return false;
            }
            break;
         case FOUNDRY:
            if (foundry == null) {
               return false;
            }

            spawn = (Vec3)GulagFoundryArena.spawns()
               .stream()
               .filter(pos -> safeRoundSpawn(level, pos))
               .filter(pos -> GulagFoundryArena.safe(pos, foundry.safe, foundry.size()))
               .min(
                  Comparator.comparingLong(
                     pos -> server.getPlayerList().getPlayers().stream().filter(other -> playing(other) && other.position().distanceToSqr(pos) < 2.0).count()
                  )
               )
               .orElse(null);
            if (spawn == null) {
               return false;
            }
            break;
         case PILLARS:
         case BUILD_BATTLE:
         case RACE:
         case LONG_RACE:
         default:
            return false;
         case POTATO: {
            List<Vec3> points = GulagPotatoArena.spawns();
            Collections.shuffle(points);
            spawn = (Vec3)points.stream().filter(pos -> safeRoundSpawn(level, pos)).findFirst().orElse(null);
            if (spawn == null) {
               return false;
            }
            break;
         }
         case DEATHMATCH:
            if (deathmatch == null) {
               return false;
            }

            refreshBetRoster();
            Entrant dmEntry = (Entrant)data.entrants.get(id);
            dmEntry.playedRounds++;
            dmEntry.points = 0;
            dmEntry.tailTicks = 0;
            dmEntry.deathmatchKills = 0;
            dmEntry.deathmatchDeaths = 0;
            runners.add(p.getUUID());
            deathmatch.fighters.put(p.getUUID(), new Fighter());
            Vec3 dmSpawn = farthestDeathmatchSpawn(p.getUUID());
            equipDeathmatchFighter(p, dmSpawn, false);
            deathmatch.markRespawned(p.getUUID());
            data.pendingRoundEntries.remove(id);
            save();
            sync();
            P.sendOverlayMessage(p, Component.literal("Te incorporaste al Duelo Orbital."));
            return true;
      }

      refreshBetRoster();
      prepareRunner(p, spawn);
      Entrant entry = (Entrant)data.entrants.get(id);
      entry.playedRounds++;
      if (phase != Gulag.Phase.HIDING && phase != Gulag.Phase.HUNTING) {
         runners.add(p.getUUID());
         floorStarts.put(p.getUUID(), spawn);
         if (phase == Gulag.Phase.TAILS) {
            data.tailRoster.add(id);
         }

         if (phase == Gulag.Phase.FLOORS) {
            entry.points = 0;
            entry.tailTicks = 0;
         }
      } else {
         hiders.add(p.getUUID());
         give(p, Items.FEATHER, "Provocar · +30 puntos / 15 s");
         p.getAttribute(Attributes.SCALE).addTransientModifier(new AttributeModifier(SCALE, -0.75, Operation.ADD_MULTIPLIED_TOTAL));
         p.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(new AttributeModifier(SPEED, -0.4, Operation.ADD_MULTIPLIED_TOTAL));
      }

      data.pendingRoundEntries.remove(id);
      save();
      sync();
      P.sendOverlayMessage(p, Component.literal("Te incorporaste a la ronda en curso."));
      return true;
   }

   private static boolean safeRoundSpawn(ServerLevel level, Vec3 pos) {
      BlockPos feet = BlockPos.containing(pos);
      return P.isSolidRender(level.getBlockState(feet.below())) && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir();
   }

   private static void setTail(ServerPlayer p, boolean value) {
      String id = p.getUUID().toString();
      if (value) {
         tails.add(p.getUUID());
         data.tailHolders.add(id);
         p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
         protectedUntil.put(p.getUUID(), tailClock + 20);
         ItemStack token = new ItemStack(Items.RABBIT_FOOT);
         token.set(DataComponents.CUSTOM_NAME, Component.literal("Cola · +1 punto por segundo"));
         p.getInventory().setItem(8, token);
      } else {
         tails.remove(p.getUUID());
         data.tailHolders.remove(id);
         p.removeEffect(MobEffects.GLOWING);
         p.getInventory().setItem(8, ItemStack.EMPTY);
      }

      P.sendOverlayMessage(p, Component.literal(value ? "§a¡Tenés la cola! Sumás puntos mientras la conserves." : "§e¡Te robaron la cola!"));
   }

   public static boolean stealTail(ServerPlayer attacker, ServerPlayer victim) {
      if (phase == Gulag.Phase.TAILS
         && attacker != victim
         && playing(attacker)
         && playing(victim)
         && authenticated(attacker)
         && authenticated(victim)
         && !attacker.isSpectator()
         && !victim.isSpectator()
         && !tails.contains(attacker.getUUID())
         && tails.contains(victim.getUUID())
         && tailClock >= (Integer)protectedUntil.getOrDefault(victim.getUUID(), 0)
         && inReach(attacker, victim)) {
         setTail(victim, false);
         setTail(attacker, true);
         send(victim, true);
         send(attacker, true);
         return true;
      } else {
         return false;
      }
   }

   private static void tickTails() {
      tailClock++;
      tails.removeIf(idx -> {
         ServerPlayer px = server.getPlayerList().getPlayer(idx);
         return px == null || !authenticated(px) || !playing(px) || px.isSpectator();
      });
      ArrayList<ServerPlayer> available = new ArrayList();

      for (UUID id : runners) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null && authenticated(p) && playing(p) && !p.isSpectator() && !tails.contains(id)) {
            available.add(p);
         }
      }

      Collections.shuffle(available);

      for (ServerPlayer p : available) {
         if (tails.size() >= data.tailCount) {
            break;
         }

         setTail(p, true);
      }

      data.tailHolders.clear();
      tails.forEach(idx -> data.tailHolders.add(idx.toString()));

      for (UUID id : tails) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         Entrant entry = (Entrant)data.entrants.get(id.toString());
         entry.tailTicks = Math.min(20000000, entry.tailTicks + 1);
         if (entry.tailTicks % 20 == 0) {
            addPoints(p, 1);
         }

         if (tailClock % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
         }
      }

      remaining = (Math.max(0, --data.tailRemainingTicks) + 19) / 20;
      if (data.tailRemainingTicks <= 0) {
         finish(data.tailWinners);
      } else {
         if (tailClock % 20 == 0) {
            sync();
            if (remaining <= 5 || remaining == 30 || remaining == 60) {
               announce(remaining == 1 ? "Queda 1 segundo." : "Quedan " + remaining + " segundos.");
            }
         }

         if (tailClock % 100 == 0) {
            save();
         }
      }
   }

   private static void give(ServerPlayer p, Item item, String name) {
      ItemStack stack = new ItemStack(item);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
      p.getInventory().setItem(0, stack);
   }

   public static boolean capture(ServerPlayer attacker, ServerPlayer victim) {
      if (phase == Gulag.Phase.HUNTING
         && playing(attacker)
         && playing(victim)
         && authenticated(attacker)
         && authenticated(victim)
         && hunters.contains(attacker.getUUID())
         && hiders.contains(victim.getUUID())
         && attacker.getMainHandItem().is(Items.STICK)
         && inReach(attacker, victim)) {
         hiders.remove(victim.getUUID());
         resetTemporary(victim);
         victim.getInventory().clearContent();
         victim.setGameMode(GameType.SPECTATOR);
         victim.level().playSound(null, victim.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35F, 1.15F);
         announce(attacker.getName().getString() + " encontró a " + victim.getName().getString() + ". Quedan " + hiders.size() + " escondidos.");
         if (hiders.isEmpty()) {
            endRound(false);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean provoke(ServerPlayer p) {
      if (phase == Gulag.Phase.HUNTING && playing(p) && hiders.contains(p.getUUID()) && authenticated(p) && !p.isSpectator()) {
         long now = server.overworld().getGameTime();
         if (now < (Long)taunts.getOrDefault(p.getUUID(), Long.MIN_VALUE)) {
            return false;
         }

         taunts.put(p.getUUID(), now + 300L);
         p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
         addPoints(p, 30);
         P.sendOverlayMessage(p, Component.literal("+30 puntos · visible durante 4 segundos"));
         save();
         return true;
      } else {
         return false;
      }
   }

   private static void addPoints(ServerPlayer p, int points) {
      Entrant e = (Entrant)data.entrants.get(p.getUUID().toString());
      if (e != null) {
         e.points = (int)Math.min(1000000000L, (long)e.points + points);
      }
   }

   private static void resetRound() {
      hunters.clear();
      hiders.clear();
      runners.clear();
      tails.clear();
      protectedUntil.clear();
      tailClock = 0;
      floorCountdown = 0;
      floorClock = 0;
      foundry = null;
      potato = null;
      race = null;

      for (GulagRaceShip ship : raceShips.values()) {
         ship.discard();
      }

      raceShips.clear();
      longRace = null;

      for (Spaceship ship : longRaceShips.values()) {
         ship.discard();
      }

      longRaceShips.clear();
      deathmatch = null;
      pillarsRound = null;
      buildBattle = null;
      pendingPillarRound = false;
      floorStarts.clear();
      taunts.clear();
      lastSafe.clear();
      data.pendingRoundEntries.clear();
      phase = Gulag.Phase.WAITING;
      remaining = 0;
      arena = null;
   }

   public static void endRound(boolean survivorsWin) {
      if (phase != Gulag.Phase.WAITING) {
         if (survivorsWin) {
            for (UUID id : List.copyOf(hiders)) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p != null && authenticated(p)) {
                  addPoints(p, 100);
               }
            }
         }

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (managed(p)) {
               resetTemporary(p);
               p.getInventory().clearContent();
               p.setGameMode(GameType.SPECTATOR);
            }
         }

         data.tailRunning = false;
         data.collapseRunning = false;
         data.foundryRunning = false;
         data.potatoRunning = false;
         data.raceRunning = false;
         data.longRaceRunning = false;
         data.deathmatchRunning = false;
         data.pillarsRunning = false;
         data.buildBattleRunning = false;
         data.tailHolders.clear();
         resetRound();
         save();
         announce(survivorsWin ? "Ronda terminada. +100 puntos para quienes sobrevivieron." : "Ronda terminada. Los puntos acumulados se conservan.");
         sync();
      }
   }

   public static List<String> finish(int count) {
      if (!data.active) {
         throw new IllegalArgumentException("No hay un gulag abierto.");
      }

      if (data.buildBattle && data.winners.isEmpty() && phase == Gulag.Phase.BUILD_BATTLE && buildBattle != null && buildBattle.stage != Stage.INTERMISSION) {
         throw new IllegalArgumentException("Terminá la votación o cancelá Build Battle antes de cerrar el resultado.");
      }

      List<String> chosen = data.winners.isEmpty() ? data.selectWinners(count) : List.copyOf(data.winners);
      data.winners.addAll(chosen);
      if (!data.publicEvent) {
         for (String id : chosen) {
            PlayerState state = Hombrosafio.instance().findPlayerState(UUID.fromString(id));
            if (state != null && state.eliminated) {
               data.pendingRevival.add(id);
            }
         }
      }

      save();
      if (phase != Gulag.Phase.WAITING) {
         endRound(false);
      }

      if (supportsBets()) {
         GulagBets.settle(server, data.winners, false);
      }

      close();
      announce(
         (
               data.publicEvent
                  ? (
                     data.buildBattle
                        ? "Ganadores de Build Battle: "
                        : (
                           data.pillars
                              ? "Ganadores de Pilares: "
                              : (
                                 data.foundry
                                    ? "Ganadores de La fundición: "
                                    : (
                                       data.potato
                                          ? "Ganadores de Papa Caliente: "
                                          : (
                                             data.race
                                                ? "Ganadores de la Carrera de naves: "
                                                : (
                                                   data.longRace
                                                      ? "Ganadores del Gran Premio Orbital: "
                                                      : (
                                                         data.deathmatch
                                                            ? "Ganadores de Duelo Orbital: "
                                                            : (data.collapse ? "Ganadores de Piso en caída: " : "Ganadores de atrapa la cola: ")
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
                  : "Ganadores del gulag: "
            )
            + String.join(", ", chosen.stream().map(idx -> ((Entrant)data.entrants.get(idx)).name).toList())
            + (data.publicEvent ? ". Los premios los entrega el administrador." : ". Recuperan su vida.")
      );
      return chosen;
   }

   public static void cancel() {
      if (opening) {
         opening = false;
         if (!data.active) {
            if (data.buildBattle) {
               GulagBuildBattleArena.invalidate();
            }

            announce("Apertura del gulag cancelada.");
            return;
         }
      }

      if (!data.active) {
         throw new IllegalArgumentException("No hay un gulag abierto.");
      }

      if (!data.winners.isEmpty()) {
         throw new IllegalArgumentException("El resultado ya está decidido. Usá /gulag finalizar " + data.winners.size() + " para completar las entregas.");
      }

      data.cancelling = true;
      save();
      if (supportsBets()) {
         GulagBets.settle(server, Set.of(), true);
      }

      close();
      announce(
         data.buildBattle
            ? (data.publicEvent ? "Build Battle cancelado. Todos regresan." : "Build Battle cancelado sin resurrecciones. Todos regresan.")
            : (
               data.pillars
                  ? (data.publicEvent ? "Evento cancelado. Todos regresan." : "Gulag cancelado sin resurrecciones. Todos regresan.")
                  : (
                     data.collapse
                        ? (data.publicEvent ? "Evento cancelado. Todos regresan." : "Gulag cancelado. Todos regresan sin otorgar resurrecciones.")
                        : (
                           data.publicEvent
                              ? "Evento cancelado. Todos regresan y las apuestas fueron devueltas."
                              : "Gulag cancelado. Todos regresan; las apuestas fueron devueltas y no se otorgaron resurrecciones."
                        )
                  )
            )
      );
   }

   private static void close() {
      ColiseoGulag.cerrar(server);
      if (data.buildBattle) {
         GulagBuildBattleArena.invalidate();
         data.buildBattleRunning = false;
      }

      if (data.pillars) {
         ServerLevel world = server.getLevel(DIMENSION);
         if (world != null) {
            GulagPillarsArena.cleanup(world);
         }

         GulagPillarsArena.invalidate();
      }

      if (data.foundry) {
         GulagFoundryArena.invalidate();
      }

      if (data.deathmatch) {
         GulagDeathmatchArena.invalidate();
      }

      data.active = false;
      data.cancelling = false;
      data.tailRunning = false;
      data.collapseRunning = false;
      data.foundryRunning = false;
      data.potatoRunning = false;
      data.raceRunning = false;
      data.longRaceRunning = false;
      data.deathmatchRunning = false;
      data.pillarsRunning = false;
      data.tailHolders.clear();
      resetRound();
      save();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (authenticated(p) && p.isAlive()) {
            restore(p);
         }
      }
   }

   private static void tick(MinecraftServer s) {
      if (s == server) {
         ticks++;
         ServerLevel tailLevel = s.getLevel(DIMENSION);
         if (tailLevel != null) {
            try {
               if (data.buildBattle && !data.cancelling) {
                  if (opening) {
                     GulagBuildBattleArena.prepare(tailLevel);
                  }

                  GulagBuildBattleArena.tick(tailLevel);
                  if (opening && GulagBuildBattleArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.pillars && !data.cancelling) {
                  if (opening) {
                     GulagPillarsArena.prepare(tailLevel, Layout.select(data.pillarsMap, 0));
                  }

                  GulagPillarsArena.buildTick(tailLevel);
                  if (opening && GulagPillarsArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.foundry && !data.cancelling) {
                  if (opening) {
                     GulagFoundryArena.prepare(tailLevel);
                  }

                  GulagFoundryArena.buildTick(tailLevel);
                  if (opening && GulagFoundryArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.potato && !data.cancelling) {
                  if (opening) {
                     GulagPotatoArena.prepare(tailLevel);
                  }

                  GulagPotatoArena.buildTick(tailLevel);
                  if (opening && GulagPotatoArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.race && !data.cancelling) {
                  if (opening) {
                     GulagRaceArena.prepare(tailLevel);
                  }

                  GulagRaceArena.buildTick(tailLevel);
                  if (opening && GulagRaceArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.longRace && !data.cancelling) {
                  ServerLevel spaceLevel = mapLevel();
                  if (spaceLevel != null) {
                     if (opening) {
                        GulagLongRaceArena.prepare(spaceLevel);
                     }

                     GulagLongRaceArena.buildTick(spaceLevel);
                     if (opening && GulagLongRaceArena.ready(spaceLevel)) {
                        opening = false;
                        openReady();
                     }
                  }
               }

               if (data.deathmatch && !data.cancelling) {
                  ServerLevel spaceLevel = mapLevel();
                  if (spaceLevel != null) {
                     if (opening) {
                        GulagDeathmatchArena.prepare(spaceLevel);
                     }

                     GulagDeathmatchArena.buildTick(spaceLevel);
                     if (opening && GulagDeathmatchArena.ready(spaceLevel)) {
                        opening = false;
                        openReady();
                     }
                  }
               }

               if (data.collapse && !data.cancelling) {
                  if (opening) {
                     GulagFloorArena.prepare(tailLevel);
                  }

                  GulagFloorArena.buildTick(tailLevel);
                  if (opening && GulagFloorArena.ready(tailLevel)) {
                     opening = false;
                     openReady();
                  }
               }

               if (data.active && data.tailTag && !GulagTailArena.ready(tailLevel)) {
                  GulagTailArena.prepare(tailLevel);
               }

               GulagTailArena.tick(tailLevel);
               if (opening
                  && !data.buildBattle
                  && !data.collapse
                  && !data.foundry
                  && !data.potato
                  && !data.race
                  && !data.longRace
                  && !data.deathmatch
                  && !data.pillars
                  && GulagTailArena.ready(tailLevel)) {
                  opening = false;
                  openReady();
               }
            } catch (RuntimeException e) {
               opening = false;
               System.err.println("[Gulag] Arena pendiente: " + e.getMessage());
            }

            if (data.active && data.tailTag && !GulagTailArena.ready(tailLevel)) {
               return;
            }
         }

         if (data.active && data.cancelling) {
            if (ticks % 100 == 0) {
               try {
                  cancel();
               } catch (RuntimeException e) {
                  System.err.println("[Gulag] Cancelación pendiente: " + e.getMessage());
               }
            }
         } else if (data.active && !data.winners.isEmpty()) {
            if (ticks % 100 == 0) {
               try {
                  finish(data.winners.size());
               } catch (RuntimeException e) {
                  System.err.println("[Gulag] Entregas pendientes: " + e.getMessage());
               }
            }
         } else {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (authenticated(p) && p.isAlive()) {
                  if (data.active) {
                     try {
                        autoEnrollConnected(p);
                     } catch (RuntimeException e) {
                        if (ticks % 100 == 0) {
                           System.err.println("[Gulag] Inscripción pendiente de " + p.getName().getString() + ": " + e.getMessage());
                        }
                        continue;
                     }

                     if (!managed(p) && data.entrants.containsKey(p.getUUID().toString())) {
                        queueRoundEntry(p.getUUID().toString());
                     }

                     if (managed(p) && inMap(p.level()) || enterSafely(p)) {
                        try {
                           joinCurrentRound(p);
                        } catch (RuntimeException e) {
                           if (ticks % 100 == 0) {
                              System.err.println("[Gulag] Incorporación pendiente de " + p.getName().getString() + ": " + e.getMessage());
                           }
                        }

                        if (data.buildBattle) {
                           tickBuilder(p);
                        } else if (!playing(p)) {
                           if (!p.isSpectator()) {
                              p.setGameMode(GameType.SPECTATOR);
                           }

                           resetTemporary(p);
                           if (!p.getInventory().isEmpty()) {
                              p.getInventory().clearContent();
                           }
                        } else {
                           if (phase == Gulag.Phase.TAILS && !lastSafe.containsKey(p.getUUID())) {
                              Entrant entry = (Entrant)data.entrants.get(p.getUUID().toString());
                              if (entry.playedRounds == 0) {
                                 entry.playedRounds = 1;
                              }

                              List<Vec3> points = GulagTailArena.spawns(tailLevel);
                              prepareRunner(p, (Vec3)points.get(tailLevel.getRandom().nextInt(points.size())));
                              if (tails.contains(p.getUUID())) {
                                 setTail(p, true);
                              }
                           }

                           if (phase == Gulag.Phase.DEATHMATCH && deathmatch != null && !deathmatch.activeFighter(p.getUUID())) {
                              if (!p.isSpectator()) {
                                 p.setGameMode(GameType.SPECTATOR);
                              }

                              p.fallDistance = (float)(0.0);
                              p.clearFire();
                           } else {
                              GameType desired = phase == Gulag.Phase.PILLARS ? GameType.SURVIVAL : GameType.ADVENTURE;
                              if (p.gameMode.getGameModeForPlayer() != desired) {
                                 p.setGameMode(desired);
                              }

                              if (phase != Gulag.Phase.PILLARS) {
                                 p.getFoodData().setFoodLevel(20);
                                 p.clearFire();
                              }

                              if (phase == Gulag.Phase.HIDING && hunters.contains(p.getUUID())) {
                                 Vec3 anchor = (Vec3)lastSafe.get(p.getUUID());
                                 p.setDeltaMovement(Vec3.ZERO);
                                 if (p.position().distanceToSqr(anchor) > 0.001) {
                                    teleport(p, s.getLevel(DIMENSION), anchor);
                                 }
                              } else if (phase == Gulag.Phase.PILLARS) {
                                 if (pillarsRound != null && !pillarsRound.started(System.nanoTime()) && P.hasClientLoaded(p.connection)) {
                                    Vec3 start = (Vec3)floorStarts.get(p.getUUID());
                                    if (start != null && p.position().distanceToSqr(start) > 0.04) {
                                       teleport(p, s.getLevel(DIMENSION), start);
                                    }
                                 }

                                 if (ticks % 20 == 0) {
                                    normalizePillarHealth(p, false);
                                 }
                              } else if (phase == Gulag.Phase.FOUNDRY) {
                                 if (foundry != null
                                    && foundry.stage == ar.hombrosafio.gulag.GulagFoundryRound.Stage.COUNTDOWN
                                    && P.hasClientLoaded(p.connection)) {
                                    Vec3 start = (Vec3)floorStarts.get(p.getUUID());
                                    if (start != null && p.position().distanceToSqr(start) > 0.04) {
                                       teleport(p, s.getLevel(DIMENSION), start);
                                    }
                                 }
                              } else if (phase == Gulag.Phase.POTATO) {
                                 if (potato != null && potato.wave == 0 && P.hasClientLoaded(p.connection)) {
                                    Vec3 start = (Vec3)floorStarts.get(p.getUUID());
                                    if (start != null && p.position().distanceToSqr(start) > 0.04) {
                                       teleport(p, s.getLevel(DIMENSION), start);
                                    }
                                 }
                              } else if (phase == Gulag.Phase.RACE || phase == Gulag.Phase.LONG_RACE) {
                                 p.fallDistance = (float)(0.0);
                              } else if (phase == Gulag.Phase.DEATHMATCH) {
                                 p.fallDistance = (float)(0.0);
                              } else if (phase == Gulag.Phase.FLOORS) {
                                 if (floorCountdown > 0) {
                                    Vec3 start = (Vec3)floorStarts.get(p.getUUID());
                                    if (start != null && p.position().distanceToSqr(start) > 0.04) {
                                       teleport(p, s.getLevel(DIMENSION), start);
                                    }
                                 }
                              } else if (arena != null) {
                                 double dx = p.getX() - arena.x;
                                 double dz = p.getZ() - arena.z;
                                 if (phase == Gulag.Phase.TAILS
                                    ? GulagTailArena.contains(p.position())
                                    : !(dx * dx + dz * dz > arena.radius * arena.radius) && !(p.getY() < P.getMinY(s.getLevel(DIMENSION)) + 2)) {
                                    if (p.onGround()) {
                                       lastSafe.put(p.getUUID(), p.position());
                                    }
                                 } else {
                                    teleport(p, s.getLevel(DIMENSION), (Vec3)lastSafe.get(p.getUUID()));
                                 }
                              }
                           }
                        }
                     }
                  } else if (data.returns.containsKey(p.getUUID().toString())) {
                     try {
                        restore(p);
                     } catch (RuntimeException e) {
                        if (ticks % 100 == 0) {
                           System.err.println("[Gulag] Devolución pendiente de " + p.getName().getString() + ": " + e.getMessage());
                        }
                     }
                  }
               }
            }

            if (data.active) {
               if (phase == Gulag.Phase.BUILD_BATTLE) {
                  try {
                     tickBuildBattle(System.nanoTime());
                  } catch (RuntimeException e) {
                     data.cancelling = true;
                     System.err.println("[Gulag] Build Battle interrumpido; se devolverán los inventarios: " + e.getMessage());
                  }
               } else if (phase == Gulag.Phase.PILLARS) {
                  tickPillars(System.nanoTime());
               } else if (phase == Gulag.Phase.FOUNDRY) {
                  tickFoundry(System.nanoTime());
               } else if (phase == Gulag.Phase.POTATO) {
                  tickPotato();
               } else if (phase == Gulag.Phase.RACE) {
                  tickRace();
               } else if (phase == Gulag.Phase.LONG_RACE) {
                  tickLongRace();
               } else if (phase == Gulag.Phase.DEATHMATCH) {
                  tickDeathmatch();
               } else if (phase == Gulag.Phase.FLOORS) {
                  tickFloors();
               } else if (phase == Gulag.Phase.TAILS) {
                  try {
                     tickTails();
                  } catch (RuntimeException e) {
                     System.err.println("[Gulag] No se pudo completar la ronda: " + e.getMessage());
                  }
               } else {
                  if (ticks % 20 == 0) {
                     if (phase != Gulag.Phase.WAITING) {
                        hiders.removeIf(idx -> {
                           ServerPlayer px = s.getPlayerList().getPlayer(idx);
                           return px == null || !authenticated(px);
                        });
                        hunters.removeIf(idx -> {
                           ServerPlayer px = s.getPlayerList().getPlayer(idx);
                           return px == null || !authenticated(px);
                        });
                        if (!hiders.isEmpty() && !hunters.isEmpty()) {
                           if (phase == Gulag.Phase.HUNTING) {
                              for (UUID id : hiders) {
                                 ServerPlayer p = s.getPlayerList().getPlayer(id);
                                 if (p != null) {
                                    addPoints(p, 1);
                                 }
                              }
                           }

                           if (--remaining <= 0) {
                              if (phase != Gulag.Phase.HIDING) {
                                 endRound(true);
                              } else {
                                 phase = Gulag.Phase.HUNTING;
                                 remaining = huntSeconds;

                                 for (UUID id : hunters) {
                                    ServerPlayer p = s.getPlayerList().getPlayer(id);
                                    if (p != null) {
                                       p.removeEffect(MobEffects.BLINDNESS);
                                    }
                                 }

                                 announce("¡Empieza la cacería!");
                              }
                           } else if (phase == Gulag.Phase.HUNTING) {
                              if (remaining % 60 == 5 || remaining == 30) {
                                 announce("Radar: en 5 segundos los escondidos brillarán durante 4 segundos.");
                              }

                              if (remaining % 60 == 0 || remaining == 25) {
                                 for (UUID id : hiders) {
                                    ServerPlayer p = s.getPlayerList().getPlayer(id);
                                    if (p != null) {
                                       p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
                                    }
                                 }
                              }
                           }
                        } else {
                           endRound(false);
                        }
                     }

                     sync();
                     if (ticks % 100 == 0) {
                        save();
                     }
                  }
               }
            }
         }
      }
   }

   private static void announce(String message) {
      if ((message = ColiseoGulag.texto(message)) != null) {
         if (server != null) {
            server.getPlayerList()
               .broadcastSystemMessage(
                  Component.literal(
                     (
                           data.publicEvent
                              ? (
                                 data.buildBattle
                                    ? "§d[Build Battle] §f"
                                    : (
                                       data.pillars
                                          ? ColiseoGulag.prefijo("§e[Pilares] §f")
                                          : (
                                             data.foundry
                                                ? "§6[Fundición] §f"
                                                : (
                                                   data.potato
                                                      ? "§c[Papa] §f"
                                                      : (
                                                         data.race
                                                            ? "§a[Carrera] §f"
                                                            : (
                                                               data.longRace
                                                                  ? "§b[Gran Premio] §f"
                                                                  : (
                                                                     data.deathmatch
                                                                        ? "§3[Duelo Orbital] §f"
                                                                        : (data.collapse ? "§d[Pisos] §f" : "§b[Colas] §f")
                                                                  )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              )
                              : "§b[Gulag] §f"
                        )
                        + message
                  ),
                  false
               );
         }
      }
   }

   public static String status() {
      return data.buildBattle
         ? ColiseoGulag.estado(
            (opening ? "Preparando Build Battle: " + GulagBuildBattleArena.progress() + "%" : (data.active ? buildLabel() : "Build Battle cerrado"))
               + " · Ronda "
               + data.buildBattleRound
               + "/"
               + data.buildBattleRounds
               + " · Tema: "
               + data.buildBattleTheme
               + " · "
               + remaining
               + " s · "
               + data.entrants.size()
               + " participantes"
         )
         : ColiseoGulag.estado(
            (
                  opening
                     ? "Preparando arena"
                        + (
                           data.foundry
                              ? " " + GulagFoundryArena.progress() + "%"
                              : (
                                 data.potato
                                    ? " " + GulagPotatoArena.progress() + "%"
                                    : (
                                       data.race
                                          ? " " + GulagRaceArena.progress() + "%"
                                          : (
                                             data.longRace
                                                ? " " + GulagLongRaceArena.progress() + "%"
                                                : (
                                                   data.deathmatch
                                                      ? " " + GulagDeathmatchArena.progress() + "%"
                                                      : (data.collapse ? " " + GulagFloorArena.progress() + "%" : "")
                                                )
                                          )
                                    )
                              )
                        )
                     : (data.active ? "Abierto" : "Cerrado")
               )
               + " · "
               + (data.publicEvent ? "Evento público · " : "")
               + (
                  data.pillars
                     ? "Pilares · " + data.pillarsMap
                     : (
                        data.foundry
                           ? "La fundición"
                           : (
                              data.potato
                                 ? "Papa Caliente"
                                 : (
                                    data.race
                                       ? "Carrera de naves"
                                       : (
                                          data.longRace
                                             ? "Carrera larga " + longRaceMapLabel()
                                             : (
                                                data.deathmatch
                                                   ? "Duelo Orbital " + deathmatchMapLabel()
                                                   : (data.collapse ? "Piso en caída" : (data.tailTag ? "Atrapa la cola" : "Escondite"))
                                             )
                                       )
                                 )
                           )
                     )
               )
               + " · "
               + data.entrants.size()
               + " participantes · "
               + (
                  phase == Gulag.Phase.PILLARS
                     ? pillarsLabel() + " · " + remaining + " s · " + runners.size() + " en pie"
                     : (
                        phase == Gulag.Phase.FOUNDRY
                           ? foundryLabel() + " · " + remaining + " s · " + runners.size() + " en pie"
                           : (
                              phase == Gulag.Phase.RACE
                                 ? raceLabel() + " · " + remaining + " s · " + runners.size() + " pilotos"
                                 : (
                                    phase == Gulag.Phase.LONG_RACE
                                       ? longRaceLabel() + " · " + remaining + " s · " + runners.size() + " pilotos"
                                       : (
                                          phase == Gulag.Phase.DEATHMATCH
                                             ? deathmatchLabel() + " · " + remaining + " s · " + runners.size() + " en pie"
                                             : (
                                                phase == Gulag.Phase.FLOORS
                                                   ? remaining + " s · " + runners.size() + " en pie"
                                                   : (phase == Gulag.Phase.TAILS ? remaining + " s · " + tails.size() + " colas" : "en espera")
                                             )
                                       )
                                 )
                           )
                     )
               )
               + " · "
               + data.returns.size()
               + " regresos pendientes"
         );
   }

   private static String raceRole(ServerPlayer p) {
      if (race != null && runners.contains(p.getUUID())) {
         Racer r = (Racer)race.racers.get(p.getUUID());
         if (r == null) {
            return "Espectador";
         }

         if (r.finished()) {
            return "Llegaste " + r.place + "°";
         }

         int place = 1;
         List<Entry<String, Entrant>> ranking = data.ranking();

         for (int i = 0; i < ranking.size(); i++) {
            if (((String)((Entry)ranking.get(i)).getKey()).equals(p.getUUID().toString())) {
               place = i + 1;
               break;
            }
         }

         return "Vuelta " + race.lap(r) + "/" + race.laps + " · " + place + "°";
      } else {
         return "Espectador";
      }
   }

   private static void sync() {
      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (authenticated(p)) {
            send(p, data.active);
         }
      }
   }

   private static void send(ServerPlayer p, boolean visible) {
      if (ServerPlayNetworking.canSend(p, GulagPayload.TYPE)) {
         if (!visible) {
            ServerPlayNetworking.send(p, GulagPayload.NONE);
         } else {
            List<Entry<String, Entrant>> ranking = data.ranking();
            List<Row> rows = ranking.stream()
               .limit(15L)
               .map(
                  e -> new Row(
                     UUID.fromString((String)e.getKey()),
                     ((Entrant)e.getValue()).name,
                     ((Entrant)e.getValue()).points,
                     server.getPlayerList().getPlayer(UUID.fromString((String)e.getKey())) != null,
                     data.winners.contains(e.getKey())
                  )
               )
               .toList();
            int rank = 0;
            int points = 0;

            for (int i = 0; i < ranking.size(); i++) {
               if (((String)((Entry)ranking.get(i)).getKey()).equals(p.getUUID().toString())) {
                  rank = i + 1;
                  points = ((Entrant)((Entry)ranking.get(i)).getValue()).points;
               }
            }

            String var10000;
            if (data.buildBattle) {
               if (buildBattle == null) {
                  var10000 = "Espectador";
               } else {
                  switch (buildBattle.stage) {
                     case PREPARING:
                        var10000 = "Preparando";
                        break;
                     case BUILDING:
                        var10000 = buildBattle.plots.containsKey(p.getUUID()) ? "Constructor" : "Espectador";
                        break;
                     case VOTING:
                        var10000 = "Votá 1–5";
                        break;
                     case INTERMISSION:
                        var10000 = "Entre rondas";
                        break;
                     default:
                        throw new MatchException(null, null);
                  }
               }
            } else {
               var10000 = phase == Gulag.Phase.RACE
                  ? raceRole(p)
                  : (
                     phase == Gulag.Phase.LONG_RACE
                        ? longRaceRole(p)
                        : (
                           phase == Gulag.Phase.DEATHMATCH
                              ? deathmatchRole(p)
                              : (
                                 phase == Gulag.Phase.POTATO
                                    ? (
                                       !runners.contains(p.getUUID())
                                          ? "Espectador"
                                          : (potato != null && potato.holders.contains(p.getUUID()) ? "¡Con papa!" : "Sin papa")
                                    )
                                    : (
                                       phase != Gulag.Phase.FLOORS && phase != Gulag.Phase.FOUNDRY && phase != Gulag.Phase.PILLARS
                                          ? (
                                             runners.contains(p.getUUID())
                                                ? (tails.contains(p.getUUID()) ? "Con cola" : "Sin cola")
                                                : (hunters.contains(p.getUUID()) ? "Cazador" : (hiders.contains(p.getUUID()) ? "Escondido" : "Espectador"))
                                          )
                                          : (runners.contains(p.getUUID()) ? "En pie" : "Espectador")
                                    )
                              )
                        )
                  );
            }

            String role = var10000;
            ServerPlayNetworking.send(
               p,
               new GulagPayload(
                  true,
                  data.buildBattle
                     ? buildLabel()
                     : (
                        phase == Gulag.Phase.PILLARS
                           ? pillarsLabel()
                           : (
                              phase == Gulag.Phase.FOUNDRY
                                 ? foundryLabel()
                                 : (
                                    phase == Gulag.Phase.POTATO
                                       ? potatoLabel()
                                       : (
                                          phase == Gulag.Phase.RACE
                                             ? raceLabel()
                                             : (
                                                phase == Gulag.Phase.LONG_RACE
                                                   ? longRaceLabel()
                                                   : (
                                                      phase == Gulag.Phase.DEATHMATCH
                                                         ? deathmatchLabel()
                                                         : (
                                                            phase == Gulag.Phase.FLOORS
                                                               ? "Piso en caída"
                                                               : (
                                                                  phase == Gulag.Phase.TAILS
                                                                     ? "Atrapa la cola"
                                                                     : (
                                                                        phase == Gulag.Phase.WAITING
                                                                           ? "Esperando inicio"
                                                                           : (phase == Gulag.Phase.HIDING ? "A esconderse" : "Cacería")
                                                                     )
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           )
                     ),
                  data.buildBattle ? "Tema: " + data.buildBattleTheme : (arena == null ? "" : arena.name),
                  remaining,
                  data.rounds,
                  data.buildBattle
                     ? runners.size()
                     : (
                        phase != Gulag.Phase.FLOORS
                              && phase != Gulag.Phase.FOUNDRY
                              && phase != Gulag.Phase.POTATO
                              && phase != Gulag.Phase.RACE
                              && phase != Gulag.Phase.LONG_RACE
                              && phase != Gulag.Phase.DEATHMATCH
                              && phase != Gulag.Phase.PILLARS
                           ? (phase == Gulag.Phase.TAILS ? tails.size() : hiders.size())
                           : runners.size()
                     ),
                  role,
                  rank,
                  points,
                  rows,
                  data.buildBattle && buildBattle != null ? List.copyOf(buildBattle.plots.keySet()) : List.copyOf(hiders)
               )
            );
         }
      }
   }

   public record Arena(String name, double x, double y, double z, int radius, String description) {
   }

   public enum Phase {
      WAITING,
      HIDING,
      HUNTING,
      TAILS,
      FLOORS,
      FOUNDRY,
      PILLARS,
      BUILD_BATTLE,
      POTATO,
      RACE,
      LONG_RACE,
      DEATHMATCH;
   }
}
