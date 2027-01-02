package ar.hombrosafio.jurasico;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class QueenSounds {
   public static final List<String> ACTIONS = List.of(
      new String[]{"idle", "hurt", "death", "emerge", "roots", "spit", "slam", "summon", "enraged", "root_impact", "poison_impact"}
   );
   private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap();

   private QueenSounds() {
   }

   public static void register() {
      for (String action : ACTIONS) {
         ResourceLocation id = JurassicContent.id("queen." + action);
         EVENTS.put(action, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
      }
   }

   public static SoundEvent event(String action) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(action), action);
   }
}
