package ar.hombrosafio;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Lo que la 26.3 daba hecho y en la 1.21.1 hay que poner a mano: la semilla y los pasos vacíos. */
public abstract class Generador extends ChunkGenerator {
    private volatile long semilla;
    protected Generador(BiomeSource b) { super(b); }
    public long seed() { return semilla; }
    public Generador conSemilla(long s) { semilla = s; return this; }
    public static long semilla(net.minecraft.server.level.ServerLevel l) { return l.getSeed(); }

    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> l, RandomState r, long seed) {
        semilla = seed;
        return super.createState(l, r, seed);
    }
    public static void pon(ChunkAccess c, BlockPos p, BlockState s) { c.setBlockState(p, s, false); }
    @Override public void applyCarvers(WorldGenRegion g, long s, RandomState r, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving k) {}
    @Override public void buildSurface(WorldGenRegion g, StructureManager m, RandomState r, ChunkAccess c) {}
}
