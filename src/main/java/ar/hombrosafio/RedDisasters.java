package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.jurasico.JurassicWorld;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.space.RedPlanetWorld;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.LevelResource;

public final class RedDisasters {
   public static final int PREPARE_TICKS = 3600;
   public static final int RADIUS = 1500;
   public static final int MOUNTAIN_TICKS = 6000;
   private static final ExplosionDamageCalculator TERRAIN_BLAST = new ExplosionDamageCalculator() {
      public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
         return false;
      }

      public float getKnockbackMultiplier(Entity entity) {
         return 0.0F;
      }

      public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, FluidState fluid) {
         if (level instanceof Level world && !world.hasChunkAt(pos)) {
            return Optional.of(3600000.0F);
         } else {
            return block.is(RedDisasters.BOMB) ? Optional.of(0.0F) : super.getBlockExplosionResistance(explosion, level, pos, block, fluid);
         }
      }

      public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, float power) {
         return !block.is(RedDisasters.BOMB);
      }
   };
   public static DisasterBombBlock BOMB;
   public static MenuType<DisasterBombMenu> MENU;
   public static SimpleParticleType ACID_DROP;
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path file;
   private static RedDisasters.Saved state = new RedDisasters.Saved();
   private static int ticks;
   static long lastClockNanos;
   private static long clockRemainder;
   private static ServerBossEvent jurassicBar;
   private static ServerBossEvent glebaBar;
   private static ServerBossEvent limboBar;
   private static ServerBossEvent biomeBar;
   private static ServerBossEvent bombBar;
   private static ServerBossEvent mountainBar;
   private static final Map<ServerPlayer, Long> noticeAfter = new WeakHashMap();

   private RedDisasters() {
   }

   static ResourceLocation id(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", name);
   }

   static ResourceKey<DamageType> damageKey(String name) {
      return ResourceKey.create(Registries.DAMAGE_TYPE, id(name));
   }

   static boolean owns(RouletteRevilMoment m) {
      return m == RouletteRevilMoment.JURASSIC_EXODUS
         || exodus(m)
         || m == RouletteRevilMoment.NUCLEAR_BOMBS
         || m == RouletteRevilMoment.ACID_RAIN
         || m == RouletteRevilMoment.TARGET_BIOME;
   }

   public static void register() {
      BOMB = (DisasterBombBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         id("event_nuclear_bomb"),
         new DisasterBombBlock(
            Properties.of()
               .setId(ResourceKey.create(Registries.BLOCK, id("event_nuclear_bomb")))
               .strength(-1.0F, 3600000.0F)
               .noLootTable()
               .pushReaction(PushReaction.BLOCK)
               .lightLevel(s -> s.getValue(DisasterBombBlock.STATUS) == 0 ? 8 : 2)
               .sound(SoundType.METAL)
         )
      );
      MENU = (MenuType<DisasterBombMenu>)Registry.register(
         BuiltInRegistries.MENU, id("disaster_bomb"), new MenuType(DisasterBombMenu::new, FeatureFlagSet.of())
      );
      ACID_DROP = (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("acid_drop"), FabricParticleTypes.simple());
      PayloadTypeRegistry.playS2C().register(AcidRainPayload.TYPE, AcidRainPayload.CODEC);
      ServerLifecycleEvents.SERVER_STARTED.register(RedDisasters::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         refreshTimers(System.nanoTime());
         save();
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         clearBars();
         state = new RedDisasters.Saved();
         ticks = 0;
         file = null;
         noticeAfter.clear();
      });
      ServerTickEvents.END_SERVER_TICK.register(RedDisasters::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(h, sender, s) -> {
         syncRain(h.player);
         updateBars(s);
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> {
         release(h.player.getUUID());
         removeViewer(h.player);
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, p, pos, block, entity) -> !block.is(BOMB));
   }

   static boolean exodus(RouletteRevilMoment m) {
      return m == RouletteRevilMoment.GLEBA_EXODUS || m == RouletteRevilMoment.LIMBO_EXODUS || m == RouletteRevilMoment.MOUNTAIN;
   }

   static void configureExodus(RouletteRevilMoment m, int ticks) {
      if (m == RouletteRevilMoment.GLEBA_EXODUS) {
         state.glebaTotal = ticks;
      } else if (m == RouletteRevilMoment.MOUNTAIN) {
         state.mountainTotal = ticks;
      } else {
         state.limboTotal = ticks;
      }
   }

   static String withMinutes(RouletteRevilMoment m, String text, int minutes) {
      return text.replace(m == RouletteRevilMoment.MOUNTAIN ? "5 minutos" : "3 minutos", minutes + (minutes == 1 ? " minuto" : " minutos"));
   }

   static String exodusDescription(RouletteRevilMoment m, int ticks) {
      return withMinutes(m, m.description, ticks / 1200);
   }

   static void configureBiome(String biome, int ticks) {
      state.biome = biome;
      state.biomeTotal = ticks;
   }

   static String biomeDescription() {
      return "El Momento Micosafío exige llegar al bioma "
         + state.biome
         + " en "
         + state.biomeTotal / 20
         + " segundos. Después del plazo, estar fuera causa 2 corazones de daño por segundo ignorando armadura. Permanecé en ese bioma hasta que finalice el cambio.";
   }

   static boolean activate(MinecraftServer server, RouletteRevilMoment moment) {
      refreshTimers(System.nanoTime());
      if (moment == RouletteRevilMoment.JURASSIC_EXODUS) {
         state.jurassicRemaining = 3600;
      }

      if (moment == RouletteRevilMoment.GLEBA_EXODUS) {
         state.glebaRemaining = state.glebaTotal;
      }

      if (moment == RouletteRevilMoment.LIMBO_EXODUS) {
         state.limboRemaining = state.limboTotal;
      }

      if (moment == RouletteRevilMoment.MOUNTAIN) {
         state.mountainRemaining = state.mountainTotal;
      }

      if (moment == RouletteRevilMoment.TARGET_BIOME) {
         state.biomeRemaining = state.biomeTotal;
      }

      if (moment == RouletteRevilMoment.NUCLEAR_BOMBS) {
         List<RedDisasters.Bomb> planned = planBombs(server);
         if (planned.size() != 3) {
            server.getPlayerList()
               .broadcastSystemMessage(
                  Component.literal("No se pudieron ubicar las tres bombas en terreno cargado y seguro. Reintentá con jugadores en el Overworld.")
                     .withStyle(ChatFormatting.RED),
                  false
               );
            return false;
         }

         state.bombs = planned;

         for (RedDisasters.Bomb b : state.bombs) {
            server.overworld().setBlock(b.pos(), BOMB.defaultBlockState(), 3);
            announce(server, "Bomba " + b.number + " · Overworld: X " + b.x + " Y " + b.y + " Z " + b.z + " · 3 minutos para desactivarla.");
         }
      }

      if (moment == RouletteRevilMoment.ACID_RAIN) {
         syncRainAll(server);
      }

      updateBars(server);
      save();
      return true;
   }

   static void finish(MinecraftServer server, RouletteRevilMoment moment) {
      if (moment == RouletteRevilMoment.JURASSIC_EXODUS) {
         state.jurassicRemaining = 0;
         if (jurassicBar != null) {
            jurassicBar.removeAllPlayers();
         }

         jurassicBar = null;
      }

      if (moment == RouletteRevilMoment.GLEBA_EXODUS) {
         state.glebaRemaining = 0;
         if (glebaBar != null) {
            glebaBar.removeAllPlayers();
         }

         glebaBar = null;
      }

      if (moment == RouletteRevilMoment.LIMBO_EXODUS) {
         state.limboRemaining = 0;
         if (limboBar != null) {
            limboBar.removeAllPlayers();
         }

         limboBar = null;
      }

      if (moment == RouletteRevilMoment.MOUNTAIN) {
         state.mountainRemaining = 0;
         if (mountainBar != null) {
            mountainBar.removeAllPlayers();
         }

         mountainBar = null;
      }

      if (moment == RouletteRevilMoment.TARGET_BIOME) {
         state.biomeRemaining = 0;
         if (biomeBar != null) {
            biomeBar.removeAllPlayers();
         }

         biomeBar = null;
      }

      if (moment == RouletteRevilMoment.ACID_RAIN) {
         syncRainAll(server);
      }

      if (moment == RouletteRevilMoment.NUCLEAR_BOMBS) {
         for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            if (p.containerMenu instanceof DisasterBombMenu) {
               p.closeContainer();
            }
         }

         state.cleanup.addAll(state.bombs);
         state.bombs = new ArrayList();
         cleanup(server);
         if (bombBar != null) {
            bombBar.removeAllPlayers();
         }

         bombBar = null;
      }

      save();
   }

   private static List<RedDisasters.Bomb> planBombs(MinecraftServer server) {
      ServerLevel level = server.overworld();
      RandomSource random = level.getRandom();
      ArrayList<BlockPos> anchors = new ArrayList();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (p.level() == level && eligible(p)) {
            anchors.add(p.blockPosition());
         }
      }

      if (anchors.isEmpty()) {
         anchors.add(P.getRespawnData(level).pos());
      }

      ArrayList<RedDisasters.Bomb> result = new ArrayList();

      for (int i = 0; i < 240 && result.size() < 3; i++) {
         BlockPos anchor = (BlockPos)anchors.get(random.nextInt(anchors.size()));
         double angle = random.nextDouble() * Math.PI * 2.0;
         int distance = 24 + random.nextInt(65);
         int x = anchor.getX() + (int)(Math.cos(angle) * distance);
         int z = anchor.getZ() + (int)(Math.sin(angle) * distance);
         BlockPos horizontal = new BlockPos(x, anchor.getY(), z);
         if (level.hasChunkAt(horizontal)) {
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isOutsideBuildHeight(pos)
               && level.getWorldBorder().isWithinBounds(pos)
               && level.getBlockState(pos).isAir()
               && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
               && !result.stream().anyMatch(bx -> Math.hypot(bx.x - x, bx.z - z) < 24.0)) {
               RedDisasters.Bomb b = new RedDisasters.Bomb();
               b.number = result.size() + 1;
               b.x = x;
               b.y = y;
               b.z = z;

               for (int a = 3; a > 0; a--) {
                  int j = random.nextInt(a + 1);
                  int temp = b.right[a];
                  b.right[a] = b.right[j];
                  b.right[j] = temp;
               }

               result.add(b);
            }
         }
      }

      return result;
   }

   static void refreshTimers(long nowNanos) {
      if (lastClockNanos == 0L) {
         lastClockNanos = nowNanos;
      } else {
         long elapsed = Math.max(0L, nowNanos - lastClockNanos) + clockRemainder;
         lastClockNanos = nowNanos;
         long steps = elapsed / 50000000L;
         clockRemainder = elapsed % 50000000L;
         if (steps != 0L) {
            state.jurassicRemaining = (int)Math.max(0L, state.jurassicRemaining - steps);
            state.glebaRemaining = (int)Math.max(0L, state.glebaRemaining - steps);
            state.limboRemaining = (int)Math.max(0L, state.limboRemaining - steps);
            state.mountainRemaining = (int)Math.max(0L, state.mountainRemaining - steps);
            state.biomeRemaining = (int)Math.max(0L, state.biomeRemaining - steps);

            for (RedDisasters.Bomb b : state.bombs) {
               if (b.status == 0) {
                  b.remaining = (int)Math.max(0L, b.remaining - steps);
               }
            }
         }
      }
   }

   static void tick(MinecraftServer server) {
      tick(server, System.nanoTime());
   }

   static void tick(MinecraftServer server, long nowNanos) {
      refreshTimers(nowNanos);
      ticks++;
      boolean changed = true;
      ArrayList<RedDisasters.Bomb> due = new ArrayList();
      if (RouletteRevilMoments.isActive(RouletteRevilMoment.NUCLEAR_BOMBS)) {
         for (RedDisasters.Bomb b : List.copyOf(state.bombs)) {
            if (b.status == 0 && b.remaining <= 0) {
               detonate(server, b, null);
               changed = true;
            } else if (b.status == 2 && --b.radiationDelay <= 0) {
               b.radiationDelay = 20;
               due.add(b);
            }
         }
      }

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (eligible(p)) {
            if (ticks % 20 == 0) {
               if (RouletteRevilMoments.isActive(RouletteRevilMoment.JURASSIC_EXODUS)
                  && state.jurassicRemaining == 0
                  && !p.level().dimension().equals(JurassicWorld.DIMENSION)) {
                  hurt(p, "revil_jurassic_exodus", 8.0F);
               }

               if (missed(p, RouletteRevilMoment.GLEBA_EXODUS, state.glebaRemaining, RedPlanetWorld.KEY)) {
                  hurt(p, "revil_gleba_exodus", 8.0F);
               }

               if (missed(p, RouletteRevilMoment.LIMBO_EXODUS, state.limboRemaining, Limbo.DIMENSION)) {
                  hurt(p, "revil_limbo_exodus", 8.0F);
               }

               if (RouletteRevilMoments.isActive(RouletteRevilMoment.TARGET_BIOME)
                  && state.biomeRemaining == 0
                  && !p.level().getBiome(p.blockPosition()).is(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(state.biome)))) {
                  hurt(p, "revil_biome", 4.0F);
               }
            }

            if (ticks % 8 == 0 && RouletteRevilMoments.isActive(RouletteRevilMoment.ACID_RAIN) && p.level().dimension().equals(Level.OVERWORLD) && exposed(p)) {
               hurt(p, "revil_acid_rain", 2.0F);
            }

            if (!due.isEmpty() && p.level() == server.overworld() && due.stream().anyMatch(b -> inRadius(p, b))) {
               hurt(p, "revil_radiation", 2.0F);
            }
         }
      }

      if (ticks % 20 == 0) {
         cleanup(server);
         syncBombBlocks(server);
         updateBars(server);
         if (changed || !state.bombs.isEmpty()) {
            save();
         }
      }
   }

   private static boolean missed(ServerPlayer p, RouletteRevilMoment m, int remaining, ResourceKey<Level> destination) {
      return RouletteRevilMoments.isActive(m) && remaining == 0 && !p.level().dimension().equals(destination) && !Gulag.temporaryInventory(p);
   }

   static boolean eligible(ServerPlayer p) {
      return p.isAlive() && !p.isSpectator() && !p.isCreative() && !p.hasDisconnected() && AuthManager.getInstance().isAuthenticated(p);
   }

   static boolean exposed(ServerPlayer p) {
      return exposed(p.level(), BlockPos.containing(p.getX(), p.getEyeY(), p.getZ()));
   }

   public static boolean exposed(Level level, BlockPos eye) {
      return level.hasChunkAt(eye) && eye.getY() >= level.getHeight(Types.MOTION_BLOCKING, eye.getX(), eye.getZ());
   }

   static void hurt(ServerPlayer p, String type, float amount) {
      P.hurtServer(p, p.level(), new DamageSource(p.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(damageKey(type))), amount);
   }

   static boolean inRadius(ServerPlayer p, RedDisasters.Bomb b) {
      double dx = p.getX() - (b.x + 0.5);
      double dz = p.getZ() - (b.z + 0.5);
      return dx * dx + dz * dz <= 2250000.0;
   }

   static void detonate(MinecraftServer server, RedDisasters.Bomb b, ServerPlayer actor) {
      if (b.status == 0) {
         b.status = 2;
         b.remaining = 0;
         b.radiationDelay = 20;
         b.viewer = null;
         save();
         announce(
            server,
            actor == null
               ? "La bomba " + b.number + " explotó al agotarse el tiempo."
               : actor.getName().getString() + " hizo explotar la bomba " + b.number + "."
         );
         ServerLevel level = server.overworld();
         level.explode(
            null,
            null,
            TERRAIN_BLAST,
            b.x + 0.5,
            b.y + 0.5,
            b.z + 0.5,
            6.0F,
            false,
            ExplosionInteraction.BLOCK,
            ParticleTypes.EXPLOSION,
            ParticleTypes.EXPLOSION_EMITTER,
            WeightedList.builder().add(new ExplosionParticleInfo(ParticleTypes.LARGE_SMOKE, 0.35F, 0.6F)).build(),
            SoundEvents.GENERIC_EXPLODE
         );

         for (ServerPlayer listener : server.getPlayerList().getPlayers()) {
            if (listener.level() == level && inRadius(listener, b)) {
               listener.connection
                  .send(
                     new ClientboundSoundPacket(
                        SoundEvents.GENERIC_EXPLODE,
                        SoundSource.BLOCKS,
                        listener.getX(),
                        listener.getEyeY(),
                        listener.getZ(),
                        2.0F,
                        0.65F,
                        level.getRandom().nextLong()
                     )
                  );
            }
         }

         level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, b.x + 0.5, b.y + 1, b.z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
         level.sendParticles(ParticleTypes.LARGE_SMOKE, b.x + 0.5, b.y + 2, b.z + 0.5, 24, 3.0, 4.0, 3.0, 0.05);

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (eligible(p) && p.level() == level && inRadius(p, b)) {
               hurt(p, "revil_nuclear_blast", 40.0F);
            }
         }

         closeBombMenus(server, b);
         syncBombBlock(level, b);
         updateBars(server);
      }
   }

   static void defuse(MinecraftServer server, RedDisasters.Bomb b, ServerPlayer actor) {
      if (b.status == 0) {
         b.status = 1;
         b.viewer = null;
         save();
         announce(server, actor.getName().getString() + " apagó la bomba " + b.number + ".");
         server.overworld().playSound(null, b.pos(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0F, 0.7F);
         closeBombMenus(server, b);
         syncBombBlock(server.overworld(), b);
         updateBars(server);
         if (state.bombs.size() == 3 && state.bombs.stream().allMatch(bomb -> bomb.status == 1)) {
            announce(server, "¡Las tres bombas fueron desactivadas! El peligro nuclear terminó.");
            RouletteRevilMoments.finish(server, RouletteRevilMoment.NUCLEAR_BOMBS.id);
         }
      }
   }

   static void openBomb(ServerPlayer p, BlockPos pos) {
      if (AuthManager.getInstance().isAuthenticated(p) && p.isAlive() && !p.isSpectator() && p.level().dimension().equals(Level.OVERWORLD)) {
         RedDisasters.Bomb b = (RedDisasters.Bomb)state.bombs.stream().filter(bomb -> bomb.pos().equals(pos)).findFirst().orElse(null);
         if (validBomb(p, b)) {
            if (b.viewer != null && !b.viewer.equals(p.getUUID())) {
               P.sendOverlayMessage(p, Component.literal("Otra persona está desactivando esta bomba.").withStyle(ChatFormatting.RED));
            } else {
               p.closeContainer();
               b.viewer = p.getUUID();
               if (p.openMenu(new SimpleMenuProvider((id, inv, player) -> new DisasterBombMenu(id, inv, b), Component.literal("Bomba nuclear " + b.number)))
                  .isEmpty()) {
                  b.viewer = null;
               }
            }
         }
      }
   }

   static boolean validBomb(ServerPlayer p, RedDisasters.Bomb b) {
      refreshTimers(System.nanoTime());
      return b != null
         && b.remaining > 0
         && state.bombs.contains(b)
         && b.status == 0
         && RouletteRevilMoments.isActive(RouletteRevilMoment.NUCLEAR_BOMBS)
         && p.isAlive()
         && !p.isSpectator()
         && AuthManager.getInstance().isAuthenticated(p)
         && p.level().dimension().equals(Level.OVERWORLD)
         && p.distanceToSqr(b.x + 0.5, b.y + 0.5, b.z + 0.5) <= 36.0
         && p.level().hasChunkAt(b.pos())
         && p.level().getBlockState(b.pos()).is(BOMB);
   }

   static void release(UUID id) {
      for (RedDisasters.Bomb b : state.bombs) {
         if (id.equals(b.viewer)) {
            b.viewer = null;
         }
      }
   }

   private static void closeBombMenus(MinecraftServer s, RedDisasters.Bomb b) {
      for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) {
         if (p.containerMenu instanceof DisasterBombMenu menu && menu.bomb == b) {
            p.closeContainer();
         }
      }
   }

   public static boolean blocksTravel(ServerPlayer p, ResourceKey<Level> destination) {
      if (AuthManager.getInstance().restoring(p)) {
         return false;
      }

      if ((
            RouletteRevilMoments.isActive(RouletteRevilMoment.NUCLEAR_BOMBS)
               || RouletteRevilMoments.isActive(RouletteRevilMoment.ACID_RAIN)
               || RouletteManager.pendingClosesDimensions()
         )
         && !destination.equals(Level.OVERWORLD)
         && !destination.equals(p.level().dimension())) {
         long now = System.currentTimeMillis();
         if (now >= (Long)noticeAfter.getOrDefault(p, 0L)) {
            noticeAfter.put(p, now + 2000L);
            P.sendOverlayMessage(p, 
               Component.literal("Las otras dimensiones están cerradas mientras haya bombas nucleares o lluvia ácida activas.").withStyle(ChatFormatting.RED)
            );
         }

         return true;
      } else {
         return false;
      }
   }

   private static void syncBombBlock(ServerLevel l, RedDisasters.Bomb b) {
      if (l.hasChunkAt(b.pos()) && l.getBlockState(b.pos()).is(BOMB)) {
         l.setBlock(b.pos(), (BlockState)BOMB.defaultBlockState().setValue(DisasterBombBlock.STATUS, b.status), 3);
      }
   }

   private static void syncBombBlocks(MinecraftServer s) {
      for (RedDisasters.Bomb b : state.bombs) {
         syncBombBlock(s.overworld(), b);
      }
   }

   private static void cleanup(MinecraftServer s) {
      boolean changed = false;
      Iterator<RedDisasters.Bomb> it = state.cleanup.iterator();

      while (it.hasNext()) {
         RedDisasters.Bomb b = (RedDisasters.Bomb)it.next();
         ServerLevel l = s.overworld();
         if (l.hasChunkAt(b.pos())) {
            if (state.bombs.stream().anyMatch(live -> live.pos().equals(b.pos()))) {
               it.remove();
               changed = true;
            } else {
               if (l.getBlockState(b.pos()).is(BOMB)) {
                  l.removeBlock(b.pos(), false);
               }

               it.remove();
               changed = true;
            }
         }
      }

      if (changed) {
         save();
      }
   }

   private static ServerBossEvent bar(ServerBossEvent bar, MinecraftServer s, String label, int remaining, int total) {
      if (remaining <= 0) {
         if (bar != null) {
            bar.removeAllPlayers();
         }

         return null;
      } else {
         int seconds = (remaining + 19) / 20;
         MutableComponent name = Component.literal(label + " · " + String.format(Locale.ROOT, "%02d:%02d", new Object[]{seconds / 60, seconds % 60}));
         if (bar == null) {
            bar = new ServerBossEvent(name, BossBarColor.RED, BossBarOverlay.PROGRESS);
         }

         bar.setName(name);
         bar.setProgress(Math.clamp((float)remaining / Math.max(1, total), 0.0F, 1.0F));

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            bar.addPlayer(p);
         }

         return bar;
      }
   }

   private static void updateBars(MinecraftServer s) {
      jurassicBar = bar(
         jurassicBar, s, "Todos a la Selva Ancestral", RouletteRevilMoments.isActive(RouletteRevilMoment.JURASSIC_EXODUS) ? state.jurassicRemaining : 0, 3600
      );
      glebaBar = bar(glebaBar, s, "Todos a Gleba", RouletteRevilMoments.isActive(RouletteRevilMoment.GLEBA_EXODUS) ? state.glebaRemaining : 0, state.glebaTotal);
      limboBar = bar(
         limboBar, s, "Todos al Limbo", RouletteRevilMoments.isActive(RouletteRevilMoment.LIMBO_EXODUS) ? state.limboRemaining : 0, state.limboTotal
      );
      mountainBar = bar(
         mountainBar, s, "Todos a la montaña", RouletteRevilMoments.isActive(RouletteRevilMoment.MOUNTAIN) ? state.mountainRemaining : 0, state.mountainTotal
      );
      biomeBar = bar(
         biomeBar, s, "Llegá a " + state.biome, RouletteRevilMoments.isActive(RouletteRevilMoment.TARGET_BIOME) ? state.biomeRemaining : 0, state.biomeTotal
      );
      int remaining = state.bombs.stream().filter(b -> b.status == 0).mapToInt(b -> b.remaining).min().orElse(0);
      long armed = state.bombs.stream().filter(b -> b.status == 0).count();
      bombBar = bar(bombBar, s, "Bombas activas: " + armed + " / 3", remaining, 3600);
   }

   private static void removeViewer(ServerPlayer p) {
      if (mountainBar != null) {
         mountainBar.removePlayer(p);
      }

      if (jurassicBar != null) {
         jurassicBar.removePlayer(p);
      }

      if (glebaBar != null) {
         glebaBar.removePlayer(p);
      }

      if (limboBar != null) {
         limboBar.removePlayer(p);
      }

      if (biomeBar != null) {
         biomeBar.removePlayer(p);
      }

      if (bombBar != null) {
         bombBar.removePlayer(p);
      }
   }

   private static void clearBars() {
      if (mountainBar != null) {
         mountainBar.removeAllPlayers();
      }

      mountainBar = null;
      if (jurassicBar != null) {
         jurassicBar.removeAllPlayers();
      }

      if (glebaBar != null) {
         glebaBar.removeAllPlayers();
      }

      if (limboBar != null) {
         limboBar.removeAllPlayers();
      }

      if (biomeBar != null) {
         biomeBar.removeAllPlayers();
      }

      if (bombBar != null) {
         bombBar.removeAllPlayers();
      }

      bombBar = null;
      biomeBar = null;
      limboBar = null;
      glebaBar = null;
      jurassicBar = null;
   }

   private static void announce(MinecraftServer s, String text) {
      s.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED), false);
   }

   private static void syncRain(ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, AcidRainPayload.TYPE)) {
         ServerPlayNetworking.send(p, new AcidRainPayload(RouletteRevilMoments.isActive(RouletteRevilMoment.ACID_RAIN)));
      }
   }

   private static void syncRainAll(MinecraftServer s) {
      for (ServerPlayer p : s.getPlayerList().getPlayers()) {
         syncRain(p);
      }
   }

   private static void load(MinecraftServer server) {
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/red-disasters.json");
      state = new RedDisasters.Saved();
      ticks = 0;
      lastClockNanos = System.nanoTime();
      clockRemainder = 0L;
      clearBars();
      if (Files.exists(file, new LinkOption[0])) {
         try {
            label58: {
               state = (RedDisasters.Saved)JSON.fromJson(Files.readString(file), RedDisasters.Saved.class);
               if (state != null && state.bombs != null && state.cleanup != null && state.biome != null) {
                  if (state.bombs.size() > 3) {
                     throw new IllegalStateException("Demasiadas bombas");
                  }

                  Iterator e = state.bombs.iterator();

                  RedDisasters.Bomb b;
                  do {
                     if (!e.hasNext()) {
                        break label58;
                     }

                     b = (RedDisasters.Bomb)e.next();
                  } while (
                     b.right != null
                        && b.right.length == 4
                        && Arrays.stream(b.right).distinct().count() == 4L
                        && !Arrays.stream(b.right).anyMatch(i -> i < 0 || i > 3)
                        && b.status >= 0
                        && b.status <= 2
                  );

                  throw new IllegalStateException("Bomba inválida");
               }

               throw new IllegalStateException("Estado incompleto");
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron cargar los desastres rojos", e);
         }
      }

      if (!RouletteRevilMoments.isActive(RouletteRevilMoment.NUCLEAR_BOMBS) && !state.bombs.isEmpty()) {
         state.cleanup.addAll(state.bombs);
         state.bombs = new ArrayList();
      }

      cleanup(server);
      updateBars(server);
   }

   static void persist() {
      save();
   }

   private static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, JSON.toJson(state), new OpenOption[0]);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron guardar los desastres rojos", e);
         }
      }
   }

   public static final class Bomb {
      public int number;
      public int x;
      public int y;
      public int z;
      public int remaining = 3600;
      public int status;
      public int completed;
      public int radiationDelay = 20;
      public int[] right = new int[]{0, 1, 2, 3};
      transient UUID viewer;

      BlockPos pos() {
         return new BlockPos(this.x, this.y, this.z);
      }
   }

   private static final class Saved {
      int jurassicRemaining;
      int glebaRemaining;
      int limboRemaining;
      int biomeRemaining;
      int biomeTotal = 3600;
      int glebaTotal = 3600;
      int limboTotal = 3600;
      int mountainRemaining;
      int mountainTotal = 6000;
      String biome = "minecraft:plains";
      List<RedDisasters.Bomb> bombs = new ArrayList();
      List<RedDisasters.Bomb> cleanup = new ArrayList();
   }
}
