package ar.hombrosafio.auth;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.ModerationAudit;
import ar.hombrosafio.ModeratorAccess;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserWhiteList;
import net.minecraft.server.players.UserWhiteListEntry;

public final class OfflineWhitelist {
   private OfflineWhitelist() {
   }

   public static boolean adminAllowed(CommandSourceStack source) {
      return ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_ADMINS).test(source)
         && !(source.getEntity() instanceof ServerPlayer p && !AuthManager.getInstance().isAuthenticated(p));
   }

   public static boolean manageAllowed(CommandSourceStack source) {
      return adminAllowed(source)
         || source.getEntity() instanceof ServerPlayer p && AuthManager.getInstance().isAuthenticated(p) && ModeratorAccess.moderator(p);
   }

   public static LiteralArgumentBuilder<CommandSourceStack> restrictTree(LiteralArgumentBuilder<CommandSourceStack> original) {
      LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("whitelist")
         .requires(OfflineWhitelist::manageAllowed);

      for (CommandNode<CommandSourceStack> child : original.getArguments()) {
         boolean manage = child.getName().equals("add") || child.getName().equals("remove");
         root.then(restrictNode(child, manage));
      }

      return root;
   }

   private static ArgumentBuilder<CommandSourceStack, ?> restrictNode(CommandNode<CommandSourceStack> original, boolean manage) {
      Predicate<CommandSourceStack> allowed = manage ? OfflineWhitelist::manageAllowed : OfflineWhitelist::adminAllowed;
      ArgumentBuilder<CommandSourceStack, ?> copy = original.createBuilder().requires(s -> allowed.test(s) && original.canUse(s));
      if (original.getCommand() != null) {
         copy.executes(ctx -> {
            if (!allowed.test((CommandSourceStack)ctx.getSource())) {
               throw new SimpleCommandExceptionType(Component.literal("No tenés permiso para modificar la whitelist.")).create();
            }

            int result = original.getCommand().run(ctx);
            if (manage) {
               ModerationAudit.action((CommandSourceStack)ctx.getSource(), ctx.getInput());
            }

            return result;
         });
      }

      for (CommandNode<CommandSourceStack> child : original.getChildren()) {
         copy.then(restrictNode(child, manage));
      }

      return copy;
   }

   private static Optional<NameAndId> known(MinecraftServer server, String name) {
      if (!name.matches("[A-Za-z0-9_]{1,16}")) {
         throw new IllegalArgumentException("Nick inválido.");
      } else {
         Map<UUID, String> saved = Hombrosafio.instance().savedPlayerNames(false);
         Optional<UUID> registered = AuthManager.getInstance().registeredIdentity(name);
         if (registered.isPresent()) {
            UUID id = (UUID)registered.get();
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            return Optional.of(P.name(new NameAndId(id, online != null ? online.getGameProfile()) : (String)saved.getOrDefault(id, name)));
         } else {
            List<ServerPlayer> online = server.getPlayerList().getPlayers().stream().filter(p -> p.getGameProfile()).equalsIgnoreCase(name)).toList();
            if (online.size() > 1) {
               throw new IllegalStateException("Hay identidades ambiguas para " + name);
            } else if (online.size() == 1) {
               return P.nameAndId(Optional.of(((ServerPlayer)online.getFirst())));
            } else {
               List<Entry<UUID, String>> matches = saved.entrySet().stream().filter(e -> ((String)e.getValue()).equalsIgnoreCase(name)).toList();
               if (matches.size() > 1) {
                  throw new IllegalStateException("Hay identidades guardadas ambiguas para " + name);
               } else {
                  return matches.isEmpty()
                     ? Optional.empty()
                     : Optional.of(new NameAndId((UUID)((Entry)matches.getFirst()).getKey(), (String)((Entry)matches.getFirst()).getValue()));
               }
            }
         }
      }
   }

   public static NameAndId resolve(MinecraftServer server, String name) {
      return (NameAndId)known(server, name).orElseGet(() -> NameAndId.createOffline(name));
   }

   public static Collection<NameAndId> removalTargets(MinecraftServer server, String name) {
      List<NameAndId> matches = server.getPlayerList()
         .getWhiteList()
         .getEntries()
         .stream()
         .map(e -> (NameAndId)e.getUser())
         .filter(Objects::nonNull)
         .filter(p -> P.name(p).equalsIgnoreCase(name))
         .toList();
      return matches.isEmpty() ? List.of(resolve(server, name)) : matches;
   }

   public static Collection<NameAndId> removalTargets(MinecraftServer server, Collection<NameAndId> targets) {
      Map<UUID, NameAndId> result = new LinkedHashMap();

      for (NameAndId target : targets) {
         for (NameAndId entry : removalTargets(server, target.name())) {
            result.put(entry.id(), entry);
         }
      }

      return result.values();
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("whitelist")
                  .requires(OfflineWhitelist::manageAllowed);

               for (String command : List.of("revisar", "reparar")) {
                  root.then(((LiteralArgumentBuilder)Commands.literal(command).requires(OfflineWhitelist::adminAllowed)).executes(ctx -> {
                     CommandSourceStack source = (CommandSourceStack)ctx.getSource();
                     if (!adminAllowed(source)) {
                        source.sendFailure(Component.literal("Este comando requiere administrador."));
                        return 0;
                     }

                     try {
                        String report = review(source.getServer(), command.equals("reparar"));
                        source.sendSuccess(() -> Component.literal(report), true);
                        return 1;
                     } catch (Exception e) {
                        source.sendFailure(Component.literal("No se pudo completar la operación de whitelist: " + e.getMessage()));
                        return 0;
                     }
                  }));
               }

               dispatcher.register(root);
            }
         );
   }

   public static String review(MinecraftServer server, boolean repair) throws Exception {
      if (server.usesAuthentication()) {
         throw new IllegalStateException("Esta reparación es sólo para servidores offline.");
      }

      UserWhiteList whitelist = server.getPlayerList().getWhiteList();
      Map<UUID, NameAndId> planned = new LinkedHashMap();
      int changed = 0;
      int unknown = 0;

      for (UserWhiteListEntry entry : whitelist.getEntries()) {
         NameAndId old = (NameAndId)entry.getUser();
         if (old != null) {
            Optional<NameAndId> actual;
            try {
               actual = known(server, old.name());
            } catch (IllegalArgumentException | IllegalStateException e) {
               actual = Optional.empty();
            }

            if (actual.isEmpty()) {
               unknown++;
            }

            NameAndId target = (NameAndId)actual.orElse(old);
            if (!target.equals(old)) {
               changed++;
            }

            NameAndId duplicate = (NameAndId)planned.putIfAbsent(target.id(), target);
            if (duplicate != null && !duplicate.name().equalsIgnoreCase(target.name())) {
               throw new IllegalStateException("Conflicto de nombres; requiere revisión manual.");
            }
         }
      }

      if (repair && changed != 0) {
         Path file = whitelist.getFile().toPath().toAbsolutePath();
         Path backups = file.getParent().resolve("backups/whitelist");
         Files.createDirectories(backups, new FileAttribute[0]);
         Path backup = backups.resolve("whitelist-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + ".json");
         Files.copy(file, backup, new CopyOption[0]);
         JsonArray json = new JsonArray();

         for (NameAndId p : planned.values()) {
            JsonObject row = new JsonObject();
            row.addProperty("uuid", p.id().toString());
            row.addProperty("name", p.name());
            json.add(row);
         }

         Path temp = Files.createTempFile(file.getParent(), "whitelist-", ".tmp", new FileAttribute[0]);

         try {
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8, new OpenOption[0]);
            FileChannel channel = FileChannel.open(temp, new OpenOption[]{StandardOpenOption.WRITE});

            try {
               channel.force(true);
            } catch (Throwable var23) {
               if (channel != null) {
                  try {
                     channel.close();
                  } catch (Throwable var20) {
                     var23.addSuppressed(var20);
                  }
               }

               throw var23;
            }

            if (channel != null) {
               channel.close();
            }

            Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});

            try {
               whitelist.load();
            } catch (Exception e) {
               Files.copy(backup, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
               whitelist.load();
               throw e;
            }
         } finally {
            Files.deleteIfExists(temp);
         }

         return "Whitelist reparada: " + changed + " entradas. Sin confirmar: " + unknown + ". Respaldo: " + backup;
      } else {
         return "Whitelist: " + changed + " entradas por corregir; " + unknown + " sin identidad confirmada (se conservan).";
      }
   }
}P.name(
