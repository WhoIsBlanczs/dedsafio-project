package ar.hombrosafio.space;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class ShipSounds {
   public static SoundEvent ENGINE;
   public static SoundEvent IGNITION;
   public static SoundEvent COUNTDOWN;
   public static SoundEvent LIFTOFF;
   public static SoundEvent JUMP;
   public static SoundEvent LANDING;
   public static SoundEvent CANOPY_OPEN;
   public static SoundEvent CANOPY_CLOSE;

   public static void register() {
      ENGINE = event("motor");
      IGNITION = event("encendido");
      COUNTDOWN = event("cuenta");
      LIFTOFF = event("despegue");
      JUMP = event("salto");
      LANDING = event("aterrizaje");
      CANOPY_OPEN = event("cabina_abre");
      CANOPY_CLOSE = event("cabina_cierra");
   }

   private static SoundEvent event(String name) {
      ResourceLocation id = Spaceflight.id("ship." + name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   private ShipSounds() {
   }
}
