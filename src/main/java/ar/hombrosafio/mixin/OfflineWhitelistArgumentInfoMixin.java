package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.OfflineWhitelistArgument;
import java.util.Map;
import java.util.Objects;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.Registry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArgumentTypeInfos.class)
public abstract class OfflineWhitelistArgumentInfoMixin {
   @Shadow
   @Final
   private static Map<Class<?>, ArgumentTypeInfo<?, ?>> BY_CLASS;

   @Inject(method = "bootstrap", at = @At("RETURN"))
   private static void hs$profileWireFormat(Registry<ArgumentTypeInfo<?, ?>> registry, CallbackInfoReturnable<ArgumentTypeInfo<?, ?>> cir) {
      BY_CLASS.put(OfflineWhitelistArgument.class, (ArgumentTypeInfo)Objects.requireNonNull((ArgumentTypeInfo)BY_CLASS.get(GameProfileArgument.class)));
   }
}
