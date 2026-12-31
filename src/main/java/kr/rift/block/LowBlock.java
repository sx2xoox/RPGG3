package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 보도보다 한 단 낮은 도로면. */
public class LowBlock extends Block {
	private final VoxelShape shape;

	public LowBlock(Properties p, int height) {
		super(p);
		this.shape = Block.box(0, 0, 0, 16, height, 16);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}
}
