package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.SavedDataType;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonConfig;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CubeWorld {
   public static final int ABSENT = 0;
   public static final int BUILDING = 1;
   public static final int STANDING = 2;
   public static final int DESTRUCT = 3;
   public static final int CLEARING = 4;
   public static final int BUILD_PER_TICK = 4000;
   public static final int CLEAR_PER_TICK = 8000;
   public static final int COUNTDOWN_TICKS = 2400;
   public static final int PATROL_TICKS = 6000;
   public static final int MAX_DRONES = 40;
   public static final float REACTOR_HEALTH = 400.0F;
   public static final float BLAST_DAMAGE = 30.0F;
   public static final String NAME = "Cubo Phora";
   public static final int HEIGHT = 1000;
   public static final int MIN_Y = 639;
   public static final int MAX_Y = 1489;
   private static CubeLayout layout;
   private static Iterator<Entry<BlockPos, BlockState>> build;
   private static Iterator<BlockPos> clearing;
   private static BlockPos buildOrigin;
   private static boolean started;
   private static int patrol;
   private static int checks;
   private static int blast;
   private static ServerBossEvent bar;
   private static ServerBossEvent alarm;

   public static ServerLevel level(MinecraftServer server) {
      return SpaceWorld.level(server, Planet.EARTH);
   }

   public static boolean is(Level level) {
      return level != null && level.dimension().equals(SpaceWorld.KEY);
   }

   public static BlockPos center(MinecraftServer server) {
      CubeWorld.Data d = CubeWorld.Data.get(server);
      return d.center == Long.MIN_VALUE ? null : BlockPos.of(d.center);
   }

   public static BlockPos origin(MinecraftServer server) {
      BlockPos c = center(server);
      return c == null ? null : c.offset(-39, -39, -39);
   }

   public static CubeLayout layout(MinecraftServer server) {
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (layout == null || layout.seed != d.seed) {
         layout = new CubeLayout(d.seed);
      }

      return layout;
   }

   public static int state(MinecraftServer server) {
      return CubeWorld.Data.get(server).state;
   }

   public static boolean sealed(MinecraftServer server) {
      return CubeWorld.Data.get(server).generators != 15;
   }

   public static int generatorsOn(MinecraftServer server) {
      return Integer.bitCount(CubeWorld.Data.get(server).generators);
   }

   public static AABB box(MinecraftServer server) {
      BlockPos o = origin(server);
      if (o == null) {
         return null;
      }

      int m = 4;
      return new AABB(o.getX() - m, o.getY() - m, o.getZ() - m, o.getX() + 79 + m, o.getY() + 79 + m, o.getZ() + 79 + m);
   }

   public static boolean protects(Level level, BlockPos pos) {
      if (level instanceof ServerLevel l && is(level)) {
         CubeWorld.Data d = CubeWorld.Data.get(l.getServer());
         if (d.state != 2 && d.state != 1 && d.state != 3) {
            return false;
         }

         AABB box = box(l.getServer());
         return box != null && box.contains(Vec3.atCenterOf(pos));
      } else {
         return false;
      }
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(CubePayload.TYPE, CubePayload.CODEC);
      ServerTickEvents.END_SERVER_TICK.register(CubeWorld::tick);
      SeasonConfig.onChange(Feature.CUBO, (server, on) -> sync(server, null));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> sync(server, handler.player));
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, entity) -> {
         if (!player.isCreative() && protects(level, pos)) {
            P.sendOverlayMessage(player, Component.literal("El casco del Cubo Phora no se puede romper.").withColor(16763238));
            return false;
         } else {
            return true;
         }
      });
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "cubo"
                              )
                              .requires(ModeratorAccess::admin))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("crear")
                                    .executes(c -> say((CommandSourceStack)c.getSource(), create((CommandSourceStack)c.getSource(), null))))
                                 .then(
                                    Commands.argument("centro", BlockPosArgument.blockPos())
                                       .executes(
                                          c -> say(
                                             (CommandSourceStack)c.getSource(),
                                             create((CommandSourceStack)c.getSource(), BlockPosArgument.getBlockPos(c, "centro"))
                                          )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("quitar")
                              .executes(c -> say((CommandSourceStack)c.getSource(), remove(((CommandSourceStack)c.getSource()).getServer())))
                        ))
                     .then(
                        Commands.literal("estado")
                           .executes(c -> say((CommandSourceStack)c.getSource(), status(((CommandSourceStack)c.getSource()).getServer())))
                     ))
                  .then(CubeWreck.command())
            )
         );
      CubeWreck.register();
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         layout = null;
         build = null;
         clearing = null;
         started = false;
         bar = null;
         alarm = null;
      });
   }

   private static boolean enabled() {
      return Feature.CUBO.on();
   }

   public static void tick(MinecraftServer server) {
      ServerLevel level = level(server);
      if (level != null) {
         CubeWorld.Data d = CubeWorld.Data.get(server);
         if (!started) {
            started = true;
            if (d.state == 1) {
               startBuild(server, level, d, false);
            }

            if (d.state == 4) {
               startClear(server, level, d);
            }
         }

         switch (d.state) {
            case 0:
               break;
            case 1:
               if (!enabled()) {
                  startClear(server, level, d);
               } else {
                  int n = 0;

                  while (build.hasNext() && n++ < 4000) {
                     place(level, (Entry<BlockPos, BlockState>)build.next());
                  }

                  if (!build.hasNext()) {
                     finish(server, level, d);
                  }
               }
               break;
            case 2:
               if (!enabled()) {
                  startClear(server, level, d);
               } else {
                  standing(server, level, d);
               }
               break;
            case 3:
               countdown(server, level, d);
               break;
            case 4:
               clearStep(server, level, d);
               break;
            default:
               d.set(0);
         }
      }
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), true);
      return 1;
   }

   public static String create(CommandSourceStack source, BlockPos at) {
      MinecraftServer server = source.getServer();
      ServerLevel level = level(server);
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (level == null) {
         return "El espacio de la Tierra no existe en este mundo.";
      }

      if (!enabled()) {
         return "El Cubo Phora está apagado en el menú de temporada: prendelo primero.";
      }

      if (d.state != 0) {
         return "Ya hay un Cubo Phora en " + describe(center(server)) + ": usá /cubo quitar antes de crear otro.";
      }

      BlockPos c = at;
      if (c == null) {
         Entity e = source.getEntity();
         if (e == null) {
            return "Desde la consola indicá el centro: /cubo crear <x> <y> <z>.";
         }

         if (is(e.level())) {
            Vec3 look = e.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
            c = BlockPos.containing(e.position().add(flat.scale(69.0)));
         } else {
            c = new BlockPos(e.getBlockX(), 1000, e.getBlockZ());
         }
      }

      c = new BlockPos(c.getX(), Math.clamp(c.getY(), 639, 1489), c.getZ());
      AABB area = new AABB(c).inflate(46.0);

      for (ServerPlayer p : level.players()) {
         if (area.contains(p.position())) {
            return "Hay alguien donde aparecería el Cubo Phora (" + p.getName().getString() + "): correlo o elegí otro lugar.";
         }
      }

      d.center = c.asLong();
      d.setDirty();
      startBuild(server, level, d, true);
      return "El Cubo Phora se está armando en " + describe(c) + " (espacio de la Tierra).";
   }

   public static String remove(MinecraftServer server) {
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (d.state == 0) {
         return "No hay ningún Cubo Phora.";
      }

      String where = describe(center(server));
      clearNow(server);
      return "Se quitó el Cubo Phora de " + where + ".";
   }

   public static String status(MinecraftServer server) {
      CubeWorld.Data d = CubeWorld.Data.get(server);

      return switch (d.state) {
         case 1 -> "El Cubo Phora se está armando en " + describe(center(server)) + ".";
         case 2 -> "El Cubo Phora está en "
            + describe(center(server))
            + ": generadores "
            + generatorsOn(server)
            + "/4"
            + (sealed(server) ? ", núcleo sellado." : ", núcleo abierto.");
         case 3 -> "El Cubo Phora se autodestruye en " + (d.countdown + 19) / 20 + " s.";
         case 4 -> "El Cubo Phora se está desarmando.";
         default -> "No hay ningún Cubo Phora. Usá /cubo crear para llamarlo.";
      };
   }

   private static String describe(BlockPos c) {
      return c == null ? "?" : c.getX() + " " + c.getY() + " " + c.getZ();
   }

   public static void buildNow(MinecraftServer server) {
      buildNow(server, null);
   }

   public static void buildNow(MinecraftServer server, BlockPos at) {
      ServerLevel level = level(server);
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (level != null) {
         clearNow(server);
         if (at != null) {
            d.center = at.asLong();
         }

         if (d.center == Long.MIN_VALUE) {
            BlockPos spawn = P.getRespawnData(server.overworld()).pos();
            d.center = new BlockPos(spawn.getX(), 1000, spawn.getZ() + 700).asLong();
         }

         startBuild(server, level, d, true);

         while (build.hasNext()) {
            place(level, (Entry<BlockPos, BlockState>)build.next());
         }

         finish(server, level, d);
      }
   }

   public static void clearNow(MinecraftServer server) {
      ServerLevel level = level(server);
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (level != null && d.state != 0) {
         if (d.state != 4) {
            startClear(server, level, d);
         }

         while (d.state == 4) {
            clearStep(server, level, d);
         }
      }
   }

   private static void startBuild(MinecraftServer server, ServerLevel level, CubeWorld.Data d, boolean fresh) {
      if (fresh) {
         d.seed = level.getRandom().nextLong();
         d.generators = 0;
         d.countdown = 0;
      }

      d.set(1);
      layout = null;
      CubeLayout l = layout(server);
      BlockPos o = origin(server);
      forceChunks(server, level, true);
      buildOrigin = o;
      build = l.blocks().entrySet().iterator();
      sync(server, null);
   }

   private static void place(ServerLevel level, Entry<BlockPos, BlockState> e) {
      level.setBlock(buildOrigin.offset((Vec3i)e.getKey()), (BlockState)e.getValue(), 2);
   }

   private static void finish(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      CubeLayout l = layout(server);
      BlockPos o = origin(server);
      RandomSource r = level.getRandom();

      for (BlockPos p : l.drones) {
         spawnDrone(level, Vec3.atCenterOf(o.offset(p)));
      }

      for (BlockPos p : l.gunships) {
         spawnShip(level, new CubeGunship(Spaceflight.CUBE_GUNSHIP, level), Vec3.atCenterOf(o.offset(p)));
      }

      for (BlockPos p : l.carriers) {
         spawnShip(level, new CubeCarrier(Spaceflight.CUBE_CARRIER, level), Vec3.atCenterOf(o.offset(p)));
      }

      for (int i = 0; i < l.chests.size(); i++) {
         fill(level, o.offset((Vec3i)l.chests.get(i)), r, i % 4 == 0);
      }

      BlockPos c = o.offset(CubeLayout.REACTOR);

      for (CubeReactor old : level.getEntitiesOfClass(CubeReactor.class, new AABB(c).inflate(8.0))) {
         old.discard();
      }

      CubeReactor reactor = new CubeReactor(Spaceflight.CUBE_REACTOR, level);
      P.snapTo(reactor, c.getX() + 0.5, c.getY() - 2.5, c.getZ() + 0.5, 0.0F, 0.0F);
      level.addFreshEntity(reactor);
      forceChunks(server, level, false);
      build = null;
      patrol = 0;
      d.set(2);
      sync(server, null);
   }

   private static void spawnShip(ServerLevel level, CubeDrone ship, Vec3 at) {
      level.getChunk(BlockPos.containing(at));
      P.snapTo(ship, at.x, at.y - ship.getBbHeight() * 0.5, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
      ship.setPersistenceRequired();
      level.addFreshEntity(ship);
   }

   private static void spawnDrone(ServerLevel level, Vec3 at) {
      level.getChunk(BlockPos.containing(at));
      CubeDrone drone = new CubeDrone(Spaceflight.CUBE_DRONE, level);
      P.snapTo(drone, at.x, at.y - 0.3, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
      drone.setPersistenceRequired();
      level.addFreshEntity(drone);
   }

   static void fill(ServerLevel level, BlockPos pos, RandomSource r, boolean rich) {
      if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
         ArrayList<ItemStack> loot = new ArrayList();
         loot.add(new ItemStack(Spaceflight.STEEL_PLATE, 3 + r.nextInt(rich ? 8 : 4)));
         loot.add(new ItemStack(Items.IRON_INGOT, 5 + r.nextInt(8)));
         loot.add(new ItemStack(Items.REDSTONE, 6 + r.nextInt(10)));
         if (r.nextInt(2) == 0) {
            loot.add(new ItemStack(Items.ENDER_PEARL, 1 + r.nextInt(3)));
         }

         loot.add(new ItemStack(r.nextInt(3) == 0 ? OxygenTanks.LARGE : OxygenTanks.MEDIUM));
         if (r.nextInt(3) == 0) {
            loot.add(new ItemStack(Items.GOLDEN_APPLE, 1 + r.nextInt(2)));
         }

         if (r.nextInt(4) == 0) {
            loot.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 4 + r.nextInt(8)));
         }

         if (rich) {
            loot.add(new ItemStack(Items.DIAMOND, 2 + r.nextInt(4)));
            loot.add(new ItemStack(Items.EMERALD, 4 + r.nextInt(8)));
         }

         if (rich && r.nextInt(3) == 0) {
            loot.add(new ItemStack(Spaceflight.BLASTER));
         }

         for (ItemStack stack : loot) {
            chest.setItem(r.nextInt(chest.getContainerSize()), stack);
         }
      }
   }

   private static List<ServerPlayer> inside(MinecraftServer server, ServerLevel level, double margin) {
      AABB box = box(server);
      ArrayList<ServerPlayer> list = new ArrayList();
      if (box == null) {
         return list;
      }

      box = box.inflate(margin);

      for (ServerPlayer p : level.players()) {
         if (p.isAlive() && !p.isSpectator() && box.contains(p.position())) {
            list.add(p);
         }
      }

      return list;
   }

   private static void tell(List<ServerPlayer> players, String text, int color) {
      for (ServerPlayer p : players) {
         p.sendSystemMessage(Component.literal(text).withColor(color));
      }
   }

   private static void standing(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      List<ServerPlayer> players = inside(server, level, 2.0);
      CubeLayout l = layout(server);
      BlockPos o = origin(server);
      if (!players.isEmpty() && ++checks % 10 == 0) {
         for (int i = 0; i < l.levers.size(); i++) {
            int bit = 1 << i;
            if ((d.generators & bit) == 0) {
               BlockPos lever = o.offset((Vec3i)l.levers.get(i));
               if (level.hasChunkAt(lever)) {
                  BlockState s = level.getBlockState(lever);
                  if (s.is(Blocks.LEVER) && (Boolean)s.getValue(LeverBlock.POWERED)) {
                     d.generators |= bit;
                     d.setDirty();
                     generatorOn(level, o.offset((Vec3i)l.generators.get(i)), players, Integer.bitCount(d.generators));
                  }
               }
            }
         }

         if (d.generators == 15 && sealsClosed(level, o, l)) {
            openCore(server, level, o, l, players);
         }
      }

      if (!players.isEmpty() && ++patrol >= 6000) {
         patrol = 0;
         AABB box = box(server);
         int alive = level.getEntitiesOfClass(CubeDrone.class, box).size();

         for (int i = 0; i < 3 && alive + i < 40 && !l.drones.isEmpty(); i++) {
            spawnDrone(level, Vec3.atCenterOf(o.offset((Vec3i)l.drones.get(level.getRandom().nextInt(l.drones.size())))));
         }

         int gunships = level.getEntitiesOfClass(CubeGunship.class, box).size();
         if (gunships < 6 && !l.gunships.isEmpty()) {
            spawnShip(
               level,
               new CubeGunship(Spaceflight.CUBE_GUNSHIP, level),
               Vec3.atCenterOf(o.offset((Vec3i)l.gunships.get(level.getRandom().nextInt(l.gunships.size()))))
            );
         }
      }

      if (bar == null) {
         bar = new ServerBossEvent(Component.literal("Cubo Phora".toUpperCase()), BossBarColor.GREEN, BossBarOverlay.NOTCHED_6);
      }

      if (d.generators != 15) {
         bar.setName(Component.literal("Cubo Phora".toUpperCase() + " · Generadores " + generatorsOn(server) + "/4"));
         bar.setColor(BossBarColor.GREEN);
         bar.setProgress(generatorsOn(server) / 4.0F);
      } else {
         CubeReactor reactor = reactor(server, level);
         bar.setName(Component.literal("NÚCLEO DEL " + "Cubo Phora".toUpperCase()));
         bar.setColor(BossBarColor.RED);
         bar.setProgress(reactor == null ? 0.0F : reactor.getHealth() / reactor.getMaxHealth());
      }

      show(bar, players);
   }

   private static void show(ServerBossEvent event, List<ServerPlayer> players) {
      for (ServerPlayer p : players) {
         if (!event.getPlayers().contains(p)) {
            event.addPlayer(p);
         }
      }

      for (ServerPlayer p : List.copyOf(event.getPlayers())) {
         if (!players.contains(p)) {
            event.removePlayer(p);
         }
      }
   }

   public static CubeReactor reactor(MinecraftServer server, ServerLevel level) {
      BlockPos o = origin(server);
      if (o == null) {
         return null;
      }

      BlockPos c = o.offset(CubeLayout.REACTOR);
      List<CubeReactor> list = level.getEntitiesOfClass(CubeReactor.class, new AABB(c).inflate(8.0));
      return list.isEmpty() ? null : (CubeReactor)list.getFirst();
   }

   private static void generatorOn(ServerLevel level, BlockPos center, List<ServerPlayer> players, int count) {
      for (int x = -2; x <= 2; x++) {
         for (int y = -2; y <= 2; y++) {
            for (int z = -2; z <= 2; z++) {
               BlockPos p = center.offset(x, y, z);
               BlockState s = level.getBlockState(p);
               if (s.is(CubeBlocks.CORE)) {
                  level.setBlock(p, CubeBlocks.CORE_LIT.defaultBlockState(), 2);
               }
            }
         }
      }

      level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 1.0F);
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 30, 1.2, 1.2, 1.2, 0.0);
      tell(players, "⚡ Generador " + count + " de 4 en línea." + (count < 4 ? "" : " Los sellos del núcleo se abren…"), 8122528);
   }

   private static boolean sealsClosed(ServerLevel level, BlockPos o, CubeLayout l) {
      for (List<BlockPos> seal : l.seals) {
         BlockPos p = o.offset((Vec3i)seal.get(seal.size() / 2));
         if (level.hasChunkAt(p) && !level.getBlockState(p).isAir()) {
            return true;
         }
      }

      return false;
   }

   private static void openCore(MinecraftServer server, ServerLevel level, BlockPos o, CubeLayout l, List<ServerPlayer> players) {
      for (List<BlockPos> seal : l.seals) {
         for (BlockPos p : seal) {
            level.setBlock(o.offset(p), Blocks.AIR.defaultBlockState(), 3);
         }
      }

      CubeReactor reactor = reactor(server, level);
      if (reactor != null) {
         int crew = Math.min(10, Math.max(1, players.size()));
         reactor.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0F + 150 * (crew - 1));
         reactor.setHealth(reactor.getMaxHealth());
      }

      BlockPos c = o.offset(CubeLayout.REACTOR);
      level.playSound(null, c, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 4.0F, 0.5F);
      level.playSound(null, c, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 4.0F, 0.5F);

      for (ServerPlayer p : players) {
         p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("¡El núcleo está abierto!").withColor(8122528)));
         p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Destruí el reactor del centro del Cubo Phora")));
      }
   }

   public static void reactorDestroyed(MinecraftServer server) {
      CubeWorld.Data d = CubeWorld.Data.get(server);
      if (d.state == 2) {
         d.countdown = 2400;
         d.set(3);
         if (bar != null) {
            bar.removeAllPlayers();
         }

         ServerLevel level = level(server);
         if (level != null) {
            for (ServerPlayer p : inside(server, level, 60.0)) {
               p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("¡AUTODESTRUCCIÓN!").withColor(16734810)));
               p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Salí del Cubo Phora antes de que explote")));
            }

            tell(
               inside(server, level, 60.0),
               "☢ El reactor cayó y el Cubo Phora se autodestruye: tenés 2 minutos para salir. El botín flota junto al núcleo.",
               16763238
            );
            sync(server, null);
         }
      }
   }

   private static void countdown(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      int left = --d.countdown;
      if (left % 20 == 0) {
         d.setDirty();
      }

      List<ServerPlayer> near = inside(server, level, 80.0);
      if (alarm == null) {
         alarm = new ServerBossEvent(Component.literal("AUTODESTRUCCIÓN"), BossBarColor.RED, BossBarOverlay.PROGRESS);
      }

      alarm.setProgress(Math.max(0.0F, left / 2400.0F));
      alarm.setName(Component.literal("AUTODESTRUCCIÓN DEL " + "Cubo Phora".toUpperCase() + " · " + (left + 19) / 20 + " s"));
      show(alarm, near);
      RandomSource r = level.getRandom();
      BlockPos o = origin(server);
      if (left % 20 == 0) {
         for (ServerPlayer p : near) {
            level.playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.8F, left < 400 ? 1.5F : 0.9F);
         }
      }

      if (left % (left < 400 ? 6 : 15) == 0 && o != null) {
         BlockPos at = o.offset(1 + r.nextInt(77), 1 + r.nextInt(77), 1 + r.nextInt(77));
         if (level.hasChunkAt(at)) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            level.playSound(null, at, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3.0F, 0.7F + r.nextFloat() * 0.3F);
         }
      }

      if (left <= 0) {
         blowUp(server, level, d);
      }
   }

   private static void blowUp(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      if (alarm != null) {
         alarm.removeAllPlayers();
      }

      BlockPos c = center(server);
      AABB box = box(server);
      if (c != null) {
         blast = 50;

         for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(c)) < 160000.0) {
               level.playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.MASTER, 4.0F, 0.4F);
            }
         }

         for (ServerPlayer p : inside(server, level, 6.0)) {
            Vec3 away = p.position().subtract(Vec3.atCenterOf(c));
            away = away.lengthSqr() < 0.01 ? new Vec3(0.0, 1.0, 0.0) : away.normalize();
            P.hurtServer(p, level, level.damageSources().explosion(null, null), 30.0F);
            p.setDeltaMovement(away.scale(3.0));
            p.hasImpulse = true;
            p.sendSystemMessage(Component.literal("\ud83d\udca5 El Cubo Phora explotó con vos adentro.").withColor(16734810));
         }

         for (Entity e : level.getEntities((Entity)null, box, ex -> ex instanceof CubeDrone || ex instanceof CubeReactor || ex instanceof LaserBolt)) {
            e.discard();
         }
      }

      startClear(server, level, d);
   }

   private static void blastStep(MinecraftServer server, ServerLevel level) {
      if (blast > 0) {
         blast--;
         BlockPos c = center(server);
         if (c != null) {
            RandomSource r = level.getRandom();

            for (int i = 0; i < 4; i++) {
               double x = c.getX() + (r.nextDouble() - 0.5) * 76.0;
               double y = c.getY() + (r.nextDouble() - 0.5) * 76.0;
               double z = c.getZ() + (r.nextDouble() - 0.5) * 76.0;
               P.sendParticles(level, ParticleTypes.EXPLOSION_EMITTER, true, true, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
               P.sendParticles(level, ParticleTypes.END_ROD, true, true, x, y, z, 10, 2.0, 2.0, 2.0, 0.6);
            }

            if (blast % 10 == 0) {
               for (ServerPlayer p : level.players()) {
                  if (p.distanceToSqr(Vec3.atCenterOf(c)) < 160000.0) {
                     level.playSound(
                        null, p.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.MASTER, 2.5F, 0.5F + r.nextFloat() * 0.3F
                     );
                  }
               }
            }
         }
      }
   }

   private static void startClear(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      if (bar != null) {
         bar.removeAllPlayers();
      }

      if (alarm != null) {
         alarm.removeAllPlayers();
      }

      d.set(4);
      build = null;
      AABB box = box(server);
      if (box == null) {
         d.set(0);
      } else {
         forceChunks(server, level, true);

         for (Entity e : level.getEntities((Entity)null, box, ex -> ex instanceof CubeDrone || ex instanceof CubeReactor || ex instanceof LaserBolt)) {
            e.discard();
         }

         ArrayList<BlockPos> own = new ArrayList();
         BlockPos o = origin(server);

         for (BlockPos p : layout(server).blocks().keySet()) {
            own.add(o.offset(p));
         }

         Collections.shuffle(own, new Random(d.seed));
         final Iterator<BlockPos> sweep = BlockPos.betweenClosed(
               BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)
            )
            .iterator();
         final Iterator<BlockPos> first = own.iterator();
         clearing = new Iterator<BlockPos>() {
            public boolean hasNext() {
               return first.hasNext() || sweep.hasNext();
            }

            public BlockPos next() {
               return first.hasNext() ? (BlockPos)first.next() : (BlockPos)sweep.next();
            }
         };
         sync(server, null);
      }
   }

   private static void clearStep(MinecraftServer server, ServerLevel level, CubeWorld.Data d) {
      if (clearing == null) {
         startClear(server, level, d);
      } else {
         blastStep(server, level);
         int n = 0;

         while (clearing.hasNext() && n++ < 8000) {
            BlockPos pos = (BlockPos)clearing.next();
            if (!level.getBlockState(pos).isAir()) {
               level.removeBlockEntity(pos);
               level.setBlock(pos, Blocks.AIR.defaultBlockState(), 34);
            }
         }

         if (!clearing.hasNext()) {
            clearing = null;
            forceChunks(server, level, false);
            d.generators = 0;
            d.set(0);
            sync(server, null);
         }
      }
   }

   public static void forceChunks(MinecraftServer server, boolean force) {
      ServerLevel level = level(server);
      if (level != null) {
         forceChunks(server, level, force);
      }
   }

   private static void forceChunks(MinecraftServer server, ServerLevel level, boolean force) {
      AABB box = box(server);
      if (box != null) {
         for (int cx = (int)Math.floor(box.minX) >> 4; cx <= (int)Math.floor(box.maxX) >> 4; cx++) {
            for (int cz = (int)Math.floor(box.minZ) >> 4; cz <= (int)Math.floor(box.maxZ) >> 4; cz++) {
               level.setChunkForced(cx, cz, force);
            }
         }
      }
   }

   public static void sync(MinecraftServer server, ServerPlayer only) {
      CubeWorld.Data d = CubeWorld.Data.get(server);
      int state = enabled() ? d.state : 0;
      CubePayload payload = new CubePayload(state, d.center, 0);

      for (ServerPlayer p : only != null ? List.of(only) : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, CubePayload.TYPE)) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   private CubeWorld() {
   }

   public static final class Data extends ar.hombrosafio.compat.SavedData26 {
      public static final Codec<CubeWorld.Data> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.INT.optionalFieldOf("state", 0).forGetter(d -> d.state),
               Codec.LONG.optionalFieldOf("center", Long.MIN_VALUE).forGetter(d -> d.center),
               Codec.LONG.optionalFieldOf("seed", 0L).forGetter(d -> d.seed),
               Codec.INT.optionalFieldOf("generators", 0).forGetter(d -> d.generators),
               Codec.INT.optionalFieldOf("countdown", 0).forGetter(d -> d.countdown),
               Codec.LONG.optionalFieldOf("rebuild", 0L).forGetter(d -> d.rebuildAt)
            )
            .apply(i, CubeWorld.Data::new)
      );
      public static final SavedDataType<CubeWorld.Data> TYPE = new SavedDataType(Spaceflight.id("cube"), CubeWorld.Data::new, CODEC, DataFixTypes.LEVEL);
      public int state;
      public int generators;
      public int countdown;
      public long center;
      public long seed;
      public long rebuildAt;

      Data() {
         this(0, Long.MIN_VALUE, 0L, 0, 0, 0L);
      }

      Data(int state, long center, long seed, int generators, int countdown, long rebuildAt) {
         this.state = state;
         this.center = center;
         this.seed = seed;
         this.generators = generators;
         this.countdown = countdown;
         this.rebuildAt = rebuildAt;
      }

      public static CubeWorld.Data get(MinecraftServer server) {
         return (CubeWorld.Data)ar.hombrosafio.compat.P.dato(server.overworld().getDataStorage(), TYPE);
      }

      void set(int state) {
         this.state = state;
         this.setDirty();
      }
   }
}
