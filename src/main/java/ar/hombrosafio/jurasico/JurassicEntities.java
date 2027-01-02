package ar.hombrosafio.jurasico; import java.util.Map; import net.minecraft.world.entity.EntityType;
/** Los dinosaurios aún no están pasados a la 1.21.1: sus generadores usan mobs normales mientras tanto. */
public final class JurassicEntities { public static final Map<String, EntityType<?>> DINOSAURS = Map.of("veloxar", EntityType.ZOMBIE, "toxilofo", EntityType.CAVE_SPIDER); }
