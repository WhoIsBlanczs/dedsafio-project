package ar.hombrosafio.juggernaut;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class PiglinJuggernautSounds {
   public static final List<String> ACTIONS = List.of("idle", "step", "hurt", "death", "roar", "charge", "cleave", "slam");
   private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap();
   public static SoundEvent IDLE;
   public static SoundEvent STEP;
   public static SoundEvent HURT;
   public static SoundEvent DEATH;
   public static SoundEvent ROAR;
   public static SoundEvent CHARGE;
   public static SoundEvent CLEAVE;
   public static SoundEvent SLAM;

   private PiglinJuggernautSounds() {
   }

   public static void register() {
      if (EVENTS.isEmpty()) {
         for (String action : ACTIONS) {
            ResourceLocation id = PiglinJuggernauts.id("juggernaut." + action);
            EVENTS.put(action, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
         }

         IDLE = event("idle");
         STEP = event("step");
         HURT = event("hurt");
         DEATH = event("death");
         ROAR = event("roar");
         CHARGE = event("charge");
         CLEAVE = event("cleave");
         SLAM = event("slam");
      }
   }

   public static SoundEvent event(String action) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(action), "Unregistered Piglin Juggernaut sound: " + action);
   }
}
