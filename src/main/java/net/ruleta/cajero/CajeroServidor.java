package net.ruleta.cajero;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.ruleta.tragamonedas.Tragamonedas;

public final class CajeroServidor {
   public static final long[] VALOR = new long[]{10000L, 100L, 1L};
   public static final int MAX_POR_FICHA = 99;

   private CajeroServidor() {
   }

   private static final String[] FICHAS_HS = new String[]{"hombrosafio:casino_token_red", "hombrosafio:casino_token_green", "hombrosafio:casino_token_blue"};

   /** Las deditas de la ruleta de cada color (roja, verde, azul). */
   public static Item[] fichas() {
      return new Item[]{Tragamonedas.DEDITA_ROJO.get(), Tragamonedas.DEDITA_VERDE.get(), Tragamonedas.DEDITA_AZUL.get()};
   }

   /** La ficha del casino de Hombrosafío de ese color (o null si Hombrosafío no está). */
   public static Item fichaHS(int i) {
      return net.minecraft.core.registries.BuiltInRegistries.ITEM
         .getOptional(net.minecraft.resources.Identifier.parse(FICHAS_HS[i]))
         .orElse(null);
   }

   /** Todo lo que vale como ficha de ese color: la dedita de la ruleta y la ficha de Hombrosafío. */
   public static Item[] grupo(int i) {
      Item hs = fichaHS(i);
      return hs == null || hs == net.minecraft.world.item.Items.AIR ? new Item[]{fichas()[i]} : new Item[]{hs, fichas()[i]};
   }

   /** Lo que se entrega al sacar: la ficha de Hombrosafío si está, si no la dedita de la ruleta. */
   public static Item paraDar(int i) {
      return grupo(i)[0];
   }

   public static int contarGrupo(Player jugador, int i) {
      int n = 0;
      for (Item it : grupo(i)) {
         n += contar(jugador, it);
      }

      return n;
   }

   public static void enviarSaldo(ServerPlayer jugador) {
      long saldo = SaldoDatos.get(jugador.level().getServer()).saldo(jugador.getUUID());
      ServerPlayNetworking.send(jugador, new CajeroRed.SaldoPayload(saldo));
   }

   private static void responder(ServerPlayer jugador, boolean ok, String clave) {
      ServerPlayNetworking.send(jugador, new CajeroRed.RespuestaPayload(ok, clave));
   }

   public static void accion(ServerPlayer jugador, CajeroRed.AccionPayload m) {
      if (jugador != null) {
         BlockPos pos = m.pos();
         if (!(jugador.distanceToSqr(Vec3.atCenterOf(pos)) > 100.0)
            && jugador.level().isLoaded(pos)
            && jugador.level().getBlockState(pos).getBlock() instanceof CajeroBloque) {
            int[] cant = new int[]{Mth.clamp(m.rojas(), 0, 99), Mth.clamp(m.verdes(), 0, 99), Mth.clamp(m.azules(), 0, 99)};
            long valor = 0L;

            for (int i = 0; i < 3; i++) {
               valor += cant[i] * VALOR[i];
            }

            if (valor <= 0L) {
               responder(jugador, false, "vacio");
            } else {
               SaldoDatos datos = SaldoDatos.get(jugador.level().getServer());
               long saldo = datos.saldo(jugador.getUUID());
               if (m.ingresar()) {
                  for (int i = 0; i < 3; i++) {
                     if (contarGrupo(jugador, i) < cant[i]) {
                        responder(jugador, false, "fichas");
                        return;
                     }
                  }

                  if (saldo + valor > 9000000000000L) {
                     responder(jugador, false, "lleno");
                     return;
                  }

                  for (int i = 0; i < 3; i++) {
                     int falta = cant[i];
                     for (Item it : grupo(i)) {
                        int t = Math.min(falta, contar(jugador, it));
                        quitar(jugador, it, t);
                        falta -= t;
                     }
                  }

                  datos.poner(jugador.getUUID(), saldo + valor);
                  jugador.containerMenu.broadcastChanges();
                  enviarSaldo(jugador);
                  responder(jugador, true, "ingresado");
               } else {
                  if (valor > saldo) {
                     responder(jugador, false, "saldo");
                     return;
                  }

                  datos.poner(jugador.getUUID(), saldo - valor);

                  for (int i = 0; i < 3; i++) {
                     dar(jugador, paraDar(i), cant[i]);
                  }

                  jugador.containerMenu.broadcastChanges();
                  enviarSaldo(jugador);
                  responder(jugador, true, "retirado");
               }
            }
         } else {
            responder(jugador, false, "lejos");
         }
      }
   }

   public static int contar(Player jugador, Item item) {
      int n = 0;

      for (ItemStack s : jugador.getInventory().getNonEquipmentItems()) {
         if (s.is(item)) {
            n += s.getCount();
         }
      }

      for (ItemStack s : java.util.List.of(jugador.getInventory().getItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND))) {
         if (s.is(item)) {
            n += s.getCount();
         }
      }

      return n;
   }

   private static void quitar(Player jugador, Item item, int cantidad) {
      int falta = cantidad;

      for (ItemStack s : jugador.getInventory().getNonEquipmentItems()) {
         if (falta <= 0) {
            return;
         }

         if (s.is(item)) {
            int t = Math.min(falta, s.getCount());
            s.shrink(t);
            falta -= t;
         }
      }

      for (ItemStack s : java.util.List.of(jugador.getInventory().getItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND))) {
         if (falta <= 0) {
            return;
         }

         if (s.is(item)) {
            int t = Math.min(falta, s.getCount());
            s.shrink(t);
            falta -= t;
         }
      }
   }

   private static void dar(Player jugador, Item item, int cantidad) {
      int resto = cantidad;

      while (resto > 0) {
         int c = Math.min(resto, 64);
         ItemStack pila = new ItemStack(item, c);
         jugador.getInventory().add(pila);
         if (!pila.isEmpty()) {
            jugador.drop(pila, false, net.minecraft.util.Prediction.SERVER_ONLY);
         }

         resto -= c;
      }
   }
}
