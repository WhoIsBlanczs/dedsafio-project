package ar.hombrosafio.jurasico;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class JurassicDinosaurSounds {
   private static final Set<String> SPECIES = Set.of("rexodon", "veloxar", "toxilofo", "espinotor", "titanodon", "ancient_mosquito");
   private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap();

   private JurassicDinosaurSounds() {
   }

   public static void register() {
      for (String species : List.of("rexodon", "veloxar", "toxilofo", "espinotor", "titanodon", "ancient_mosquito")) {
         for (String action : List.of("idle", "hurt", "death", "attack", "step")) {
            register(species, action);
         }
      }

      register("toxilofo", "spit");
      register("espinotor", "shoot");
      register("titanodon", "eat");
      register("titanodon", "poop");
      register("ancient_mosquito", "sting");
   }

   private static void register(String species, String action) {
      String key = species + "." + action;
      ResourceLocation id = JurassicContent.id("dinosaur." + key);
      EVENTS.put(key, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
   }

   public static boolean supports(String species) {
      return SPECIES.contains(species);
   }

   public static SoundEvent event(String species, String action) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(species + "." + action), species + "." + action);
   }
}
