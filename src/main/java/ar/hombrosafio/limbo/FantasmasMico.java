package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.mixin.LimboTotemAccess;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import org.slf4j.LoggerFactory;

public final class FantasmasMico {
   private static final double GOLPE = 2.0;
   private static MethodHandle quitar;
   private static boolean buscado;

   private FantasmasMico() {
   }

   public static boolean puede(Level var0, LimboGhost var1) {
      if (Limbo.is(var0)) {
         String var2 = var1.color();
         if (!var2.equals("yellow")) {
            if (var2.equals("black")) {
               AttributeInstance var3 = var1.getAttribute(Attributes.ATTACK_DAMAGE);
               if (var3 != null && var3.getBaseValue() != 2.0) {
                  var3.setBaseValue(2.0);
               }
            }

            return true;
         }
      }

      return false;
   }

   public static void quitar(ServerPlayer var0) {
      if (!buscado) {
         buscado = true;

         try {
            quitar = MethodHandles.publicLookup()
               .findStatic(Class.forName("net.ruleta.fan.fantasmas.Fantasmas"), "quitarCorazon", MethodType.methodType(void.class, ServerPlayer.class));
         } catch (Throwable var3) {
            quitar = null;
         }
      }

      if (quitar == null) {
         LimboHearts.blackDrain(var0);
      } else {
         try {
            quitar.invoke(var0);
         } catch (Throwable var2) {
            LoggerFactory.getLogger("hombrosafio").warn("Fantasma negro: no se pudo quitar el corazon", var2);
         }
      }
   }

   public static boolean saltarTotem(LivingEntity var0, LivingEntity var1) {
      if (!(var0 instanceof ServerPlayer var2 && var2.isAlive() && !var2.isCreative() && !var2.isSpectator())) {
         return false;
      } else {
         if (!((LimboTotemAccess)var2).hs$limboTryTotem(var1.damageSources().mobAttack(var1))) {
            return false;
         }

         var2.level().broadcastDamageEvent(var2, var2.damageSources().magic());
         return true;
      }
   }

   public static void muerte(LivingEntity var0, DamageSource var1) {
      if (var0 instanceof LimboGhost var2 && !var2.soul() && !var2.eye() && var2.level() instanceof ServerLevel var3 && Limbo.is(var3)) {
         int var8 = var3.getRandom().nextInt(100);
         String var5 = var8 < 18 ? "black" : (var8 < 25 ? "yellow" : null);
         if (var5 != null && LimboContent.ITEMS.get("limbo_essence_" + var5) instanceof Item var6) {
            P.spawnAtLocation(var2, var3, new ItemStack(var6));
         }
      }
   }

   public static Properties descripcion(Properties var0) {
      return var0.component(
         DataComponents.LORE, new ItemLore(List.of(Component.literal("Daño: 13").withStyle(var0x -> var0x.withColor(ChatFormatting.RED).withItalic(false))))
      );
   }
}
