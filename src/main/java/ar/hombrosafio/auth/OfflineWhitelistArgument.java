package ar.hombrosafio.auth;

import ar.hombrosafio.compat.NameAndId;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.GameProfileArgument.Result;
import net.minecraft.network.chat.Component;

public final class OfflineWhitelistArgument extends GameProfileArgument {
   private final boolean removing;

   public OfflineWhitelistArgument(boolean removing) {
      this.removing = removing;
   }

   public <S> Result parse(StringReader reader, S source) throws CommandSyntaxException {
      int start = reader.getCursor();
      Result original = super.parse(reader, source);
      return this.wrap(reader.getString().substring(start, reader.getCursor()), original);
   }

   public Result parse(StringReader reader) throws CommandSyntaxException {
      int start = reader.getCursor();
      Result original = super.parse(reader);
      return this.wrap(reader.getString().substring(start, reader.getCursor()), original);
   }

   private Result wrap(String name, Result original) {
      return source -> {
         if (source.getServer().usesAuthentication()) {
            return original.getNames(source);
         }

         try {
            if (name.startsWith("@")) {
               Collection<NameAndId> targets = ar.hombrosafio.compat.P.perfiles(original.getNames(source));
               return (this.removing ? OfflineWhitelist.removalTargets(source.getServer(), targets) : targets).stream().map(NameAndId::perfil).toList();
            } else {
               Collection<NameAndId> uno = this.removing ? OfflineWhitelist.removalTargets(source.getServer(), name) : List.of(OfflineWhitelist.resolve(source.getServer(), name));
               return uno.stream().map(NameAndId::perfil).toList();
            }
         } catch (IllegalArgumentException | IllegalStateException e) {
            throw new SimpleCommandExceptionType(Component.literal(e.getMessage())).create();
         }
      };
   }
}
