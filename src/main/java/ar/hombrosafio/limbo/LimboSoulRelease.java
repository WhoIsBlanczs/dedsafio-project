package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;

public final class LimboSoulRelease {
   public static final int CRACK_TICKS = 60;
   private static final Map<UUID, LimboSoulRelease.Pending> pending = new HashMap();

   public static void register() {
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> pending.remove(h.player.getUUID()));
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            LimboSoulRelease.Pending waiting = (LimboSoulRelease.Pending)pending.get(p.getUUID());
            if (waiting != null) {
               if (waiting.ticks() <= 1) {
                  pending.remove(p.getUUID());
                  shatter(p, waiting);
               } else {
                  crackAt(p, waiting.ticks() - 1);
                  pending.put(p.getUUID(), new LimboSoulRelease.Pending(waiting.collectorId(), waiting.receipt(), waiting.ticks() - 1));
               }
            } else if (server.getTickCount() % 10 == 0) {
               tryStart(p);
            }
         }
      });
   }

   public static boolean cracking(ServerPlayer p) {
      return pending.containsKey(p.getUUID());
   }

   private static boolean ready(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      return state != null && state.soulSpent && Limbo.eligible(p) && LimboAccess.allowed(p);
   }

   public static boolean tryStart(ServerPlayer p) {
      if (!cracking(p) && ready(p)) {
         ItemStack stack = p.getOffhandItem();
         if (!stack.is(LimboContent.COLLECTOR)) {
            return false;
         }

         LimboContent.normalize(stack);
         if (LimboContent.charge(stack) < LimboContent.soulsNeeded()) {
            return false;
         }

         String receipt = LimboContent.receipt(stack);
         pending.put(p.getUUID(), new LimboSoulRelease.Pending(collectorId(stack), receipt, 60));
         ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
         crack(p, 0.3F, 2.0F);
         l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1.0, p.getZ(), 12, 0.3, 0.3, 0.3, 0.01);
         P.sendOverlayMessage(p, Component.literal("El Recolector de Almas se está quebrando...").withStyle(ChatFormatting.AQUA));
         return true;
      } else {
         return false;
      }
   }

   private static void crack(ServerPlayer p, float volume, float pitch) {
      p.level().playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, volume, pitch);
   }

   private static void crackAt(ServerPlayer p, int ticksLeft) {
      if (ticksLeft == 38) {
         crack(p, 0.45F, 1.85F);
         P.sendParticles(p.level()
            , 
               new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.15, 0.15, 0.15, 0.02
            );
      } else if (ticksLeft == 16) {
         crack(p, 0.65F, 1.65F);
         P.sendParticles(p.level()
            , 
               new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), p.getX(), p.getY() + 1.0, p.getZ(), 8, 0.2, 0.2, 0.2, 0.04
            );
      }
   }

   private static String collectorId(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data == null ? "" : P.getStringOr(data.copyTag(), "LimboCollectorId", "");
   }

   private static void shatter(ServerPlayer p, LimboSoulRelease.Pending waiting) {
      if (ready(p)) {
         Inventory inv = p.getInventory();
         int slot = -1;

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(LimboContent.COLLECTOR) && collectorId(s).equals(waiting.collectorId())) {
               LimboContent.normalize(s);
               if (LimboContent.charge(s) >= LimboContent.soulsNeeded() && LimboContent.receipt(s).equals(waiting.receipt())) {
                  slot = i;
               }
               break;
            }
         }

         if (slot >= 0) {
            inv.setItem(slot, ItemStack.EMPTY);
            inv.setChanged();
            p.containerMenu.broadcastChanges();
            ServerLevel l = ((net.minecraft.server.level.ServerLevel)p.level());
            PlayerState state = Hombrosafio.instance().getPlayerState(p);
            if (state.limboSoulToken == null || state.limboSoulToken.isEmpty()) {
               state.limboSoulToken = UUID.randomUUID().toString();
               Hombrosafio.instance().persist();
            }

            for (LimboGhost old : l.getEntitiesOfClass(LimboGhost.class, p.getBoundingBox().inflate(256.0), g -> g.soul() && g.ownedBy(p, state.limboSoulToken))) {
               old.discard();
            }

            l.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
            l.sendParticles(
               new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.25, 0.25, 0.25, 0.12
            );
            l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 2.0, p.getZ(), 30, 0.4, 0.6, 0.4, 0.04);
            LimboGhost soul = (LimboGhost)ar.hombrosafio.compat.P.create(LimboContent.SOUL, l, EntitySpawnReason.EVENT);
            if (soul != null) {
               soul.owner(p, state.limboSoulToken);
               soul.release(waiting.receipt(), p.position().add(0.0, 2.3, 0.0));
               soul.setPos(p.getX(), p.getY() + 2.3, p.getZ());
               l.addFreshEntity(soul);
               P.sendOverlayMessage(p, Component.literal("¡Tu alma escapó! Alcanzala y hacé clic derecho para recuperarla.").withStyle(ChatFormatting.AQUA));
            }
         }
      }
   }

   private LimboSoulRelease() {
   }

   private record Pending(String collectorId, String receipt, int ticks) {
   }
}
