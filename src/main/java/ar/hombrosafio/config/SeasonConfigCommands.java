package ar.hombrosafio.config;

import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.config.Feature.Applies;
import ar.hombrosafio.config.SeasonConfig.Origin;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class SeasonConfigCommands {
   private static final SuggestionProvider<CommandSourceStack> FEATURES = (c, b) -> SharedSuggestionProvider.suggest(
      Arrays.stream(Feature.values()).map(f -> f.id), b
   );
   private static final SuggestionProvider<CommandSourceStack> SETTINGS = (c, b) -> SharedSuggestionProvider.suggest(Settings.all().stream().map(s -> s.key), b);
   private static final SuggestionProvider<CommandSourceStack> CATEGORIES = (c, b) -> SharedSuggestionProvider.suggest(
      Arrays.stream(Category.values()).map(x -> x.name().toLowerCase(Locale.ROOT)), b
   );

   private SeasonConfigCommands() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root().then(HombrosafioCommandAccess.admin().then(tree()))
            )
         );
   }

   static LiteralArgumentBuilder<CommandSourceStack> tree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "config"
                           )
                           .executes(c -> list((CommandSourceStack)c.getSource(), null)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("lista").executes(c -> list((CommandSourceStack)c.getSource(), null)))
                              .then(
                                 Commands.argument("categoria", StringArgumentType.word())
                                    .suggests(CATEGORIES)
                                    .executes(c -> list((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "categoria")))
                              )
                        ))
                     .then(
                        Commands.literal("activar")
                           .then(Commands.argument("cosa", StringArgumentType.word()).suggests(FEATURES).executes(c -> toggle(c, true)))
                     ))
                  .then(
                     Commands.literal("desactivar")
                        .then(Commands.argument("cosa", StringArgumentType.word()).suggests(FEATURES).executes(c -> toggle(c, false)))
                  ))
               .then(
                  Commands.literal("valor")
                     .then(
                        Commands.argument("numero", StringArgumentType.word())
                           .suggests(SETTINGS)
                           .then(Commands.argument("valor", DoubleArgumentType.doubleArg()).executes(c -> setValue(c, false)))
                     )
               ))
            .then(
               Commands.literal("restaurar").then(Commands.argument("numero", StringArgumentType.word()).suggests(SETTINGS).executes(c -> setValue(c, true)))
            ))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("preset")
                  .then(Commands.literal("nueva").executes(c -> preset((CommandSourceStack)c.getSource(), Origin.NUEVA))))
               .then(Commands.literal("anterior").executes(c -> preset((CommandSourceStack)c.getSource(), Origin.ANTERIOR)))
         );
   }

   private static int toggle(CommandContext<CommandSourceStack> c, boolean on) {
      CommandSourceStack source = (CommandSourceStack)c.getSource();
      String id = StringArgumentType.getString(c, "cosa");
      Optional<Feature> feature = Feature.byId(id);
      if (feature.isEmpty()) {
         source.sendFailure(Component.literal("No existe: " + id));
         return 0;
      }

      try {
         boolean changed = SeasonConfig.set(source, (Feature)feature.get(), on);
         Feature f = (Feature)feature.get();
         source.sendSuccess(
            () -> Component.literal(
               f.title
                  + (changed ? (on ? " activado." : " desactivado.") : (on ? " ya estaba activado." : " ya estaba desactivado."))
                  + (changed && f.applies == Applies.RESTART ? " Se aplica al reiniciar el servidor." : "")
            ),
            true
         );
         if (on) {
            for (Feature needed : f.requires()) {
               if (!needed.on()) {
                  source.sendSuccess(() -> Component.literal("Ojo: necesita " + needed.title + ", que está desactivado.").withStyle(ChatFormatting.GOLD), false);
               }
            }
         }

         return 1;
      } catch (RuntimeException e) {
         source.sendFailure(Component.literal(e.getMessage()));
         return 0;
      }
   }

   private static int setValue(CommandContext<CommandSourceStack> c, boolean reset) {
      CommandSourceStack source = (CommandSourceStack)c.getSource();
      String key = StringArgumentType.getString(c, "numero");
      Optional<Setting> setting = Settings.byKey(key);
      if (setting.isEmpty()) {
         source.sendFailure(Component.literal("No existe: " + key));
         return 0;
      }

      Setting s = (Setting)setting.get();
      double wanted = reset ? s.defaultValue : DoubleArgumentType.getDouble(c, "valor");

      try {
         double result = SeasonConfig.set(source, s, wanted);
         source.sendSuccess(
            () -> Component.literal(s.title + ": " + s.format(result) + (result != wanted ? " (límite " + s.format(s.min) + " a " + s.format(s.max) + ")" : "")),
            true
         );
         return 1;
      } catch (RuntimeException e) {
         source.sendFailure(Component.literal(e.getMessage()));
         return 0;
      }
   }

   private static int preset(CommandSourceStack source, Origin preset) {
      try {
         SeasonConfig.preset(source, preset);
         source.sendSuccess(
            () -> Component.literal(
               preset == Origin.NUEVA
                  ? "Temporada nueva: solo la base activada, todos los números como vienen."
                  : "Como la temporada anterior: todo activado, todos los números como vienen."
            ),
            true
         );
         return 1;
      } catch (RuntimeException e) {
         source.sendFailure(Component.literal(e.getMessage()));
         return 0;
      }
   }

   private static int list(CommandSourceStack source, String category) {
      Category only = null;
      if (category != null) {
         try {
            only = Category.valueOf(category.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("No existe la categoría " + category));
            return 0;
         }
      }

      MutableComponent text = Component.literal("Temporada (" + (SeasonConfig.origin() == Origin.NUEVA ? "mundo nuevo" : "temporada anterior") + ")")
         .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});

      for (Category cat : Category.values()) {
         if (only == null || cat == only) {
            text.append(Component.literal("\n" + cat.title).withStyle(ChatFormatting.YELLOW));

            for (Feature f : Feature.values()) {
               if (f.category == cat) {
                  text.append(Component.literal("\n  " + (f.on() ? "● " : "○ ") + f.id).withStyle(f.on() ? ChatFormatting.GREEN : ChatFormatting.GRAY));
               }
            }

            for (Setting s : Settings.all()) {
               if (s.category == cat) {
                  text.append(
                     Component.literal("\n  " + s.key + " = " + s.format(s.get()))
                        .withStyle(s.get() == s.defaultValue ? ChatFormatting.WHITE : ChatFormatting.AQUA)
                  );
               }
            }
         }
      }

      source.sendSuccess(() -> text, false);
      return 1;
   }
}
