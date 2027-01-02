package ar.hombrosafio.limbo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class LimboSounds {
   private static final Map<String, SoundEvent> EVENTS = new HashMap();

   public static void register() {
      for (String n : List.of("idle", "hurt", "death", "attack")) {
         ResourceLocation id = Limbo.id("limbo.ghost." + n);
         EVENTS.put(n, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
      }
   }

   public static SoundEvent of(String name) {
      return (SoundEvent)EVENTS.get(name);
   }
}
