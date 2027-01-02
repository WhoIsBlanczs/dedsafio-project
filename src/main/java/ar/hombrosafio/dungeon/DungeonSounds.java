package ar.hombrosafio.dungeon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class DungeonSounds {
   private static final Map<String, SoundEvent> EVENTS = new HashMap();

   private DungeonSounds() {
   }

   public static void register() {
      for (String creature : List.of("guard", "archer", "cantor", "roach")) {
         for (String action : List.of("idle", "hurt", "death", "attack", "step")) {
            String key = creature + "." + action;
            ResourceLocation id = DungeonCreatures.id("crypt." + key);
            EVENTS.put(key, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
         }
      }

      for (String action : List.of("chant", "spit", "impact")) {
         ResourceLocation id = DungeonCreatures.id("crypt." + action);
         EVENTS.put(action, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
      }
   }

   public static SoundEvent event(String key) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(key), key);
   }
}
