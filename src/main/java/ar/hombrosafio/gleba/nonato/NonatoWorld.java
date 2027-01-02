package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import net.minecraft.Util;
import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.dungeon.DungeonLoot;
import ar.hombrosafio.gleba.GlebaChest;
import ar.hombrosafio.gleba.GlebaMobs;
import ar.hombrosafio.gleba.GlebaChest.ChestBlock;
import ar.hombrosafio.gleba.nonato.NonatoBoss.Attack;
import ar.hombrosafio.gleba.nonato.NonatoLayout.Cavity;
import ar.hombrosafio.gleba.nonato.NonatoLayout.Kind;
import ar.hombrosafio.gleba.nonato.NonatoLayout.Rib;
import ar.hombrosafio.gleba.nonato.NonatoLayout.Room;
import ar.hombrosafio.space.GlebaContent;
import ar.hombrosafio.space.GlebaTerrain;
import ar.hombrosafio.space.RedPlanetWorld;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class NonatoWorld {
   public static final String MOB_TAG = "nonato_mob";
   public static final String KEEPER_TAG = "nonato_keeper";
   private static final int WRITE_BUDGET = 8000;
   private static final int CHUNKS_PER_TICK = 1;
   private static final int SNAPSHOT_HEIGHT = 320;
   private static NonatoWorld.Saved data = new NonatoWorld.Saved();
   private static Path file;
   private static NonatoLayout layout;
   private static int cursorX = Integer.MIN_VALUE;
   private static int cursorY;
   private static int cursorZ;
   private static int ticks;

   private NonatoWorld() {
   }

   public static NonatoWorld.Saved data() {
      return data;
   }

   public static NonatoLayout layout() {
      if (data.present && (layout == null || layout.centerX != data.centerX || layout.centerZ != data.centerZ)) {
         layout = new NonatoLayout(data.centerX, data.centerZ, data.entrySurface);
      }

      return data.present ? layout : null;
   }

   public static boolean ready() {
      return data.present && !data.building && !data.removing;
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(NonatoWorld::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         data = new NonatoWorld.Saved();
         file = null;
         layout = null;
      });
      ServerTickEvents.END_SERVER_TICK.register(NonatoWorld::tick);
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (P.entityTags(entity).contains("nonato_keeper") && entity.level() instanceof ServerLevel level) {
            level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY() + 0.5, entity.getZ(), new ItemStack(Nonato.KEY)));
            announce(level.getServer(), "El Guardián de la Matriz cayó. La Llave de Carne quedó en el suelo.");
         }
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, entity) -> player.isCreative() || !protectedAt(level, pos));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> {
               ItemStack stack = player.getItemInHand(hand);
               if (level.getBlockState(hit.getBlockPos()).is(Nonato.GATE)) {
                  if (!level.isClientSide() && level instanceof ServerLevel server && player instanceof ServerPlayer p) {
                     if (!stack.is(Nonato.KEY)) {
                        P.sendOverlayMessage(p, Component.literal("El sello palpita. Hace falta la Llave de Carne.").withStyle(ChatFormatting.RED));
                        return InteractionResult.FAIL;
                     }

                     stack.shrink(1);
                     openGate(server);
                  }

                  return InteractionResult.SUCCESS;
               } else {
                  boolean edit = stack.getItem() instanceof BlockItem
                     || stack.getItem() instanceof BucketItem
                     || stack.is(Items.FLINT_AND_STEEL)
                     || stack.is(Items.FIRE_CHARGE);
                  return (InteractionResult)(!edit
                        || player.isCreative()
                        || !protectedAt(level, hit.getBlockPos()) && !protectedAt(level, hit.getBlockPos().relative(hit.getDirection()))
                     ? InteractionResult.PASS
                     : InteractionResult.FAIL);
               }
            }
         );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                         "nonato"
                                                      )
                                                      .requires(ModeratorAccess::admin))
                                                   .then(
                                                      ((LiteralArgumentBuilder)Commands.literal("construir")
                                                            .executes(
                                                               c -> say(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  prepare(((CommandSourceStack)c.getSource()).getPlayerOrException(), false)
                                                               )
                                                            ))
                                                         .then(
                                                            Commands.literal("forzar")
                                                               .executes(
                                                                  c -> say(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     prepare(((CommandSourceStack)c.getSource()).getPlayerOrException(), true)
                                                                  )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("quitar")
                                                      .executes(
                                                         c -> say((CommandSourceStack)c.getSource(), remove(((CommandSourceStack)c.getSource()).getServer()))
                                                      )
                                                ))
                                             .then(Commands.literal("estado").executes(c -> say((CommandSourceStack)c.getSource(), status()))))
                                          .then(
                                             Commands.literal("ir")
                                                .executes(
                                                   c -> say(
                                                      (CommandSourceStack)c.getSource(), visit(((CommandSourceStack)c.getSource()).getPlayerOrException())
                                                   )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("invocar")
                                             .executes(c -> say((CommandSourceStack)c.getSource(), summon(((CommandSourceStack)c.getSource()).getServer())))
                                       ))
                                    .then(
                                       Commands.literal("cancelar")
                                          .executes(c -> say((CommandSourceStack)c.getSource(), cancel(((CommandSourceStack)c.getSource()).getServer())))
                                    ))
                                 .then(
                                    Commands.literal("cofre")
                                       .then(
                                          Commands.argument("nivel", StringArgumentType.word())
                                             .suggests((c, b) -> {
                                                for (String n : List.of("1", "2", "3", "jefe")) {
                                                   b.suggest(n);
                                                }

                                                return b.buildFuture();
                                             })
                                             .executes(
                                                c -> say(
                                                   (CommandSourceStack)c.getSource(),
                                                   placeSac(
                                                      ((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "nivel")
                                                   )
                                                )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("llave")
                                    .executes(
                                       c -> {
                                          P.placeItemBackInInventory(((CommandSourceStack)c.getSource())
                                             .getPlayerOrException()
                                             .getInventory()
                                             , new ItemStack(Nonato.KEY), Prediction.SERVER_ONLY);
                                          return say((CommandSourceStack)c.getSource(), "Recibiste la Llave de Carne.");
                                       }
                                    )
                              ))
                           .then(
                              Commands.literal("herramientas")
                                 .executes(
                                    c -> {
                                       for (Attack attack : Attack.values()) {
                                          P.placeItemBackInInventory(((CommandSourceStack)c.getSource())
                                             .getPlayerOrException()
                                             .getInventory()
                                             , new ItemStack((ItemLike)Nonato.CONTROLS.get(attack)), Prediction.SERVER_ONLY);
                                       }

                                       return say(
                                          (CommandSourceStack)c.getSource(), "Recibiste los controles del Nonato. Click derecho para activar cada ataque."
                                       );
                                    }
                                 )
                           ))
                        .then(Commands.literal("automatico").then(Commands.argument("activo", BoolArgumentType.bool()).executes(c -> {
                           data.automatic = BoolArgumentType.getBool(c, "activo");
                           save();
                           return say(
                              (CommandSourceStack)c.getSource(), data.automatic ? "El Nonato ataca solo." : "El Nonato solo usa los ataques de los controles."
                           );
                        }))))
                     .then(Commands.literal("vida").then(Commands.argument("corazones", IntegerArgumentType.integer(100, 1000000)).executes(c -> {
                        data.hearts = IntegerArgumentType.getInteger(c, "corazones");
                        save();
                        ServerLevel level = level(((CommandSourceStack)c.getSource()).getServer());
                        if (level != null) {
                           for (NonatoBoss boss : level.getEntitiesOfClass(NonatoBoss.class, arena(), b -> true)) {
                              boss.applyHealth(false);
                           }
                        }

                        return say((CommandSourceStack)c.getSource(), "Nonato: " + data.hearts + " corazones.");
                     }))))
                  .then(Commands.literal("atacar").then(Commands.argument("ataque", StringArgumentType.word()).suggests((c, b) -> {
                     for (Attack a : Attack.values()) {
                        b.suggest(a.id);
                     }

                     return b.buildFuture();
                  }).executes(c -> {
                     Attack attack = Attack.byId(StringArgumentType.getString(c, "ataque"));
                     if (attack == null) {
                        return say((CommandSourceStack)c.getSource(), "Ese ataque no existe.");
                     }

                     ServerLevel level = level(((CommandSourceStack)c.getSource()).getServer());
                     List<NonatoBoss> bosses = level == null ? List.of() : level.getEntitiesOfClass(NonatoBoss.class, arena(), b -> b.isAlive());
                     if (bosses.isEmpty()) {
                        return say((CommandSourceStack)c.getSource(), "No hay un Nonato activo.");
                     }

                     ((NonatoBoss)bosses.getFirst()).perform(attack);
                     return say((CommandSourceStack)c.getSource(), "Nonato: " + attack.label);
                  })))
            )
         );
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), false);
      return 1;
   }

   private static void announce(MinecraftServer server, String text) {
      server.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.DARK_RED), false);
   }

   public static ServerLevel level(MinecraftServer server) {
      return server.getLevel(RedPlanetWorld.KEY);
   }

   private static AABB arena() {
      return new AABB(data.centerX - 100, 0.0, data.centerZ - 100, data.centerX + 100, 100.0, data.centerZ + 100);
   }

   public static boolean protectedAt(Level level, BlockPos pos) {
      if (data.present && RedPlanetWorld.is(level)) {
         NonatoLayout l = layout();
         return l != null && l.nearStructure(pos.getX(), pos.getY(), pos.getZ());
      } else {
         return false;
      }
   }

   public static int[] nearestSite(long seed, int x, int z) {
      for (int r = 0; r <= 2400; r += 48) {
         for (int a = 0; a < Math.max(1, r / 24); a++) {
            double angle = a * Math.PI * 2.0 / Math.max(1, r / 24);
            int px = x + (int)(Math.cos(angle) * r);
            int pz = z + (int)(Math.sin(angle) * r);
            if (NonatoLayout.validSite(seed, px, pz)) {
               return new int[]{px, pz};
            }
         }
      }

      return null;
   }

   public static String prepare(ServerPlayer player, boolean force) {
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      if (!RedPlanetWorld.is(level)) {
         return "Hay que estar en Gleba: la Herida se abre cerca tuyo.";
      }

      if (data.present) {
         return "Ya hay un complejo del Nonato. Usá /nonato quitar antes de construir otro.";
      }

      int x = player.getBlockX();
      int z = player.getBlockZ();
      int[] entrance = NonatoLayout.entrance(x, z);
      if (!force && !NonatoLayout.validSite(level.getSeed(), x, z)) {
         int[] site = nearestSite(level.getSeed(), x, z);
         return "Acá la Herida quedaría bajo el agua o el Útero asomaría del suelo. "
            + (site == null ? "No encontré un lugar cercano." : "Probá parado en X " + site[0] + " Z " + site[1] + ".");
      }

      NonatoWorld.Saved saved = new NonatoWorld.Saved();
      saved.hearts = data.hearts;
      saved.automatic = data.automatic;
      saved.present = true;
      saved.building = true;
      saved.centerX = x;
      saved.centerZ = z;
      saved.entrySurface = Math.max(48, GlebaTerrain.surface(level.getSeed(), entrance[0], entrance[1]));
      data = saved;
      layout = null;
      cursorX = Integer.MIN_VALUE;
      LinkedHashSet<Long> chunks = new LinkedHashSet();

      for (Cavity c : layout().cavities) {
         int r = (int)Math.max(c.rx(), c.rz()) + 3 + 1;

         for (int cx = (int)(c.x() - r) >> 4; cx <= (int)(c.x() + r) >> 4; cx++) {
            for (int cz = (int)(c.z() - r) >> 4; cz <= (int)(c.z() + r) >> 4; cz++) {
               chunks.add(P.pack(cx, cz));
            }
         }
      }

      data.chunks = new ArrayList();

      for (long c : chunks) {
         data.chunks.add(new long[]{ChunkPos.getX(c), ChunkPos.getZ(c)});
      }

      save();
      return "Construyendo el complejo del Nonato (" + data.chunks.size() + " chunks). Mirá el avance con /nonato estado.";
   }

   public static String placeSac(ServerPlayer player, String level) {
      boolean boss = level.equals("jefe");
      int tier;
      switch (level) {
         case "1":
            tier = 0;
            break;
         case "2":
            tier = 1;
            break;
         case "3":
         case "jefe":
            tier = 2;
            break;
         default:
            return "Nivel inválido: usá 1, 2, 3 o jefe.";
      }

      HitResult hit = player.pick(8.0, 0.0F, false);
      BlockPos pos = hit instanceof BlockHitResult block && hit.getType() == Type.BLOCK
         ? block.getBlockPos().relative(block.getDirection())
         : player.blockPosition();
      ServerLevel world = ((net.minecraft.server.level.ServerLevel)player.level());
      if (!world.getBlockState(pos).canBeReplaced()) {
         return "Ahí no hay lugar para el saco.";
      }

      sac(world, pos, world.getRandom().nextLong(), tier, boss, player.getDirection().getOpposite());
      return "Saco de Gleba " + (boss ? "del jefe" : "de nivel " + level) + " colocado en " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + ".";
   }

   public static String status() {
      if (!data.present) {
         return "No hay complejo del Nonato.";
      }

      String state = data.removing
         ? "quitando, chunk " + data.index + "/" + data.chunks.size()
         : (data.building ? "construyendo, etapa " + data.stage + "/4, paso " + data.index : "listo");
      int[] entry = NonatoLayout.entrance(data.centerX, data.centerZ);
      return "Nonato: "
         + state
         + ". Útero en X "
         + data.centerX
         + " Z "
         + data.centerZ
         + ", Herida en X "
         + entry[0]
         + " Z "
         + entry[1]
         + ". Sello "
         + (data.gateOpen ? "abierto" : "cerrado")
         + ", salas activadas "
         + data.triggered.size()
         + ", "
         + (data.defeated ? "derrotado" : "sin derrotar")
         + ".";
   }

   public static String visit(ServerPlayer player) {
      if (!data.present) {
         return "No hay complejo del Nonato.";
      }

      ServerLevel level = level(player.level().getServer());
      int[] entry = NonatoLayout.entrance(data.centerX, data.centerZ);
      P.teleportTo(player, level, entry[0] + 0.5, data.entrySurface + 8, entry[1] + 0.5, Set.of(), 0.0F, 30.0F, true);
      return "Estás sobre la Herida.";
   }

   public static String summon(MinecraftServer server) {
      if (!ready()) {
         return "El complejo no está listo.";
      }

      ServerLevel level = level(server);
      if (!level.getEntitiesOfClass(NonatoBoss.class, arena(), b -> b.isAlive()).isEmpty()) {
         return "Ya hay un Nonato en el Útero.";
      }

      for (int cx = (data.centerX >> 4) - 1; cx <= (data.centerX >> 4) + 1; cx++) {
         for (int cz = (data.centerZ >> 4) - 1; cz <= (data.centerZ >> 4) + 1; cz++) {
            level.getChunk(cx, cz);
         }
      }

      NonatoBoss boss = (NonatoBoss)ar.hombrosafio.compat.P.create(Nonato.BOSS, level, EntitySpawnReason.COMMAND);
      if (boss == null) {
         return "No se pudo crear el Nonato.";
      }

      boss.setPos(data.centerX + 0.5, 8.0, data.centerZ + 0.5);
      boss.prepare();
      level.addFreshEntity(boss);
      data.defeated = false;
      save();
      return "El Nonato duerme en el Útero. Despierta cuando alguien se acerca.";
   }

   public static String cancel(MinecraftServer server) {
      ServerLevel level = level(server);
      if (level != null && data.present) {
         List<NonatoBoss> bosses = level.getEntitiesOfClass(NonatoBoss.class, arena(), b -> true);
         bosses.forEach(NonatoBoss::cancel);
         return bosses.isEmpty() ? "No había un Nonato activo." : "Nonato cancelado.";
      } else {
         return "No hay complejo del Nonato.";
      }
   }

   public static String remove(MinecraftServer server) {
      if (!data.present) {
         return "No hay complejo del Nonato.";
      }

      if (!data.building && !data.removing) {
         cancel(server);
         ServerLevel level = level(server);

         for (Entity e : new ArrayList(
            level.getEntitiesOfClass(
               Entity.class,
               new AABB(data.centerX - 280, 0.0, data.centerZ - 280, data.centerX + 280, 320.0, data.centerZ + 280),
               ex -> P.entityTags(ex).contains("nonato_mob")
            )
         )) {
            e.discard();
         }

         data.removing = true;
         data.index = 0;
         save();
         return "Quitando el complejo y restaurando el terreno.";
      } else {
         return "Ya hay una operación en curso.";
      }
   }

   private static void tick(MinecraftServer server) {
      if (data.present) {
         ServerLevel level = level(server);
         if (level != null) {
            ticks++;
            if (data.building) {
               build(level);
            } else if (data.removing) {
               restore(level);
            } else if (!data.floors) {
               repairFloors(level);
            } else if (!data.glebaChests) {
               convertChests(level);
            } else if (ticks % 20 == 0) {
               rooms(level);
            }

            if (ticks % 100 == 0 && (data.building || data.removing)) {
               save();
            }
         }
      }
   }

   private static Path snapshot(ServerLevel level, int x, int z) {
      return level.getServer().getWorldPath(LevelResource.ROOT).resolve("hombrosafio/nonato-snapshot/c_" + x + "_" + z + ".nbt");
   }

   private static void capture(ServerLevel level, int cx, int cz) {
      Path path = snapshot(level, cx, cz);
      if (!Files.exists(path, new LinkOption[0])) {
         LevelChunk chunk = level.getChunk(cx, cz);
         LinkedHashMap<BlockState, Integer> palette = new LinkedHashMap();
         palette.put(Blocks.AIR.defaultBlockState(), 0);
         int[] states = new int[81920];
         MutableBlockPos p = new MutableBlockPos();

         for (int i = 0; i < states.length; i++) {
            int column = i % 256;
            int y = i / 256;
            p.set((cx << 4) + column % 16, y, (cz << 4) + column / 16);
            states[i] = (Integer)palette.computeIfAbsent(chunk.getBlockState(p), s -> palette.size());
         }

         CompoundTag tag = new CompoundTag();
         ListTag list = new ListTag();
         palette.keySet().forEach(s -> list.add(NbtUtils.writeBlockState(s)));
         tag.put("Palette", list);
         tag.putIntArray("States", states);
         Path temp = path.resolveSibling(path.getFileName() + ".tmp");

         try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            NbtIo.writeCompressed(tag, temp);
            Files.move(temp, path, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la copia del chunk " + cx + "," + cz, e);
         }
      }
   }

   private static void build(ServerLevel level) {
      NonatoLayout l = layout();
      if (data.stage == 0) {
         for (int n = 0; n < 1 && data.index < data.chunks.size(); n++) {
            long[] c = (long[])data.chunks.get(data.index++);
            level.setChunkForced((int)c[0], (int)c[1], true);
            capture(level, (int)c[0], (int)c[1]);
         }

         if (data.index >= data.chunks.size()) {
            data.stage = 1;
            data.index = 0;
         }
      } else if (data.stage != 1 && data.stage != 2) {
         BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();

         for (Rib rib : l.ribs) {
            sphere(level, rib, bone);
         }

         for (Rib tumor : l.tumors) {
            sphere(level, tumor, wall(1, 2, 3));
         }

         for (BlockPos pos : l.gate) {
            if (level.getBlockState(pos).isAir()) {
               level.setBlock(pos, Nonato.GATE.defaultBlockState(), 2);
            }
         }

         RandomSource random = RandomSource.create(level.getSeed() ^ data.centerX);

         for (Room room : l.rooms) {
            int count = switch (room.kind()) {
               case ENTRY -> 0;
               case CHAMBER -> 1;
               default -> 2;
            };
            int tier = room.kind() == Kind.CHAMBER ? room.index() / 3 : 2;

            for (int n = 0; n < count; n++) {
               chest(level, room.chest(n), random.nextLong(), tier, room.kind() == Kind.ANTECHAMBER);
            }
         }

         for (long[] c : data.chunks) {
            level.setChunkForced((int)c[0], (int)c[1], false);
         }

         data.building = false;
         data.floors = true;
         data.glebaChests = true;
         data.stage = 0;
         data.index = 0;
         save();
         announce(level.getServer(), "Algo se abrió bajo la superficie de Gleba.");
      } else {
         boolean carve = data.stage == 2;
         int budget = 8000;
         MutableBlockPos p = new MutableBlockPos();

         while (budget > 0) {
            if (data.index >= l.cavities.size()) {
               data.stage++;
               data.index = 0;
               cursorX = Integer.MIN_VALUE;
               return;
            }

            Cavity c = (Cavity)l.cavities.get(data.index);
            double extra = carve ? 0.0 : 3.0;
            int x0 = (int)Math.floor(c.x() - c.rx() - extra);
            int x1 = (int)Math.ceil(c.x() + c.rx() + extra);
            int y0 = (int)Math.max(1.0, Math.floor(c.y() - c.ry() - extra));
            int y1 = (int)Math.ceil(c.y() + c.ry() + extra);
            int z0 = (int)Math.floor(c.z() - c.rz() - extra);
            int z1 = (int)Math.ceil(c.z() + c.rz() + extra);
            if (cursorX == Integer.MIN_VALUE) {
               cursorX = x0;
               cursorY = y0;
               cursorZ = z0;
            }

            boolean finished = false;

            while (budget > 0) {
               budget--;
               p.set(cursorX, cursorY, cursorZ);
               if (c.holds(cursorX, cursorY, cursorZ, extra) && (carve ? cursorY >= c.minY() : cursorY <= c.shellTop()) && level.getBlockEntity(p) == null) {
                  boolean inside = c.holds(cursorX, cursorY, cursorZ, 0.0) && cursorY >= c.minY();
                  BlockState target = carve ? Blocks.AIR.defaultBlockState() : wall(cursorX, cursorY, cursorZ);
                  if (carve ? inside : !level.getBlockState(p).is(target.getBlock())) {
                     level.setBlock(p, target, 18);
                  }
               }

               if (++cursorZ > z1) {
                  cursorZ = z0;
                  if (++cursorY > y1) {
                     cursorY = y0;
                     if (++cursorX > x1) {
                        finished = true;
                        break;
                     }
                  }
               }
            }

            if (finished) {
               data.index++;
               cursorX = Integer.MIN_VALUE;
            }
         }
      }
   }

   private static void repairFloors(ServerLevel level) {
      NonatoLayout l = layout();
      MutableBlockPos p = new MutableBlockPos();

      for (int n = 0; n < 16 && data.index < l.tunnels.size(); n++) {
         Cavity c = (Cavity)l.tunnels.get(data.index++);

         for (int x = (int)Math.floor(c.x() - c.rx()); x <= Math.ceil(c.x() + c.rx()); x++) {
            for (int z = (int)Math.floor(c.z() - c.rz()); z <= Math.ceil(c.z() + c.rz()); z++) {
               for (int y = (int)Math.floor(c.y() - c.ry()); y < c.minY(); y++) {
                  p.set(x, y, z);
                  if (c.holds(x, y, z, 0.0) && level.getBlockState(p).isAir() && !l.carved(x, y, z)) {
                     level.setBlock(p, wall(x, y, z), 18);
                  }
               }
            }
         }
      }

      if (data.index >= l.tunnels.size()) {
         for (int y = 5; y < 8; y++) {
            for (int z = -11; z <= 11; z++) {
               p.set(l.centerX + 78, y, l.centerZ + z);
               BlockState state = level.getBlockState(p);
               if ((state.isAir() || state.is(Nonato.GATE)) && !l.carved(p.getX(), y, p.getZ())) {
                  level.setBlock(p, wall(p.getX(), y, p.getZ()), 18);
               }
            }
         }

         for (Cavity c : l.doorway) {
            for (int x = (int)Math.floor(c.x() - c.rx()); x <= Math.ceil(c.x() + c.rx()); x++) {
               for (int z = (int)Math.floor(c.z() - c.rz()); z <= Math.ceil(c.z() + c.rz()); z++) {
                  for (int y = c.minY(); y <= Math.ceil(c.y() + c.ry()); y++) {
                     p.set(x, y, z);
                     BlockState state = level.getBlockState(p);
                     if (c.holds(x, y, z, 0.0) && !state.isAir() && !state.is(Nonato.GATE) && level.getBlockEntity(p) == null) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 18);
                     }
                  }
               }
            }
         }

         for (int x = l.centerX + 50; x <= l.centerX + 78 + 30; x++) {
            for (int z = -9; z <= 9; z++) {
               for (int y = 5; y < 8; y++) {
                  p.set(x, y, l.centerZ + z);
                  if (level.getBlockState(p).isAir() && !l.carved(x, y, l.centerZ + z)) {
                     level.setBlock(p, wall(x, y, l.centerZ + z), 18);
                  }
               }
            }
         }

         if (!data.gateOpen) {
            for (BlockPos pos : l.gate) {
               if (level.getBlockState(pos).isAir()) {
                  level.setBlock(pos, Nonato.GATE.defaultBlockState(), 2);
               }
            }
         }

         data.floors = true;
         data.index = 0;
         save();
      }
   }

   private static void convertChests(ServerLevel level) {
      ArrayList<BlockPos> spots = new ArrayList();

      for (Room room : layout().rooms) {
         for (int n = 0; n < 2; n++) {
            spots.add(room.chest(n));
         }
      }

      spots.add(BlockPos.containing(data.centerX + 20, 8.0, data.centerZ));

      for (BlockPos pos : spots) {
         if (level.getBlockState(pos).is(Blocks.CHEST) && level.getBlockEntity(pos) instanceof ChestBlockEntity old) {
            ArrayList<ItemStack> kept = new ArrayList();

            for (int i = 0; i < old.getContainerSize(); i++) {
               kept.add(old.getItem(i).copy());
            }

            old.clearContent();
            Direction facing = P.getApproximateNearest(data.centerX - pos.getX(), 0.0F, data.centerZ - pos.getZ());
            level.setBlock(pos, (BlockState)GlebaChest.BLOCK.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
            if (level.getBlockEntity(pos) instanceof ar.hombrosafio.gleba.GlebaChest.Entity sac) {
               for (int i = 0; i < kept.size(); i++) {
                  sac.setItem(i, (ItemStack)kept.get(i));
               }
            }
         }
      }

      data.glebaChests = true;
      save();
   }

   private static void sphere(ServerLevel level, Rib rib, BlockState state) {
      int r = (int)Math.ceil(rib.radius());
      MutableBlockPos p = new MutableBlockPos();

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               if (x * x + y * y + z * z <= rib.radius() * rib.radius()) {
                  p.set(rib.x() + x, rib.y() + y, rib.z() + z);
                  if (p.getY() >= 8) {
                     level.setBlock(p, state, 18);
                  }
               }
            }
         }
      }
   }

   private static BlockState wall(int x, int y, int z) {
      long h = x * 341873128712L + y * 132897987541L + z * 42317861L;
      h ^= h >>> 21;
      h *= -7046029254386353131L;
      h ^= h >>> 29;
      int roll = Math.floorMod(h, 1000);
      if (roll < 9) {
         return Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
      } else {
         double band = Math.sin(x * 0.21 + Math.sin(z * 0.17) * 2.0) + Math.sin(z * 0.19 + y * 0.23);
         if (band > 0.7) {
            return GlebaContent.STEM.defaultBlockState();
         } else {
            return band < -0.6 ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : GlebaContent.SKIN_PATCH.defaultBlockState();
         }
      }
   }

   private static void chest(ServerLevel level, BlockPos pos, long seed, int tier, boolean boss) {
      BlockPos support = pos.below();
      if (level.getBlockState(support).isAir()) {
         level.setBlock(support, wall(1, 2, 3), 2);
      }

      sac(level, pos, seed, tier, boss, P.getApproximateNearest(data.centerX - pos.getX(), 0.0F, data.centerZ - pos.getZ()));
   }

   public static void sac(ServerLevel level, BlockPos pos, long seed, int tier, boolean boss, Direction facing) {
      level.setBlock(pos, (BlockState)GlebaChest.BLOCK.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
      if (level.getBlockEntity(pos) instanceof ar.hombrosafio.gleba.GlebaChest.Entity chest) {
         ArrayList var13 = new ArrayList(GlebaChest.loot(seed, Math.min(2, tier), boss));
         RandomSource random = RandomSource.create(seed);
         List piles = DungeonLoot.scatter(var13, seed, boss);
         ArrayList slots = new ArrayList();

         for (int i = 0; i < 27; i++) {
            slots.add(i);
         }

         Util.shuffle(slots, random);

         for (int i = 0; i < piles.size() && i < 27; i++) {
            chest.setItem((Integer)slots.get(i), (ItemStack)piles.get(i));
         }
      }
   }

   public static void defeated(ServerLevel level, NonatoBoss boss) {
      data.defeated = true;
      save();
      BlockPos pos = BlockPos.containing(data.centerX + 20, 8.0, data.centerZ);
      chest(level, pos, level.getRandom().nextLong(), 2, true);
      if (level.getBlockEntity(pos) instanceof ar.hombrosafio.gleba.GlebaChest.Entity chest) {
         chest.setItem(level.getRandom().nextInt(27), new ItemStack(Nonato.TROPHY));
      }

      announce(level.getServer(), "El Nonato murió sin nacer. Un cofre emergió de la carne en el Útero.");
   }

   private static void openGate(ServerLevel level) {
      data.gateOpen = true;
      save();

      for (BlockPos pos : layout().gate) {
         if (level.getBlockState(pos).is(Nonato.GATE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
         }
      }

      level.playSound(null, layout().centerX + 78, 10.0, layout().centerZ, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 4.0F, 0.6F);
      announce(level.getServer(), "El Sello de la Matriz se abrió. El Útero espera.");
   }

   private static void rooms(ServerLevel level) {
      NonatoLayout l = layout();
      boolean changed = false;

      for (Room room : l.rooms) {
         if (!data.triggered.contains(room.index()) && room.kind() != Kind.ENTRY && room.kind() != Kind.ANTECHAMBER) {
            boolean entered = false;

            for (ServerPlayer p : level.players()) {
               if (!p.isSpectator() && p.distanceToSqr(room.x(), room.floor() + 4, room.z()) < room.radius() * room.radius()) {
                  entered = true;
               }
            }

            if (entered) {
               populate(level, room);
               data.triggered.add(room.index());
               changed = true;
            }
         }
      }

      if (changed) {
         save();
      }
   }

   private static void populate(ServerLevel level, Room room) {
      RandomSource random = level.getRandom();
      List<EntityType<? extends Mob>> pool = List.of(
         GlebaMobs.WORM, GlebaMobs.HEADCRAB, GlebaMobs.TICK, GlebaMobs.FLYING_PARASITE, GlebaMobs.CREEPER, GlebaMobs.RED_BRAIN
      );

      int count = switch (room.kind()) {
         case CHAMBER -> 9 + room.index();
         case TREASURE -> 14;
         default -> 8;
      };

      for (int i = 0; i < count; i++) {
         spawn(level, room, (EntityType<? extends Mob>)pool.get(random.nextInt(pool.size())), null, 1);
      }

      if (room.kind() == Kind.TREASURE || room.kind() == Kind.CHAMBER && room.index() % 2 == 0) {
         spawn(level, room, GlebaMobs.RED_BRAIN, "Parásito Mayor", 140);
      }

      if (room.kind() == Kind.KEEPER) {
         Mob keeper = spawn(level, room, GlebaMobs.RED_BRAIN, "Guardián de la Matriz", 500);
         if (keeper != null) {
            keeper.addTag("nonato_keeper");
         }

         announce(level.getServer(), "Algo guarda la Llave de Carne.");
      }
   }

   private static Mob spawn(ServerLevel level, Room room, EntityType<? extends Mob> type, String elite, int eliteHealth) {
      RandomSource random = level.getRandom();
      Mob mob = (Mob)ar.hombrosafio.compat.P.create(type, level, EntitySpawnReason.EVENT);
      if (mob == null) {
         return null;
      }

      double angle = random.nextDouble() * Math.PI * 2.0;
      double distance = random.nextDouble() * (room.radius() - 4);
      mob.setPos(room.x() + 0.5 + Math.cos(angle) * distance, room.floor() + 0.1, room.z() + 0.5 + Math.sin(angle) * distance);
      mob.setPersistenceRequired();
      mob.addTag("nonato_mob");
      if (elite != null) {
         mob.setCustomName(Component.literal(elite).withStyle(ChatFormatting.DARK_RED));
         mob.setCustomNameVisible(true);
         AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
         if (health != null) {
            health.setBaseValue(eliteHealth);
            mob.setHealth(mob.getMaxHealth());
         }

         AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
         if (damage != null) {
            damage.setBaseValue(damage.getBaseValue() * (eliteHealth > 300 ? 3.0 : 1.6));
         }

         AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
         if (scale != null) {
            scale.setBaseValue(eliteHealth > 300 ? 2.4 : 1.5);
         }
      }

      level.addFreshEntity(mob);
      return mob;
   }

   private static void restore(ServerLevel level) {
      if (data.index >= data.chunks.size()) {
         try {
            Path dir = level.getServer().getWorldPath(LevelResource.ROOT).resolve("hombrosafio/nonato-snapshot");
            if (Files.isDirectory(dir, new LinkOption[0])) {
               Stream<Path> files = Files.list(dir);

               try {
                  for (Path f : files.toList()) {
                     Files.delete(f);
                  }
               } catch (Throwable var19) {
                  if (files != null) {
                     try {
                        files.close();
                     } catch (Throwable var18) {
                        var19.addSuppressed(var18);
                     }
                  }

                  throw var19;
               }

               if (files != null) {
                  files.close();
               }
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo borrar la copia del Nonato", e);
         }

         NonatoWorld.Saved saved = new NonatoWorld.Saved();
         saved.hearts = data.hearts;
         saved.automatic = data.automatic;
         data = saved;
         layout = null;
         save();
         announce(level.getServer(), "El complejo del Nonato fue quitado.");
      } else {
         long[] c = (long[])data.chunks.get(data.index++);
         int cx = (int)c[0];
         int cz = (int)c[1];
         Path path = snapshot(level, cx, cz);
         if (Files.exists(path, new LinkOption[0])) {
            try {
               CompoundTag tag = NbtIo.readCompressed(path, NbtAccounter.create(67108864L));
               ListTag entries = P.getListOrEmpty(tag, "Palette");
               BlockState[] palette = new BlockState[entries.size()];
               int n = 0;

               for (Tag entry : entries) {
                  palette[n++] = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), (CompoundTag)entry);
               }

               int[] states = (int[])tag.getIntArray("States").orElseThrow();
               LevelChunk chunk = level.getChunk(cx, cz);
               MutableBlockPos p = new MutableBlockPos();

               for (int i = 0; i < states.length; i++) {
                  int column = i % 256;
                  int y = i / 256;
                  p.set((cx << 4) + column % 16, y, (cz << 4) + column / 16);
                  BlockState target = palette[states[i]];
                  if (!chunk.getBlockState(p).equals(target)) {
                     if (level.getBlockEntity(p) instanceof Clearable clear) {
                        clear.clearContent();
                     }

                     level.setBlock(p, target, 18);
                  }
               }
            } catch (IOException e) {
               throw new IllegalStateException("No se pudo leer la copia del chunk " + cx + "," + cz, e);
            }
         }
      }
   }

   private static void load(MinecraftServer server) {
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/nonato.json");
      data = new NonatoWorld.Saved();
      layout = null;
      cursorX = Integer.MIN_VALUE;
      if (Files.exists(file, new LinkOption[0])) {
         try {
            NonatoWorld.Saved read = (NonatoWorld.Saved)new GsonBuilder().create().fromJson(Files.readString(file), NonatoWorld.Saved.class);
            if (read != null) {
               data = read;
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer el estado del Nonato", e);
         }
      }
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling("nonato.json.tmp");
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(data), new OpenOption[0]);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar el estado del Nonato", e);
         }
      }
   }

   public static final class Saved {
      public boolean present;
      public boolean building;
      public boolean removing;
      public boolean gateOpen;
      public boolean defeated;
      public boolean floors;
      public boolean glebaChests;
      public boolean automatic = true;
      public int centerX;
      public int centerZ;
      public int entrySurface;
      public int stage;
      public int index;
      public int hearts = 20000;
      public Set<Integer> triggered = new HashSet();
      public List<long[]> chunks = new ArrayList();
   }
}
