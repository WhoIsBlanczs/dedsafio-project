package ar.hombrosafio.crystal;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class CrystalSounds {
   public static final SoundEvent GOLEM_AMBIENT = register("golem.ambient");
   public static final SoundEvent GOLEM_HURT = register("golem.hurt");
   public static final SoundEvent GOLEM_DEATH = register("golem.death");
   public static final SoundEvent GOLEM_STEP = register("golem.step");
   public static final SoundEvent GOLEM_ATTACK = register("golem.attack");
   public static final SoundEvent WISP_AMBIENT = register("wisp.ambient");
   public static final SoundEvent WISP_HURT = register("wisp.hurt");
   public static final SoundEvent WISP_DEATH = register("wisp.death");
   public static final SoundEvent WISP_CHARGE = register("wisp.charge");
   public static final SoundEvent GEODE_HURT = register("geode.hurt");
   public static final SoundEvent GEODE_DEATH = register("geode.death");
   public static final SoundEvent GEODE_STEP = register("geode.step");
   public static final SoundEvent GEODE_FUSE = register("geode.fuse");
   public static final SoundEvent NAUTILUS_AMBIENT = register("nautilus.ambient");
   public static final SoundEvent NAUTILUS_HURT = register("nautilus.hurt");
   public static final SoundEvent NAUTILUS_DEATH = register("nautilus.death");
   public static final SoundEvent NAUTILUS_ATTACK = register("nautilus.attack");
   public static final SoundEvent NAUTILUS_SWIM = register("nautilus.swim");

   private CrystalSounds() {
   }

   private static SoundEvent register(String name) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hombrosafio", "crystal." + name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   public static void register() {
   }
}
