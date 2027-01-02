package ar.hombrosafio.coliseo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.RouletteColor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class MapachePowers {
   public static final String TAG = "hs_mapache_power";
   public static final int ROULETTE_WARN = 60;
   public static final int ROULETTE_BURN = 100;
   public static final int ROULETTE_COOLDOWN = 300;
   public static final int SLAM_COOLDOWN = 200;
   public static final int ROAR_COOLDOWN = 400;
   public static final float ROULETTE_BLAST = 140.0F;
   public static final float ROULETTE_BURN_DAMAGE = 20.0F;
   public static final float SLAM_DAMAGE = 135.0F;
   public static final double SLAM_RADIUS = 8.0;
   public static final double ROAR_RADIUS = 14.0;
   private static BlockPos testArena;
   private static final Map<UUID, Integer> picked = new HashMap();
   private static final List<MapachePowers.Wedge> wedges = new ArrayList();
   private static final Map<UUID, Integer> leaping = new HashMap();
   private static final Map<UUID, Long> lastUse = new HashMap();

   public static long lastUse(ServerPlayer boss) {
      return (Long)lastUse.getOrDefault(boss.getUUID(), -100L);
   }

   private MapachePowers() {
   }

   public static void register() {
      UseItemCallback.EVENT.register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(player, level, hand) -> use(player, hand)));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> (InteractionResult)(power(player.getItemInHand(hand)) == null
               ? InteractionResult.PASS
               : use(player, hand))
         );
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(player, level, hand, entity, hit) -> (InteractionResult)(power(player.getItemInHand(hand)) == null
               ? InteractionResult.PASS
               : use(player, hand))
         );
      registerRest();
   }

   public static InteractionResult use(Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      MapachePowers.Power power = power(stack);
      if (power == null) {
         return InteractionResult.PASS;
      }

      if (player instanceof ServerPlayer boss) {
         if (MapacheBoss.isBoss(boss) && MapacheBoss.transformingTicks() < 0) {
            lastUse.put(boss.getUUID(), boss.level().getGameTime());
            switch (power) {
               case RULETA:
                  if (boss.isShiftKeyDown()) {
                     cycle(boss);
                     return InteractionResult.SUCCESS;
                  }

                  if (!roulette((ServerLevel)boss.level(), pick(boss))) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case GOLPE:
                  leap(boss);
                  break;
               case RUGIDO:
                  roar(boss);
                  break;
               case ONDA:
                  if (!MapacheAttacks.wave(boss)) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case ESCUPITAJO:
                  if (!MapacheAttacks.spit(boss)) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case TORMENTA:
                  if (!MapacheAttacks.storm(boss)) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case TELETRANSPORTE:
                  if (!MapacheAttacks.teleport(boss)) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case AGARRE:
                  if (!MapacheAttacks.grab(boss)) {
                     return InteractionResult.FAIL;
                  }
                  break;
               case BOLA_DE_FUEGO:
                  if (!MapacheAttacks.fireball(boss)) {
                     return InteractionResult.FAIL;
                  }
            }

            return InteractionResult.SUCCESS;
         } else {
            P.sendOverlayMessage(boss, Component.literal("§7Solo el Mapache puede usar esto."));
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private static void registerRest() {
      ServerTickEvents.END_SERVER_TICK.register(MapachePowers::tick);
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (player instanceof ServerPlayer boss && MapacheBoss.isBoss(boss) && MapacheBoss.transformingTicks() < 0) {
            MapacheAttacks.scratch(boss);
         }

         return InteractionResult.PASS;
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         lastUse.clear();
         wedges.clear();
         leaping.clear();
         picked.clear();
         testArena = null;
         MapacheAttacks.clear();
      });
   }

   public static void arenaForTest(BlockPos center) {
      testArena = center;
   }

   public static BlockPos arena() {
      return testArena != null ? testArena : ColiseoSite.floorCenter();
   }

   public static ItemStack item(MapachePowers.Power power, ServerLevel level) {
      ItemStack stack = new ItemStack(power.item);
      CompoundTag tag = new CompoundTag();
      tag.putString("hs_mapache_power", power.name());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(power.title).withStyle(s -> s.withColor(15249482).withBold(true).withItalic(false)));
      stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(power.help).withStyle(s -> s.withColor(11774365).withItalic(false)))));
      stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
      stack.remove(DataComponents.INSTRUMENT);
      return stack;
   }

   public static MapachePowers.Power power(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data == null) {
         return null;
      }

      String name = P.getStringOr(data.copyTag(), "hs_mapache_power", "");

      for (MapachePowers.Power p : MapachePowers.Power.values()) {
         if (p.name().equals(name)) {
            return p;
         }
      }

      return null;
   }

   public static void give(ServerPlayer boss) {
      Inventory inventory = boss.getInventory();

      for (MapachePowers.Power power : MapachePowers.Power.values()) {
         ItemStack stack = item(power, (ServerLevel)boss.level());
         int slot = power.ordinal();
         ItemStack old = inventory.getItem(slot);
         if (!old.isEmpty() && !inventory.add(old.copy())) {
            P.spawnAtLocation(boss, boss.level(), old.copy());
         }

         inventory.setItem(slot, stack);
      }

      P.setSelectedSlot(inventory, 0);
      boss.inventoryMenu.broadcastChanges();
   }

   public static void take(ServerPlayer player) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (power(inventory.getItem(i)) != null) {
            inventory.setItem(i, ItemStack.EMPTY);
         }
      }

      player.inventoryMenu.broadcastChanges();
      picked.remove(player.getUUID());
      leaping.remove(player.getUUID());
      MapacheAttacks.stop(player.getUUID());
   }

   private static void cycle(ServerPlayer boss) {
      int next = (Integer)picked.getOrDefault(boss.getUUID(), -1) + 1;
      if (next >= RouletteColor.values().length) {
         next = -1;
      }

      picked.put(boss.getUUID(), next);
      if (next < 0) {
         P.sendOverlayMessage(boss, Component.literal("Ruleta: color al azar").withStyle(s -> s.withColor(15249482)));
      } else {
         RouletteColor color = RouletteColor.values()[next];
         P.sendOverlayMessage(boss, Component.literal("Ruleta: " + color.command).withStyle(s -> s.withColor(color.argb & 16777215).withBold(true)));
      }

      boss.level().playSound(null, boss.blockPosition(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
   }

   private static RouletteColor pick(ServerPlayer boss) {
      int choice = (Integer)picked.getOrDefault(boss.getUUID(), -1);
      return choice < 0 ? RouletteColor.values()[boss.getRandom().nextInt(RouletteColor.values().length)] : RouletteColor.values()[choice];
   }

   public static boolean roulette(ServerLevel level, RouletteColor color) {
      if (wedges.stream().anyMatch(w -> w.color == color)) {
         return false;
      }

      wedges.add(new MapachePowers.Wedge(level, color, new int[]{0}));
      level.playSound(null, arena(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 4.0F, 0.6F);
      return true;
   }

   public static boolean onWedge(Vec3 pos, RouletteColor color) {
      double x = pos.x - (arena().getX() + 0.5);
      double z = pos.z - (arena().getZ() + 0.5);
      return pos.y >= arena().getY()
         && pos.y <= arena().getY() + 6
         && ColiseoLayout.onFloor(x, z)
         && Math.hypot(x, z) > 3.6
         && ColiseoLayout.wedge(x, z) == color;
   }

   private static List<ServerPlayer> onArena(ServerLevel level) {
      return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(Vec3.atCenterOf(arena())) < 4900.0).toList();
   }

   private static void wedgeTick(MapachePowers.Wedge w) {
      int t = w.ticks[0]++;
      ServerLevel level = w.level;
      RouletteColor color = w.color;
      RandomSource random = level.getRandom();
      boolean warning = t < 60;
      DustParticleOptions dust = ar.hombrosafio.compat.P.polvo(color.argb & 16777215, 2.2F);

      for (int i = 0; i < (warning ? 6 : 4); i++) {
         double a = (color.ordinal() + random.nextDouble()) * Math.PI / 4.0;
         double r = 4.0 + random.nextDouble() * 35.0;
         double x = arena().getX() + 0.5 + Math.cos(a) * r;
         double z = arena().getZ() + 0.5 + Math.sin(a) * r;
         double y = arena().getY() + 1.1;
         if (warning) {
            if (t / 5 % 2 == 0) {
               level.sendParticles(dust, x, y, z, 1, 0.3, 0.05, 0.3, 0.0);
            }
         } else {
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 2, 0.4, 0.2, 0.4, 0.02);
            if (i == 0) {
               level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.5, z, 1, 0.3, 0.3, 0.3, 0.01);
            }
         }
      }

      if (warning && t % 20 == 0) {
         level.playSound(null, arena(), (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.HOSTILE, 3.0F, 0.8F + t / 60.0F);
      }

      if (t == 60) {
         level.playSound(null, arena(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5.0F, 0.7F);

         for (int i = 0; i < 8; i++) {
            double a = (color.ordinal() + (i + 0.5) / 8.0) * Math.PI / 4.0;
            double r = 8 + i % 3 * 10;
            level.sendParticles(
               ParticleTypes.EXPLOSION,
               arena().getX() + 0.5 + Math.cos(a) * r,
               arena().getY() + 1.5,
               arena().getZ() + 0.5 + Math.sin(a) * r,
               1,
               0.0,
               0.0,
               0.0,
               0.0
            );
         }

         ServerPlayer boss = MapacheBoss.player(level.getServer());

         for (ServerPlayer p : onArena(level)) {
            if (onWedge(p.position(), color)) {
               P.hurtServer(p, level, boss == null ? level.damageSources().explosion(null, null) : level.damageSources().mobAttack(boss), 140.0F);
               p.igniteForSeconds(5.0F);
            }
         }
      }

      if (!warning && t % 20 == 0) {
         for (ServerPlayer p : onArena(level)) {
            if (onWedge(p.position(), color)) {
               P.hurtServer(p, level, level.damageSources().inFire(), 20.0F);
               p.igniteForSeconds(3.0F);
            }
         }
      }
   }

   private static void leap(ServerPlayer boss) {
      Vec3 look = boss.getLookAngle();
      boss.setDeltaMovement(look.x * 0.9, 1.15, look.z * 0.9);
      boss.connection.send(new ClientboundSetEntityMotionPacket(boss));
      leaping.put(boss.getUUID(), 0);
      boss.level().playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 3.0F, 0.6F);
   }

   public static boolean leaping(ServerPlayer player) {
      return leaping.containsKey(player.getUUID());
   }

   public static void slam(ServerPlayer boss) {
      leaping.remove(boss.getUUID());
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)boss.level());
      Vec3 center = boss.position();
      level.playSound(null, boss.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.3, center.z, 1, 0.0, 0.0, 0.0, 0.0);

      for (int i = 0; i < 16; i++) {
         double a = i * Math.PI / 8.0;
         level.sendParticles(
            ParticleTypes.CLOUD, center.x + Math.cos(a) * 8.0 * 0.6, center.y + 0.3, center.z + Math.sin(a) * 8.0 * 0.6, 1, 0.0, 0.0, 0.0, 0.05
         );
      }

      for (ServerPlayer p : level.players()) {
         if (p != boss && !p.isSpectator() && p.isAlive()) {
            double d = p.position().distanceTo(center);
            if (!(d > 8.0)) {
               float damage = (float)(135.0 * (1.0 - d / 8.0 * 0.6));
               P.hurtServer(p, level, level.damageSources().mobAttack(boss), damage);
               Vec3 away = p.position().subtract(center).multiply(1.0, 0.0, 1.0);
               if (away.lengthSqr() < 1.0E-4) {
                  away = new Vec3(1.0, 0.0, 0.0);
               }

               away = away.normalize().scale(1.6 * (1.0 - d / 8.0) + 0.4);
               p.setDeltaMovement(away.x, 0.7, away.z);
               p.connection.send(new ClientboundSetEntityMotionPacket(p));
            }
         }
      }
   }

   public static void roar(ServerPlayer boss) {
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)boss.level());
      level.playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5.0F, 0.5F);
      level.sendParticles(ParticleTypes.SONIC_BOOM, boss.getX(), boss.getEyeY(), boss.getZ(), 1, 0.0, 0.0, 0.0, 0.0);

      for (int i = 0; i < 12; i++) {
         double a = i * Math.PI / 6.0;
         level.sendParticles(
            ParticleTypes.SONIC_BOOM, boss.getX() + Math.cos(a) * 5.0, boss.getY() + 1.5, boss.getZ() + Math.sin(a) * 5.0, 1, 0.0, 0.0, 0.0, 0.0
         );
      }

      for (ServerPlayer p : level.players()) {
         if (p != boss && !p.isSpectator() && p.isAlive() && !(p.distanceTo(boss) > 14.0)) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1), boss);
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0), boss);
         }
      }
   }

   private static void tick(MinecraftServer server) {
      MapacheAttacks.tick(server);

      for (MapachePowers.Wedge w : List.copyOf(wedges)) {
         wedgeTick(w);
         if (w.ticks[0] > 160) {
            wedges.remove(w);
         }
      }

      for (UUID id : List.copyOf(leaping.keySet())) {
         ServerPlayer boss = server.getPlayerList().getPlayer(id);
         if (boss == null) {
            leaping.remove(id);
         } else {
            int t = (Integer)leaping.merge(id, 1, Integer::sum);
            if (t > 5 && boss.onGround() || t > 80) {
               slam(boss);
            }
         }
      }
   }

   public static int activeWedges() {
      return wedges.size();
   }

   public enum Power {
      RULETA("Ruleta de la muerte", Items.CLOCK, "Agachado + click derecho: elegir color. Click derecho: lanzarla."),
      GOLPE("Golpe al piso", Items.RABBIT_FOOT, "Saltás y al caer una onda expansiva daña y empuja."),
      RUGIDO("Rugido", Items.GOAT_HORN, "Ralentiza y debilita a los jugadores cercanos."),
      ONDA("Onda expansiva", Items.ECHO_SHARD, "Un anillo sale de vos por el piso: daña y empuja lejos. Se esquiva saltando."),
      ESCUPITAJO("Escupitajo", Items.SLIME_BALL, "Marca círculos bajo los jugadores: al caer, daña y envenena a los que no salieron."),
      TORMENTA("Tormenta", (Item)Items.LIGHTNING_ROD, "Un rayo cae sobre cada jugador y le saca mucha vida."),
      TELETRANSPORTE("Teletransporte", Items.ENDER_EYE, "Te lleva a vos y a todos los que pelean a un lugar al azar."),
      AGARRE("Agarre", Items.LEAD, "Agarrás al de adelante y lo aplastás: daño constante hasta soltarlo."),
      BOLA_DE_FUEGO("Bola de fuego", Items.FIRE_CHARGE, "Lanzás una bola de fuego que explota, hace mucho daño y rompe todo.");

      final String title;
      final Item item;
      final String help;

      Power(String title, Item item, String help) {
         this.title = title;
         this.item = item;
         this.help = help;
      }
   }

   private record Wedge(ServerLevel level, RouletteColor color, int[] ticks) {
   }
}
