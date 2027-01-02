package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.auth.OfflineWhitelist;
import ar.hombrosafio.gulag.Gulag;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class ModerationTools implements ModInitializer {
   public static boolean allowed(ServerPlayer p) {
      return ModeratorAccess.allowed(p);
   }

   private static void require(ServerPlayer p) {
      if (!allowed(p)) {
         throw new IllegalStateException("Necesitás rango moderador u OP y una sesión iniciada.");
      }
   }

   public void onInitialize() {
      ModeratorAccess.register();
      ModeratorMode.register();
      OfflineWhitelist.register();
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("mod")
                     .requires(s -> AuthManager.isConsoleSource(s) || s.getEntity() instanceof ServerPlayer p && allowed(p)))
                  .executes(c -> run((CommandSourceStack)c.getSource(), p -> help(p)));

               for (String type : List.of("inventario", "enderchest", "info")) {
                  root.then(
                     Commands.literal(type)
                        .then(Commands.argument("jugador", EntityArgument.player()).executes(c -> run((CommandSourceStack)c.getSource(), p -> {
                           ServerPlayer target = EntityArgument.getPlayer(c, "jugador");
                           if (type.equals("info")) {
                              info(p, target);
                           } else {
                              inspectPlayer(p, target, type.equals("enderchest"));
                           }
                        })))
                  );
               }

               root.then(
                  ((LiteralArgumentBuilder)Commands.literal("cofre").executes(c -> run((CommandSourceStack)c.getSource(), p -> {
                        HitResult hit = p.pick(6.0, 0.0F, false);
                        if (hit instanceof BlockHitResult block && hit.getType() == Type.BLOCK) {
                           inspectBlock(p, block.getBlockPos());
                        } else {
                           throw new IllegalArgumentException("Mirá un cofre a menos de 6 bloques.");
                        }
                     })))
                     .then(
                        Commands.argument("pos", BlockPosArgument.blockPos())
                           .executes(c -> run((CommandSourceStack)c.getSource(), p -> inspectBlock(p, BlockPosArgument.getLoadedBlockPos(c, "pos"))))
                     )
               );
               root.then(Commands.literal("ayuda").executes(c -> run((CommandSourceStack)c.getSource(), ModerationTools::help)));
               registerExtra(root);
               dispatcher.register(root);
               dispatcher.register(buildRanksNode());
            }
         );
   }

   private static int run(CommandSourceStack source, ModerationTools.Action action) {
      try {
         ServerPlayer p = source.getPlayerOrException();
         require(p);
         action.run(p);
         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo inspeccionar." : e.getMessage()));
         return 0;
      }
   }

   private static void help(ServerPlayer p) {
      p.sendSystemMessage(
         Component.literal(
            "/mod inventario <jugador> · /mod enderchest <jugador> · /mod cofre [x y z] · /mod info <jugador>\nInspecciones en vivo, solo lectura. /mod editar inventario|enderchest <jugador> · /mod editar cofre [x y z] · /mod tp <jugador> · /mod traer <jugador> · /mod modo [activar|desactivar] · /mod montana · /mod isla crear [radio]|ir|estado · /mod espectador [activar|desactivar] · /mod traer_retorno <jugador> · /mod traer_retorno aleatorios <cantidad> · /mod quitar_retorno <jugador>|todos · /mod palo_retorno · /mod tempban <jugador> <15m|2h|7d> <motivo> · /mod mute <jugador> <duración> <motivo> · /mod unmute <jugador> · /mod rango dar|quitar <jugador> [admin|moderador] (solo OP)."
         )
      );
   }

   private static boolean connected(ServerPlayer p) {
      return p.level().getServer().getPlayerList().getPlayer(p.getUUID()) == p && AuthManager.getInstance().isAuthenticated(p);
   }

   public static void inspectPlayer(ServerPlayer admin, ServerPlayer target, boolean ender) {
      require(admin);
      if (!connected(target)) {
         throw new IllegalStateException("El jugador debe estar conectado y autenticado.");
      }

      Container source = (Container)(ender ? target.getEnderChestInventory() : target.getInventory());
      open(
         admin,
         (ender ? "Ender: " : "Inventario: ") + target.getName().getString(),
         source.getContainerSize(),
         source::getItem,
         () -> connected(target),
         !ender
      );
      audit(admin, (ender ? "enderchest " : "inventario ") + target.getName().getString() + " " + target.getUUID());
   }

   public static void inspectBlock(ServerPlayer admin, BlockPos requested) {
      require(admin);
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)admin.level());
      BlockPos pos = requested.immutable();
      if (!level.hasChunkAt(pos)) {
         throw new IllegalStateException("Ese bloque no está cargado.");
      }

      BlockEntity entity = level.getBlockEntity(pos);
      BlockState state = level.getBlockState(pos);
      if (entity instanceof PinChestEntity pin) {
         List<PinChestEntity> pair = ProtectedChests.pair(level, pin);
         if (pair.isEmpty()) {
            throw new IllegalStateException("El cofre protegido está incompleto o no está cargado.");
         }

         open(
            admin,
            "Cofre protegido · solo lectura",
            pair.size() * 27,
            i -> ((PinChestEntity)pair.get(i / 27)).storedItem(i % 27),
            () -> admin.level() == level
               && pair.stream().allMatch(e -> level.hasChunkAt(e.getBlockPos()) && level.getBlockEntity(e.getBlockPos()) == e)
               && ProtectedChests.pair(level, pin).equals(pair)
         );
      } else {
         Container storage = state.getBlock() instanceof ChestBlock chest
            ? ChestBlock.getContainer(chest, state, level, pos, true)
            : (entity instanceof Container c ? c : null);
         if (storage == null) {
            throw new IllegalArgumentException("Ese bloque no tiene un inventario inspeccionable. Para un ender chest usá /mod enderchest <jugador>.");
         }

         BlockPos other = state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
            ? P.getConnectedBlockPos(pos, state)
            : pos;
         BlockEntity otherEntity = level.getBlockEntity(other);
         open(
            admin,
            "Contenedor · solo lectura",
            storage.getContainerSize(),
            storage::getItem,
            () -> admin.level() == level
               && level.hasChunkAt(pos)
               && level.hasChunkAt(other)
               && level.getBlockEntity(pos) == entity
               && level.getBlockEntity(other) == otherEntity
               && level.getBlockState(pos).equals(state)
         );
      }

      audit(admin, "cofre " + level.dimension().location() + " " + pos.toShortString());
   }

   public static void info(ServerPlayer admin, ServerPlayer target) {
      require(admin);
      PlayerState state = Hombrosafio.instance().getPlayerState(target);
      admin.sendSystemMessage(
         Component.literal(
            target.getName().getString()
               + " · UUID: "
               + target.getUUID()
               + "\n"
               + target.level().dimension().location()
               + " · "
               + target.blockPosition().toShortString()
               + "\nVida: "
               + target.getHealth()
               + "/"
               + target.getMaxHealth()
               + " · Modo: "
               + target.gameMode.getGameModeForPlayer().getName()
               + "\nSesión: "
               + (AuthManager.getInstance().isAuthenticated(target) ? "iniciada" : "pendiente")
               + " · Eliminado: "
               + (state != null && state.eliminated ? "sí" : "no")
         )
      );
      audit(admin, "info " + target.getName().getString());
   }

   private static void audit(ServerPlayer admin, String action) {
      ModerationAudit.action(admin.createCommandSourceStack(), action);
   }

   private static void open(ServerPlayer admin, String title, int size, IntFunction<ItemStack> source, BooleanSupplier valid) {
      open(admin, title, size, source, valid, false);
   }

   private static void open(ServerPlayer admin, String title, int size, IntFunction<ItemStack> source, BooleanSupplier valid, boolean equipment) {
      if (size >= 1 && size <= 54) {
         admin.openMenu(
            new SimpleMenuProvider((id, inv, p) -> new ModerationTools.InspectionMenu(id, inv, size, source, valid, equipment), Component.literal(title))
         );
      } else {
         throw new IllegalArgumentException("Ese contenedor no tiene un tamaño compatible (máximo 54 slots).");
      }
   }

   private static ItemStack label(String text) {
      ItemStack stack = new ItemStack((ItemLike)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.withDefaultNamespace("gray_stained_glass_pane")));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(text));
      return stack;
   }

   private static String equipmentName(int slot) {
      return switch (slot) {
         case 36 -> "Botas";
         case 37 -> "Pantalones";
         case 38 -> "Pechera";
         case 39 -> "Casco";
         case 40 -> "Mano izquierda";
         case 41 -> "Cuerpo";
         case 42 -> "Montura";
         default -> "Sin ranura";
      };
   }

   public static LiteralArgumentBuilder<CommandSourceStack> buildRanksNode() {
      LiteralArgumentBuilder<CommandSourceStack> ranks = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("rango").requires(ModeratorAccess::admin);

      for (boolean grant : List.of(true, false)) {
         ranks.then(
            Commands.literal(grant ? "dar" : "quitar")
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("jugador", EntityArgument.player())
                        .executes(c -> executeRank((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador"), null, grant)))
                     .then(
                        Commands.argument("rango", StringArgumentType.word())
                           .suggests((c, b) -> {
                              b.suggest("admin");
                              b.suggest("moderador");
                              return b.buildFuture();
                           })
                           .executes(
                              c -> executeRank(
                                 (CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador"), StringArgumentType.getString(c, "rango"), grant
                              )
                           )
                     )
               )
         );
      }

      ranks.then(Commands.literal("lista").executes(c -> {
         ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(ModeratorAccess.list()), false);
         return 1;
      }));
      return ranks;
   }

   private static int executeRank(CommandSourceStack source, ServerPlayer target, String rank, boolean grant) {
      try {
         ModeratorAccess.grant(source, target, rank, grant);
         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo cambiar el rango." : e.getMessage()));
         return 0;
      }
   }

   private static BlockPos looking(ServerPlayer p) {
      HitResult hit = p.pick(6.0, 0.0F, false);
      if (hit instanceof BlockHitResult block && hit.getType() == Type.BLOCK) {
         return block.getBlockPos();
      } else {
         throw new IllegalArgumentException("Mirá un contenedor a menos de 6 bloques.");
      }
   }

   private static void registerExtra(LiteralArgumentBuilder<CommandSourceStack> root) {
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("isla")
                           .executes(c -> run((CommandSourceStack)c.getSource(), ModerationIsland::status)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("crear")
                                 .executes(c -> run((CommandSourceStack)c.getSource(), p -> ModerationIsland.start(p, 120))))
                              .then(
                                 Commands.argument("radio", IntegerArgumentType.integer(16, 120))
                                    .executes(
                                       c -> run((CommandSourceStack)c.getSource(), p -> ModerationIsland.start(p, IntegerArgumentType.getInteger(c, "radio")))
                                    )
                              )
                        ))
                     .then(Commands.literal("ir").executes(c -> run((CommandSourceStack)c.getSource(), ModerationIsland::go))))
                  .then(Commands.literal("estado").executes(c -> run((CommandSourceStack)c.getSource(), ModerationIsland::status))))
               .then(Commands.literal("reintentar").executes(c -> run((CommandSourceStack)c.getSource(), ModerationIsland::retry))))
            .then(Commands.literal("cancelar").executes(c -> run((CommandSourceStack)c.getSource(), ModerationIsland::cancel)))
      );
      root.then(Commands.literal("montana").executes(c -> run((CommandSourceStack)c.getSource(), ModerationTravel::mountain)));
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("espectador")
                  .executes(c -> run((CommandSourceStack)c.getSource(), p -> ModerationTravel.spectator(p, !p.isSpectator()))))
               .then(Commands.literal("activar").executes(c -> run((CommandSourceStack)c.getSource(), p -> ModerationTravel.spectator(p, true)))))
            .then(Commands.literal("desactivar").executes(c -> run((CommandSourceStack)c.getSource(), p -> ModerationTravel.spectator(p, false))))
      );
      root.then(Commands.literal("palo_retorno").executes(c -> run((CommandSourceStack)c.getSource(), ModerationTravel::giveStick)));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("quitar_retorno")
               .then(Commands.literal("todos").executes(c -> run((CommandSourceStack)c.getSource(), ModerationTravel::clearAllReturns))))
            .then(Commands.argument("jugador", GameProfileArgument.gameProfile()).executes(c -> run((CommandSourceStack)c.getSource(), p -> {
               Collection<NameAndId> targets = ar.hombrosafio.compat.P.perfiles(GameProfileArgument.getGameProfiles(c, "jugador"));
               if (targets.size() != 1) {
                  throw new IllegalArgumentException("Elegí un solo jugador.");
               }

               NameAndId target = (NameAndId)targets.iterator().next();
               ModerationTravel.clearReturn(p, target.id(), target.name());
            })))
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("traer_retorno")
               .then(
                  Commands.argument("jugador", EntityArgument.player())
                     .executes(c -> run((CommandSourceStack)c.getSource(), p -> ModerationTravel.bring(p, EntityArgument.getPlayer(c, "jugador"))))
               ))
            .then(
               Commands.literal("aleatorios")
                  .then(
                     Commands.argument("cantidad", IntegerArgumentType.integer(1))
                        .executes(
                           c -> run((CommandSourceStack)c.getSource(), p -> ModerationTravel.bringRandom(p, IntegerArgumentType.getInteger(c, "cantidad")))
                        )
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("modo")
                  .executes(c -> run((CommandSourceStack)c.getSource(), p -> ModeratorMode.set(p, !ModeratorMode.active(p)))))
               .then(Commands.literal("activar").executes(c -> run((CommandSourceStack)c.getSource(), p -> ModeratorMode.set(p, true)))))
            .then(Commands.literal("desactivar").executes(c -> run((CommandSourceStack)c.getSource(), p -> ModeratorMode.set(p, false))))
      );
      root.then(buildRanksNode());

      for (boolean bring : List.of(false, true)) {
         root.then(
            Commands.literal(bring ? "traer" : "tp")
               .then(
                  Commands.argument("jugador", EntityArgument.player())
                     .executes(
                        c -> run(
                           (CommandSourceStack)c.getSource(),
                           p -> {
                              ServerPlayer target = EntityArgument.getPlayer(c, "jugador");
                              if (!connected(target)) {
                                 throw new IllegalArgumentException("El jugador debe iniciar sesión.");
                              }

                              if (!Gulag.inMap(target.level()) && !Gulag.inMap(p.level())) {
                                 if (bring && !ModeratorAccess.admin((CommandSourceStack)c.getSource())) {
                                    ModeratorAccess.protectTarget((CommandSourceStack)c.getSource(), P.nameAndId(target));
                                 }

                                 ServerPlayer who = bring ? target : p;
                                 ServerPlayer destination = bring ? p : target;
                                 who.stopRiding();
                                 P.teleportTo(who, 
                                    destination.level(),
                                    destination.getX(),
                                    destination.getY(),
                                    destination.getZ(),
                                    Set.of(),
                                    destination.getYRot(),
                                    destination.getXRot(),
                                    true
                                 );
                                 who.fallDistance = (float)(0.0);
                                 ModerationIsland.release(who);
                                 audit(p, (bring ? "traer " : "tp ") + target.getName().getString());
                              } else {
                                 throw new IllegalStateException("No se puede usar este TP durante el gulag.");
                              }
                           }
                        )
                     )
               )
         );
      }

      for (String action : List.of("tempban", "mute")) {
         root.then(
            Commands.literal(action)
               .then(
                  Commands.argument("jugador", GameProfileArgument.gameProfile())
                     .then(
                        Commands.argument("duracion", StringArgumentType.word())
                           .then(
                              Commands.argument("motivo", StringArgumentType.greedyString())
                                 .executes(
                                    c -> run(
                                       (CommandSourceStack)c.getSource(),
                                       p -> {
                                          Collection<NameAndId> targets = ar.hombrosafio.compat.P.perfiles(GameProfileArgument.getGameProfiles(c, "jugador"));
                                          if (targets.size() != 1) {
                                             throw new IllegalArgumentException("Elegí un solo jugador.");
                                          }

                                          NameAndId target = (NameAndId)targets.iterator().next();
                                          String duration = StringArgumentType.getString(c, "duracion");
                                          String reason = StringArgumentType.getString(c, "motivo");
                                          ModeratorAccess.protectTarget((CommandSourceStack)c.getSource(), target);
                                          if (action.equals("mute")) {
                                             ModeratorAccess.mute((CommandSourceStack)c.getSource(), target, duration, reason);
                                          } else {
                                             UserBanListEntry entry = new UserBanListEntry(
                                                target.perfil(),
                                                new Date(),
                                                p.getName().getString(),
                                                new Date(System.currentTimeMillis() + ModeratorAccess.duration(duration)),
                                                reason
                                             );
                                             ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getBans().add(entry);
                                             ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayer(target.id());
                                             if (online != null) {
                                                online.connection.disconnect(Component.literal("Ban temporal: " + duration + ". Motivo: " + reason));
                                             }

                                             audit(p, "tempban " + target.name() + " " + duration + " " + reason);
                                             p.sendSystemMessage(Component.literal(target.name() + " baneado por " + duration + ". Motivo: " + reason));
                                          }
                                       }
                                    )
                                 )
                           )
                     )
               )
         );
      }

      root.then(
         Commands.literal("unmute")
            .then(Commands.argument("jugador", GameProfileArgument.gameProfile()).executes(c -> run((CommandSourceStack)c.getSource(), p -> {
               Collection<NameAndId> targets = ar.hombrosafio.compat.P.perfiles(GameProfileArgument.getGameProfiles(c, "jugador"));
               if (targets.size() != 1) {
                  throw new IllegalArgumentException("Elegí un solo jugador.");
               }

               ModeratorAccess.unmute((CommandSourceStack)c.getSource(), (NameAndId)targets.iterator().next());
            })))
      );
      LiteralArgumentBuilder<CommandSourceStack> edit = Commands.literal("editar");

      for (boolean ender : List.of(false, true)) {
         edit.then(
            Commands.literal(ender ? "enderchest" : "inventario")
               .then(
                  Commands.argument("jugador", EntityArgument.player())
                     .executes(c -> run((CommandSourceStack)c.getSource(), p -> editPlayer(p, EntityArgument.getPlayer(c, "jugador"), ender)))
               )
         );
      }

      edit.then(
         ((LiteralArgumentBuilder)Commands.literal("cofre").executes(c -> run((CommandSourceStack)c.getSource(), p -> editBlock(p, looking(p)))))
            .then(
               Commands.argument("pos", BlockPosArgument.blockPos())
                  .executes(c -> run((CommandSourceStack)c.getSource(), p -> editBlock(p, BlockPosArgument.getLoadedBlockPos(c, "pos"))))
            )
      );
      root.then(edit);
   }

   private static boolean mayEdit(ServerPlayer admin, ServerPlayer target) {
      return connected(target)
         && (
            ModeratorAccess.admin(admin.createCommandSourceStack())
               || admin == target
               || !ModeratorAccess.moderator(target) && !P.permissions(target.createCommandSourceStack()).hasPermission(Permissions.COMMANDS_GAMEMASTER)
         );
   }

   public static void editPlayer(ServerPlayer admin, ServerPlayer target, boolean ender) {
      require(admin);
      if (admin == target && !ender) {
         throw new IllegalStateException("Usá tu inventario normal para editar tus propios objetos.");
      }

      if (!mayEdit(admin, target)) {
         throw new IllegalStateException("No podés editar ese jugador o no está autenticado.");
      }

      Container source = (Container)(ender ? target.getEnderChestInventory() : target.getInventory());
      openEditor(admin, "Editar " + (ender ? "ender: " : "inventario: ") + target.getName().getString(), source, () -> mayEdit(admin, target), !ender);
      audit(admin, "editar " + (ender ? "enderchest " : "inventario ") + target.getName().getString());
   }

   public static void editBlock(ServerPlayer admin, BlockPos requested) {
      require(admin);
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)admin.level());
      BlockPos pos = requested.immutable();
      if (!level.hasChunkAt(pos)) {
         throw new IllegalStateException("Bloque no cargado.");
      }

      BlockEntity entity = level.getBlockEntity(pos);
      BlockState state = level.getBlockState(pos);
      Container source;
      if (entity instanceof PinChestEntity pin) {
         List<PinChestEntity> pair = ProtectedChests.pair(level, pin);
         if (pair.isEmpty()) {
            throw new IllegalStateException("Cofre incompleto.");
         }

         source = new ModerationTools.PinEditorStorage(level, pair);
      } else {
         source = state.getBlock() instanceof ChestBlock chest
            ? ChestBlock.getContainer(chest, state, level, pos, true)
            : (entity instanceof Container container ? container : null);
      }

      if (source == null) {
         throw new IllegalStateException("Este bloque no tiene un inventario editable.");
      }

      BlockPos partner = state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
         ? P.getConnectedBlockPos(pos, state)
         : pos;
      BlockEntity other = level.getBlockEntity(partner);
      openEditor(
         admin,
         "Editar contenedor",
         source,
         () -> admin.level() == level
            && level.hasChunkAt(pos)
            && level.hasChunkAt(partner)
            && level.getBlockEntity(pos) == entity
            && level.getBlockEntity(partner) == other
            && level.getBlockState(pos).equals(state),
         false
      );
      audit(admin, "editar cofre " + level.dimension().location() + " " + pos.toShortString());
   }

   private static void openEditor(ServerPlayer admin, String title, Container source, BooleanSupplier valid, boolean equipment) {
      if (source.getContainerSize() > 54) {
         throw new IllegalStateException("Inventario demasiado grande.");
      }

      admin.openMenu(
         new SimpleMenuProvider((id, inventory, p) -> new ModerationTools.EditingMenu(id, inventory, source, valid, equipment), Component.literal(title))
      );
   }

   @FunctionalInterface
   private interface Action {
      void run(ServerPlayer var1) throws Exception;
   }

   public static final class EditingMenu extends AbstractContainerMenu {
      final ServerPlayer viewer;
      final Container storage;
      final BooleanSupplier valid;
      boolean active = true;

      public boolean ledgerChest() {
         return this.storage instanceof LedgerChestInventory;
      }

      EditingMenu(int id, Inventory inventory, final Container source, BooleanSupplier valid, boolean equipment) {
         super(MenuType.GENERIC_9x6, id);
         this.viewer = (ServerPlayer)inventory.player;
         this.storage = source;
         this.valid = valid;
         SimpleContainer decorations = new SimpleContainer(54);

         for (int i = 0; i < 54; i++) {
            if (i < source.getContainerSize()) {
               this.addSlot(new Slot(source, i, i % 9 * 18 + 8, i / 9 * 18 + 18) {
                  public boolean mayPickup(Player p) {
                     return p == EditingMenu.this.viewer && EditingMenu.this.stillValid(p);
                  }

                  public boolean mayPlace(ItemStack stack) {
                     return EditingMenu.this.stillValid(EditingMenu.this.viewer) && source.canPlaceItem(this.index, stack);
                  }
               });
            } else {
               decorations.setItem(i, ModerationTools.label(equipment && i >= 45 && i < 52 ? ModerationTools.equipmentName(i - 9) : "Sin ranura"));
               this.addSlot(new Slot(decorations, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                  public boolean mayPickup(Player p) {
                     return false;
                  }

                  public boolean mayPlace(ItemStack s) {
                     return false;
                  }
               });
            }
         }

         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
               this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
         }

         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 198));
         }
      }

      public boolean stillValid(Player p) {
         return this.active
            && p == this.viewer
            && this.viewer.containerMenu == this
            && ModerationTools.allowed(this.viewer)
            && this.valid.getAsBoolean()
            && (!(this.storage instanceof ModerationTools.PinEditorStorage) || this.storage.stillValid(this.viewer));
      }

      public void clicked(int slot, int button, ClickType input, Player p) {
         if (this.stillValid(p) && input != ClickType.CLONE) {
            String before = this.snapshot();
            super.clicked(slot, button, input, p);
            this.storage.setChanged();
            if (!before.equals(this.snapshot())) {
               ModerationTools.audit(this.viewer, "edición menú " + this.containerId + " antes=" + before + " después=" + this.snapshot());
            }
         }
      }

      private String snapshot() {
         StringBuilder result = new StringBuilder();

         for (int i = 0; i < this.storage.getContainerSize(); i++) {
            if (!this.storage.getItem(i).isEmpty()) {
               result.append(i).append('=').append(this.storage.getItem(i)).append(';');
            }
         }

         return result.toString();
      }

      public ItemStack quickMoveStack(Player p, int slot) {
         return ItemStack.EMPTY;
      }

      public void removed(Player p) {
         if (p == this.viewer && this.active) {
            this.active = false;
            this.storage.setChanged();
            super.removed(p);
         }
      }
   }

   public static final class InspectionMenu extends ChestMenu {
      private final ServerPlayer viewer;
      private final int size;
      private final IntFunction<ItemStack> source;
      private final BooleanSupplier valid;
      private boolean active = true;
      private final boolean equipment;

      InspectionMenu(int id, Inventory inventory, int size, IntFunction<ItemStack> source, BooleanSupplier valid, boolean equipment) {
         super(MenuType.GENERIC_9x6, id, inventory, new SimpleContainer(54), 6);
         this.viewer = (ServerPlayer)inventory.player;
         this.size = size;
         this.source = source;
         this.valid = valid;
         this.equipment = equipment;
         this.refresh();
      }

      private void refresh() {
         for (int i = 0; i < 54; i++) {
            ItemStack stack = i < this.size ? ((ItemStack)this.source.apply(i)).copy() : ItemStack.EMPTY;
            if (i < this.size && stack.isEmpty()) {
               stack = ModerationTools.label(
                  this.equipment && i >= 36 && i < 43 ? ModerationTools.equipmentName(i) + " · vacío" : "Ranura " + (i + 1) + " · vacía"
               );
            }

            if (this.equipment && i >= 45 && i < 52) {
               stack = ModerationTools.label(ModerationTools.equipmentName(i - 9));
            }

            this.getContainer().setItem(i, stack);
         }
      }

      public boolean stillValid(Player p) {
         return this.active && p == this.viewer && this.viewer.containerMenu == this && ModerationTools.allowed(this.viewer) && this.valid.getAsBoolean();
      }

      public void broadcastChanges() {
         if (this.active && ModerationTools.allowed(this.viewer) && this.valid.getAsBoolean()) {
            this.refresh();
         } else {
            this.getContainer().clearContent();
         }

         super.broadcastChanges();
      }

      public void clicked(int slot, int button, ClickType input, Player p) {
      }

      public ItemStack quickMoveStack(Player p, int slot) {
         return ItemStack.EMPTY;
      }

      public boolean clickMenuButton(Player p, int button) {
         return false;
      }

      public void removed(Player p) {
         if (p == this.viewer) {
            this.active = false;
            this.getContainer().clearContent();
            super.removed(p);
         }
      }
   }

   static class PinEditorStorage implements Container, LedgerChestInventory {
      final ServerLevel level;
      final List<PinChestEntity> pair;

      PinEditorStorage(ServerLevel level, List<PinChestEntity> pair) {
         this.level = level;
         this.pair = pair;
      }

      public int getContainerSize() {
         return this.pair.size() * 27;
      }

      public boolean isEmpty() {
         for (int i = 0; i < this.getContainerSize(); i++) {
            if (!this.getItem(i).isEmpty()) {
               return false;
            }
         }

         return true;
      }

      public ItemStack getItem(int i) {
         return ((PinChestEntity)this.pair.get(i / 27)).storedItem(i % 27);
      }

      public void setItem(int i, ItemStack stack) {
         ((PinChestEntity)this.pair.get(i / 27)).putItem(i % 27, stack);
      }

      public ItemStack removeItem(int i, int count) {
         return ((PinChestEntity)this.pair.get(i / 27)).removeItem(i % 27, count);
      }

      public ItemStack removeItemNoUpdate(int i) {
         return ((PinChestEntity)this.pair.get(i / 27)).takeItem(i % 27);
      }

      public void setChanged() {
         this.pair.forEach(BlockEntity::setChanged);
      }

      public boolean stillValid(Player p) {
         return this.pair.stream().allMatch(e -> this.level.hasChunkAt(e.getBlockPos()) && this.level.getBlockEntity(e.getBlockPos()) == e)
            && ProtectedChests.pair(this.level, (PinChestEntity)this.pair.getFirst()).equals(this.pair);
      }

      public void clearContent() {
         for (int i = 0; i < this.getContainerSize(); i++) {
            this.setItem(i, ItemStack.EMPTY);
         }
      }

      public BlockPos ledgerLocation(int slot) {
         return ((PinChestEntity)this.pair.get(slot / 27)).getBlockPos();
      }
   }
}
