package ar.hombrosafio;

import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.math.BigInteger;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

public final class DeditasAdmin {
   private static final ChipTier[] FICHAS = new ChipTier[]{ChipTier.BLUE, ChipTier.GREEN, ChipTier.RED};
   private static final long TOPE = 1000000000L;

   private DeditasAdmin() {
   }

   static void register() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(var0, var1, var2) -> registrar(var0));
   }

   private static boolean operador(CommandSourceStack var0) {
      return AuthManager.isConsoleSource(var0)
         || var0.getEntity() instanceof ServerPlayer var1 && SpawnProtection.isOp(var1) && AuthManager.getInstance().isAuthenticated(var1);
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> jugador() {
      return Commands.argument("jugador", StringArgumentType.word()).suggests((var0, var1) -> {
         for (String var3 : Hombrosafio.instance().savedPlayerNames(false).values()) {
            if (var3.toLowerCase(Locale.ROOT).startsWith(var1.getRemainingLowerCase())) {
               var1.suggest(var3);
            }
         }

         return var1.buildFuture();
      });
   }

   private static void registrar(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("deditas").requires(DeditasAdmin::operador))
               .then(Commands.literal("ver").then(jugador().executes(DeditasAdmin::ver))))
            .then(
               Commands.literal("quitar")
                  .then(
                     jugador()
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("cantidad", LongArgumentType.longArg(1L, 1000000000L))
                                 .executes(var0x -> quitar(var0x, "azul")))
                              .then(
                                 Commands.argument("color", StringArgumentType.word())
                                    .suggests((var0x, var1) -> var1.suggest("azul").suggest("verde").suggest("roja").buildFuture())
                                    .executes(var0x -> quitar(var0x, StringArgumentType.getString(var0x, "color")))
                              )
                        )
                  )
            )
      );
   }

   private static Entry<UUID, String> buscar(CommandContext<CommandSourceStack> var0) {
      String var1 = StringArgumentType.getString(var0, "jugador");
      List var2 = Hombrosafio.instance()
         .savedPlayerNames(false)
         .entrySet()
         .stream()
         .filter(var1x -> ((String)var1x.getValue()).equalsIgnoreCase(var1))
         .toList();
      if (var2.size() == 1 && Hombrosafio.instance().findPlayerState((UUID)((Entry)var2.get(0)).getKey()) != null) {
         return (Entry<UUID, String>)var2.get(0);
      }

      ((CommandSourceStack)var0.getSource())
         .sendFailure(Component.literal(var2.size() > 1 ? "Hay más de una cuenta con ese nombre." : "No se encontró a ese jugador."));
      return null;
   }

   private static SafeFunds cajero(PlayerState var0) {
      return SafeFunds.ofRaw(var0.safeRed, var0.safeGreen, var0.safeBlue);
   }

   private static int ver(CommandContext<CommandSourceStack> var0) {
      Entry var1 = buscar(var0);
      if (var1 == null) {
         return 0;
      }

      ServerPlayer var2 = ((CommandSourceStack)var0.getSource()).getServer().getPlayerList().getPlayer((UUID)var1.getKey());
      SafeFunds var3 = cajero(Hombrosafio.instance().findPlayerState((UUID)var1.getKey()));
      String var4 = var2 == null
         ? " · desconectado: no se ve lo que lleva encima"
         : " · encima y cofre de ender: " + texto(SafeFunds.ofRaw(0L, 0L, encima(var2, true)));
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal((String)var1.getValue() + " · cajero: " + texto(var3) + var4), false);
      return 1;
   }

   private static int quitar(CommandContext<CommandSourceStack> var0, String var1) {
      CommandSourceStack var2 = (CommandSourceStack)var0.getSource();
      ChipTier var3 = ficha(var1);
      if (var3 == null) {
         var2.sendFailure(Component.literal("Color no válido: usa azul, verde o roja."));
         return 0;
      }

      Entry var4 = buscar(var0);
      if (var4 == null) {
         return 0;
      }

      long var5 = LongArgumentType.getLong(var0, "cantidad");
      long var7 = var5 * var3.value;
      ServerPlayer var9 = var2.getServer().getPlayerList().getPlayer((UUID)var4.getKey());
      PlayerState var10 = Hombrosafio.instance().findPlayerState((UUID)var4.getKey());
      SafeFunds var11 = cajero(var10);
      long var12 = BigInteger.valueOf(var7).subtract(var11.value()).max(BigInteger.ZERO).longValueExact();
      if (var12 <= 0L || var9 != null && encima(var9, true) >= var12) {
         long var14 = var12 > 0L ? valorNecesario(var9, true, var12) : 0L;
         SafeFunds var16 = var11.credit(1L, var14).debit(1L, var7);
         if (!guardar(var10, var11, var16)) {
            var2.sendFailure(Component.literal("No se pudo guardar el saldo. No se quitó nada."));
            return 0;
         }

         if (var12 > 0L) {
            recoger(var9, true, var12);
         }

         if (var9 != null) {
            SafeManager.sync(var9);
            var9.containerMenu.broadcastChanges();
         }

         BankRankings.sync(var2.getServer());
         var2.sendSuccess(
            () -> Component.literal(
               "Le quitaste "
                  + var5
                  + " dedita(s) "
                  + var1.toLowerCase(Locale.ROOT)
                  + " a "
                  + (String)var4.getValue()
                  + ". Le queda en el cajero: "
                  + texto(var16)
            ),
            true
         );
         LoggerFactory.getLogger("hombrosafio-bank")
            .info("deditas quitar actor={} target={} valor={} antes={} despues={}", new Object[]{var2.getTextName(), var4.getValue(), var7, var11, var16});
         return 1;
      } else {
         var2.sendFailure(Component.literal((String)var4.getValue() + " no tiene tantas deditas. Míralo con /deditas ver " + (String)var4.getValue() + "."));
         return 0;
      }
   }

   private static boolean guardar(PlayerState var0, SafeFunds var1, SafeFunds var2) {
      poner(var0, var2);

      try {
         Hombrosafio.instance().persist();
         return true;
      } catch (RuntimeException var4) {
         poner(var0, var1);
         return false;
      }
   }

   private static void poner(PlayerState var0, SafeFunds var1) {
      var0.safeRed = var1.red();
      var0.safeGreen = var1.green();
      var0.safeBlue = var1.blue();
   }

   private static ChipTier ficha(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      return var1.startsWith("az") ? ChipTier.BLUE : (var1.startsWith("ver") ? ChipTier.GREEN : (var1.startsWith("roj") ? ChipTier.RED : null));
   }

   private static String texto(SafeFunds var0) {
      return var0.red() + " rojas, " + var0.green() + " verdes, " + var0.blue() + " azules";
   }

   private static Container[] donde(ServerPlayer var0, boolean var1) {
      return var1 ? new Container[]{var0.getInventory(), var0.getEnderChestInventory()} : new Container[]{var0.getInventory()};
   }

   private static long encima(ServerPlayer var0, boolean var1) {
      return mover(var0, var1, Long.MAX_VALUE, false);
   }

   private static long valorNecesario(ServerPlayer var0, boolean var1, long var2) {
      return mover(var0, var1, var2, false);
   }

   private static long recoger(ServerPlayer var0, boolean var1, long var2) {
      return mover(var0, var1, var2, true);
   }

   private static long mover(ServerPlayer var0, boolean var1, long var2, boolean var4) {
      long var5 = 0L;

      for (ChipTier var10 : FICHAS) {
         Item var11 = Casino.chip(var10);

         for (Container var15 : donde(var0, var1)) {
            for (int var16 = 0; var16 < var15.getContainerSize() && var5 < var2; var16++) {
               ItemStack var17 = var15.getItem(var16);
               if (var17.is(var11)) {
                  long var18 = Math.min(var17.getCount(), (var2 - var5 - 1L) / var10.value + 1L);
                  var5 += var18 * var10.value;
                  if (var4) {
                     var17.shrink((int)var18);
                     var15.setChanged();
                  }
               }
            }
         }
      }

      return var5;
   }

   public static void alcanzar(ServerPlayer var0, long var1) {
      PlayerState var3 = Hombrosafio.instance().findPlayerState(var0.getUUID());
      if (var3 != null) {
         SafeFunds var4 = cajero(var3);
         long var5 = BigInteger.valueOf(var1).subtract(var4.value()).max(BigInteger.ZERO).longValueExact();
         if (var5 != 0L && encima(var0, false) >= var5) {
            if (guardar(var3, var4, var4.credit(1L, valorNecesario(var0, false, var5)))) {
               recoger(var0, false, var5);
               SafeManager.sync(var0);
               var0.containerMenu.broadcastChanges();
            }
         }
      }
   }
}
