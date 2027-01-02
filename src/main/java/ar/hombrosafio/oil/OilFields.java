package ar.hombrosafio.oil;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.JurassicWorld;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

public final class OilFields {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static OilFields.State state = new OilFields.State();
   private static MinecraftServer server;
   private static Path file;

   public static int cycleTicks() {
      return state.cycleTicks;
   }

   public static Collection<OilFields.Field> all() {
      return Collections.unmodifiableCollection(state.fields.values());
   }

   public static boolean admin(CommandSourceStack s) {
      return AuthManager.isConsoleSource(s)
         || s.getEntity() instanceof ServerPlayer p
            && AuthManager.getInstance().isAuthenticated(p)
            && P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER);
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(OilFields::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         state = new OilFields.State();
         server = null;
         file = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> tick());
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "petroleo"
                              )
                              .requires(OilFields::admin))
                           .then(
                              Commands.literal("crear")
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("nombre", StringArgumentType.word())
                                          .executes(c -> createCommand((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "nombre"), 10)))
                                       .then(
                                          Commands.argument("radio", IntegerArgumentType.integer(4, 24))
                                             .executes(
                                                c -> createCommand(
                                                   (CommandSourceStack)c.getSource(),
                                                   StringArgumentType.getString(c, "nombre"),
                                                   IntegerArgumentType.getInteger(c, "radio")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("lista")
                              .executes(
                                 c -> {
                                    for (OilFields.Field f : all()) {
                                       ((CommandSourceStack)c.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                f.name + " · " + f.x + ", " + f.z + " · radio " + f.radius + (f.ready ? " · habilitada" : " · preparando")
                                             ),
                                             false
                                          );
                                    }

                                    if (all().isEmpty()) {
                                       ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("No hay zonas de petróleo."), false);
                                    }

                                    return 1;
                                 }
                              )
                        ))
                     .then(Commands.literal("quitar").then(Commands.argument("nombre", StringArgumentType.word()).suggests((c, b) -> {
                        state.fields.keySet().forEach(b::suggest);
                        return b.buildFuture();
                     }).executes(c -> {
                        OilFields.Field removed = (OilFields.Field)state.fields.remove(StringArgumentType.getString(c, "nombre"));
                        if (removed == null) {
                           ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("No existe esa zona."));
                           return 0;
                        } else {
                           save();
                           ((CommandSourceStack)c.getSource())
                              .sendSuccess(() -> Component.literal("Zona deshabilitada. Las marcas del terreno se conservan."), true);
                           return 1;
                        }
                     }))))
                  .then(
                     Commands.literal("tiempo")
                        .then(
                           Commands.argument("segundos", IntegerArgumentType.integer(1, 600))
                              .executes(
                                 c -> {
                                    state.cycleTicks = IntegerArgumentType.getInteger(c, "segundos") * 20;
                                    save();
                                    ((CommandSourceStack)c.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "Un ámbar produce un balde cada " + state.cycleTicks / 20 + " segundos. Se aplica a los próximos ciclos."
                                          ),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        )
                  )
            )
         );
   }

   private static int createCommand(CommandSourceStack s, String name, int radius) {
      try {
         create(s, name, s.getPlayerOrException().blockPosition(), radius);
         s.sendSuccess(() -> Component.literal("Preparando zona de petróleo '" + name + "' (radio " + radius + ")."), true);
         return 1;
      } catch (Exception e) {
         s.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo crear la zona." : e.getMessage()));
         return 0;
      }
   }

   public static OilFields.Field create(CommandSourceStack s, String name, BlockPos center, int radius) {
      if (!admin(s)) {
         throw new IllegalArgumentException("Necesitás OP y sesión iniciada.");
      }

      if (!s.getLevel().dimension().equals(JurassicWorld.DIMENSION)) {
         throw new IllegalArgumentException("Las zonas sólo pueden crearse en la dimensión jurásica.");
      }

      if (!name.matches("[a-zA-Z0-9_-]{1,32}") || state.fields.containsKey(name)) {
         throw new IllegalArgumentException("Usá un nombre nuevo, sin espacios, de hasta 32 caracteres.");
      }

      if (radius >= 4 && radius <= 24) {
         for (OilFields.Field f : all()) {
            if (Math.hypot(center.getX() - f.x, center.getZ() - f.z) < radius + f.radius + 2) {
               throw new IllegalArgumentException("La zona se superpone con " + f.name + ".");
            }
         }

         ServerLevel level = s.getLevel();

         for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
               BlockPos p = new BlockPos(x, center.getY(), z);
               if (!level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p)) {
                  throw new IllegalArgumentException("La zona completa debe estar cargada y dentro del borde del mundo.");
               }
            }
         }

         OilFields.Field f = new OilFields.Field();
         f.name = name;
         f.x = center.getX();
         f.y = center.getY();
         f.z = center.getZ();
         f.radius = radius;
         f.creator = s.getEntity() == null ? null : s.getEntity().getUUID();
         f.surface = new int[f.side() * f.side()];
         Arrays.fill(f.surface, Integer.MIN_VALUE);
         state.fields.put(name, f);
         save();
         return f;
      } else {
         throw new IllegalArgumentException("Radio permitido: 4–24 bloques.");
      }
   }

   public static boolean usable(ServerLevel level, BlockPos base) {
      if (level.dimension().equals(JurassicWorld.DIMENSION) && level.getBlockState(base.below()).is(OilMachine.SOIL)) {
         for (OilFields.Field f : all()) {
            if (f.ready
               && f.contains(base.getX(), base.getZ())
               && f.surface[f.index(base.getX(), base.getZ())] != Integer.MIN_VALUE
               && Math.abs(f.surface[f.index(base.getX(), base.getZ())] - (base.getY() - 1)) <= 3) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean soil(BlockState s) {
      return s.is(Blocks.GRASS_BLOCK)
         || s.is(Blocks.DIRT)
         || s.is(Blocks.COARSE_DIRT)
         || s.is(Blocks.ROOTED_DIRT)
         || s.is(Blocks.PODZOL)
         || s.is(OilMachine.SOIL)
         || s.is(JurassicContent.block("jurassic_grass_block"))
         || s.is(JurassicContent.block("ancestral_soil"));
   }

   public static void tick() {
      if (server != null) {
         ServerLevel level = server.getLevel(JurassicWorld.DIMENSION);
         if (level != null) {
            long deadline = System.nanoTime() + 2000000L;
            int columns = 0;

            for (OilFields.Field f : all()) {
               if (!f.ready) {
                  while (f.cursor < f.surface.length && columns++ < 64 && System.nanoTime() < deadline) {
                     int i = f.cursor;
                     int x = f.x - f.radius + i % f.side();
                     int z = f.z - f.radius + i / f.side();
                     if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                        return;
                     }

                     f.cursor++;
                     if (f.contains(x, z)) {
                        for (int y = Math.min(P.getMaxY(level) - 2, f.y + 8); y >= Math.max(P.getMinY(level) + 1, f.y - 32); y--) {
                           BlockPos p = new BlockPos(x, y, z);
                           BlockState old = level.getBlockState(p);
                           if (soil(old) && level.getBlockState(p.above()).canBeReplaced()) {
                              f.surface[i] = p.getY();

                              for (int d = 0; d < 3; d++) {
                                 BlockPos q = p.below(d);
                                 if (soil(level.getBlockState(q))) {
                                    level.setBlock(q, OilMachine.SOIL.defaultBlockState(), 3);
                                 }
                              }

                              long hash = x * 73428767L ^ z * 912931L;
                              if (Math.floorMod(hash, 11) == 0 && level.getBlockState(p.above()).isAir()) {
                                 level.setBlock(p.above(), OilMachine.SEEP.defaultBlockState(), 3);
                              }
                              break;
                           }
                        }
                     }
                  }

                  if (f.cursor >= f.surface.length) {
                     f.ready = true;
                     save();
                     ServerPlayer p = f.creator == null ? null : server.getPlayerList().getPlayer(f.creator);
                     if (p != null) {
                        p.sendSystemMessage(Component.literal("Zona de petróleo '" + f.name + "' habilitada."));
                     }
                  } else if (server.getTickCount() % 100 == 0) {
                     save();
                  }

                  if (columns >= 64 || System.nanoTime() >= deadline) {
                     return;
                  }
               }
            }
         }
      }
   }

   public static void load(MinecraftServer s) {
      server = s;
      state = new OilFields.State();
      file = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/oil_fields.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            state = (OilFields.State)JSON.fromJson(Files.readString(file), OilFields.State.class);
         }

         if (state != null && state.fields != null) {
            state.cycleTicks = Math.clamp(state.cycleTicks, 20, 12000);

            for (OilFields.Field f : all()) {
               if (f.radius < 4 || f.radius > 24 || f.surface == null || f.surface.length != f.side() * f.side() || f.cursor < 0 || f.cursor > f.surface.length
                  )
                {
                  throw new IllegalStateException("Zona inválida");
               }
            }
         } else {
            throw new IllegalStateException("Registro inválido");
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo cargar petróleo; se preservó el archivo original", e);
      }
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path tmp = file.resolveSibling("oil_fields.json.tmp");
            Files.writeString(tmp, JSON.toJson(state), new OpenOption[0]);

            try {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar petróleo", e);
         }
      }
   }

   private OilFields() {
   }

   public static final class Field {
      public String name;
      public int x;
      public int y;
      public int z;
      public int radius;
      public int cursor;
      public int[] surface;
      public boolean ready;
      public UUID creator;

      public int side() {
         return this.radius * 2 + 1;
      }

      public int index(int px, int pz) {
         return (pz - this.z + this.radius) * this.side() + px - this.x + this.radius;
      }

      public boolean contains(int px, int pz) {
         return (long)(px - this.x) * (px - this.x) + (long)(pz - this.z) * (pz - this.z) <= this.radius * this.radius;
      }
   }

   private static final class State {
      int cycleTicks = 600;
      Map<String, OilFields.Field> fields = new LinkedHashMap();
   }
}
