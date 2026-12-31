package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 여러 칸을 이어 한 장의 창으로 보이게 하는 블록. 네 변에 틀이 있는지를 상태로 가진다. */
public class FramedBlock extends HorizontalDirectionalBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final BooleanProperty LEFT = BooleanProperty.create("left");
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	public static final BooleanProperty TOP = BooleanProperty.create("top");
	public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
	private static final VoxelShape PANE_X = Block.box(0, 0, 6, 16, 16, 10);
	private static final VoxelShape PANE_Z = Block.box(6, 0, 0, 10, 16, 16);
	private final boolean glass;

	public FramedBlock(Properties p, boolean glass) {
		super(p);
		this.glass = glass;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(LEFT, true).setValue(RIGHT, true).setValue(TOP, true).setValue(BOTTOM, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(FACING, LIT, LEFT, RIGHT, TOP, BOTTOM);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext c) {
		return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext context) {
		return !glass ? Shapes.block() : s.getValue(FACING).getAxis() == Direction.Axis.Z ? PANE_X : PANE_Z;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState s) {
		return glass;
	}
}
