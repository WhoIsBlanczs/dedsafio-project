package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Spider;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.crystal.CrystalMobs.Golem;
import ar.hombrosafio.gulag.ColiseoGulag;
import ar.hombrosafio.jurasico.JurassicCreepers;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboFlashbang;
import ar.hombrosafio.limbo.leviatan.LeviatanBoss;
import ar.hombrosafio.mixin.MobNavigationAccessor;
import ar.hombrosafio.nuclear.NuclearCreepers;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RouletteDifficultyChanges {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Set<RouletteDifficultyChange> ACTIVE = EnumSet.noneOf(RouletteDifficultyChange.class);
   private static Path savePath;
   private static final Map<RouletteDifficultyChange, Long> SINCE = new EnumMap(RouletteDifficultyChange.class);
   private static final Map<String, String> FIRST_DATES = Map.ofEntries(
      new Entry[]{
         Map.entry("zombis_trepadores", "2026-11-11T21:45:00Z"),
         Map.entry("zombis_rapidos", "2026-11-11T21:45:00Z"),
         Map.entry("zombis_cualquier_luz", "2026-11-11T21:45:00Z"),
         Map.entry("flashbang_overworld", "2026-11-11T21:45:00Z"),
         Map.entry("luna_limbo", "2026-11-11T21:45:00Z"),
         Map.entry("corazones_limbo_una_barra", "2026-11-11T21:45:00Z"),
         Map.entry("regeneracion", "2026-11-11T03:00:00Z"),
         Map.entry("perlas_10", "2026-11-11T03:00:00Z"),
         Map.entry("perlas_ignoran_armadura", "2026-11-11T03:00:00Z"),
         Map.entry("fuego_x3", "2026-11-11T03:00:00Z"),
         Map.entry("fuego_x10", "2026-11-11T03:00:00Z"),
         Map.entry("caida_x2", "2026-11-11T03:00:00Z"),
         Map.entry("aranas_fuerza_3", "2026-11-11T03:00:00Z"),
         Map.entry("aranas_fuerza_4", "2026-11-11T03:00:00Z"),
         Map.entry("oxigeno_x5", "2026-11-11T03:00:00Z"),
         Map.entry("ahogamiento_x10", "2026-11-11T03:00:00Z"),
         Map.entry("sin_brotes", "2026-11-11T03:00:00Z"),
         Map.entry("vacas_sin_leche", "2026-11-11T03:00:00Z"),
         Map.entry("magma_instakill", "2026-11-11T03:00:00Z"),
         Map.entry("aranas_velocidad_1", "2026-11-11T03:00:00Z")
      }
   );
   private static Path datesPath;
   private static MinecraftServer server;
   private static final Map<EquipmentSlot, Item> DIAMOND_ARMOR = Map.of(
      EquipmentSlot.HEAD,
      Items.DIAMOND_HELMET,
      EquipmentSlot.CHEST,
      Items.DIAMOND_CHESTPLATE,
      EquipmentSlot.LEGS,
      Items.DIAMOND_LEGGINGS,
      EquipmentSlot.FEET,
      Items.DIAMOND_BOOTS
   );
   public static final float ZOMBIE_SWORD_HEALTH = 6.0F;
   private static final int FLASHBANGS_NEAR = 2;
   private static final int FLASHBANGS_TOTAL = 30;
   private static final double MOON_GAZE = Math.cos(Math.toRadians(7.0));
   static final int MOON_SIGHT = 384;

   public static void register() {
      PhantomTnt.register();
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> load(server));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> RouletteDifficultyChanges.server = null);
      PayloadTypeRegistry.playS2C().register(ActiveChangesPayload.TYPE, ActiveChangesPayload.CODEC);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, s) -> sync(handler.player));
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof Spider spider) {
            applySpiderEffects(spider);
         }

         if (isRouletteZombie(entity)) {
            applyZombieChanges((Zombie)entity);
            applyZombieSpeed((Zombie)entity);
            applyZombieArmor((Zombie)entity);
         }
      });
      ServerTickEvents.END_SERVER_TICK.register(RouletteDifficultyChanges::tickMoon);
      ServerTickEvents.END_SERVER_TICK.register(RouletteDifficultyChanges::tickFlashbangs);
      UseItemCallback.EVENT
         .register(
            (UseItemCallback)(player, level, hand) -> (InteractionResult)(!level.isClientSide() && blocksMilk(player.getItemInHand(hand))
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(player, level, hand, entity, hit) -> (InteractionResult)(!level.isClientSide()
                  && blocksMilking(entity, player.getItemInHand(hand))
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
   }

   static void activate(MinecraftServer server, RouletteDifficultyChange change) {
      if (ACTIVE.add(change)) {
         SINCE.put(change, System.currentTimeMillis());
         apply(server, change);
         save();
      }
   }

   public static boolean deactivate(MinecraftServer server, RouletteDifficultyChange change) {
      if (!ACTIVE.remove(change)) {
         return false;
      }

      SINCE.remove(change);
      if (change == RouletteDifficultyChange.NATURAL_REGEN_OFF) {
         for (ServerLevel level : server.getAllLevels()) {
            level.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, true, server);
         }
      }

      if (change == RouletteDifficultyChange.PHANTOMS_TNT) {
         PhantomTnt.disarmAll(server);
      }

      ArrayList<Mob> mobs = new ArrayList();

      for (ServerLevel level : server.getAllLevels()) {
         for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Spider || isRouletteZombie(entity)) {
               mobs.add((Mob)entity);
            }
         }
      }

      for (Mob mob : mobs) {
         undo(mob, change);
      }

      save();
      return true;
   }

   private static void undo(Mob mob, RouletteDifficultyChange change) {
      if (mob instanceof Spider spider) {
         if (change == RouletteDifficultyChange.SPIDERS_SPEED_1) {
            removeEndless(spider, MobEffects.MOVEMENT_SPEED, 0);
         }
      } else {
         Zombie zombie = (Zombie)mob;
         if (change == RouletteDifficultyChange.ZOMBIES_FAST) {
            removeEndless(zombie, MobEffects.MOVEMENT_SPEED, 1);
         }

         if (change == RouletteDifficultyChange.ZOMBIES_CLIMBERS) {
            if (zombie.getNavigation() instanceof ClimbingNavigation) {
               ((MobNavigationAccessor)zombie).hs$setNavigation(new GroundPathNavigation(zombie, zombie.level()));
            }

            EquipmentSlot slot = EquipmentSlot.MAINHAND;
            if (zombie.getItemBySlot(slot).is(Items.IRON_SWORD) && zombie.getDropChances().byEquipment(slot) == 0.0F) {
               zombie.setItemSlot(slot, ItemStack.EMPTY);
            }
         }

         if (change == RouletteDifficultyChange.ZOMBIES_DIAMOND) {
            for (Entry<EquipmentSlot, Item> piece : DIAMOND_ARMOR.entrySet()) {
               if (zombie.getItemBySlot((EquipmentSlot)piece.getKey()).is((Item)piece.getValue())
                  && zombie.getDropChances().byEquipment((EquipmentSlot)piece.getKey()) == 0.0F) {
                  zombie.setItemSlot((EquipmentSlot)piece.getKey(), ItemStack.EMPTY);
               }
            }
         }
      }
   }

   private static void removeEndless(LivingEntity mob, Holder<MobEffect> effect, int amplifier) {
      MobEffectInstance current = mob.getEffect(effect);
      if (current != null && current.getAmplifier() == amplifier && current.isInfiniteDuration()
         || current != null && current.getAmplifier() == amplifier && current.getDuration() > 1000000) {
         mob.removeEffect(effect);
      }
   }

   private static void sync(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, ActiveChangesPayload.TYPE)) {
         ServerPlayNetworking.send(
            player,
            new ActiveChangesPayload(
               ACTIVE.stream()
                  .filter(c -> c != RouletteDifficultyChange.TEXT)
                  .sorted(Comparator.comparingLong(c -> (Long)SINCE.getOrDefault(c, 0L)).reversed())
                  .map(c -> new ar.hombrosafio.ActiveChangesPayload.Entry(c.id, (Long)SINCE.getOrDefault(c, 0L)))
                  .toList(),
               System.currentTimeMillis()
            )
         );
      }
   }

   private static void syncAll() {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player);
         }
      }
   }

   private static void load(MinecraftServer server) {
      RouletteDifficultyChanges.server = server;
      ACTIVE.clear();
      SINCE.clear();
      savePath = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/difficulty-changes.json");
      datesPath = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/difficulty-changes-dates.json");
      if (Files.exists(savePath, new LinkOption[0])) {
         try {
            String[] saved = (String[])JSON.fromJson(Files.readString(savePath), String[].class);
            if (saved != null) {
               for (String id : saved) {
                  for (RouletteDifficultyChange change : RouletteDifficultyChange.values()) {
                     if (change.id.equals(id) && change != RouletteDifficultyChange.TEXT) {
                        ACTIVE.add(change);
                     }
                  }
               }
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron cargar los cambios de dificultad guardados", e);
         }
      }

      for (RouletteDifficultyChange change : ACTIVE) {
         apply(server, change);
      }

      loadDates();
   }

   private static void loadDates() {
      long fallback = System.currentTimeMillis();

      try {
         if (savePath != null && Files.exists(savePath, new LinkOption[0])) {
            fallback = Files.getLastModifiedTime(savePath, new LinkOption[0]).toMillis();
         }

         if (datesPath != null && Files.exists(datesPath, new LinkOption[0])) {
            JsonObject stored = (JsonObject)JSON.fromJson(Files.readString(datesPath), JsonObject.class);
            if (stored != null) {
               for (RouletteDifficultyChange change : ACTIVE) {
                  if (stored.has(change.id)) {
                     SINCE.put(change, stored.get(change.id).getAsLong());
                  }
               }
            }
         }
      } catch (IOException | RuntimeException e) {
         throw new IllegalStateException("No se pudieron leer las fechas de los cambios de dificultad", e);
      }

      for (RouletteDifficultyChange change : ACTIVE) {
         if (!SINCE.containsKey(change)) {
            String first = (String)FIRST_DATES.get(change.id);
            SINCE.put(change, first != null ? Instant.parse(first).toEpochMilli() : fallback);
         }
      }
   }

   private static void apply(MinecraftServer server, RouletteDifficultyChange change) {
      if (change == RouletteDifficultyChange.NATURAL_REGEN_OFF) {
         for (ServerLevel level : server.getAllLevels()) {
            level.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, server);
         }
      }

      if (change == RouletteDifficultyChange.SPIDERS_STRENGTH_3
         || change == RouletteDifficultyChange.SPIDERS_STRENGTH_4
         || change == RouletteDifficultyChange.SPIDERS_SPEED_1) {
         for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
               if (entity instanceof Spider spider) {
                  applySpiderEffects(spider);
               }
            }
         }
      }

      if (change == RouletteDifficultyChange.ZOMBIES_FAST) {
         ArrayList<Zombie> zombies = new ArrayList();

         for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
               if (isRouletteZombie(entity)) {
                  zombies.add((Zombie)entity);
               }
            }
         }

         zombies.forEach(RouletteDifficultyChanges::applyZombieSpeed);
      }

      if (change == RouletteDifficultyChange.PHANTOMS_TNT) {
         PhantomTnt.armAll(server);
      }

      if (change == RouletteDifficultyChange.ZOMBIES_DIAMOND) {
         ArrayList<Zombie> zombies = new ArrayList();

         for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
               if (isRouletteZombie(entity)) {
                  zombies.add((Zombie)entity);
               }
            }
         }

         zombies.forEach(RouletteDifficultyChanges::applyZombieArmor);
      }

      if (change == RouletteDifficultyChange.ZOMBIES_CLIMBERS) {
         ArrayList<Zombie> zombies = new ArrayList();

         for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
               if (isRouletteZombie(entity)) {
                  zombies.add((Zombie)entity);
               }
            }
         }

         zombies.forEach(RouletteDifficultyChanges::applyZombieChanges);
      }
   }

   public static boolean isRouletteZombie(Entity entity) {
      return entity instanceof Zombie && !(entity instanceof ZombifiedPiglin) && !(entity instanceof Golem);
   }

   public static boolean zombiesClimb() {
      return ACTIVE.contains(RouletteDifficultyChange.ZOMBIES_CLIMBERS);
   }

   public static boolean zombiesAnyLight() {
      return ACTIVE.contains(RouletteDifficultyChange.ZOMBIES_ANY_LIGHT);
   }

   public static boolean creepersAnyLight() {
      return ACTIVE.contains(RouletteDifficultyChange.CREEPERS_ANY_LIGHT);
   }

   static void deactivateForTest(RouletteDifficultyChange change) {
      ACTIVE.remove(change);
      SINCE.remove(change);
      save();
   }

   static long sinceForTest(RouletteDifficultyChange change) {
      return (Long)SINCE.getOrDefault(change, 0L);
   }

   public static boolean zombiesFast() {
      return ACTIVE.contains(RouletteDifficultyChange.ZOMBIES_FAST);
   }

   private static void applyZombieSpeed(Zombie zombie) {
      if (zombiesFast()) {
         MobEffectInstance speed = zombie.getEffect(MobEffects.MOVEMENT_SPEED);
         if (speed == null || speed.getAmplifier() < 1) {
            zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 1, true, false));
         }
      }
   }

   public static boolean phantomsTnt() {
      return ACTIVE.contains(RouletteDifficultyChange.PHANTOMS_TNT);
   }

   public static boolean zombiesDiamond() {
      return ACTIVE.contains(RouletteDifficultyChange.ZOMBIES_DIAMOND);
   }

   private static void applyZombieArmor(Zombie zombie) {
      if (zombiesDiamond()) {
         Reference<Enchantment> protection = zombie.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);

         for (Entry<EquipmentSlot, Item> piece : DIAMOND_ARMOR.entrySet()) {
            EquipmentSlot slot = (EquipmentSlot)piece.getKey();
            ItemStack worn = zombie.getItemBySlot(slot);
            if ((!zombie.getDropChances().isPreserved(slot) || worn.isEmpty())
               && (
                  !worn.is((Item)piece.getValue())
                     || EnchantmentHelper.getItemEnchantmentLevel(protection, worn) < 4
                     || zombie.getDropChances().byEquipment(slot) != 0.0F
               )) {
               ItemStack stack = new ItemStack((ItemLike)piece.getValue());
               stack.enchant(protection, 4);
               zombie.setItemSlot(slot, stack);
               zombie.setDropChance(slot, 0.0F);
            }
         }
      }
   }

   private static void applyZombieChanges(Zombie zombie) {
      if (zombiesClimb()) {
         if (!(zombie.getNavigation() instanceof ClimbingNavigation)) {
            ((MobNavigationAccessor)zombie).hs$setNavigation(new ClimbingNavigation(zombie, zombie.level()));
         }

         if (zombie.getMainHandItem().isEmpty()) {
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            zombie.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
         }
      }
   }

   private static boolean zombieSword(DamageSource source) {
      return zombiesClimb()
         && isRouletteZombie(source.getEntity())
         && source.getDirectEntity() == source.getEntity()
         && ((LivingEntity)source.getEntity()).getMainHandItem().is(Items.IRON_SWORD);
   }

   public static boolean limboHeartsOneBar() {
      return ACTIVE.contains(RouletteDifficultyChange.LIMBO_HEARTS_ONE_BAR);
   }

   public static boolean zombification() {
      return ACTIVE.contains(RouletteDifficultyChange.ZOMBIFICATION);
   }

   public static boolean flashbangsOverworld() {
      return ACTIVE.contains(RouletteDifficultyChange.FLASHBANG_OVERWORLD);
   }

   private static void tickFlashbangs(MinecraftServer server) {
      if (flashbangsOverworld() && server.getTickCount() % 160 == 0 && LimboFlashbang.TYPE != null) {
         ServerLevel level = server.overworld();
         int total = 0;

         for (Entity e : level.getAllEntities()) {
            if (e instanceof LimboFlashbang) {
               total++;
            }
         }

         for (ServerPlayer p : List.copyOf(level.players())) {
            if (total >= 30) {
               return;
            }

            if (p.isAlive()
               && !p.isCreative()
               && !p.isSpectator()
               && level.getRandom().nextInt(2) == 0
               && level.getEntitiesOfClass(LimboFlashbang.class, p.getBoundingBox().inflate(48.0)).size() < 2
               && spawnFlashbang(level, p)) {
               total++;
            }
         }
      }
   }

   private static boolean spawnFlashbang(ServerLevel level, ServerPlayer p) {
      RandomSource random = level.getRandom();

      for (int attempt = 0; attempt < 16; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         double radius = 16 + random.nextInt(17);
         int x = (int)Math.floor(p.getX() + Math.cos(angle) * radius);
         int z = (int)Math.floor(p.getZ() + Math.sin(angle) * radius);
         if (level.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) {
            for (int y = p.getBlockY() + 8; y >= p.getBlockY() - 8; y--) {
               BlockPos pos = new BlockPos(x, y, z);
               if (level.getBlockState(pos).isAir()
                  && level.getBlockState(pos.above()).isAir()
                  && P.isSolidRender(level.getBlockState(pos.below()))
                  && level.getFluidState(pos.below()).isEmpty()) {
                  LimboFlashbang mob = (LimboFlashbang)ar.hombrosafio.compat.P.create(LimboFlashbang.TYPE, level, EntitySpawnReason.NATURAL);
                  if (mob == null) {
                     return false;
                  }

                  mob.setPos(x + 0.5, y, z + 0.5);
                  if (level.noCollision(mob)) {
                     return level.addFreshEntity(mob);
                  }

                  mob.discard();
                  break;
               }
            }
         }
      }

      return false;
   }

   public static boolean moonKills() {
      return ACTIVE.contains(RouletteDifficultyChange.MOON_KILLS);
   }

   public static boolean moonBanishes() {
      return ACTIVE.contains(RouletteDifficultyChange.MOON_LIMBO);
   }

   private static void tickMoon(MinecraftServer server) {
      if ((moonKills() || moonBanishes()) && server.getTickCount() % 5 == 0) {
         ServerLevel level = server.overworld();
         float angle = (Float)level.environmentAttributes().getDimensionValue(EnvironmentAttributes.MOON_ANGLE) * (float) (Math.PI / 180.0);
         Vec3 moon = new Vec3(-Math.sin(angle), Math.cos(angle), 0.0);
         if (!(moon.y < 0.05)) {
            Reference<DamageType> type = level.registryAccess()
               .lookupOrThrow(Registries.DAMAGE_TYPE)
               .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_moon")));

            for (ServerPlayer p : List.copyOf(level.players())) {
               if (p.isAlive()
                  && !p.isCreative()
                  && !p.isSpectator()
                  && AuthManager.getInstance().isAuthenticated(p)
                  && !(p.getLookAngle().dot(moon) < MOON_GAZE)
                  && moonVisible(level, p.getEyePosition(), moon)) {
                  if (moonKills()) {
                     P.hurtServer(p, level, new DamageSource(type), Float.MAX_VALUE);
                  } else {
                     Limbo.enter(p);
                  }
               }
            }
         }
      }
   }

   static boolean moonVisible(Level level, Vec3 eye, Vec3 moon) {
      MutableBlockPos at = new MutableBlockPos();

      for (double d = 0.5; d <= 384.0; d += 0.5) {
         double x = eye.x + moon.x * d;
         double y = eye.y + moon.y * d;
         double z = eye.z + moon.z * d;
         if (y > P.getMaxY(level)) {
            return true;
         }

         at.set(x, y, z);
         if (!level.hasChunkAt(at)) {
            return true;
         }

         BlockState state = level.getBlockState(at);
         if (!state.isAir() && !P.propagatesSkylightDown(state)) {
            return false;
         }
      }

      return true;
   }

   private static void applySpiderEffects(Spider spider) {
      boolean strength3 = ACTIVE.contains(RouletteDifficultyChange.SPIDERS_STRENGTH_3);
      boolean strength4 = ACTIVE.contains(RouletteDifficultyChange.SPIDERS_STRENGTH_4);
      if (strength3 || strength4) {
         int amplifier = strength4 ? 3 : 2;
         MobEffectInstance current = spider.getEffect(MobEffects.DAMAGE_BOOST);
         if (current == null || current.getAmplifier() < amplifier || current.getDuration() < 40) {
            spider.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, amplifier, true, false));
         }
      }

      if (ACTIVE.contains(RouletteDifficultyChange.SPIDERS_SPEED_1)) {
         MobEffectInstance speed = spider.getEffect(MobEffects.MOVEMENT_SPEED);
         if (speed == null || speed.getAmplifier() < 0 || speed.getDuration() < 40) {
            spider.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0, true, false));
         }
      }
   }

   public static float modifyDamage(DamageSource source, float amount) {
      if (ColiseoGulag.enJuego()) {
         return amount;
      }

      if (source.is(DamageTypes.HOT_FLOOR) && ACTIVE.contains(RouletteDifficultyChange.MAGMA_INSTANT_KILL)) {
         return 10000.0F;
      }

      if (source.is(DamageTypes.ENDER_PEARL) && ACTIVE.contains(RouletteDifficultyChange.PEARL_DAMAGE_10)) {
         amount = 10.0F;
      }

      if (source.is(DamageTypes.DROWN) && ACTIVE.contains(RouletteDifficultyChange.DROWNING_X10)) {
         amount *= 10.0F;
      }

      if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.HOT_FLOOR)) {
         if (ACTIVE.contains(RouletteDifficultyChange.FIRE_DAMAGE_X10)) {
            amount *= 10.0F;
         } else if (ACTIVE.contains(RouletteDifficultyChange.FIRE_DAMAGE_X3)) {
            amount *= 3.0F;
         }
      }

      if (source.is(DamageTypes.FALL) && ACTIVE.contains(RouletteDifficultyChange.FALL_DAMAGE_X2)) {
         amount *= 2.0F;
      }

      if (zombieSword(source)) {
         amount = LeviatanBoss.rawForLimbo(6.0F);
      }

      return amount;
   }

   public static boolean ignoresArmor(DamageSource source) {
      return ACTIVE.contains(RouletteDifficultyChange.PEARL_BYPASS_ARMOR) && source.is(DamageTypes.ENDER_PEARL);
   }

   public static boolean blocksMilk(ItemStack stack) {
      return ACTIVE.contains(RouletteDifficultyChange.MILK_DISABLED) && stack.is(Items.MILK_BUCKET);
   }

   public static boolean blocksMilking(Entity entity, ItemStack held) {
      return ACTIVE.contains(RouletteDifficultyChange.COWS_NO_MILK)
         && (entity.getType() == EntityType.COW || entity.getType() == EntityType.MOOSHROOM)
         && held.is(Items.BUCKET);
   }

   static boolean isActive(RouletteDifficultyChange change) {
      return ACTIVE.contains(change);
   }

   static Set<RouletteDifficultyChange> snapshotForGameTest() {
      return EnumSet.copyOf(ACTIVE);
   }

   static void restoreForGameTest(MinecraftServer server, Set<RouletteDifficultyChange> snapshot) {
      ACTIVE.clear();
      ACTIVE.addAll(snapshot);
      SINCE.keySet().retainAll(snapshot);

      for (RouletteDifficultyChange change : ACTIVE) {
         apply(server, change);
      }

      save();
   }

   public static boolean golemsDisabled(Entity entity) {
      return ACTIVE.contains(RouletteDifficultyChange.GOLEMS_DISABLED)
         && (entity.getType() == EntityType.IRON_GOLEM || entity.getType() == EntityType.SNOW_GOLEM);
   }

   public static int airAfterVanilla(int remainingAir) {
      return ACTIVE.contains(RouletteDifficultyChange.AIR_X5) ? remainingAir - 4 : remainingAir;
   }

   public static boolean doorAirDisabled() {
      return ACTIVE.contains(RouletteDifficultyChange.NO_DOOR_AIR);
   }

   public static boolean nuclearCreepers() {
      return ACTIVE.contains(RouletteDifficultyChange.NUCLEAR_CREEPERS);
   }

   public static boolean someNuclearCreepers() {
      return ACTIVE.contains(RouletteDifficultyChange.NUCLEAR_CREEPERS_10);
   }

   public static boolean jurassicCreepers() {
      return ACTIVE.contains(RouletteDifficultyChange.JURASSIC_CREEPERS);
   }

   public static EntityType<?> creeperReplacement(RandomSource random) {
      if (!nuclearCreepers() && (!someNuclearCreepers() || random.nextInt(10) != 0)) {
         return jurassicCreepers() ? JurassicCreepers.TYPE : null;
      } else {
         return NuclearCreepers.TYPE;
      }
   }

   public static boolean saplingsDisabled() {
      return ACTIVE.contains(RouletteDifficultyChange.NO_SAPLINGS);
   }

   public static boolean suppressSapling(ItemStack stack) {
      return saplingsDisabled() && stack.is(ItemTags.SAPLINGS);
   }

   public static boolean shouldBlockDoorAir(LivingEntity entity) {
      if (doorAirDisabled() && entity instanceof Player && !entity.isEyeInFluid(FluidTags.WATER)) {
         Level level = entity.level();
         BlockPos origin = entity.blockPosition();
         AABB bounds = entity.getBoundingBox();
         boolean nearbyWater = false;
         boolean bodyTouchesWater = false;
         boolean nearbyDoor = false;

         for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) {
               for (int z = -2; z <= 2; z++) {
                  BlockPos pos = origin.offset(x, y, z);
                  BlockState state = level.getBlockState(pos);
                  if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock) {
                     nearbyDoor = true;
                  }

                  if (level.getFluidState(pos).is(FluidTags.WATER)) {
                     nearbyWater = true;
                     AABB fluidCell = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
                     if (bounds.intersects(fluidCell)) {
                        bodyTouchesWater = true;
                     }
                  }
               }
            }
         }

         return nearbyDoor && nearbyWater && bodyTouchesWater;
      } else {
         return false;
      }
   }

   private static void save() {
      if (savePath != null) {
         try {
            Files.createDirectories(savePath.getParent(), new FileAttribute[0]);
            Files.writeString(
               savePath, JSON.toJson(ACTIVE.stream().filter(c -> c != RouletteDifficultyChange.TEXT).map(c -> c.id).toArray(String[]::new)), new OpenOption[0]
            );
            LinkedHashMap<String, Long> dates = new LinkedHashMap();

            for (RouletteDifficultyChange change : ACTIVE) {
               if (change != RouletteDifficultyChange.TEXT) {
                  dates.put(change.id, (Long)SINCE.getOrDefault(change, System.currentTimeMillis()));
               }
            }

            if (datesPath != null) {
               Files.writeString(datesPath, JSON.toJson(dates), new OpenOption[0]);
            }

            syncAll();
         } catch (IOException e) {
            throw new IllegalStateException("No se pudieron guardar los cambios de dificultad", e);
         }
      }
   }

   private RouletteDifficultyChanges() {
   }
}
