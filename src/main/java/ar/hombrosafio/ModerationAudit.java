package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

public final class ModerationAudit {
   private static final Gson JSON = new Gson();
   private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

   private ModerationAudit() {
   }

   public static void command(CommandSourceStack source, String input) {
      String command = input.stripLeading().replaceFirst("^/", "");
      String root = command.split("\\s+", 2)[0];
      if (root.equals("mod") || HombrosafioCommandAccess.isCommand(command)) {
         write(source, "comando", command);
      }
   }

   public static void action(CommandSourceStack source, String action) {
      write(source, "accion", action);
   }

   private static synchronized void write(CommandSourceStack source, String kind, String detail) {
      ZonedDateTime now = ZonedDateTime.now(ZONE);
      JsonObject row = new JsonObject();
      row.addProperty("fecha", now.toOffsetDateTime().toString());
      row.addProperty("zona", ZONE.getId());
      row.addProperty("tipo", kind);
      row.addProperty("actor", source.getTextName());
      if (source.getEntity() instanceof ServerPlayer p) {
         row.addProperty("uuid", p.getUUID().toString());
         row.addProperty("autenticado", AuthManager.getInstance().isAuthenticated(p));
         row.addProperty(
            "autorizado", kind.equals("comando") && HombrosafioCommandAccess.isCommand(detail) ? ModeratorAccess.admin(source) : ModeratorAccess.allowed(p)
         );
      } else {
         row.addProperty("origen", AuthManager.isConsoleSource(source) ? "consola" : "otro");
      }

      row.addProperty("dimension", source.getLevel().dimension().identifier().toString());
      row.addProperty("x", source.getPosition().x);
      row.addProperty("y", source.getPosition().y);
      row.addProperty("z", source.getPosition().z);
      row.addProperty("detalle", detail);
      String line = JSON.toJson(row);
      LogUtils.getLogger().info("[Moderacion] {}", line);

      try {
         Path dir = source.getServer().getServerDirectory().resolve("logs/moderation");
         Files.createDirectories(dir, new FileAttribute[0]);
         Files.writeString(
            dir.resolve(now.toLocalDate() + ".jsonl"),
            line + "\n",
            StandardCharsets.UTF_8,
            new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.APPEND}
         );
      } catch (IOException e) {
         LogUtils.getLogger().error("No se pudo escribir el archivo de moderación; el registro queda en latest.log", e);
      }
   }
}
