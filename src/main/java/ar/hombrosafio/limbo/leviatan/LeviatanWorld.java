package ar.hombrosafio.limbo.leviatan;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboAsh;
import ar.hombrosafio.limbo.LimboChunkGenerator;
import ar.hombrosafio.limbo.LimboContent;
import ar.hombrosafio.limbo.LimboWater;
import ar.hombrosafio.limbo.leviatan.LeviatanBoss.Attack;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class LeviatanWorld {
   public static final int SEA = 35;
   public static final int DECK = 38;
   public static final int JETTY = 36;
   public static final int JETTY_LENGTH = 36;
   public static final int PIER_END = 45;
   public static final int WALK = 4;
   public static final int PIER_HALF = 9;
   public static final int RING = 20;
   public static final int CLEAR = 62;
   public static final int DEFAULT_DISTANCE = 300;
   public static final String CANOE_TAG = "leviatan_canoe";
   public static final String DUMMY_TAG = "leviatan_dummy";
   private static final int COLUMNS_PER_TICK = 120;
   public static final int[] MOORINGS = new int[]{6, 12, 18, 24, 30};
   public static final double MOORING_SIDE = 9.0;
   private static LeviatanWorld.Saved data = new LeviatanWorld.Saved();
   private static Path file;
   private static final double OUTER = 28.0;
   private static final double INNER = 15.5;
   private static final double[][] ROCKS = rocks();
   public static final double CHANNEL = 21.0;
   private static final Map<UUID, int[]> DUMMIES = new HashMap();

   private static LeviatanWorld.Saved fresh() {
      LeviatanWorld.Saved saved = new LeviatanWorld.Saved();
      saved.hearts = data.hearts;
      saved.automatic = data.automatic;
      return saved;
   }

   private LeviatanWorld() {
   }

   public static LeviatanWorld.Saved data() {
      return data;
   }

   public static boolean ready() {
      return data.arena && !data.building && !data.removing;
   }

   private static boolean busy() {
      return data.building || data.removing;
   }

   public static ServerLevel level(MinecraftServer server) {
      return server.getLevel(Limbo.DIMENSION);
   }

   public static Vec3 center() {
      return new Vec3(data.arenaX + 0.5, 39.0, data.arenaZ + 0.5);
   }

   private static int dx() {
      return switch (data.dir) {
         case 0 -> 1;
         case 2 -> -1;
         default -> 0;
      };
   }

   private static int dz() {
      return switch (data.dir) {
         case 1 -> 1;
         case 3 -> -1;
         default -> 0;
      };
   }

   public static void register() {
      registerDummies();
      ServerLifecycleEvents.SERVER_STARTED.register(LeviatanWorld::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         data = new LeviatanWorld.Saved();
         file = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (data.building || data.removing) {
            ServerLevel level = level(server);
            if (level != null) {
               work(level, 120);
            }
         }
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, entity) -> player.isCreative() || !protectedAt(level, pos));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> {
               ItemStack stack = player.getItemInHand(hand);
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
         );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                               "leviatan"
                                                            )
                                                            .requires(ModeratorAccess::admin))
                                                         .then(
                                                            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                           "construir"
                                                                        )
                                                                        .executes(
                                                                           c -> say(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              prepare(((CommandSourceStack)c.getSource()).getPlayerOrException(), 300)
                                                                           )
                                                                        ))
                                                                     .then(
                                                                        Commands.argument("distancia", IntegerArgumentType.integer(120, 1500))
                                                                           .executes(
                                                                              c -> say(
                                                                                 (CommandSourceStack)c.getSource(),
                                                                                 prepare(
                                                                                    ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                                                    IntegerArgumentType.getInteger(c, "distancia")
                                                                                 )
                                                                              )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("muelle")
                                                                        .executes(
                                                                           c -> say(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              prepareJetty(((CommandSourceStack)c.getSource()).getPlayerOrException())
                                                                           )
                                                                        )
                                                                  ))
                                                               .then(
                                                                  Commands.literal("arena")
                                                                     .executes(
                                                                        c -> say(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           prepareArena(((CommandSourceStack)c.getSource()).getPlayerOrException())
                                                                        )
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("quitar")
                                                                  .executes(
                                                                     c -> say(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        remove(((CommandSourceStack)c.getSource()).getServer())
                                                                     )
                                                                  ))
                                                               .then(
                                                                  Commands.literal("muelle")
                                                                     .executes(
                                                                        c -> say(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           remove(((CommandSourceStack)c.getSource()).getServer(), true, false)
                                                                        )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("arena")
                                                                  .executes(
                                                                     c -> say(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        remove(((CommandSourceStack)c.getSource()).getServer(), false, true)
                                                                     )
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("prueba")
                                                               .executes(
                                                                  c -> say(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     dummies(((CommandSourceStack)c.getSource()).getServer(), 8)
                                                                  )
                                                               ))
                                                            .then(
                                                               Commands.argument("cantidad", IntegerArgumentType.integer(1, 30))
                                                                  .executes(
                                                                     c -> say(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        dummies(
                                                                           ((CommandSourceStack)c.getSource()).getServer(),
                                                                           IntegerArgumentType.getInteger(c, "cantidad")
                                                                        )
                                                                     )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("quitar")
                                                               .executes(
                                                                  c -> say(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     "Maniquíes quitados: "
                                                                        + removeDummies(((CommandSourceStack)c.getSource()).getServer())
                                                                        + "."
                                                                  )
                                                               )
                                                         )
                                                   ))
                                                .then(Commands.literal("herramientas").executes(c -> {
                                                   ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                                                   for (Attack attack : Attack.values()) {
                                                      P.placeItemBackInInventory(p.getInventory()
                                                         , 
                                                            new ItemStack((ItemLike)Leviatan.CONTROLS.get(attack)), Prediction.SERVER_ONLY
                                                         );
                                                   }

                                                   return say(
                                                      (CommandSourceStack)c.getSource(),
                                                      "Recibiste los controles de Nyxaroth. Click derecho para ordenar cada ataque."
                                                   );
                                                })))
                                             .then(Commands.literal("estado").executes(c -> say((CommandSourceStack)c.getSource(), status()))))
                                          .then(
                                             Commands.literal("ir")
                                                .executes(
                                                   c -> say(
                                                      (CommandSourceStack)c.getSource(),
                                                      visit(((CommandSourceStack)c.getSource()).getPlayerOrException(), true)
                                                   )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("muelle")
                                             .executes(
                                                c -> say(
                                                   (CommandSourceStack)c.getSource(), visit(((CommandSourceStack)c.getSource()).getPlayerOrException(), false)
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
                                 Commands.literal("canoa")
                                    .executes(c -> say((CommandSourceStack)c.getSource(), canoe(((CommandSourceStack)c.getSource()).getPlayerOrException())))
                              ))
                           .then(
                              Commands.literal("canoas")
                                 .executes(
                                    c -> say(
                                       (CommandSourceStack)c.getSource(),
                                       "Canoas repuestas en el muelle: " + moor(level(((CommandSourceStack)c.getSource()).getServer())) + "."
                                    )
                                 )
                           ))
                        .then(
                           Commands.literal("automatico")
                              .then(
                                 Commands.argument("activo", BoolArgumentType.bool())
                                    .executes(
                                       c -> {
                                          data.automatic = BoolArgumentType.getBool(c, "activo");
                                          save();
                                          return say(
                                             (CommandSourceStack)c.getSource(),
                                             data.automatic ? "Nyxaroth ataca solo." : "Nyxaroth solo usa los ataques que le ordenes con /leviatan atacar."
                                          );
                                       }
                                    )
                              )
                        ))
                     .then(Commands.literal("vida").then(Commands.argument("corazones", IntegerArgumentType.integer(100, 1000000)).executes(c -> {
                        data.hearts = IntegerArgumentType.getInteger(c, "corazones");
                        save();
                        bosses(((CommandSourceStack)c.getSource()).getServer()).forEach(b -> b.applyHealth(false));
                        return say((CommandSourceStack)c.getSource(), "Nyxaroth: " + data.hearts + " corazones.");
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

                     List<LeviatanBoss> bosses = bosses(((CommandSourceStack)c.getSource()).getServer());
                     if (bosses.isEmpty()) {
                        return say((CommandSourceStack)c.getSource(), "No hay un Nyxaroth activo.");
                     }

                     ((LeviatanBoss)bosses.getFirst()).perform(attack);
                     return say((CommandSourceStack)c.getSource(), "Nyxaroth: " + attack.label);
                  })))
            )
         );
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), false);
      return 1;
   }

   private static void announce(MinecraftServer server, String text) {
      server.getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(ChatFormatting.DARK_PURPLE), false);
   }

   private static AABB arenaBox() {
      return new AABB(data.arenaX - 120, 0.0, data.arenaZ - 120, data.arenaX + 120, 160.0, data.arenaZ + 120);
   }

   public static List<LeviatanBoss> bosses(MinecraftServer server) {
      ServerLevel level = level(server);
      return level != null && data.present ? level.getEntitiesOfClass(LeviatanBoss.class, arenaBox(), LivingEntity::isAlive) : List.of();
   }

   private static int along(int x, int z) {
      return (x - data.dockX) * dx() + (z - data.dockZ) * dz();
   }

   private static int across(int x, int z) {
      return -(x - data.dockX) * dz() + (z - data.dockZ) * dx();
   }

   private static boolean onJetty(int x, int z) {
      int u = along(x, z);
      int a = Math.abs(across(x, z));
      return u >= -3 && u <= 46 && a <= (u >= 36 ? 10 : 6);
   }

   private static boolean mooring(int u) {
      for (int m : MOORINGS) {
         if (Math.abs(u - m) <= 1) {
            return true;
         }
      }

      return false;
   }

   private static BlockState rail(boolean across) {
      boolean xAxis = dx() != 0 != across;
      BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
      return xAxis
         ? (BlockState)((BlockState)fence.setValue(FenceBlock.EAST, true)).setValue(FenceBlock.WEST, true)
         : (BlockState)((BlockState)fence.setValue(FenceBlock.NORTH, true)).setValue(FenceBlock.SOUTH, true);
   }

   public static double edge(double angle) {
      return 45.0 + Math.sin(angle * 5.0) * 1.6 + Math.sin(angle * 11.0 + 1.0) * 0.7;
   }

   private static double[][] rocks() {
      double[][] list = new double[12][];

      for (int k = 0; k < 6; k++) {
         double a = Math.toRadians(k * 60 + 30);
         list[k] = new double[]{Math.cos(a) * 28.0, Math.sin(a) * 28.0, 0.0};
      }

      for (int k = 0; k < 6; k++) {
         double a = Math.toRadians(k * 60);
         list[6 + k] = new double[]{Math.cos(a) * 15.5, Math.sin(a) * 15.5, 1.0};
      }

      return list;
   }

   public static int height(double ox, double oz) {
      int h = 0;

      for (double[] rock : ROCKS) {
         double d = Math.hypot(ox - rock[0], oz - rock[1]);
         h = Math.max(
            h, rock[2] == 0.0 ? (d <= 1.8 ? 4 : (d <= 2.7 ? 3 : (d <= 3.6 ? 2 : (d <= 4.5 ? 1 : 0)))) : (d <= 1.4 ? 3 : (d <= 2.3 ? 2 : (d <= 3.2 ? 1 : 0)))
         );
      }

      double d = Math.hypot(ox, oz);
      return Math.max(h, d <= 4.2 ? 3 : (d <= 6.2 ? 2 : (d <= 8.2 ? 1 : 0)));
   }

   private static boolean rockTop(double ox, double oz) {
      for (double[] rock : ROCKS) {
         if (rock[2] == 0.0 && Math.round(rock[0]) == Math.round(ox) && Math.round(rock[1]) == Math.round(oz)) {
            return true;
         }
      }

      return false;
   }

   public static boolean channel(double r) {
      return Math.abs(r - 21.0) < 0.85;
   }

   private static long hash(int x, int z) {
      long h = x * 341873128712L + z * 132897987541L;
      h ^= h >>> 21;
      h *= -7046029254386353131L;
      return h ^ h >>> 29;
   }

   private static BlockState b(Block block) {
      return block.defaultBlockState();
   }

   private static BlockState floor(int x, int z, double r, double angle, double edge) {
      int roll = Math.floorMod(hash(x, z), 100);
      if (r > edge - 1.3) {
         return b(roll < 50 ? Blocks.BLACKSTONE : Blocks.POLISHED_BLACKSTONE);
      } else if (Math.abs(r - 36.0) < 0.5 && Math.floorMod((int)Math.round(Math.toDegrees(angle)), 20) < 3) {
         return b(Blocks.CRYING_OBSIDIAN);
      } else {
         double spoke = Math.abs(Math.sin((angle - Math.toRadians(30.0)) * 3.0)) * r;
         if (r > 8.0 && r < 26.0 && spoke < 0.8) {
            return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else {
            return roll < 9 ? b(LimboAsh.BLOCK) : b(roll < 22 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_BLACKSTONE);
         }
      }
   }

   private static BlockState core(int x, int y, int z) {
      int roll = Math.floorMod(hash(x * 7 + y, z * 3 - y), 100);
      return b(roll < 45 ? Blocks.DEEPSLATE : (roll < 80 ? Blocks.BLACKSTONE : Blocks.TUFF));
   }

   public static BlockState arena(int x, int y, int z, int cx, int cz) {
      double ox = x - cx;
      double oz = z - cz;
      double r = Math.hypot(ox, oz);
      double angle = Math.atan2(oz, ox);
      double edge = edge(angle);
      if (!(r <= edge)) {
         if (r <= edge + 20.0) {
            if (y > 35) {
               return y <= 100 ? b(Blocks.AIR) : null;
            } else {
               return y >= 21 ? LimboWater.BLOCK.defaultBlockState() : null;
            }
         } else {
            return null;
         }
      } else {
         if (y <= 2) {
            return null;
         }

         if (y < 38) {
            return core(x, y, z);
         }

         if (y == 38) {
            return channel(r) && height(ox, oz) == 0 ? LimboWater.BLOCK.defaultBlockState() : floor(x, z, r, angle, edge);
         }

         int h = height(ox, oz);
         if (y > 38 + h) {
            if (y == 38 + h + 1 && h == 4 && rockTop(ox, oz)) {
               return b(Blocks.SOUL_LANTERN);
            } else {
               return y <= 100 ? b(Blocks.AIR) : null;
            }
         } else if (h >= 3 && r <= 4.2) {
            return b(y == 38 + h && r < 0.8 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else {
            return r <= 8.2
               ? b(Blocks.POLISHED_BLACKSTONE_BRICKS)
               : b(y == 38 + h ? Blocks.POLISHED_BLACKSTONE : ((y - 38) % 2 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.BLACKSTONE));
         }
      }
   }

   public static BlockState jetty(int x, int y, int z, BlockState current) {
      int u = along(x, z);
      int v = across(x, z);
      int a = Math.abs(v);
      if (!onJetty(x, z)) {
         return null;
      }

      boolean head = u >= 36;
      int half = head ? 9 : 4;
      boolean sunk = y > 2 && y < 35 && (current.isAir() || !current.getFluidState().isEmpty());
      if (u <= 0) {
         if (u == -1 && a == 5) {
            if (y >= 35 && y <= 42 || sunk) {
               return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
            }

            if (y == 43) {
               return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
            }
         }

         if (u == -1 && a <= 5 && y == 43) {
            return b(a == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else if (u == -1 && a == 2 && y == 42) {
            return (BlockState)Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
         } else if (a <= 4 && u >= -2 && y == 36) {
            return b(a == 4 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_PLANKS);
         } else {
            return y > 36 && y <= 44 ? b(Blocks.AIR) : null;
         }
      } else {
         if (a > half) {
            return y > 36 && y <= 44 ? b(Blocks.AIR) : null;
         }

         boolean back = head && u == 36 && a > 4;
         boolean end = u == 45;
         boolean edge = a == half || end || back;
         boolean gap = !head && a == half && mooring(u);
         boolean pillar = edge && !gap && (!head ? u % 6 == 3 : a == half && (u - 36) % 3 == 0 || (end || back) && a % 3 == 0 && a > 0);
         if (pillar) {
            if ((y < 35 || y > 38) && !sunk) {
               if (y == 39) {
                  return b(Blocks.SOUL_LANTERN);
               } else {
                  return y > 39 && y <= 44 ? b(Blocks.AIR) : null;
               }
            } else {
               return b(Blocks.DARK_OAK_LOG);
            }
         } else {
            double brazier = Math.hypot(u - 40.5, v);
            if (y == 36) {
               if (head && brazier < 1.0) {
                  return b(Blocks.CRYING_OBSIDIAN);
               } else if (head && brazier <= 3.6) {
                  return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
               } else if (edge) {
                  return b(Blocks.STRIPPED_DARK_OAK_LOG);
               } else {
                  return !head && a == 0
                     ? b(u % 6 == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.DARK_OAK_PLANKS)
                     : b(u % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
               }
            } else if (y != 35 || !edge && u % 3 != 0) {
               if (y == 37) {
                  if (edge && !gap) {
                     return rail(end || back);
                  }

                  if (head && brazier < 1.0) {
                     return b(Blocks.SOUL_CAMPFIRE);
                  }
               }

               return y > 36 && y <= 44 ? b(Blocks.AIR) : null;
            } else {
               return b(Blocks.DARK_OAK_LOG);
            }
         }
      }
   }

   public static boolean protectedAt(Level level, BlockPos pos) {
      if (data.present && Limbo.is(level)) {
         int x = pos.getX();
         int z = pos.getZ();
         if (data.jetty && onJetty(x, z)) {
            return pos.getY() <= 44;
         }

         if (!data.arena) {
            return false;
         }

         double r = Math.hypot(x - data.arenaX, z - data.arenaZ);
         return r <= 47.5 && pos.getY() >= 21 && pos.getY() <= 100;
      } else {
         return false;
      }
   }

   private static LeviatanWorld.Region region(String piece) {
      if (piece.equals("muelle")) {
         int ax = data.dockX + dx() * -3;
         int az = data.dockZ + dz() * -3;
         int bx = data.dockX + dx() * 46;
         int bz = data.dockZ + dz() * 46;
         return new LeviatanWorld.Region(Math.min(ax, bx) - 11, Math.min(az, bz) - 11, Math.max(ax, bx) + 11, Math.max(az, bz) + 11);
      } else {
         int pad = 69;
         return new LeviatanWorld.Region(data.arenaX - pad, data.arenaZ - pad, data.arenaX + pad, data.arenaZ + pad);
      }
   }

   private static String direction() {
      return switch (data.dir) {
         case 0 -> "este";
         case 1 -> "sur";
         case 2 -> "oeste";
         default -> "norte";
      };
   }

   private static void setDock(ServerPlayer player) {
      data.dir = switch (player.getDirection()) {
         case SOUTH -> 1;
         case WEST -> 2;
         case NORTH -> 3;
         default -> 0;
      };
      data.dockX = player.getBlockX();
      data.dockZ = player.getBlockZ();
   }

   private static void start(String... pieces) {
      data.queue = new ArrayList(List.of(pieces));
      data.region = 0;
      data.cursor = 0;
      data.present = true;
      save();
   }

   public static String prepare(ServerPlayer player, int distance) {
      if (!Limbo.is(player.level())) {
         return "Hay que estar en el Limbo, parado en la orilla donde empieza el mar.";
      } else if (busy()) {
         return "Ya hay una operación en curso.";
      } else if (!data.jetty && !data.arena) {
         data = fresh();
         setDock(player);
         data.building = true;
         data.arenaX = data.dockX + dx() * (45 + distance);
         data.arenaZ = data.dockZ + dz() * (45 + distance);
         start("muelle", "arena");
         return "Construyendo el muelle hacia el "
            + direction()
            + " y la arena en X "
            + data.arenaX
            + " Z "
            + data.arenaZ
            + ". Mirá el avance con /leviatan estado.";
      } else {
         return "Ya hay un muelle o una arena. Usá /leviatan quitar antes de construir los dos juntos.";
      }
   }

   public static String prepareJetty(ServerPlayer player) {
      if (!Limbo.is(player.level())) {
         return "Hay que estar en el Limbo, parado en la orilla donde empieza el mar.";
      }

      if (busy()) {
         return "Ya hay una operación en curso.";
      }

      if (data.jetty) {
         return "Ya hay un muelle. Usá /leviatan quitar muelle antes de construir otro.";
      }

      setDock(player);
      data.building = true;
      start("muelle");
      return "Construyendo el muelle hacia el " + direction() + " desde X " + data.dockX + " Z " + data.dockZ + ".";
   }

   public static String prepareArena(ServerPlayer player) {
      if (!Limbo.is(player.level())) {
         return "Hay que estar en el Limbo, sobre el mar donde va la arena.";
      }

      if (busy()) {
         return "Ya hay una operación en curso.";
      }

      if (data.arena) {
         return "Ya hay una arena. Usá /leviatan quitar arena antes de construir otra.";
      }

      data.arenaX = player.getBlockX();
      data.arenaZ = player.getBlockZ();
      data.building = true;
      start("arena");
      return "Construyendo la arena en X " + data.arenaX + " Z " + data.arenaZ + ".";
   }

   public static void work(ServerLevel level, int budget) {
      List<String> queue = data.queue;
      MutableBlockPos p = new MutableBlockPos();
      LimboChunkGenerator generator = data.removing && level.getChunkSource().getGenerator() instanceof LimboChunkGenerator g ? g : null;
      long seed = level.getSeed();

      while (budget-- > 0) {
         if (data.region >= queue.size()) {
            finish(level);
            return;
         }

         LeviatanWorld.Region region = region((String)queue.get(data.region));
         if (data.cursor >= region.columns()) {
            data.region++;
            data.cursor = 0;
         } else {
            int x = region.x0 + data.cursor % region.width();
            int z = region.z0 + data.cursor / region.width();
            data.cursor++;
            boolean jettyRegion = ((String)queue.get(data.region)).equals("muelle");

            for (int y = 100; y >= 1; y--) {
               p.set(x, y, z);
               BlockState current = level.getBlockState(p);
               BlockState target;
               if (data.removing) {
                  BlockState placed = jettyRegion ? jetty(x, y, z, current) : arena(x, y, z, data.arenaX, data.arenaZ);
                  if (placed == null && (!jettyRegion || !onJetty(x, z) || y <= 2)) {
                     continue;
                  }

                  target = generator == null ? null : generator.layout(seed).state(x, y, z);
                  if (target == null) {
                     continue;
                  }
               } else {
                  target = jettyRegion ? jetty(x, y, z, current) : arena(x, y, z, data.arenaX, data.arenaZ);
               }

               if (target != null && !current.equals(target) && level.getBlockEntity(p) == null) {
                  level.setBlock(p, target, 18);
               }
            }
         }
      }

      if (level.getGameTime() % 100L == 0L) {
         save();
      }
   }

   private static void finish(ServerLevel level) {
      boolean jetty = data.queue.contains("muelle");
      boolean arena = data.queue.contains("arena");
      if (data.removing) {
         if (jetty) {
            for (LeviatanCanoe canoe : canoes(level)) {
               canoe.discard();
            }

            data.jetty = false;
         }

         if (arena) {
            data.arena = false;
         }

         if (!data.jetty && !data.arena) {
            data = fresh();
         } else {
            data.removing = false;
            data.queue = new ArrayList();
            data.region = 0;
            data.cursor = 0;
         }

         save();
         announce(
            level.getServer(),
            jetty && arena
               ? "El muelle y la arena de Nyxaroth fueron quitados."
               : (jetty ? "El muelle de Nyxaroth fue quitado." : "La arena de Nyxaroth fue quitada.")
         );
      } else {
         if (jetty) {
            data.jetty = true;
         }

         if (arena) {
            data.arena = true;
         }

         data.building = false;
         data.queue = new ArrayList();
         data.region = 0;
         data.cursor = 0;
         save();
         if (jetty) {
            moor(level);
         }

         announce(
            level.getServer(),
            jetty && arena
               ? "En la orilla del Limbo apareció un muelle. Algo enorme nada en el mar."
               : (jetty ? "En la orilla del Limbo apareció un muelle." : "En medio del mar del Limbo emergió una arena.")
         );
      }
   }

   private static List<LeviatanCanoe> canoes(ServerLevel level) {
      ArrayList<LeviatanCanoe> list = new ArrayList();

      for (Entity e : level.getAllEntities()) {
         if (e instanceof LeviatanCanoe canoe && P.entityTags(canoe).contains("leviatan_canoe")) {
            list.add(canoe);
         }
      }

      return list;
   }

   public static int moor(ServerLevel level) {
      if (level != null && data.jetty) {
         for (LeviatanCanoe canoe : canoes(level)) {
            if (!canoe.isVehicle()) {
               canoe.discard();
            }
         }

         int placed = 0;

         for (int u : MOORINGS) {
            for (int side = -1; side <= 1; side += 2) {
               int ox = -dz() * side;
               int oz = dx() * side;
               double x = data.dockX + 0.5 + dx() * u + ox * 9.0;
               double z = data.dockZ + 0.5 + dz() * u + oz * 9.0;
               if (spawnCanoe(level, x, 35.6, z, (float)Math.toDegrees(Math.atan2(-ox, oz))) != null) {
                  placed++;
               }
            }
         }

         return placed;
      } else {
         return 0;
      }
   }

   public static LeviatanCanoe spawnCanoe(ServerLevel level, double x, double y, double z, float yaw) {
      LeviatanCanoe canoe = (LeviatanCanoe)ar.hombrosafio.compat.P.create(Leviatan.CANOE, level, EntitySpawnReason.EVENT);
      if (canoe == null) {
         return null;
      }

      P.snapTo(canoe, x, y, z, yaw, 0.0F);
      canoe.addTag("leviatan_canoe");
      level.addFreshEntity(canoe);
      return canoe;
   }

   private static String canoe(ServerPlayer player) {
      HitResult hit = player.pick(12.0, 0.0F, true);
      Vec3 at = hit.getLocation();
      LeviatanCanoe canoe = spawnCanoe((ServerLevel)player.level(), at.x, at.y + 0.1, at.z, player.getYRot());
      return canoe == null ? "No se pudo crear la canoa." : "Canoa de 6 lugares colocada.";
   }

   public static String status() {
      if (!data.present) {
         return "No hay muelle ni arena de Nyxaroth.";
      }

      int total = Math.max(1, data.queue.size());
      String state = data.removing
         ? "quitando (" + (data.region + 1) + "/" + total + ")"
         : (data.building ? "construyendo (" + (data.region + 1) + "/" + total + ")" : "listo");
      String jetty = data.jetty ? "muelle en X " + data.dockX + " Z " + data.dockZ : "sin muelle";
      String arena = data.arena ? "arena en X " + data.arenaX + " Z " + data.arenaZ : "sin arena";
      return "Nyxaroth: "
         + state
         + ". "
         + jetty
         + ", "
         + arena
         + ". "
         + data.hearts
         + " corazones, "
         + (data.automatic ? "ataca solo" : "ataques manuales")
         + (data.defeated ? ", derrotado." : ".");
   }

   public static String visit(ServerPlayer player, boolean arena) {
      if (arena ? data.arena : data.jetty) {
         ServerLevel level = level(player.level().getServer());
         if (arena) {
            Vec3 c = center();
            P.teleportTo(player, level, c.x, c.y + 4.2, c.z + 8.0, Set.of(), 180.0F, 10.0F, true);
            return "Estás en la arena.";
         } else {
            P.teleportTo(player, level, data.dockX + 0.5, 37.0, data.dockZ + 0.5, Set.of(), (float)Math.toDegrees(Math.atan2(-dx(), dz())), 0.0F, true);
            return "Estás en el muelle.";
         }
      } else {
         return arena ? "No hay arena de Nyxaroth." : "No hay muelle de Nyxaroth.";
      }
   }

   public static String summon(MinecraftServer server) {
      if (!ready()) {
         return "La arena no está lista.";
      }

      ServerLevel level = level(server);
      if (!bosses(server).isEmpty()) {
         return "Nyxaroth ya está en la arena.";
      }

      for (int cx = (data.arenaX >> 4) - 4; cx <= (data.arenaX >> 4) + 4; cx++) {
         for (int cz = (data.arenaZ >> 4) - 4; cz <= (data.arenaZ >> 4) + 4; cz++) {
            level.getChunk(cx, cz);
         }
      }

      LeviatanBoss boss = (LeviatanBoss)ar.hombrosafio.compat.P.create(Leviatan.BOSS, level, EntitySpawnReason.COMMAND);
      if (boss == null) {
         return "No se pudo crear a Nyxaroth.";
      }

      boss.prepare(center());
      level.addFreshEntity(boss);
      data.defeated = false;
      save();
      announce(server, "El mar del Limbo se agita. Nyxaroth despertó.");
      return "Nyxaroth emerge en la arena.";
   }

   public static String dummies(MinecraftServer server, int count) {
      if (!data.arena) {
         return "No hay arena de Nyxaroth.";
      }

      ServerLevel level = level(server);
      Vec3 c = center();
      removeDummies(server);
      RandomSource random = level.getRandom();
      int placed = 0;

      for (int i = 0; i < count; i++) {
         Husk dummy = (Husk)ar.hombrosafio.compat.P.create(EntityType.HUSK, level, EntitySpawnReason.COMMAND);
         if (dummy != null) {
            double angle = (Math.PI * 2) * i / count + random.nextDouble() * 0.3;
            double radius = i % 2 == 0 ? 42.0 : 10.0 + random.nextDouble() * 24.0;
            double x = c.x + Math.cos(angle) * radius;
            double z = c.z + Math.sin(angle) * radius;
            level.getChunk((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4);
            int y = arenaFloor(level, (int)Math.floor(x), (int)Math.floor(z));
            P.snapTo(dummy, x, y, z, (float)Math.toDegrees(Math.atan2(-(c.x - x), c.z - z)), 0.0F);
            dummy.setNoAi(true);
            dummy.setPersistenceRequired();
            dummy.addTag("leviatan_dummy");
            dummy.setCustomNameVisible(true);
            DUMMIES.put(dummy.getUUID(), new int[]{i + 1, 0});
            if (!level.addFreshEntity(dummy)) {
               DUMMIES.remove(dummy.getUUID());
            } else {
               dress(dummy, level);
               placed++;
               dummy.setHealth(dummy.getMaxHealth());
               dummyName(dummy);
            }
         }
      }

      return placed + " maniquíes de prueba en la arena, con armadura del Limbo y Protección IV. Su vida aparece en el nombre.";
   }

   public static int arenaFloor(ServerLevel level, int x, int z) {
      MutableBlockPos p = new MutableBlockPos();

      for (int y = 46; y > 29; y--) {
         p.set(x, y, z);
         if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir()
            )
          {
            return y + 1;
         }
      }

      return 39;
   }

   public static void dress(LivingEntity e, ServerLevel level) {
      Reference<Enchantment> protection = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         String piece = switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            default -> "boots";
         };
         ItemStack stack = new ItemStack((ItemLike)LimboContent.ITEMS.get("limbo_" + piece));
         stack.enchant(protection, 4);
         e.setItemSlot(slot, stack);
      }
   }

   public static int removeDummies(MinecraftServer server) {
      ServerLevel level = level(server);
      if (level == null) {
         return 0;
      }

      int n = 0;
      ArrayList<Entity> found = new ArrayList();

      for (Entity e : level.getAllEntities()) {
         if (e != null && P.entityTags(e).contains("leviatan_dummy")) {
            found.add(e);
         }
      }

      for (Entity e : found) {
         DUMMIES.remove(e.getUUID());
         e.discard();
         n++;
      }

      return n;
   }

   private static void registerDummies() {
      ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(e, source, base, taken, blocked) -> {
         if (P.entityTags(e).contains("leviatan_dummy")) {
            dummyName(e);
         }
      });
      ServerLivingEntityEvents.ALLOW_DEATH.register((AllowDeath)(e, source, amount) -> {
         if (!P.entityTags(e).contains("leviatan_dummy")) {
            return true;
         }

         int[] info = (int[])DUMMIES.computeIfAbsent(e.getUUID(), k -> new int[]{0, 0});
         info[1]++;
         e.setHealth(e.getMaxHealth());
         dummyName(e);
         return false;
      });
   }

   static void dummyName(LivingEntity e) {
      int[] info = (int[])DUMMIES.getOrDefault(e.getUUID(), new int[]{0, 0});
      int number = info[0];
      int falls = info[1];
      String hearts = String.format(Locale.ROOT, "%.1f/%.0f", new Object[]{e.getHealth() / 2.0F, e.getMaxHealth() / 2.0F});
      e.setCustomName(
         Component.literal("Prueba " + number + " ❤ " + hearts + (falls > 0 ? " · cayó " + falls : ""))
            .withStyle(falls > 0 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE)
      );
   }

   public static String cancel(MinecraftServer server) {
      List<LeviatanBoss> bosses = bosses(server);
      bosses.forEach(LeviatanBoss::cancel);
      return bosses.isEmpty() ? "No había un Nyxaroth activo." : "Nyxaroth cancelado.";
   }

   public static String remove(MinecraftServer server) {
      return remove(server, true, true);
   }

   public static String remove(MinecraftServer server, boolean jetty, boolean arena) {
      jetty &= data.jetty;
      arena &= data.arena;
      if (!jetty && !arena) {
         return "No hay nada de eso para quitar.";
      }

      if (busy()) {
         return "Ya hay una operación en curso.";
      }

      if (arena) {
         cancel(server);
      }

      ArrayList<String> pieces = new ArrayList();
      if (jetty) {
         pieces.add("muelle");
      }

      if (arena) {
         pieces.add("arena");
      }

      data.removing = true;
      start((String[])pieces.toArray(String[]::new));
      return jetty && arena ? "Quitando el muelle y la arena, y devolviendo el mar a como era." : (jetty ? "Quitando el muelle." : "Quitando la arena.");
   }

   public static void defeated(ServerLevel level) {
      data.defeated = true;
      save();
      announce(level.getServer(), "Nyxaroth se hundió para siempre en el mar del Limbo.");
   }

   private static void load(MinecraftServer server) {
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/leviatan.json");
      data = new LeviatanWorld.Saved();
      if (Files.exists(file, new LinkOption[0])) {
         try {
            LeviatanWorld.Saved read = (LeviatanWorld.Saved)new GsonBuilder().create().fromJson(Files.readString(file), LeviatanWorld.Saved.class);
            if (read != null) {
               data = read;
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer el estado de Nyxaroth", e);
         }
      }

      if (data.queue == null) {
         data.queue = new ArrayList();
      }

      if (data.present && !data.jetty && !data.arena && !data.building && !data.removing) {
         data.jetty = true;
         data.arena = true;
      }

      if ((data.building || data.removing) && data.queue.isEmpty()) {
         data.queue = new ArrayList(List.of("muelle", "arena"));
      }
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling("leviatan.json.tmp");
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(data), new OpenOption[0]);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar el estado de Nyxaroth", e);
         }
      }
   }

   private record Region(int x0, int z0, int x1, int z1) {
      int width() {
         return this.x1 - this.x0 + 1;
      }

      int columns() {
         return this.width() * (this.z1 - this.z0 + 1);
      }
   }

   public static final class Saved {
      public boolean present;
      public boolean building;
      public boolean removing;
      public boolean defeated;
      public boolean automatic = true;
      public boolean jetty;
      public boolean arena;
      public List<String> queue = new ArrayList();
      public int dockX;
      public int dockZ;
      public int dir;
      public int arenaX;
      public int arenaZ;
      public int hearts = 20000;
      public int region;
      public int cursor;
   }
}
