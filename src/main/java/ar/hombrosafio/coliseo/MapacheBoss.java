package ar.hombrosafio.coliseo;

import net.minecraft.world.level.GameRules;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.config.JsonFiles;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AfterRespawn;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class MapacheBoss {
   public static final double SCALE = 3.0;
   public static final int TRANSFORM_TICKS = 70;
   public static final int FIREWORK_TICKS = 120;
   public static final int FIREWORK_EVERY = 6;
   private static final ResourceLocation HEALTH = ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_boss_health");
   private static final ResourceLocation DAMAGE = ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_boss_damage");
   private static final ResourceLocation KNOCKBACK = ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_boss_knockback");
   private static final ResourceLocation REACH = ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_boss_reach");
   private static final boolean CPM = FabricLoader.getInstance().isModLoaded("cpm");
   private static UUID boss;
   private static int transforming = -1;
   private static ServerBossEvent bar;
   private static ServerLevel fxLevel;
   private static Vec3 fxPos;
   private static int fxTicks;
   private static UUID respawning;
   private static UUID sleeper;
   private static long sleepAt = -1L;
   public static final int SLEEP_TICKS = 200;
   private static int hearts;
   public static final int DEFAULT_HEARTS = 20000;
   private static float bossMaxHealth;
   public static final double PUNCH_BONUS = 58.0;
   private static final Set<UUID> pvpTesters = new HashSet();
   private static final ResourceLocation WOUND = ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_wound");
   private static final Set<UUID> wounded = new HashSet();

   public static UUID sleeper() {
      return sleeper;
   }

   private MapacheBoss() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "coliseo"
                              )
                              .requires(ModeratorAccess::admin))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("transformar")
                                    .executes(c -> transform((CommandSourceStack)c.getSource(), ((CommandSourceStack)c.getSource()).getPlayerOrException())))
                                 .then(
                                    Commands.argument("jugador", EntityArgument.player())
                                       .executes(c -> transform((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador")))
                                 )
                           ))
                        .then(Commands.literal("destransformar").executes(c -> untransform((CommandSourceStack)c.getSource()))))
                     .then(
                        Commands.literal("pvp")
                           .executes(c -> togglePvp((CommandSourceStack)c.getSource(), ((CommandSourceStack)c.getSource()).getPlayerOrException()))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vida").executes(c -> {
                           ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(healthText()), false);
                           return 1;
                        })).then(Commands.literal("auto").executes(c -> setHearts((CommandSourceStack)c.getSource(), 0))))
                        .then(
                           Commands.argument("corazones", IntegerArgumentType.integer(1, 1000000))
                              .executes(c -> setHearts((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "corazones")))
                        )
                  )
            )
         );
      ServerLifecycleEvents.SERVER_STARTED.register(MapacheBoss::loadHearts);
      ServerTickEvents.END_SERVER_TICK.register(MapacheBoss::tick);
      MapachePowers.register();
      MapacheCutscene.register();
      ServerLivingEntityEvents.ALLOW_DAMAGE
         .register(
            (AllowDamage)(entity, source, amount) -> !(
               entity instanceof ServerPlayer p && p.getUUID().equals(boss) && (transforming >= 0 || source.is(DamageTypeTags.IS_FALL))
            )
         );
      ServerLivingEntityEvents.ALLOW_DEATH.register((AllowDeath)(entity, source, amount) -> {
         if (entity instanceof ServerPlayer p && p.getUUID().equals(boss) && transforming < 0) {
            defeated(p);
            return false;
         } else {
            return true;
         }
      });
      ServerPlayerEvents.AFTER_RESPAWN.register((AfterRespawn)(old, fresh, alive) -> {
         if (fresh.getUUID().equals(respawning)) {
            respawning = null;
            if (CPM) {
               MapacheCpm.reset(fresh);
            }

            fly(fresh, false);
            immediateRespawn(fresh, fresh.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN));
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> pvpTesters.remove(handler.player.getUUID()));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         if (handler.player.getUUID().equals(boss)) {
            fly(handler.player, false);
            finish(server, handler.player, false);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         pvpTesters.clear();
         wounded.clear();
         boss = null;
         transforming = -1;
         bar = null;
         fxLevel = null;
         fxTicks = 0;
         respawning = null;
         sleeper = null;
         sleepAt = -1L;
      });
   }

   public static float maxHealthOverride(ServerPlayer player) {
      return bossMaxHealth > 0.0F && player.getUUID().equals(boss) ? bossMaxHealth : 0.0F;
   }

   public static int hearts() {
      return hearts;
   }

   private static Path heartsFile(MinecraftServer s) {
      return s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/mapache.json");
   }

   private static void loadHearts(MinecraftServer s) {
      hearts = 0;

      try {
         Path f = heartsFile(s);
         if (Files.exists(f, new LinkOption[0])) {
            hearts = JsonParser.parseString(Files.readString(f)).getAsJsonObject().get("hearts").getAsInt();
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo leer la vida del Mapache", e);
      }
   }

   private static String healthText() {
      return "Vida del Mapache: " + (hearts > 0 ? hearts + " corazones" : "20000 corazones (la predeterminada)") + ".";
   }

   private static int setHearts(CommandSourceStack source, int value) {
      hearts = value;

      try {
         Path f = heartsFile(source.getServer());
         Files.createDirectories(f.getParent(), new FileAttribute[0]);
         JsonFiles.writeAtomic(f, "{\"hearts\":" + value + "}");
      } catch (Exception e) {
         source.sendFailure(Component.literal("No se pudo guardar la vida."));
         return 0;
      }

      ServerPlayer player = boss != null && transforming < 0 ? source.getServer().getPlayerList().getPlayer(boss) : null;
      if (player != null) {
         float share = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
         applyHealth(player, startingHealth(player));
         player.setHealth(Math.max(1.0F, share * player.getMaxHealth()));
         updateBar(player);
      }

      source.sendSuccess(() -> Component.literal(healthText()), true);
      return 1;
   }

   private static int startingHealth(ServerPlayer player) {
      return (hearts > 0 ? hearts : 20000) * 2;
   }

   private static void applyHealth(ServerPlayer player, int health) {
      bossMaxHealth = health;
      player.getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(HEALTH, Math.min(health, 1024) - 20, Operation.ADD_VALUE));
   }

   public static ServerPlayer player(MinecraftServer server) {
      return boss == null ? null : server.getPlayerList().getPlayer(boss);
   }

   public static boolean active() {
      return boss != null;
   }

   public static boolean pvpTester(ServerPlayer p) {
      return pvpTesters.contains(p.getUUID());
   }

   private static int togglePvp(CommandSourceStack source, ServerPlayer player) {
      boolean on = pvpTesters.add(player.getUUID());
      if (!on) {
         pvpTesters.remove(player.getUUID());
      }

      source.sendSuccess(
         () -> Component.literal(
            on
               ? "PvP de prueba activado solo para vos: podés pegarle a otros y te pueden pegar, aunque el PvP esté apagado. /coliseo pvp lo desactiva."
               : "PvP de prueba desactivado."
         ),
         false
      );
      return 1;
   }

   public static void wound(ServerPlayer p) {
      AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
      if (attr != null) {
         AttributeModifier old = attr.getModifier(WOUND);
         double was = old == null ? 0.0 : old.amount();
         double without = attr.getValue() - was;
         double now = Math.max(was - 2.0, 2.0 - without);
         if (!(now >= was) || old == null) {
            attr.addOrUpdateTransientModifier(new AttributeModifier(WOUND, Math.min(0.0, now), Operation.ADD_VALUE));
            if (p.getHealth() > p.getMaxHealth()) {
               p.setHealth(p.getMaxHealth());
            }

            wounded.add(p.getUUID());
         }
      }
   }

   private static void healWounds(MinecraftServer server) {
      for (UUID id : wounded) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null && p.getAttribute(Attributes.MAX_HEALTH) != null) {
            p.getAttribute(Attributes.MAX_HEALTH).removeModifier(WOUND);
         }
      }

      wounded.clear();
   }

   public static void animate(ServerPlayer player, String name) {
      if (CPM) {
         MapacheCpm.play(player, name);
      }
   }

   public static void animate(ServerPlayer player, String name, int value) {
      if (CPM) {
         MapacheCpm.play(player, name, value);
      }
   }

   public static boolean isBoss(ServerPlayer player) {
      return player.getUUID().equals(boss);
   }

   public static int transformingTicks() {
      return transforming;
   }

   public static void bossForTest(ServerPlayer player) {
      boss = player == null ? null : player.getUUID();
      transforming = -1;
   }

   public static boolean fightAllowed(Entity victim, Entity attacker) {
      if ((victim == null || !pvpTesters.contains(victim.getUUID())) && (attacker == null || !pvpTesters.contains(attacker.getUUID()))) {
         return boss != null && transforming < 0
            ? victim != null && boss.equals(victim.getUUID()) || attacker != null && boss.equals(attacker.getUUID())
            : false;
      } else {
         return true;
      }
   }

   public static int transform(CommandSourceStack source, ServerPlayer player) {
      if (boss != null) {
         source.sendFailure(Component.literal("Ya hay un mapache transformado."));
         return 0;
      }

      boss = player.getUUID();
      transforming = 0;
      if (CPM) {
         MapacheCpm.wear(player, "mapache_jefe");
      }

      player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 9, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.JUMP, 80, 128, false, false, false));
      MapacheCutscene.start(player);
      MapacheAttacks.newFight();
      source.sendSuccess(() -> Component.literal("El mapache se está transformando..."), true);
      return 1;
   }

   public static int untransform(CommandSourceStack source) {
      if (boss == null && sleeper != null) {
         ServerPlayer p = source.getServer().getPlayerList().getPlayer(sleeper);
         sleeper = null;
         sleepAt = -1L;
         if (p != null) {
            if (CPM) {
               MapacheCpm.reset(p);
            }

            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            p.removeEffect(MobEffects.JUMP);
            p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
         }

         source.sendSuccess(() -> Component.literal("El mapache despertó y volvió a ser quien era."), true);
         return 1;
      } else if (boss == null) {
         source.sendFailure(Component.literal("No hay ningún mapache transformado."));
         return 0;
      } else {
         ServerPlayer player = source.getServer().getPlayerList().getPlayer(boss);
         finish(source.getServer(), player, true);
         source.sendSuccess(() -> Component.literal("El mapache volvió a la normalidad."), true);
         return 1;
      }
   }

   private static void tick(MinecraftServer server) {
      if (fxTicks > 0) {
         celebrate();
      }

      if (sleepAt >= 0L && server.getTickCount() >= sleepAt) {
         sleepAt = -1L;
         ServerPlayer p = sleeper == null ? null : server.getPlayerList().getPlayer(sleeper);
         if (p != null && CPM) {
            MapacheCpm.play(p, "Sleep");
         }
      }

      if (boss != null) {
         ServerPlayer player = server.getPlayerList().getPlayer(boss);
         if (player != null) {
            if (transforming >= 0) {
               transformTick(player);
            } else {
               updateBar(player);
               fly(player, true);
            }
         }
      }
   }

   static void fly(ServerPlayer player, boolean on) {
      Abilities abilities = player.getAbilities();
      if (!player.isCreative() && !player.isSpectator()) {
         if (abilities.mayfly != on || !on && abilities.flying) {
            abilities.mayfly = on;
            if (!on) {
               abilities.flying = false;
            }

            player.onUpdateAbilities();
         }
      }
   }

   private static void transformTick(ServerPlayer player) {
      int t = transforming++;
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      if (t == 8 && CPM) {
         MapacheCpm.play(player, "transformar");
      }

      double progress = Math.clamp((t - 8) / 62.0, 0.0, 1.0);
      double eased = progress * progress * (3.0 - 2.0 * progress);
      player.getAttribute(Attributes.SCALE).setBaseValue(1.0 + 2.0 * eased);
      if (t % 2 == 0) {
         double r = 0.6 + 1.6 * eased;
         double a = t * 0.45;

         for (int i = 0; i < 4; i++) {
            double b = a + i * Math.PI / 2.0;
            level.sendParticles(
               ParticleTypes.LARGE_SMOKE,
               player.getX() + Math.cos(b) * r,
               player.getY() + 0.2 + eased * 2.5,
               player.getZ() + Math.sin(b) * r,
               1,
               0.05,
               0.2,
               0.05,
               0.01
            );
         }

         level.sendParticles(ParticleTypes.ANGRY_VILLAGER, player.getX(), player.getY() + 1.5 + eased * 2.5, player.getZ(), 1, 0.6, 0.6, 0.6, 0.0);
      }

      if (t == 8) {
         level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F, 0.6F);
      }

      if (t == 30) {
         level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.5F, 0.7F);
      }

      if (t == 50) {
         level.playSound(null, player.blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.HOSTILE, 3.0F, 0.5F);
      }

      if (t >= 70) {
         becomeBeast(player);
      }
   }

   private static void becomeBeast(ServerPlayer player) {
      transforming = -1;
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      if (CPM) {
         MapacheCpm.wear(player, "mapache_malvado");
      }

      player.getAttribute(Attributes.SCALE).setBaseValue(3.0);
      applyHealth(player, startingHealth(player));
      player.getAttribute(Attributes.ATTACK_DAMAGE).addOrReplacePermanentModifier(new AttributeModifier(DAMAGE, 58.0, Operation.ADD_VALUE));
      player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).addOrReplacePermanentModifier(new AttributeModifier(KNOCKBACK, 1.0, Operation.ADD_VALUE));
      player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).addOrReplacePermanentModifier(new AttributeModifier(REACH, 2.5, Operation.ADD_VALUE));
      player.setHealth(player.getMaxHealth());
      player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
      player.removeEffect(MobEffects.JUMP);
      immediateRespawn(player, true);
      MapachePowers.give(player);
      fly(player, true);
      bar = new ServerBossEvent(Component.translatable("boss.hombrosafio.mapache"), BossBarColor.YELLOW, BossBarOverlay.NOTCHED_10);
      updateBar(player);
      level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 4.0F, 0.55F);
      level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 2.0, player.getZ(), 6, 1.4, 1.4, 1.4, 0.0);
      level.getServer()
         .getPlayerList()
         .broadcastSystemMessage(Component.literal("¡El Mapache se transformó!").withStyle(s -> s.withColor(15249482).withBold(true)), false);
   }

   private static void updateBar(ServerPlayer player) {
      if (bar != null) {
         bar.setProgress(Math.clamp(player.getHealth() / player.getMaxHealth(), 0.0F, 1.0F));
         ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());

         for (ServerPlayer p : List.copyOf(bar.getPlayers())) {
            if (p.level() != level || p.distanceToSqr(player) > 65536.0 || p.isRemoved()) {
               bar.removePlayer(p);
            }
         }

         for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(player) <= 65536.0) {
               bar.addPlayer(p);
            }
         }
      }
   }

   private static void defeated(ServerPlayer player) {
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      MinecraftServer server = level.getServer();
      level.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.9F);
      level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_DEATH, SoundSource.HOSTILE, 4.0F, 0.7F);
      level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 2.0, player.getZ(), 60, 1.6, 2.0, 1.6, 0.05);
      level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 2.0, player.getZ(), 4, 1.2, 1.2, 1.2, 0.0);
      fxLevel = level;
      fxPos = player.position();
      fxTicks = 120;
      finish(server, player, true, true);
      player.setHealth(player.getMaxHealth());
      player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 9, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 128, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4, false, false, false));
      sleeper = player.getUUID();
      sleepAt = server.getTickCount() + 10;
      server.getPlayerList()
         .broadcastSystemMessage(Component.literal("¡El Mapache fue derrotado!").withStyle(s -> s.withColor(15249482).withBold(true)), false);
   }

   private static void finish(MinecraftServer server, ServerPlayer player, boolean restore) {
      finish(server, player, restore, false);
   }

   private static void finish(MinecraftServer server, ServerPlayer player, boolean restore, boolean asleep) {
      MapacheCutscene.stop(server);
      healWounds(server);
      if (bar != null) {
         bar.removeAllPlayers();
         bar = null;
      }

      bossMaxHealth = 0.0F;
      if (player != null && restore) {
         player.getAttribute(Attributes.SCALE).setBaseValue(1.0);
         player.getAttribute(Attributes.MAX_HEALTH).removeModifier(HEALTH);
         player.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(DAMAGE);
         player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).removeModifier(KNOCKBACK);
         player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).removeModifier(REACH);
         player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
         player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
         player.removeEffect(MobEffects.JUMP);
         if (CPM) {
            if (asleep) {
               MapacheCpm.wear(player, "mapache_jefe");
            } else {
               MapacheCpm.reset(player);
            }
         }

         MapachePowers.take(player);
         fly(player, false);
         immediateRespawn(player, player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN));
      }

      boss = null;
      transforming = -1;
   }

   private static void celebrate() {
      int t = 120 - fxTicks--;
      if (t % 6 == 0 && fxLevel != null) {
         RandomSource random = fxLevel.getRandom();
         int[] palette = new int[]{15015226, 15542171, 10827753, 4482287, 2743263, 5824323, 16048962, 16095785};
         FireworkExplosion explosion = new FireworkExplosion(
            Shape.values()[random.nextInt(Shape.values().length)],
            IntList.of(palette[random.nextInt(8)], palette[random.nextInt(8)]),
            IntList.of(16777215),
            true,
            true
         );
         ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
         stack.set(DataComponents.FIREWORKS, new Fireworks(1 + random.nextInt(2), List.of(explosion)));
         double a = random.nextDouble() * Math.PI * 2.0;
         double r = 2.0 + random.nextDouble() * 6.0;
         fxLevel.addFreshEntity(new FireworkRocketEntity(fxLevel, fxPos.x + Math.cos(a) * r, fxPos.y + 1.0, fxPos.z + Math.sin(a) * r, stack));
         if (fxTicks <= 0) {
            fxLevel = null;
         }
      }
   }

   private static void immediateRespawn(ServerPlayer player, boolean on) {
      player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.IMMEDIATE_RESPAWN, on ? 1.0F : 0.0F));
   }
}
