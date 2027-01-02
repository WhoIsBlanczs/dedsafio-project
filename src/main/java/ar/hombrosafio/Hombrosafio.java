package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.ModerationTravel.ReturnPoint;
import ar.hombrosafio.Sanctuary.Data;
import ar.hombrosafio.ViewSnapshot.Fallen;
import ar.hombrosafio.auth.AuthCommands;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.auth.SkinManager;
import ar.hombrosafio.coliseo.ColiseoBuilder;
import ar.hombrosafio.coliseo.MapacheBoss;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.dungeon.Dungeons;
import ar.hombrosafio.evento.EventoCommands;
import ar.hombrosafio.evento.PaloMontana;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.musica.FadeOut;
import ar.hombrosafio.musica.ForcedMusic;
import ar.hombrosafio.simon.SimonDice;
import ar.hombrosafio.space.ShipAudit;
import ar.hombrosafio.team.TeamCommands;
import ar.hombrosafio.team.TeamManager;
import ar.hombrosafio.trade.TradeManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.IOException;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.CopyFrom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents.AllowChatMessage;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

public final class Hombrosafio implements ModInitializer {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private MinecraftServer server;
   private Path directory;
   private Hombrosafio.State state;
   private int ticks;
   private Sanctuary sanctuary;
   private String ritualActor;
   private String ritualTarget;
   private int ritualTicks;
   private boolean ritualPreview;
   private int ritualFlashTicks;
   private RevivalMethod ritualMethod;
   private final Set<UUID> bonfireViewers = new HashSet();
   private static Hombrosafio INSTANCE;

   public static Hombrosafio instance() {
      return INSTANCE;
   }

   public Hombrosafio.PlayerState getPlayerState(ServerPlayer player) {
      return this.state == null ? null : (Hombrosafio.PlayerState)this.state.players.computeIfAbsent(id(player), k -> {
         Hombrosafio.PlayerState data = new Hombrosafio.PlayerState();
         data.name = player.getName().getString();
         return data;
      });
   }

   public void persist() {
      this.save();
   }

   public boolean setPersonalSoul(UUID id, boolean available) {
      if (this.server != null && this.server.isSameThread()) {
         Hombrosafio.PlayerState p = this.findPlayerState(id);
         if (p == null) {
            throw new IllegalArgumentException("Unknown player");
         }

         if (p.soulSpent == !available) {
            return false;
         }

         boolean previous = p.soulSpent;
         String token = p.limboSoulToken;
         p.soulSpent = !available;
         p.limboSoulToken = available ? "" : UUID.randomUUID().toString();

         try {
            this.save();
            return true;
         } catch (RuntimeException e) {
            p.soulSpent = previous;
            p.limboSoulToken = token;
            throw e;
         }
      } else {
         throw new IllegalStateException("Soul changes require the server thread");
      }
   }

   public boolean limboReceiptUsed(String receipt) {
      return this.state != null && this.state.limboCollectorReceipts != null && this.state.limboCollectorReceipts.contains(receipt);
   }

   public boolean recoverLimboSoul(ServerPlayer player, String token, String receipt) {
      if (this.server != null && this.server.isSameThread() && this.state != null) {
         Hombrosafio.PlayerState p = this.getPlayerState(player);
         if (p.soulSpent && Objects.equals(p.limboSoulToken, token) && !this.limboReceiptUsed(receipt)) {
            if (this.state.limboCollectorReceipts == null) {
               this.state.limboCollectorReceipts = new HashSet();
            }

            p.soulSpent = false;
            p.limboSoulToken = "";
            this.state.limboCollectorReceipts.add(receipt);

            try {
               this.save();
               return true;
            } catch (RuntimeException e) {
               p.soulSpent = true;
               p.limboSoulToken = token;
               this.state.limboCollectorReceipts.remove(receipt);
               throw e;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   boolean recordRedDisconnectDeath(UUID id) {
      if (this.server != null && this.server.isSameThread()) {
         Hombrosafio.PlayerState data = this.findPlayerState(id);
         if (data != null && !data.eliminated) {
            data.eliminated = true;
            data.deaths++;
            data.redDisconnectDeath = true;
            this.save();
            return true;
         } else {
            return false;
         }
      } else {
         throw new IllegalStateException("Death verdict requires server thread");
      }
   }

   public Hombrosafio.PlayerState findPlayerState(UUID player) {
      return this.state == null ? null : (Hombrosafio.PlayerState)this.state.players.get(player.toString());
   }

   public Collection<Hombrosafio.PlayerState> allPlayerStates() {
      return (Collection<Hombrosafio.PlayerState>)(this.state == null ? List.of() : this.state.players.values());
   }

   public Map<UUID, String> savedPlayerNames(boolean eliminatedOnly) {
      LinkedHashMap<UUID, String> names = new LinkedHashMap();
      if (this.state != null) {
         this.state.players.forEach((id, p) -> {
            if (p.name != null && (!eliminatedOnly || p.eliminated)) {
               names.put(UUID.fromString(id), p.name);
            }
         });
      }

      return Collections.unmodifiableMap(names);
   }

   public void settleAuctionAccounts(Map<UUID, SafeFunds> balances, UUID winner, String marker) {
      if (this.server != null && this.server.isSameThread()) {
         LinkedHashMap<UUID, SafeFunds> previous = new LinkedHashMap();
         Hombrosafio.PlayerState account = this.findPlayerState(winner);
         if (account == null) {
            throw new IllegalArgumentException("No se encontró el cajero del ganador.");
         }

         String previousMarker = account.auctionBankTransaction;

         for (Entry<UUID, SafeFunds> entry : balances.entrySet()) {
            Hombrosafio.PlayerState target = this.findPlayerState((UUID)entry.getKey());
            if (target == null) {
               throw new IllegalArgumentException("No se encontró el cajero de la subasta.");
            }

            previous.put((UUID)entry.getKey(), SafeFunds.ofRaw(target.safeRed, target.safeGreen, target.safeBlue));
         }

         try {
            balances.forEach((id, funds) -> {
               Hombrosafio.PlayerState targetx = this.findPlayerState(id);
               targetx.safeRed = funds.red();
               targetx.safeGreen = funds.green();
               targetx.safeBlue = funds.blue();
            });
            account.auctionBankTransaction = marker;
            this.save();
         } catch (RuntimeException e) {
            previous.forEach((id, funds) -> {
               Hombrosafio.PlayerState targetx = this.findPlayerState(id);
               targetx.safeRed = funds.red();
               targetx.safeGreen = funds.green();
               targetx.safeBlue = funds.blue();
            });
            account.auctionBankTransaction = previousMarker;
            throw e;
         }
      } else {
         throw new IllegalStateException("Settlement requires the server thread");
      }
   }

   public boolean auctionBankTransactionSaved(UUID player, String marker) throws IOException {
      Hombrosafio.State saved = this.read("state.json", Hombrosafio.State.class, null);
      if (saved != null && saved.players != null) {
         Hombrosafio.PlayerState account = (Hombrosafio.PlayerState)saved.players.get(player.toString());
         return account != null && marker.equals(account.auctionBankTransaction);
      } else {
         throw new IOException("No se pudo verificar el cajero guardado.");
      }
   }

   public Sanctuary getSanctuary() {
      return this.sanctuary;
   }

   public Data sanctuaryData() {
      return this.state.sanctuary;
   }

   public void onInitialize() {
      MapacheBoss.register();
      ColiseoBuilder.register();
      SimonDice.register();
      ForcedMusic.register();
      FadeOut.register();
      TreasureHour.register();
      INSTANCE = this;
      ModerationIsland.register();
      ModerationTravel.register();
      Limbo.register();
      BankRankings.register();
      SoulAdminCommands.register();
      BankAdminCommands.register();
      ShipAudit.register();
      RouletteManager.register();
      RouletteBreak.register();
      PayloadTypeRegistry.playS2C().register(ViewSnapshot.TYPE, ViewSnapshot.CODEC);
      PayloadTypeRegistry.playS2C().register(BonfireViewPayload.TYPE, BonfireViewPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(OpenScreenPayload.TYPE, OpenScreenPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(DeathAnimationPayload.TYPE, DeathAnimationPayload.CODEC);
      Gulag.register();
      Dungeons.register();
      SpawnProtection.register();
      WardenHeart.register();
      EndAccess.register();
      TradeManager.register();
      PayloadTypeRegistry.playC2S().register(SanctuaryActionPayload.TYPE, SanctuaryActionPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(SanctuaryActionPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         if (AuthManager.getInstance().isAuthenticated(player)) {
            context.server().execute(() -> {
               if (AuthManager.getInstance().isAuthenticated(player)) {
                  this.handleSanctuaryAction(player, payload);
               }
            });
         }
      });
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> (InteractionResult)(!level.isClientSide()
                  && !AuthManager.getInstance().isAuthenticated(player.getUUID())
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(player, level, hand, pos, direction) -> (InteractionResult)(!level.isClientSide()
                  && !AuthManager.getInstance().isAuthenticated(player.getUUID())
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(player, level, hand, entity, hitResult) -> (InteractionResult)(!level.isClientSide()
                  && !AuthManager.getInstance().isAuthenticated(player.getUUID())
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hitResult) -> {
         if (!level.isClientSide()) {
            if (!AuthManager.getInstance().isAuthenticated(player.getUUID())) {
               return InteractionResult.FAIL;
            }

            if (player instanceof ServerPlayer sp && entity instanceof ServerPlayer victim) {
               InteractionResult r = PaloMontana.handleAttack(sp, victim);
               if (r != InteractionResult.PASS) {
                  return r;
               }
            }
         }

         return InteractionResult.PASS;
      });
      ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((AllowChatMessage)(message, player, params) -> {
         if (!AuthManager.getInstance().isAuthenticated(player.getUUID())) {
            AuthManager.getInstance().prompt(player);
            return false;
         } else {
            return ModeratorAccess.allowChat(player);
         }
      });
      ServerLifecycleEvents.SERVER_STARTING.register((ServerStarting)s -> this.clearSession());
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         this.server = s;
         this.directory = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio");

         try {
            Files.createDirectories(this.directory, new FileAttribute[0]);
            this.state = this.readState();
            if (this.state.players == null) {
               throw new IOException("Estado incompleto");
            }

            if (this.state.sanctuary == null) {
               this.state.sanctuary = new Data();
            }

            this.sanctuary = new Sanctuary(this.state.sanctuary, this::broadcast, this::save);
            TeamManager.getInstance().init(s, this.directory.resolve("teams.json"));
            AuthManager.getInstance().init(s, this.directory.resolve("auth.json"));
            SkinManager.getInstance().init(s, this.directory.resolve("skins.json"));
            this.save();
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar Micosafio; se preservaron los archivos", e);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         TradeManager.clear();
         Casino.refundPending();
         TeamManager.getInstance().save();
         AuthManager.getInstance().save();
         SkinManager.getInstance().save();
         this.save();
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         Casino.clear();
         this.clearSession();
         TradeManager.clear();
      });
      ServerPlayerEvents.COPY_FROM.register((CopyFrom)(previous, current, alive) -> AuthManager.getInstance().transferConnection(previous, current));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, s) -> {
         if (this.state != null && this.server == s) {
            ServerPlayer player = handler.player;
            this.getPlayerState(player);
            if (this.participant(player)) {
               Hombrosafio.PlayerState data = (Hombrosafio.PlayerState)this.state.players.get(id(player));
               if (!player.getName().getString().equals(data.name)) {
                  data.name = player.getName().getString();
                  this.save();
               }

               if (data.eliminated) {
                  player.setGameMode(GameType.SPECTATOR);
               }
            }

            this.clearLegacyEffect(player);
            this.sendView(player);
            SafeManager.sync(player);
            TeamManager.getInstance().onPlayerJoin(player);
            AuthManager.getInstance().onPlayerJoin(player);
            SkinManager.getInstance().onPlayerJoin(player);
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, s) -> {
         TeamManager.getInstance().onPlayerLeave(handler.player);
         RedRouletteAccess.disconnected(handler.player);
         AuthManager.getInstance().onPlayerLeave(handler.player);
         this.bonfireViewers.remove(handler.player.getUUID());
         TradeManager.onPlayerDisconnect(handler.player);
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (this.state != null && this.server == s) {
            this.ticks++;
            this.sanctuary.tick(s);
            Casino.tick(s);
            AuthManager.getInstance().tick(s);
            TradeManager.tick(s);
            if (!this.sanctuary.busy()) {
               this.frame();
            }

            if (this.ticks % 20 == 0) {
               if (!this.sanctuary.busy()) {
                  this.tick();
               } else {
                  this.save();
               }
            }

            if (this.ticks % 4 == 0) {
               this.publishView();
            }
         }
      });
      ServerLivingEntityEvents.ALLOW_DAMAGE
         .register(
            (AllowDamage)(entity, damage, amount) -> {
               if (entity instanceof ServerPlayer p && !AuthManager.getInstance().isAuthenticated(p.getUUID())) {
                  return false;
               } else {
                  return damage.getEntity() instanceof ServerPlayer atacante && !AuthManager.getInstance().isAuthenticated(atacante.getUUID())
                     ? false
                     : !(this.state != null && entity instanceof ServerPlayer quemado)
                        || !Feature.FOGATA.on()
                        || !this.nearFire(quemado)
                        || !damage.is(DamageTypeTags.IS_FIRE) && !damage.is(DamageTypes.HOT_FLOOR);
               }
            }
         );
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, damage) -> {
         if (entity instanceof ServerPlayer p) {
            String name = p.getName().getString();
            String msg = damage.getLocalizedDeathMessage(p).getString();
            DeathAnimationPayload deathPayload = new DeathAnimationPayload(name, msg);
            MinecraftServer srv = p.level().getServer();
            if (srv != null) {
               for (ServerPlayer other : srv.getPlayerList().getPlayers()) {
                  ServerPlayNetworking.send(other, deathPayload);
               }
            }
         }

         if (this.state != null) {
            if (entity instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() && Feature.MUERTE_HARDCORE.on()) {
               Hombrosafio.PlayerState data = this.getPlayerState(p);
               if (!data.eliminated) {
                  data.deaths++;
               }

               data.eliminated = true;
               this.broadcast(p.getName().getString() + " ha caído. Su alma espera en la fogata.");
               this.save();
            }
         }
      });
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof LivingEntity living) {
            LegacyCampaignCleanup.cleanMob(living);
         }
      });
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                                 .executes(c -> this.feedback((CommandSourceStack)c.getSource(), this.status())))
                              .then(Commands.literal("estado").executes(c -> this.feedback((CommandSourceStack)c.getSource(), this.status()))))
                           .then(Commands.literal("spawn").executes(c -> this.travelToFire(((CommandSourceStack)c.getSource()).getPlayerOrException()))))
                        .then(Commands.literal("tienda").executes(c -> this.openShop(((CommandSourceStack)c.getSource()).getPlayerOrException()))))
                     .then(Commands.literal("comprar").then(Commands.argument("producto", StringArgumentType.word()).suggests((c, b) -> {
                        for (ShopOffer offer : ShopOffer.values()) {
                           b.suggest(offer.id);
                        }

                        return b.buildFuture();
                     }).executes(c -> this.purchase(((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "producto"))))))
                  .then(
                     Commands.literal("revivir")
                        .then(
                           Commands.argument("jugador", EntityArgument.player())
                              .then(
                                 Commands.argument("metodo", StringArgumentType.word())
                                    .suggests((c, b) -> {
                                       b.suggest("cuchara");
                                       b.suggest("tenedor");
                                       return b.buildFuture();
                                    })
                                    .executes(
                                       c -> this.startRevival(
                                             ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                             EntityArgument.getPlayer(c, "jugador"),
                                             RevivalMethod.find(StringArgumentType.getString(c, "metodo"))
                                          )
                                          ? 1
                                          : 0
                                    )
                              )
                        )
                  );
               LiteralArgumentBuilder<CommandSourceStack> admin = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)HombrosafioCommandAccess.admin()
                                                      .then(
                                                         Commands.literal("probar_ritual")
                                                            .executes(c -> this.previewRitual(((CommandSourceStack)c.getSource()).getPlayerOrException()))
                                                      ))
                                                   .then(
                                                      Commands.literal("probar_muerte")
                                                         .executes(
                                                            c -> {
                                                               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                               DeathAnimationPayload deathPayload = new DeathAnimationPayload(
                                                                  p.getName().getString(), p.getName().getString() + " cayó en combate."
                                                               );
                                                               MinecraftServer srv = ((CommandSourceStack)c.getSource()).getServer();
                                                               if (srv != null) {
                                                                  for (ServerPlayer other : srv.getPlayerList().getPlayers()) {
                                                                     ServerPlayNetworking.send(other, deathPayload);
                                                                  }
                                                               }

                                                               return 1;
                                                            }
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("santuario")
                                                            .then(
                                                               Commands.literal("aqui")
                                                                  .executes(
                                                                     c -> {
                                                                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                        if (!p.level().dimension().equals(Level.OVERWORLD)) {
                                                                           return this.feedback(
                                                                              (CommandSourceStack)c.getSource(), "Construí el santuario en el Overworld."
                                                                           );
                                                                        } else {
                                                                           return this.sanctuary
                                                                                 .start(
                                                                                    this.server.overworld(), p.blockPosition().getX(), p.blockPosition().getZ()
                                                                                 )
                                                                              ? 1
                                                                              : this.feedback(
                                                                                 (CommandSourceStack)c.getSource(),
                                                                                 "El santuario ya existe, se está construyendo o no hay altura suficiente."
                                                                              );
                                                                        }
                                                                     }
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("nuevo")
                                                               .executes(
                                                                  c -> {
                                                                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                     if (p.level().dimension().equals(Level.OVERWORLD) && this.ritualTicks <= 0) {
                                                                        return this.sanctuary
                                                                              .startNew(
                                                                                 this.server.overworld(), p.blockPosition().getX(), p.blockPosition().getZ()
                                                                              )
                                                                           ? 1
                                                                           : this.feedback(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              "Alejate al menos "
                                                                                 + (145 + this.sanctuary.radius() + 10)
                                                                                 + " bloques del santuario actual y elegí terreno con altura suficiente."
                                                                           );
                                                                     } else {
                                                                        return this.feedback(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "Elegí terreno en el Overworld sin un ritual en curso."
                                                                        );
                                                                     }
                                                                  }
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("importar")
                                                            .executes(
                                                               c -> {
                                                                  ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                  if (p.level().dimension().equals(Level.OVERWORLD) && this.ritualTicks <= 0) {
                                                                     return this.sanctuary
                                                                           .importNew(
                                                                              this.server.overworld(), p.blockPosition().getX(), p.blockPosition().getZ()
                                                                           )
                                                                        ? 1
                                                                        : this.feedback(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "Elegí un lugar separado del santuario actual, con al menos 180 bloques libres de altura."
                                                                        );
                                                                  } else {
                                                                     return this.feedback(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        "Elegí terreno en el Overworld sin un ritual en curso."
                                                                     );
                                                                  }
                                                               }
                                                            )
                                                      )
                                                ))
                                             .then(MountainPortalCommands.branch()))
                                          .then(
                                             Commands.literal("interior_montana")
                                                .executes(
                                                   c -> {
                                                      if (this.ritualTicks > 0) {
                                                         return this.feedback((CommandSourceStack)c.getSource(), "Esperá a que termine el ritual.");
                                                      } else {
                                                         return this.sanctuary.addInterior()
                                                            ? 1
                                                            : this.feedback(
                                                               (CommandSourceStack)c.getSource(),
                                                               "Necesitás una montaña actual terminada y un refugio pendiente de actualizar."
                                                            );
                                                      }
                                                   }
                                                )
                                          ))
                                       .then(
                                          Commands.literal("dar_tragamonedas")
                                             .executes(
                                                c -> {
                                                   ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                   ItemStack item = new ItemStack(Casino.MACHINE_ITEM);
                                                   if (!p.getInventory().add(item)) {
                                                      p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), item));
                                                   }

                                                   return this.feedback(
                                                      (CommandSourceStack)c.getSource(),
                                                      "Recibiste una tragamonedas. Colocala donde quieras; necesita tres bloques libres de altura."
                                                   );
                                                }
                                             )
                                       ))
                                    .then(Commands.literal("dar_armadura_azufre").executes(c -> {
                                       SulfurArmor.give(((CommandSourceStack)c.getSource()).getPlayerOrException());
                                       return this.feedback((CommandSourceStack)c.getSource(), "Recibiste las cuatro piezas de la armadura de azufre.");
                                    })))
                                 .then(
                                    Commands.literal("dar_ficha")
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("color", StringArgumentType.word()).suggests((c, b) -> {
                                                for (ChipTier t : ChipTier.values()) {
                                                   b.suggest(t.id);
                                                }

                                                return b.buildFuture();
                                             }).executes(
                                                c -> this.giveChip(
                                                   ((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "color"), 1
                                                )
                                             ))
                                             .then(
                                                Commands.argument("cantidad", IntegerArgumentType.integer(1, 64))
                                                   .executes(
                                                      c -> this.giveChip(
                                                         ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                         StringArgumentType.getString(c, "color"),
                                                         IntegerArgumentType.getInteger(c, "cantidad")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("cambista")
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          if (p.level() instanceof ServerLevel sl) {
                                             Cambista.spawn(sl, p.getX(), p.getY(), p.getZ(), p.getYRot() + 180.0F);
                                             return this.feedback(
                                                (CommandSourceStack)c.getSource(),
                                                "Apareció el Cambista del Casino frente a vos. Hacele clic derecho para canjear fichas."
                                             );
                                          } else {
                                             return 0;
                                          }
                                       }
                                    )
                              ))
                           .then(
                              Commands.literal("quitar_cambista")
                                 .executes(
                                    c -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                       boolean removed = Cambista.removeNearest(p);
                                       return removed
                                          ? this.feedback((CommandSourceStack)c.getSource(), "Se removió al Cambista del Casino más cercano.")
                                          : this.feedback((CommandSourceStack)c.getSource(), "No hay ningún Cambista del Casino cerca (radio 8 bloques).");
                                    }
                                 )
                           ))
                        .then(Commands.literal("dar_caja_fuerte").executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           ItemStack item = new ItemStack(SafeManager.SAFE_ITEM);
                           if (!p.getInventory().add(item)) {
                              p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), item));
                           }

                           return this.feedback((CommandSourceStack)c.getSource(), "Recibiste una Caja Fuerte.");
                        })))
                     .then(Commands.literal("dar_fichas").executes(c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                        ItemStack item = new ItemStack(Casino.TOKEN, 16);
                        if (!p.getInventory().add(item)) {
                           p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), item));
                        }

                        return this.feedback((CommandSourceStack)c.getSource(), "Recibiste 16 fichas. Usá una sobre la tragamonedas.");
                     })))
                  .then(
                     Commands.literal("rescatar")
                        .then(
                           Commands.argument("jugadores", EntityArgument.players())
                              .executes(c -> this.rescue((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "jugadores")))
                        )
                  );
               dispatcher.register((LiteralArgumentBuilder)root.then(admin));
               TeamCommands.register(dispatcher);
               AuthCommands.register(dispatcher);
               EventoCommands.register(dispatcher);
            }
         );
   }

   private void tick() {
      for (ServerPlayer p : this.server.getPlayerList().getPlayers()) {
         if (this.participant(p) && ((Hombrosafio.PlayerState)this.state.players.get(id(p))).eliminated && p.isAlive() && !p.isSpectator() && !Gulag.playing(p)
            )
          {
            p.setGameMode(GameType.SPECTATOR);
         }
      }

      if (this.ticks % 600 == 0) {
         this.save();
      }
   }

   boolean startRevival(ServerPlayer actor, ServerPlayer target, RevivalMethod method) {
      Fogatas.pide(actor);
      if (!Feature.FOGATA.on()) {
         actor.sendSystemMessage(Component.literal("El ritual de la fogata está desactivado esta temporada.").withStyle(ChatFormatting.RED));
         return false;
      }

      if (this.state == null || this.server == null || !AuthManager.getInstance().isAuthenticated(actor.getUUID())) {
         return false;
      }

      if (method == null) {
         return this.revivalError(actor, "Elegí cuchara o tenedor.");
      }

      if (!this.active(actor)) {
         return this.revivalError(actor, "Necesitás estar vivo y en supervivencia para revivir a alguien.");
      }

      if (!Fogatas.lista(this.state.sanctuary) || Fogatas.ocupada(this.sanctuary)) {
         return this.revivalError(actor, "El santuario debe estar terminado antes del ritual.");
      }

      if (this.ritualTicks > 0) {
         return this.revivalError(actor, "Ya hay un ritual en curso.");
      }

      if (target == null
         || this.server.getPlayerList().getPlayer(target.getUUID()) != target
         || !this.participant(target)
         || !this.getPlayerState(target).eliminated) {
         return this.revivalError(actor, "Ese jugador ya no está muerto y conectado.");
      }

      if (!target.isAlive() || !target.isSpectator()) {
         return this.revivalError(actor, "Ese jugador debe pulsar Reaparecer antes del ritual.");
      }

      if (!this.clearArrival(Fogatas.llegada(this.sanctuary))) {
         return this.revivalError(actor, "Despejá el pedestal de llegada antes del ritual.");
      }

      if (method == RevivalMethod.SPOON && this.getPlayerState(actor).soulSpent) {
         return this.revivalError(actor, "Ya usaste tu alma. Necesitás un tenedor.");
      }

      if (actor.getInventory().countItem(method.item()) < 1) {
         return this.revivalError(actor, "Necesitás " + (method == RevivalMethod.SPOON ? "una cuchara" : "un tenedor") + " en tu inventario.");
      }

      this.ritualActor = id(actor);
      this.ritualTarget = id(target);
      this.ritualMethod = method;
      this.ritualTicks = 320;
      Fogatas.empieza();
      this.ritualPreview = false;
      this.sendBonfire(actor, "", true);
      this.broadcast("La fogata invoca a " + target.getName().getString() + ". El ritual dura 16 segundos.");
      return true;
   }

   private boolean revivalError(ServerPlayer actor, String message) {
      this.sendBonfire(actor, message, false);
      return false;
   }

   private boolean hasRitualPayment(ServerPlayer actor) {
      return this.ritualMethod != null
         && actor.getInventory().countItem(this.ritualMethod.item()) > 0
         && (this.ritualMethod != RevivalMethod.SPOON || !this.getPlayerState(actor).soulSpent);
   }

   private void consumeRitualPayment(ServerPlayer actor) {
      for (int i = 0; i < actor.getInventory().getContainerSize(); i++) {
         ItemStack item = actor.getInventory().getItem(i);
         if (item.is(this.ritualMethod.item())) {
            item.shrink(1);
            break;
         }
      }

      if (this.ritualMethod == RevivalMethod.SPOON) {
         this.getPlayerState(actor).soulSpent = true;
      }

      actor.getInventory().setChanged();
      actor.containerMenu.broadcastChanges();
   }

   private int rescue(CommandSourceStack source, Collection<ServerPlayer> targets) {
      Fogatas.principal();
      if (Fogatas.lista(this.state.sanctuary) && !Fogatas.ocupada(this.sanctuary)) {
         BlockPos pos = Fogatas.llegada(this.sanctuary);
         if (!this.clearArrival(pos)) {
            return this.feedback(source, "El pedestal de la fogata está obstruido o sin suelo. Despejalo antes del rescate.");
         }

         int rescued = 0;
         String rescuerName = source.getEntity() instanceof ServerPlayer admin ? admin.getName().getString() : "un administrador";

         for (ServerPlayer target : targets) {
            if (this.participant(target)
               && ((Hombrosafio.PlayerState)this.state.players.get(id(target))).eliminated
               && target.isAlive()
               && target.isSpectator()) {
               this.restorePlayer(target, pos);
               rescued++;
               ChatPresentation.broadcastRevival(this.server, target.getName().getString(), rescuerName);
            }
         }

         if (rescued == 0) {
            return this.feedback(source, "No hay participantes eliminados y reaparecidos en espectador entre los seleccionados.");
         }

         this.save();
         this.broadcast("Un administrador rescató a " + rescued + " participante(s). La partida continúa; no se consumieron objetos ni almas.");
         if (rescued < targets.size()) {
            this.feedback(source, "Los demás jugadores no estaban eliminados o aún deben pulsar Reaparecer.");
         }

         return rescued;
      } else {
         return this.feedback(source, "El santuario debe estar terminado para rescatar participantes.");
      }
   }

   private boolean clearArrival(BlockPos pos) {
      return this.server.overworld().getBlockState(pos).isAir()
         && this.server.overworld().getBlockState(pos.above()).isAir()
         && !this.server.overworld().getBlockState(pos.below()).isAir();
   }

   private void restorePlayer(ServerPlayer target, BlockPos pos) {
      P.teleportTo(target, this.server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
      ((Hombrosafio.PlayerState)this.state.players.get(id(target))).eliminated = false;
      ((Hombrosafio.PlayerState)this.state.players.get(id(target))).redDisconnectDeath = false;
      target.setGameMode(GameType.SURVIVAL);
      target.removeAllEffects();
      target.clearFire();
      HeartItems.clearRedHeartBonus(target);
      target.setHealth(target.getMaxHealth());
      target.getFoodData().setFoodLevel(20);
      target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Settings.REVIVIR_RESISTENCIA.getInt() * 20, 4));
   }

   public void reviveFromGulag(ServerPlayer target) {
      this.getPlayerState(target).eliminated = false;
      this.getPlayerState(target).redDisconnectDeath = false;
      target.setGameMode(GameType.SURVIVAL);
      target.removeAllEffects();
      target.clearFire();
      HeartItems.clearRedHeartBonus(target);
      target.setHealth(target.getMaxHealth());
      target.getFoodData().setFoodLevel(20);
      target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Settings.REVIVIR_RESISTENCIA.getInt() * 20, 4));
      this.save();
   }

   private int previewRitual(ServerPlayer p) {
      Fogatas.prueba(p);
      if (Fogatas.lista(this.state.sanctuary) && !Fogatas.ocupada(this.sanctuary) && this.ritualTicks <= 0) {
         this.ritualActor = id(p);
         this.ritualTarget = id(p);
         this.ritualTicks = 320;
         Fogatas.empieza();
         this.ritualPreview = true;
         this.ritualMethod = null;
         return this.feedback(p.createCommandSourceStack(), "Vista de prueba: 16 segundos de animación, sin consumir objetos ni almas ni cambiar tu estado.");
      } else {
         return this.feedback(p.createCommandSourceStack(), "El santuario debe estar terminado y sin un ritual en curso.");
      }
   }

   private int openShop(ServerPlayer p) {
      if (!this.sanctuary.nearShop(p.level(), p.getX(), p.getY(), p.getZ())) {
         return this.feedback(p.createCommandSourceStack(), "Acercate al puesto de la cima (al norte de la fogata).");
      }

      this.sendView(p);
      ServerPlayNetworking.send(p, new OpenScreenPayload(true));
      return 1;
   }

   private int purchase(ServerPlayer p, String product) {
      if (this.active(p) && this.sanctuary.nearShop(p.level(), p.getX(), p.getY(), p.getZ())) {
         ShopOffer offer = (ShopOffer)ShopOffer.find(product).orElse(null);
         if (offer == null) {
            return this.feedback(p.createCommandSourceStack(), "Ese producto no existe.");
         }

         Inventory inventory = p.getInventory();
         int emeralds = 0;

         for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(Items.EMERALD)) {
               emeralds += inventory.getItem(i).getCount();
            }
         }

         if (!Feature.TIENDA_FOGATA.on()) {
            return this.feedback(p.createCommandSourceStack(), "La tienda de la fogata está cerrada esta temporada.");
         }

         if (emeralds < offer.price()) {
            return this.feedback(p.createCommandSourceStack(), "Necesitás " + offer.price() + " esmeraldas para comprar " + offer.label() + ".");
         }

         int remaining = offer.price();

         for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.EMERALD)) {
               int take = Math.min(remaining, stack.getCount());
               stack.shrink(take);
               remaining -= take;
            }
         }
         ItemStack item = switch (offer) {
            case FOOD -> new ItemStack(Items.BREAD, offer.amount());
            case TORCHES -> new ItemStack(Items.TORCH, offer.amount());
            default -> new ItemStack(Items.GOLDEN_APPLE, 1);
         };
         if (!inventory.add(item)) {
            P.drop(p, item, false, Prediction.SERVER_ONLY);
         }

         inventory.setChanged();
         p.containerMenu.broadcastChanges();
         return this.feedback(p.createCommandSourceStack(), "Compraste " + offer.label() + " por " + offer.price() + " esmeraldas.");
      } else {
         return this.feedback(p.createCommandSourceStack(), "Comprá en el puesto, como participante vivo en supervivencia.");
      }
   }

   void handleSanctuaryAction(ServerPlayer player, SanctuaryActionPayload payload) {
      if (this.state != null && this.server != null && AuthManager.getInstance().isAuthenticated(player.getUUID())) {
         switch (payload.action()) {
            case "close_fire":
               this.bonfireViewers.remove(player.getUUID());
               break;
            case "open_fire":
               this.openFire(player);
               break;
            case "buy":
               this.purchase(player, payload.data());
               break;
            case "revive_cuchara":
            case "revive_tenedor":
               UUID target;
               try {
                  target = UUID.fromString(payload.data());
               } catch (IllegalArgumentException e) {
                  this.revivalError(player, "Jugador inválido.");
                  return;
               }

               this.startRevival(
                  player, this.server.getPlayerList().getPlayer(target), payload.action().equals("revive_cuchara") ? RevivalMethod.SPOON : RevivalMethod.FORK
               );
         }
      }
   }

   private boolean nearFire(ServerPlayer p) {
      return this.sanctuary != null && Fogatas.near(this.sanctuary, p.level(), p.getX(), p.getY(), p.getZ());
   }

   private int openFire(ServerPlayer p) {
      Fogatas.pide(p);
      if (Fogatas.lista(this.state.sanctuary) && !Fogatas.ocupada(this.sanctuary)) {
         this.bonfireViewers.add(p.getUUID());
         this.sendView(p);
         this.sendBonfire(p, "", false);
         ServerPlayNetworking.send(p, new OpenScreenPayload(false));
         return 1;
      } else {
         return this.feedback(p.createCommandSourceStack(), "El santuario debe estar terminado.");
      }
   }

   BonfireViewPayload bonfireView(ServerPlayer p, String message, boolean started) {
      return new BonfireViewPayload(
         !this.getPlayerState(p).soulSpent,
         this.active(p),
         this.ritualTicks > 0,
         p.getInventory().countItem(CutleryItems.CUCHARA),
         p.getInventory().countItem(CutleryItems.TENEDOR),
         this.fallenOnline(),
         message,
         started
      );
   }

   private List<Fallen> fallenOnline() {
      return this.server
         .getPlayerList()
         .getPlayers()
         .stream()
         .filter(p -> this.participant(p) && this.getPlayerState(p).eliminated)
         .sorted(Comparator.comparing(p -> p.getName().getString(), String.CASE_INSENSITIVE_ORDER))
         .map(p -> new Fallen(id(p), p.getName().getString()))
         .toList();
   }

   private void sendBonfire(ServerPlayer p, String message, boolean started) {
      if (ServerPlayNetworking.canSend(p, BonfireViewPayload.TYPE)) {
         ServerPlayNetworking.send(p, this.bonfireView(p, message, started));
      }
   }

   private int travelToFire(ServerPlayer p) {
      Fogatas.principal();
      if (!Fogatas.lista(this.state.sanctuary)) {
         return this.feedback(p.createCommandSourceStack(), "El santuario todavía no está listo. /micosafio admin santuario aqui");
      }

      if (!p.isSpectator()
         && (this.server == null || !this.server.isSingleplayer())
         && !P.permissions(p.createCommandSourceStack()).hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
         return this.feedback(p.createCommandSourceStack(), "Solo los participantes eliminados en espectador o administradores pueden usar este comando.");
      }

      BlockPos pos = Fogatas.llegada(this.sanctuary);
      P.teleportTo(p, this.server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, -20.0F, true);
      return 1;
   }

   private void frame() {
      Fogatas.cuadro(this.ritualTicks, this.ritualFlashTicks);
      if (this.ritualFlashTicks > 0) {
         this.ritualFlashTicks--;
      }

      if (this.ritualTicks <= 0
         && Fogatas.encendida(this.state.sanctuary)
         && this.ticks % 10 == 0
         && this.server.getPlayerList().getPlayers().stream().anyMatch(this::nearFire)) {
         BlockPos c = this.sanctuary.heart();
         this.server.overworld().sendParticles(ParticleTypes.FLAME, c.getX() + 0.5, c.getY() + 2, c.getZ() + 0.5, 18, 1.5, 1.0, 1.5, 0.025);
         this.server.overworld().sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, c.getX() + 0.5, c.getY() + 6, c.getZ() + 0.5, 4, 0.8, 1.0, 0.8, 0.02);
      }

      if (this.ritualTicks > 0) {
         ServerPlayer actor = this.server.getPlayerList().getPlayer(UUID.fromString(this.ritualActor));
         ServerPlayer target = this.server.getPlayerList().getPlayer(UUID.fromString(this.ritualTarget));
         boolean missing = actor == null || target == null || !actor.isAlive();
         boolean invalid = !this.ritualPreview
            && (
               missing
                  || !this.active(actor)
                  || !this.participant(target)
                  || !((Hombrosafio.PlayerState)this.state.players.get(id(target))).eliminated
                  || !target.isAlive()
                  || !target.isSpectator()
                  || !AuthManager.getInstance().isAuthenticated(actor.getUUID())
                  || !this.hasRitualPayment(actor)
            );
         if (!missing && !invalid) {
            RitualEffects.frame(this.server.overworld(), Fogatas.corazonRitual(this.sanctuary), Fogatas.llegadaRitual(this.sanctuary), 320 - this.ritualTicks);
            this.ritualTicks--;
            if (this.ritualTicks == 0) {
               BlockPos pos = Fogatas.llegadaRitual(this.sanctuary);
               if (this.ritualPreview) {
                  this.ritualPreview = false;
                  this.ritualFlashTicks = 16;
                  RitualEffects.finish(this.server.overworld(), pos);
                  this.broadcast("Vista de prueba completada. No se consumieron objetos ni almas.");
                  return;
               }

               if (!this.clearArrival(pos)) {
                  this.broadcast("El pedestal está obstruido o sin suelo. Despejalo y repetí el ritual; conservás el objeto y tu alma.");
                  return;
               }

               this.consumeRitualPayment(actor);
               this.restorePlayer(target, pos);
               this.save();
               this.ritualMethod = null;
               this.ritualFlashTicks = 16;
               RitualEffects.finish(this.server.overworld(), pos);
               ChatPresentation.broadcastRevival(this.server, target.getName().getString(), actor.getName().getString());
            }
         } else {
            this.ritualTicks = 0;
            this.ritualPreview = false;
            this.broadcast("El ritual se interrumpió. Conservás el objeto y tu alma.");
         }
      }
   }

   private void publishView() {
      this.bonfireViewers.removeIf(uuidx -> this.server.getPlayerList().getPlayer(uuidx) == null);

      for (UUID uuid : this.bonfireViewers) {
         this.sendBonfire(this.server.getPlayerList().getPlayer(uuid), "", false);
      }

      ViewSnapshot snapshot = this.snapshot();

      for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(player, ViewSnapshot.TYPE)) {
            ServerPlayNetworking.send(player, snapshot);
         }
      }
   }

   private void sendView(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, ViewSnapshot.TYPE)) {
         ServerPlayNetworking.send(player, this.snapshot());
      }
   }

   private ViewSnapshot snapshot() {
      List<Fallen> dead = this.fallenOnline();
      return new ViewSnapshot(
         true,
         Fogatas.listaVista(this.state.sanctuary),
         Fogatas.xVista(this.state.sanctuary),
         Fogatas.corazonRitual(this.sanctuary).getY(),
         Fogatas.zVista(this.state.sanctuary),
         0,
         this.status(),
         this.sanctuary.progress(),
         this.state.sanctuary.interiorBuilding ? "CONSTRUYENDO REFUGIO" : (this.state.sanctuary.phase.equals("scan") ? "REVISANDO TERRENO" : "CONSTRUYENDO"),
         0,
         0,
         this.ritualTicks > 0 && this.ritualTarget != null ? this.ritualTarget : "",
         this.ritualTicks,
         this.ritualPreview,
         this.ritualFlashTicks,
         this.state.sanctuary.revision,
         dead,
         List.of()
      );
   }

   private void clearSession() {
      this.state = null;
      this.server = null;
      this.sanctuary = null;
      this.ticks = 0;
      this.ritualTicks = 0;
      this.ritualPreview = false;
      this.ritualFlashTicks = 0;
      this.ritualActor = null;
      this.ritualTarget = null;
      this.ritualMethod = null;
      this.bonfireViewers.clear();
   }

   private int giveChip(ServerPlayer p, String color, int count) {
      Optional<ChipTier> tier = ChipTier.find(color);
      if (tier.isEmpty()) {
         return this.feedback(p.createCommandSourceStack(), "Color de ficha desconocido: " + color + ". Opciones: naranja, azul, verde, roja.");
      }

      ItemStack item = new ItemStack(Casino.chip((ChipTier)tier.get()), count);
      if (!p.getInventory().add(item)) {
         P.drop(p, item, false, Prediction.SERVER_ONLY);
      }

      return this.feedback(p.createCommandSourceStack(), "Recibiste " + ((ChipTier)tier.get()).describe(count) + ".");
   }

   private String status() {
      if (this.state == null) {
         return "Micosafío está cargando.";
      }

      long fallen = this.state.players.values().stream().filter(p -> p.eliminated).count();
      return "Micosafío · Resurrecciones · Jugadores caídos: " + fallen + " · Cuchara + alma / tenedor";
   }

   private Hombrosafio.State readState() throws IOException {
      Path file = this.directory.resolve("state.json");
      if (!Files.exists(file, new LinkOption[0])) {
         return new Hombrosafio.State();
      }

      String original = Files.readString(file);
      JsonObject document = JsonParser.parseString(original).getAsJsonObject();
      Hombrosafio.State loaded = (Hombrosafio.State)JSON.fromJson(document, Hombrosafio.State.class);
      if (loaded != null && loaded.players != null) {
         if (document.has("threats") || document.has("event") || document.has("playedSeconds")) {
            Path backup = this.directory.resolve("state-before-0.13.0.json");
            if (!Files.exists(backup, new LinkOption[0])) {
               Files.writeString(backup, original, new OpenOption[]{StandardOpenOption.CREATE_NEW});
            }

            for (Hombrosafio.PlayerState player : loaded.players.values()) {
               player.clearLegacyDarkness = true;
            }
         }

         return loaded;
      } else {
         throw new IOException("Estado incompleto");
      }
   }

   private void clearLegacyEffect(ServerPlayer player) {
      Hombrosafio.PlayerState data = (Hombrosafio.PlayerState)this.state.players.get(id(player));
      if (data != null && data.clearLegacyDarkness) {
         player.removeEffect(MobEffects.DARKNESS);
         data.clearLegacyDarkness = false;
         this.save();
      }
   }

   private static String id(ServerPlayer p) {
      return p.getUUID().toString();
   }

   private boolean participant(ServerPlayer p) {
      return this.state.players.containsKey(id(p));
   }

   private boolean active(ServerPlayer p) {
      return this.participant(p) && !((Hombrosafio.PlayerState)this.state.players.get(id(p))).eliminated && p.isAlive() && !p.isSpectator() && !p.isCreative();
   }

   private List<ServerPlayer> alive() {
      return this.server.getPlayerList().getPlayers().stream().filter(this::active).toList();
   }

   private void broadcast(String s) {
      this.server.sendSystemMessage(Component.literal("[Micosafío] " + s));
   }

   private int feedback(CommandSourceStack source, String s) {
      if (source.getEntity() instanceof ServerPlayer player) {
         P.sendOverlayMessage(player, Component.literal(s));
      } else {
         source.sendSuccess(() -> Component.literal(s), false);
      }

      return 1;
   }

   private <T> T read(String name, Class<T> type, T fallback) throws IOException {
      Path file = this.directory.resolve(name);
      if (!Files.exists(file, new LinkOption[0])) {
         return fallback;
      } else {
         T value = (T)JSON.fromJson(Files.readString(file), type);
         if (value == null) {
            throw new IOException("Archivo vacío: " + name);
         } else {
            return value;
         }
      }
   }

   private void write(String name, Object value) throws IOException {
      Path file = this.directory.resolve(name);
      Path temp = this.directory.resolve(name + ".tmp");
      Files.writeString(temp, JSON.toJson(value), new OpenOption[0]);

      try {
         Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
      }
   }

   private void save() {
      if (this.state != null) {
         try {
            this.write("state.json", this.state);
         } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar Micosafio", e);
         }
      }
   }

   public static final class PlayerState {
      public String name;
      public boolean eliminated;
      public int deaths;
      public boolean redDisconnectDeath;
      public boolean soulSpent;
      public double limboHealthDebt;
      public String limboSoulToken = "";
      public ReturnPoint moderatorReturn;
      public String moderatorSpectatorPrevious;
      public boolean moderatorIslandConfined;
      public long safeRed;
      public long safeGreen;
      public long safeBlue;
      public String auctionBankTransaction;
      public Set<String> missionChipReceipts = new LinkedHashSet();
      public List<String> safeItems = new ArrayList();
      public boolean clearLegacyDarkness;
   }

   public static final class State {
      public Set<String> limboCollectorReceipts = new HashSet();
      public Map<String, Hombrosafio.PlayerState> players = new LinkedHashMap();
      public Data sanctuary = new Data();
   }
}
