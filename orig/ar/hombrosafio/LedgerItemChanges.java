package ar.hombrosafio;

import java.lang.reflect.Method;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class LedgerItemChanges {
   public static void changed(AbstractContainerMenu menu, ItemStack before, ItemStack after, BlockPos pos) {
      try {
         ServerPlayer player = (ServerPlayer)LedgerItemChanges.Bridge.PLAYER.invoke(menu, new Object[0]);
         if (player != null) {
            if (ItemStack.isSameItemSameComponents(before, after)) {
               int delta = after.getCount() - before.getCount();
               if (delta > 0) {
                  emit(true, after.copyWithCount(delta), pos, player);
               } else if (delta < 0) {
                  emit(false, before.copyWithCount(-delta), pos, player);
               }
            } else {
               if (!before.isEmpty()) {
                  emit(false, before.copy(), pos, player);
               }

               if (!after.isEmpty()) {
                  emit(true, after.copy(), pos, player);
               }
            }
         }
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException("No se pudo registrar el movimiento de cofre en Ledger", e);
      }
   }

   private static void emit(boolean insert, ItemStack stack, BlockPos pos, ServerPlayer player) throws ReflectiveOperationException {
      Class<?> type = insert ? LedgerItemChanges.Bridge.INSERT : LedgerItemChanges.Bridge.REMOVE;
      Event<?> event = (Event<?>)type.getField("EVENT").get(null);
      (insert ? LedgerItemChanges.Bridge.INSERT_CALL : LedgerItemChanges.Bridge.REMOVE_CALL)
         .invoke(event.invoker(), new Object[]{stack, pos, player.level(), "player", player});
   }

   private LedgerItemChanges() {
   }

   private static final class Bridge {
      static final Class<?> CONTEXT = type("com.github.quiltservertools.ledger.utility.HandlerWithContext");
      static final Method PLAYER = method(CONTEXT, "getPlayer");
      static final Class<?> INSERT = type("com.github.quiltservertools.ledger.callbacks.ItemInsertCallback");
      static final Class<?> REMOVE = type("com.github.quiltservertools.ledger.callbacks.ItemRemoveCallback");
      static final Method INSERT_CALL = callback(INSERT, "insert");
      static final Method REMOVE_CALL = callback(REMOVE, "remove");

      static Class<?> type(String name) {
         try {
            return Class.forName(name);
         } catch (Exception e) {
            throw new IllegalStateException(e);
         }
      }

      static Method method(Class<?> c, String name) {
         try {
            return c.getMethod(name, new Class[0]);
         } catch (Exception e) {
            throw new IllegalStateException(e);
         }
      }

      static Method callback(Class<?> c, String name) {
         try {
            return c.getMethod(name, new Class[]{ItemStack.class, BlockPos.class, ServerLevel.class, String.class, LivingEntity.class});
         } catch (Exception e) {
            throw new IllegalStateException(e);
         }
      }
   }
}
