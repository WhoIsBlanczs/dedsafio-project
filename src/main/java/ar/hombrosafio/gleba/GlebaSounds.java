package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class GlebaSounds {
   public static final List<String> CREATURES = List.of("nautilus", "creeper", "yellow_brain", "red_brain", "worm", "flyer", "tick", "octopus", "devourer");
   private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap();

   public static void register() {
      for (String creature : CREATURES) {
         for (String action : List.of("idle", "hurt", "death", "attack", "step")) {
            register(creature, action);
         }
      }

      for (String brain : List.of("yellow_brain", "red_brain")) {
         register(brain, "attach");
      }

      for (String action : List.of("fuse", "explode")) {
         register("creeper", action);
      }

      for (String action : List.of("roar", "heartbeat", "grab", "spill", "impact")) {
         register("devourer", action);
      }
   }

   private static void register(String creature, String action) {
      String key = creature + "." + action;
      ResourceLocation id = Spaceflight.id("gleba." + key);
      EVENTS.put(key, (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
   }

   public static SoundEvent of(String creature, String action) {
      return (SoundEvent)Objects.requireNonNull((SoundEvent)EVENTS.get(creature + "." + action), creature + "." + action);
   }

   public static SoundEvent of(Entity mob, String action) {
      return of(kind(mob), action);
   }

   public static String kind(Entity mob) {
      EntityType<?> type = mob.getType();
      if (type == GlebaMobs.NAUTILUS) {
         return "nautilus";
      } else if (type == GlebaMobs.CREEPER) {
         return "creeper";
      } else if (type == GlebaMobs.HEADCRAB) {
         return "yellow_brain";
      } else if (type == GlebaMobs.RED_BRAIN) {
         return "red_brain";
      } else if (type == GlebaMobs.WORM) {
         return "worm";
      } else if (type == GlebaMobs.FLYING_PARASITE) {
         return "flyer";
      } else if (type == GlebaMobs.TICK) {
         return "tick";
      } else if (type == GlebaMobs.WATER_PARASITE) {
         return "octopus";
      } else if (mob instanceof GlebaDevourer) {
         return "devourer";
      } else {
         throw new IllegalArgumentException("No Gleba voice for " + type);
      }
   }

   public static Collection<SoundEvent> events() {
      return Collections.unmodifiableCollection(EVENTS.values());
   }

   private GlebaSounds() {
   }
}
