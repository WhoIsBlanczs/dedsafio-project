package ar.hombrosafio.compat;
import net.minecraft.core.BlockPos; import net.minecraft.resources.ResourceKey; import net.minecraft.world.level.Level;
public record RespawnData(ResourceKey<Level> dimension, BlockPos pos, float yaw, float pitch) { public static RespawnData of(ResourceKey<Level> d, BlockPos p, float a, float b) { return new RespawnData(d, p, a, b); } }
