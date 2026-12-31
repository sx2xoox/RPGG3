package kr.rift.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 방향이 있는 모델 소품. 모델 정면이 FACING 을 향한다. */
public class PropBlock extends HorizontalDirectionalBlock {
	private static final VoxelShape PICK = Block.box(0, 0, 0, 16, 1, 16);
	private final Map<Direction, VoxelShape> shapes;
	private final boolean solid;

	public PropBlock(Properties p, VoxelShape north, boolean solid) {
		super(p);
		this.shapes = north.isEmpty() ? Map.of() : Shapes.rotateHorizontal(north);
		this.solid = solid;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.getOrDefault(s.getValue(FACING), PICK);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext context) {
		return solid ? shapes.getOrDefault(s.getValue(FACING), Shapes.empty()) : Shapes.empty();
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState s) {
		return Shapes.empty();
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState s) {
		return true;
	}

	@Override
	protected float getShadeBrightness(BlockState s, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}
}
