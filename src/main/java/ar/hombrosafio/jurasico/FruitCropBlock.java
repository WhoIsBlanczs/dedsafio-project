package ar.hombrosafio.jurasico;

import ar.hombrosafio.Contenido;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class FruitCropBlock extends Block {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
    public static final DirectionProperty FACING = DirectionProperty.create("facing", Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP);
    public final String log, fruit;
    public FruitCropBlock(Properties p, String log, String fruit) {
        super(p); this.log = log; this.fruit = fruit;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE, FACING); }
    @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        BlockState a = l.getBlockState(p.relative(s.getValue(FACING)));
        return a.is(Contenido.bloque(log)) || s.getValue(FACING) == Direction.UP && a.is(Contenido.bloque(log.replace("_log", "_leaves")));
    }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return canSurvive(s, l, p) ? s : Blocks.AIR.defaultBlockState(); }
    @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (s.getValue(AGE) < 3 && r.nextInt(4) == 0) l.setBlock(p, s.setValue(AGE, s.getValue(AGE) + 1), 3); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
        if (s.getValue(AGE) != 3) return InteractionResult.PASS;
        if (!l.isClientSide) { popResource(l, p, new ItemStack(Contenido.OBJETOS.get(fruit), 2)); l.setBlock(p, s.setValue(AGE, 1), 3); }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
