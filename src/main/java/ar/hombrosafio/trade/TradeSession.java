package ar.hombrosafio.trade;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Prediction;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.Hombrosafio.PlayerState;
import java.math.BigInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class TradeSession {
   public static final double MAX_DISTANCE = 10.0;
   public static final double MAX_DISTANCE_SQR = 100.0;
   public final ServerPlayer player1;
   public final ServerPlayer player2;
   public final TradeOfferContainer offer1;
   public final TradeOfferContainer offer2;
   public long red1 = 0L;
   public long green1 = 0L;
   public long blue1 = 0L;
   public boolean confirmed1 = false;
   public long red2 = 0L;
   public long green2 = 0L;
   public long blue2 = 0L;
   public boolean confirmed2 = false;
   private final AtomicBoolean finished = new AtomicBoolean(false);
   private final AtomicBoolean cancelled = new AtomicBoolean(false);
   private boolean mutating = false;

   public TradeSession(ServerPlayer player1, ServerPlayer player2) {
      this.player1 = player1;
      this.player2 = player2;
      this.offer1 = new TradeOfferContainer(() -> this.onOfferEdited(true));
      this.offer2 = new TradeOfferContainer(() -> this.onOfferEdited(false));
   }

   public boolean isPlayer1(Player p) {
      return p.getUUID().equals(this.player1.getUUID());
   }

   public ServerPlayer getOther(Player p) {
      return this.isPlayer1(p) ? this.player2 : this.player1;
   }

   public boolean isConfirmed(Player p) {
      return this.isPlayer1(p) ? this.confirmed1 : this.confirmed2;
   }

   public boolean isFinished() {
      return this.finished.get();
   }

   public boolean isCancelled() {
      return this.cancelled.get();
   }

   public boolean isValid() {
      if (this.finished.get() || this.cancelled.get()) {
         return false;
      }

      if (this.player1.hasDisconnected() || this.player2.hasDisconnected()) {
         return false;
      }

      if (!this.player1.isAlive() || !this.player2.isAlive()) {
         return false;
      }

      if (!this.player1.isSpectator() && !this.player2.isSpectator()) {
         if (this.player1.level() != this.player2.level()) {
            return false;
         } else if (this.player1.distanceToSqr(this.player2) > 100.0) {
            return false;
         } else {
            return !(this.player1.containerMenu instanceof TradeMenu menu1 && menu1.session == this)
               ? false
               : this.player2.containerMenu instanceof TradeMenu menu2 && menu2.session == this;
         }
      } else {
         return false;
      }
   }

   public void onOfferEdited(boolean isP1) {
      if (!this.mutating && !this.finished.get() && !this.cancelled.get()) {
         if (isP1) {
            if (this.confirmed2) {
               this.confirmed2 = false;
            }

            this.confirmed1 = false;
         } else {
            if (this.confirmed1) {
               this.confirmed1 = false;
            }

            this.confirmed2 = false;
         }

         this.sync();
      }
   }

   public boolean setChips(ServerPlayer player, long r, long g, long b) {
      if (this.mutating || this.finished.get() || this.cancelled.get()) {
         return false;
      }

      if (this.isConfirmed(player)) {
         return false;
      }

      if (r >= 0L && g >= 0L && b >= 0L) {
         BigInteger avail = TradeManager.getAvailableCajeroValue(player);
         BigInteger wanted = BigInteger.valueOf(r)
            .multiply(BigInteger.valueOf(10000L))
            .add(BigInteger.valueOf(g).multiply(BigInteger.valueOf(100L)))
            .add(BigInteger.valueOf(b));
         if (wanted.compareTo(avail) > 0) {
            player.sendSystemMessage(Component.literal("§c[Trade] Saldo insuficiente en tu cajero para ofrecer esa cantidad de fichas."));
            this.sync();
            return false;
         }

         boolean isP1 = this.isPlayer1(player);
         if (isP1) {
            if (this.red1 == r && this.green1 == g && this.blue1 == b) {
               return true;
            }

            this.red1 = r;
            this.green1 = g;
            this.blue1 = b;
            if (this.confirmed2) {
               this.confirmed2 = false;
            }

            this.confirmed1 = false;
         } else {
            if (this.red2 == r && this.green2 == g && this.blue2 == b) {
               return true;
            }

            this.red2 = r;
            this.green2 = g;
            this.blue2 = b;
            if (this.confirmed1) {
               this.confirmed1 = false;
            }

            this.confirmed2 = false;
         }

         this.sync();
         return true;
      } else {
         return false;
      }
   }

   public void confirm(ServerPlayer player) {
      if (!this.mutating && !this.finished.get() && !this.cancelled.get()) {
         boolean isP1 = this.isPlayer1(player);
         if (!this.isConfirmed(player)) {
            if (player.containerMenu instanceof TradeMenu) {
               ItemStack carried = player.containerMenu.getCarried();
               if (!carried.isEmpty()) {
                  if (!player.getInventory().add(carried)) {
                     P.drop(player, carried, false, Prediction.SERVER_ONLY);
                  }

                  player.containerMenu.setCarried(ItemStack.EMPTY);
                  player.containerMenu.broadcastChanges();
               }
            }

            long r = isP1 ? this.red1 : this.red2;
            long g = isP1 ? this.green1 : this.green2;
            long b = isP1 ? this.blue1 : this.blue2;
            BigInteger avail = TradeManager.getAvailableCajeroValue(player);
            BigInteger wanted = BigInteger.valueOf(r)
               .multiply(BigInteger.valueOf(10000L))
               .add(BigInteger.valueOf(g).multiply(BigInteger.valueOf(100L)))
               .add(BigInteger.valueOf(b));
            if (wanted.compareTo(avail) > 0) {
               player.sendSystemMessage(Component.literal("§c[Trade] Saldo insuficiente en tu cajero para confirmar esta cantidad de fichas."));
               this.sync();
            } else {
               if (isP1) {
                  this.confirmed1 = true;
               } else {
                  this.confirmed2 = true;
               }

               player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.9F, 1.4F);
               this.sync();
               if (this.confirmed1 && this.confirmed2) {
                  this.complete();
               }
            }
         }
      }
   }

   public void unconfirm(ServerPlayer player) {
      if (!this.mutating && !this.finished.get() && !this.cancelled.get()) {
         boolean isP1 = this.isPlayer1(player);
         if (isP1) {
            this.confirmed1 = false;
         } else {
            this.confirmed2 = false;
         }

         this.sync();
      }
   }

   public void cancel(Component reason) {
      if (!this.finished.get() && !this.cancelled.getAndSet(true)) {
         this.mutating = true;

         try {
            this.returnItems(this.player1, this.offer1);
            this.returnItems(this.player2, this.offer2);
            if (reason != null) {
               this.player1.sendSystemMessage(reason);
               this.player2.sendSystemMessage(reason);
            }

            if (this.player1.containerMenu instanceof TradeMenu) {
               this.player1.closeContainer();
            }

            if (this.player2.containerMenu instanceof TradeMenu) {
               this.player2.closeContainer();
            }
         } finally {
            TradeManager.removeSession(this);
         }
      }
   }

   public void complete() {
      if (!this.cancelled.get() && !this.finished.getAndSet(true)) {
         this.mutating = true;
         boolean success = false;

         try {
            if (this.player1.distanceToSqr(this.player2) > 100.0 || this.player1.level() != this.player2.level()) {
               this.finished.set(false);
               this.cancel(Component.literal("§c[Trade] Intercambio cancelado (los jugadores se alejaron más de 10 bloques)."));
               return;
            }

            BigInteger val1 = BigInteger.valueOf(this.red1)
               .multiply(BigInteger.valueOf(10000L))
               .add(BigInteger.valueOf(this.green1).multiply(BigInteger.valueOf(100L)))
               .add(BigInteger.valueOf(this.blue1));
            BigInteger val2 = BigInteger.valueOf(this.red2)
               .multiply(BigInteger.valueOf(10000L))
               .add(BigInteger.valueOf(this.green2).multiply(BigInteger.valueOf(100L)))
               .add(BigInteger.valueOf(this.blue2));
            BigInteger avail1 = TradeManager.getAvailableCajeroValue(this.player1);
            BigInteger avail2 = TradeManager.getAvailableCajeroValue(this.player2);
            if (val1.compareTo(avail1) > 0 || val2.compareTo(avail2) > 0) {
               this.confirmed1 = false;
               this.confirmed2 = false;
               this.finished.set(false);
               this.mutating = false;
               this.sync();
               this.player1.sendSystemMessage(Component.literal("§c[Trade] Fondos insuficientes en el cajero; confirmación reseteada."));
               this.player2.sendSystemMessage(Component.literal("§c[Trade] Fondos insuficientes en el cajero; confirmación reseteada."));
               return;
            }

            PlayerState state1 = Hombrosafio.instance().getPlayerState(this.player1);
            PlayerState state2 = Hombrosafio.instance().getPlayerState(this.player2);
            if (state1 == null || state2 == null) {
               this.finished.set(false);
               this.cancel(Component.literal("§c[Trade] Error leyendo cajero; intercambio cancelado."));
               return;
            }

            SafeFunds funds1 = SafeFunds.ofRaw(state1.safeRed, state1.safeGreen, state1.safeBlue);
            SafeFunds funds2 = SafeFunds.ofRaw(state2.safeRed, state2.safeGreen, state2.safeBlue);
            BigInteger newBal1 = funds1.value().subtract(val1).add(val2);
            BigInteger newBal2 = funds2.value().subtract(val2).add(val1);
            BigInteger[] redRest1 = newBal1.divideAndRemainder(BigInteger.valueOf(10000L));
            BigInteger[] greenBlue1 = redRest1[1].divideAndRemainder(BigInteger.valueOf(100L));
            SafeFunds newFunds1 = SafeFunds.ofRaw(redRest1[0].longValueExact(), greenBlue1[0].longValueExact(), greenBlue1[1].longValueExact());
            BigInteger[] redRest2 = newBal2.divideAndRemainder(BigInteger.valueOf(10000L));
            BigInteger[] greenBlue2 = redRest2[1].divideAndRemainder(BigInteger.valueOf(100L));
            SafeFunds newFunds2 = SafeFunds.ofRaw(redRest2[0].longValueExact(), greenBlue2[0].longValueExact(), greenBlue2[1].longValueExact());
            state1.safeRed = newFunds1.red();
            state1.safeGreen = newFunds1.green();
            state1.safeBlue = newFunds1.blue();
            state2.safeRed = newFunds2.red();
            state2.safeGreen = newFunds2.green();
            state2.safeBlue = newFunds2.blue();
            Hombrosafio.instance().persist();
            SafeManager.sync(this.player1);
            SafeManager.sync(this.player2);

            for (int i = 0; i < this.offer1.getContainerSize(); i++) {
               ItemStack s1 = this.offer1.getItem(i);
               if (!s1.isEmpty()) {
                  ItemStack copy = s1.copy();
                  this.offer1.setItem(i, ItemStack.EMPTY);
                  if (!this.player2.getInventory().add(copy)) {
                     P.drop(this.player2, copy, false, Prediction.SERVER_ONLY);
                  }
               }
            }

            for (int i = 0; i < this.offer2.getContainerSize(); i++) {
               ItemStack s2 = this.offer2.getItem(i);
               if (!s2.isEmpty()) {
                  ItemStack copy = s2.copy();
                  this.offer2.setItem(i, ItemStack.EMPTY);
                  if (!this.player1.getInventory().add(copy)) {
                     P.drop(this.player1, copy, false, Prediction.SERVER_ONLY);
                  }
               }
            }

            this.offer1.clearContent();
            this.offer2.clearContent();
            this.player1.getInventory().setChanged();
            this.player2.getInventory().setChanged();
            this.player1.level().playSound(null, this.player1.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            this.player2.level().playSound(null, this.player2.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            success = true;
            this.player1.closeContainer();
            this.player2.closeContainer();
         } finally {
            if (success) {
               TradeManager.removeSession(this);
            }
         }
      }
   }

   private void returnItems(ServerPlayer player, TradeOfferContainer offer) {
      for (int i = 0; i < offer.getContainerSize(); i++) {
         ItemStack stack = offer.getItem(i);
         if (!stack.isEmpty()) {
            ItemStack copy = stack.copy();
            offer.setItem(i, ItemStack.EMPTY);
            if (!player.getInventory().add(copy)) {
               P.drop(player, copy, false, Prediction.SERVER_ONLY);
            }
         }
      }

      offer.clearContent();
      player.getInventory().setChanged();
   }

   public void sync() {
      if (!this.mutating && !this.finished.get() && !this.cancelled.get()) {
         PlayerState s1 = Hombrosafio.instance().getPlayerState(this.player1);
         PlayerState s2 = Hombrosafio.instance().getPlayerState(this.player2);
         SafeFunds avail1 = s1 != null ? SafeFunds.ofRaw(s1.safeRed, s1.safeGreen, s1.safeBlue) : SafeFunds.ofRaw(0L, 0L, 0L);
         SafeFunds avail2 = s2 != null ? SafeFunds.ofRaw(s2.safeRed, s2.safeGreen, s2.safeBlue) : SafeFunds.ofRaw(0L, 0L, 0L);
         if (this.player1.containerMenu instanceof TradeMenu menu1) {
            ServerPlayNetworking.send(
               this.player1,
               new TradeSyncPayload(
                  menu1.containerId,
                  this.red1,
                  this.green1,
                  this.blue1,
                  this.confirmed1,
                  this.red2,
                  this.green2,
                  this.blue2,
                  this.confirmed2,
                  this.player2.getScoreboardName(),
                  avail1.red(),
                  avail1.green(),
                  avail1.blue()
               )
            );
            menu1.broadcastChanges();
         }

         if (this.player2.containerMenu instanceof TradeMenu menu2) {
            ServerPlayNetworking.send(
               this.player2,
               new TradeSyncPayload(
                  menu2.containerId,
                  this.red2,
                  this.green2,
                  this.blue2,
                  this.confirmed2,
                  this.red1,
                  this.green1,
                  this.blue1,
                  this.confirmed1,
                  this.player1.getScoreboardName(),
                  avail2.red(),
                  avail2.green(),
                  avail2.blue()
               )
            );
            menu2.broadcastChanges();
         }
      }
   }
}
