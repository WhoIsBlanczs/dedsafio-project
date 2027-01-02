package ar.hombrosafio.compat;
import net.minecraft.world.entity.MobSpawnType;
public enum EntitySpawnReason { NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, BREEDING, MOB_SUMMONED, JOCKEY, EVENT, CONVERSION, REINFORCEMENT, TRIGGERED, BUCKET, SPAWN_ITEM_USE, COMMAND, DISPENSER, PATROL, TRIAL_SPAWNER, LOAD, DIMENSION_TRAVEL;
    public MobSpawnType viejo() { return switch (this) { case SPAWN_ITEM_USE -> MobSpawnType.SPAWN_EGG; case LOAD, DIMENSION_TRAVEL -> MobSpawnType.EVENT; default -> MobSpawnType.valueOf(name()); }; }
    public static EntitySpawnReason de(MobSpawnType t) { return t == MobSpawnType.SPAWN_EGG ? SPAWN_ITEM_USE : valueOf(t.name()); } }
