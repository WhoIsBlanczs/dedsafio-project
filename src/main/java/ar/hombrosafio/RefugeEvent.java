package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

public final class RefugeEvent {
   public static final int COUNTDOWN_TICKS = 6000;
   public static final int DEATH_DELAY_TICKS = 80;
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static RefugeEvent.Saved state = new RefugeEvent.Saved();
   private static Path file;
   private static ServerBossEvent bar;
   private static int pulse;

   static BlockPos origin() {
      return state.x == null ? null : new BlockPos(state.x, state.y, state.z);
   }

   public static boolean ready() {
      return state.ready && !state.building;
   }

   static boolean sealed() {
      return state.sealed;
   }

   static int remaining() {
      return state.remaining;
   }

   static int deathDelay() {
      return state.deathDelay;
   }

   static boolean isInside(ServerPlayer player) {
      if (ready() && player.level().dimension().equals(Level.OVERWORLD)) {
         AABB a = state.layoutVersion >= 2 ? RefugeStructure.interior(origin()) : RefugeStructure.legacyInterior(origin());
         AABB p = player.getBoundingBox();
         return p.minX >= a.minX && p.maxX <= a.maxX && p.minY >= a.minY - 0.01 && p.maxY <= a.maxY && p.minZ >= a.minZ && p.maxZ <= a.maxZ;
      } else {
         return false;
      }
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(RefugeEvent::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         removeBar();
         state = new RefugeEvent.Saved();
         file = null;
      });
      ServerTickEvents.END_SERVER_TICK.register(RefugeEvent::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, s) -> {
         if (state.remaining > 0 && eligible(handler.player)) {
            state.participants.put(handler.player.getUUID().toString(), isInside(handler.player));
            save();
         }

         if (bar != null) {
            bar.removePlayer(handler.player);
         }
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, s) -> {
         if (bar != null) {
            bar.addPlayer(handler.player);
         }
      });
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, a, e) -> d.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(
                     HombrosafioCommandAccess.admin()
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("refugio")
                                       .then(Commands.literal("crear").executes(c -> create((CommandSourceStack)c.getSource()))))
                                    .then(Commands.literal("ampliar").executes(c -> expand((CommandSourceStack)c.getSource()))))
                                 .then(
                                    Commands.literal("ubicacion")
                                       .executes(
                                          c -> {
                                             ((CommandSourceStack)c.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal(
                                                      origin() == null
                                                         ? "Todavía no hay un refugio."
                                                         : "Refugio: "
                                                            + coordinates()
                                                            + " · "
                                                            + (
                                                               state.building
                                                                  ? "construyendo " + state.cursor * 100 / 466004 + "%"
                                                                  : (state.sealed ? "cerrado" : "abierto")
                                                            )
                                                   ),
                                                   false
                                                );
                                             return 1;
                                          }
                                       )
                                 ))
                              .then(Commands.literal("abrir").executes(c -> {
                                 if (!ready()) {
                                    ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("Primero creá el refugio."));
                                    return 0;
                                 } else {
                                    RouletteRevilMoments.finish(((CommandSourceStack)c.getSource()).getServer(), RouletteRevilMoment.REFUGE.id);
                                    finish(((CommandSourceStack)c.getSource()).getServer());
                                    return 1;
                                 }
                              }))
                        )
                  )
            )
         );
   }

   private static int create(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      if (player.level().dimension().equals(Level.OVERWORLD) && origin() == null) {
         ServerLevel level = source.getServer().overworld();
         int x = player.blockPosition().getX();
         int z = player.blockPosition().getZ() + 12;
         int y = P.getMinY(level);

         for (int dx = -44; dx <= 44; dx += 6) {
            for (int dz = -4; dz <= 114; dz += 6) {
               y = Math.max(y, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz));
            }
         }

         if (y + 43 < P.getMaxY(level)
            && level.getWorldBorder().isWithinBounds(new BlockPos(x + -44, y, z + -4))
            && level.getWorldBorder().isWithinBounds(new BlockPos(x + 44, y, z + 114))) {
            state.x = x;
            state.y = y;
            state.z = z;
            state.layoutVersion = 2;
            state.building = true;
            state.cursor = 0;
            save();
            source.sendSuccess(
               () -> Component.literal(
                  "Construyendo refugio griego de 89 × 119 bloques en " + coordinates() + ". La entrada mira al norte. Esperá el aviso de finalización."
               ),
               true
            );
            return 1;
         } else {
            source.sendFailure(Component.literal("No hay espacio vertical o el refugio quedaría fuera del borde del mundo."));
            return 0;
         }
      } else {
         source.sendFailure(Component.literal("Usá este comando en el Overworld. Solo puede existir un refugio por mundo."));
         return 0;
      }
   }

   private static int expand(CommandSourceStack source) {
      if (!ready()) {
         source.sendFailure(Component.literal("Primero debe haber un refugio terminado."));
         return 0;
      } else if (state.remaining > 0 || state.sealed || RouletteRevilMoments.isActive(RouletteRevilMoment.REFUGE)) {
         source.sendFailure(Component.literal("Finalizá el evento del refugio antes de ampliarlo."));
         return 0;
      } else if (state.layoutVersion >= 2) {
         source.sendFailure(Component.literal("El refugio ya tiene el tamaño ampliado: 89 × 119 bloques."));
         return 0;
      } else {
         BlockPos base = origin();
         ServerLevel level = source.getServer().overworld();
         if (level.getWorldBorder().isWithinBounds(base.offset(-44, 0, -4)) && level.getWorldBorder().isWithinBounds(base.offset(44, 0, 114))) {
            state.layoutVersion = 2;
            state.building = true;
            state.cursor = 0;
            save();
            source.sendSuccess(
               () -> Component.literal("Ampliando el refugio a 89 × 119 bloques en su ubicación actual. Esperá el aviso de finalización."), true
            );
            return 1;
         } else {
            source.sendFailure(Component.literal("La ampliación quedaría fuera del borde del mundo."));
            return 0;
         }
      }
   }

   static void activate(MinecraftServer server) {
      activate(server, 6000);
   }

   static void activate(MinecraftServer server, int ticks) {
      if (ticks >= 20 && ticks <= 144000) {
         if (ready() && state.remaining <= 0 && !state.sealed) {
            state.totalTicks = ticks;
            state.remaining = ticks;
            state.participants.clear();

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (eligible(p)) {
                  state.participants.put(p.getUUID().toString(), isInside(p));
               }
            }

            setGate(server, false, true);
            updateBar(server);
            save();
            server.getPlayerList()
               .broadcastSystemMessage(
                  Component.literal(
                     "¡Tenés "
                        + ticks / 20
                        + " segundos para entrar al refugio! Entrada: "
                        + coordinates()
                        + " (Overworld). Al terminar, las puertas se cierran y quienes queden afuera mueren, incluso con tótem."
                  ),
                  false
               );
         }
      } else {
         throw new IllegalArgumentException("El plazo debe ser de 1 a 7200 segundos.");
      }
   }

   static void finish(MinecraftServer server) {
      state.remaining = 0;
      state.sealed = false;
      state.deathDelay = 0;
      state.participants.clear();
      removeBar();
      if (ready()) {
         setGate(server, false, true);
      }

      save();
   }

   private static boolean eligible(ServerPlayer p) {
      return p.isAlive() && !p.isCreative() && !p.isSpectator();
   }

   static void tick(MinecraftServer server) {
      if (state.building) {
         ServerLevel level = server.overworld();
         BlockPos base = origin();
         int end = Math.min(466004, state.cursor + 3000);
         RefugeBlocks.edit(() -> {
            for (; state.cursor < end; state.cursor++) {
               BlockPos pos = RefugeStructure.position(base, state.cursor);
               int x = pos.getX() - base.getX();
               int y = pos.getY() - base.getY();
               int z = pos.getZ() - base.getZ();
               BlockState block = RefugeStructure.cell(x, y, z);
               if (block != null && !level.getBlockState(pos).equals(block)) {
                  level.setBlock(pos, block, 2);
               }
            }
         });
         if (state.cursor == 466004) {
            state.building = false;
            state.ready = true;
            RefugeStructure.barriers(level, base, false);
            save();
            server.getPlayerList().broadcastSystemMessage(Component.literal("Refugio terminado. Entrada: " + coordinates() + " · Overworld."), false);
         } else if (state.cursor % 30000 == 0) {
            save();
         }
      }

      if (state.remaining > 0) {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (eligible(p)) {
               state.participants.put(p.getUUID().toString(), isInside(p));
            } else {
               state.participants.remove(p.getUUID().toString());
            }
         }

         state.remaining--;
         if (state.remaining == 0) {
            close(server);
         } else if (state.remaining % 20 == 0) {
            updateBar(server);
            save();
         }
      }

      if (state.deathDelay > 0) {
         state.deathDelay--;
         if (state.deathDelay == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               String id = p.getUUID().toString();
               if (state.pendingDeaths.contains(id) && AuthManager.getInstance().isAuthenticated(p)) {
                  if (p.isAlive()) {
                     p.kill(p.level());
                  }

                  if (!p.isAlive()) {
                     state.pendingDeaths.remove(id);
                  }
               }
            }

            save();
         }
      }

      if (state.deathDelay == 0 && ++pulse % 10 == 0) {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String id = p.getUUID().toString();
            if (state.pendingDeaths.contains(id) && AuthManager.getInstance().isAuthenticated(p)) {
               if (p.isAlive()) {
                  p.kill(p.level());
               }

               if (!p.isAlive()) {
                  state.pendingDeaths.remove(id);
                  save();
               }
            }
         }
      }
   }

   private static void close(MinecraftServer server) {
      state.sealed = true;
      state.deathDelay = 80;
      state.participants.forEach((id, inside) -> {
         if (!inside) {
            state.pendingDeaths.add(id);
         }
      });
      state.participants.clear();
      setGate(server, true, true);
      removeBar();
      save();
      server.getPlayerList().broadcastSystemMessage(Component.literal("Las puertas del refugio se cerraron. El plazo terminó."), false);
   }

   private static void setGate(MinecraftServer server, boolean closed, boolean animate) {
      BlockPos base = origin();
      if (base != null) {
         ServerLevel level = server.overworld();
         RefugeStructure.barriers(level, base, closed);
         if (level.getBlockEntity(RefugeStructure.gate(base)) instanceof RefugeGateEntity gate) {
            gate.setClosed(closed, animate);
         }

         if (animate) {
            level.playSound(
               null, RefugeStructure.gate(base), closed ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 6.0F, 0.45F
            );
         }
      }
   }

   private static String coordinates() {
      BlockPos b = origin();
      return b == null ? "sin definir" : b.getX() + " " + (b.getY() + 5) + " " + (b.getZ() + 12);
   }

   private static void updateBar(MinecraftServer server) {
      if (state.remaining <= 0) {
         removeBar();
      } else {
         int sec = (state.remaining + 19) / 20;
         MutableComponent title = Component.literal(
            "¡Entrá al refugio! · " + String.format(Locale.ROOT, "%02d:%02d", new Object[]{sec / 60, sec % 60}) + " · " + coordinates()
         );
         if (bar == null) {
            bar = new ServerBossEvent(title, BossBarColor.RED, BossBarOverlay.PROGRESS);
         }

         bar.setName(title);
         bar.setProgress((float)state.remaining / state.totalTicks);
         server.getPlayerList().getPlayers().forEach(bar::addPlayer);
      }
   }

   private static void removeBar() {
      if (bar != null) {
         bar.removeAllPlayers();
      }

      bar = null;
   }

   private static void load(MinecraftServer server) {
      removeBar();
      state = new RefugeEvent.Saved();
      pulse = 0;
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/refuge.json");
      if (Files.exists(file, new LinkOption[0])) {
         try {
            state = (RefugeEvent.Saved)JSON.fromJson(Files.readString(file), RefugeEvent.Saved.class);
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el refugio", e);
         }
      }

      if (state == null) {
         throw new IllegalStateException("Estado de refugio vacío");
      }

      if (state.participants == null) {
         state.participants = new LinkedHashMap();
      }

      if (state.pendingDeaths == null) {
         state.pendingDeaths = new LinkedHashSet();
      }

      if (state.building && state.layoutVersion < 2) {
         state.cursor = 0;
         state.layoutVersion = 2;
      }

      state.totalTicks = Math.clamp(state.totalTicks, 20, 144000);
      state.remaining = Math.clamp(state.remaining, 0, state.totalTicks);
      state.deathDelay = Math.max(0, state.deathDelay);
      if (ready()) {
         setGate(server, state.sealed, false);
      }

      updateBar(server);
   }

   private static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path tmp = file.resolveSibling("refuge.json.tmp");
            Files.writeString(tmp, JSON.toJson(state), new OpenOption[0]);

            try {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el refugio", e);
         }
      }
   }

   private RefugeEvent() {
   }

   private static final class Saved {
      Integer x;
      Integer y;
      Integer z;
      int cursor;
      int layoutVersion;
      boolean building;
      boolean ready;
      boolean sealed;
      int remaining;
      int totalTicks = 6000;
      int deathDelay;
      Map<String, Boolean> participants = new LinkedHashMap();
      Set<String> pendingDeaths = new LinkedHashSet();
   }
}
