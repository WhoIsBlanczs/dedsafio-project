package ar.hombrosafio;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;

/** Un líquido con su fuente, su corriente, su bloque y su cubo. */
public final class Agua {
    public FlowingFluid quieta, corre;
    public Block bloque;
    public Item cubo;
    static Agua crea(String n) {
        Agua a = new Agua();
        a.quieta = Registry.register(BuiltInRegistries.FLUID, Contenido.id(n), new Quieta(a));
        a.corre = Registry.register(BuiltInRegistries.FLUID, Contenido.id("flowing_" + n), new Corre(a));
        a.bloque = Registry.register(BuiltInRegistries.BLOCK, Contenido.id(n), new LiquidBlock(a.quieta, BlockBehaviour.Properties.of().noCollission().strength(100F).noLootTable().replaceable().liquid()) {});
        Contenido.BLOQUES.put(n, a.bloque);
        return a;
    }
    private abstract static class Base extends WaterFluid {
        final Agua a;
        Base(Agua a) { this.a = a; }
        @Override public Fluid getSource() { return a.quieta; }
        @Override public Fluid getFlowing() { return a.corre; }
        @Override public Item getBucket() { return a.cubo; }
        @Override public boolean isSame(Fluid f) { return f == a.quieta || f == a.corre; }
        @Override public BlockState createLegacyBlock(FluidState s) { return a.bloque.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(s)); }
    }
    private static final class Quieta extends Base {
        Quieta(Agua a) { super(a); }
        @Override public int getAmount(FluidState s) { return 8; }
        @Override public boolean isSource(FluidState s) { return true; }
    }
    private static final class Corre extends Base {
        Corre(Agua a) { super(a); }
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> b) { super.createFluidStateDefinition(b); b.add(LEVEL); }
        @Override public int getAmount(FluidState s) { return s.getValue(LEVEL); }
        @Override public boolean isSource(FluidState s) { return false; }
    }
}
