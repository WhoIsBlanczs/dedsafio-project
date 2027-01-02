package ar.hombrosafio;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class MerchantSounds {
   public static final SoundEvent IDLE = sound("idle");
   public static final SoundEvent TRADE = sound("trade");
   public static final SoundEvent READY = sound("ready");
   public static final SoundEvent ERROR = sound("error");
   public static final SoundEvent HURT = sound("hurt");
   public static final SoundEvent SHUTDOWN = sound("shutdown");
   public static final SoundEvent ACTIVATE = sound("activate");
   public static final SoundEvent PICKUP = sound("pickup");

   private MerchantSounds() {
   }

   public static void register() {
   }

   private static SoundEvent sound(String name) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hombrosafio", "merchant." + name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }
}
