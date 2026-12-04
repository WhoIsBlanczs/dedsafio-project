package dev.qumara.registry;

import dev.qumara.QumaraMod;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModSounds {
   public static final SoundEvent TENSION_THEME = reg("tension_theme");
   public static final SoundEvent IDLE = reg("idle");
   public static final SoundEvent SPAWN_RUMBLE = reg("spawn_rumble");
   public static final SoundEvent EARTH_CRACK = reg("earth_crack");
   public static final SoundEvent ROOTS_GROW = reg("roots_grow");
   public static final SoundEvent ARM_MOVE = reg("arm_move");
   public static final SoundEvent TONGUE_LASH = reg("tongue_lash");
   public static final SoundEvent IMPACT = reg("impact");
   public static final SoundEvent WARNING = reg("warning");
   public static final SoundEvent FURY = reg("fury");
   public static final SoundEvent HURT = reg("hurt");
   public static final SoundEvent DEATH = reg("death");
   public static final SoundEvent GARDEN_BLOOM = reg("garden_bloom");
   public static final SoundEvent VINE_WHIP = reg("vine_whip");
   public static final SoundEvent BREATH = reg("breath");
   public static final SoundEvent TONGUE_FLICK = reg("tongue_flick");
   public static final SoundEvent TONGUE_EXTEND = reg("tongue_extend");
   public static final SoundEvent TONGUE_RETRACT = reg("tongue_retract");
   public static final SoundEvent DRAG_SCRAPE = reg("drag_scrape");
   public static final SoundEvent ARM_WHOOSH = reg("arm_whoosh");
   public static final SoundEvent SLAM_HEAVY = reg("slam_heavy");
   public static final SoundEvent ROOT_BURST = reg("root_burst");
   public static final SoundEvent PLANT_GROW = reg("plant_grow");
   public static final SoundEvent GRAB_CATCH = reg("grab_catch");
   public static final SoundEvent SQUEEZE = reg("squeeze");
   public static final SoundEvent PHASE_SHIFT = reg("phase_shift");
   public static final SoundEvent DEATH_ROAR = reg("death_roar");
   public static final SoundEvent VENOM_SPIT = reg("venom_spit");
   public static final SoundEvent STEP_HEAVY = reg("step_heavy");
   public static final SoundEvent OFIDIA_AMBIENT = reg("ofidia_ambient");
   public static final SoundEvent OFIDIA_RUMBLE = reg("ofidia_rumble");
   public static final SoundEvent OFIDIA_ROAR = reg("ofidia_roar");
   public static final SoundEvent OFIDIA_FLAP = reg("ofidia_flap");
   public static final SoundEvent OFIDIA_GRAB = reg("ofidia_grab");
   public static final SoundEvent OFIDIA_PROJECTILE = reg("ofidia_projectile");
   public static final SoundEvent OFIDIA_IMPACT = reg("ofidia_impact");
   public static final SoundEvent OFIDIA_PHASE = reg("ofidia_phase");
   public static final SoundEvent OFIDIA_DEATH = reg("ofidia_death");
   public static final SoundEvent CINEMATIC_RUMBLE = reg("cinematic_rumble");
   public static final SoundEvent CINEMATIC_CRACK = reg("cinematic_crack");
   public static final SoundEvent CINEMATIC_ROOTS = reg("cinematic_roots");
   public static final SoundEvent CINEMATIC_ARM = reg("cinematic_arm");
   public static final SoundEvent CINEMATIC_GRAB = reg("cinematic_grab");
   public static final SoundEvent CINEMATIC_BREATH = reg("cinematic_breath");
   public static final SoundEvent CINEMATIC_SQUEEZE = reg("cinematic_squeeze");
   public static final SoundEvent CINEMATIC_WHOOSH = reg("cinematic_whoosh");
   public static final SoundEvent CINEMATIC_IMPACT = reg("cinematic_impact");
   public static final SoundEvent CINEMATIC_DRAG = reg("cinematic_drag");
   public static final SoundEvent CINEMATIC_ROAR = reg("cinematic_roar");
   public static final SoundEvent CINEMATIC_PHASE = reg("cinematic_phase");
   public static final SoundEvent CINEMATIC_WARNING = reg("cinematic_warning");
   public static final SoundEvent CINEMATIC_TONGUE = reg("cinematic_tongue");

   private static SoundEvent reg(String name) {
      Identifier id = QumaraMod.id(name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   public static void init() {
   }

   private ModSounds() {
   }
}
