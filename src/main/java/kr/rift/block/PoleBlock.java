package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 전선이 걸리는 완철. 정면 방향의 다음 완철까지 전선을 늘어뜨린다. */
public class PoleBlock extends PropBlock implements EntityBlock {
	public PoleBlock(Properties p, VoxelShape shape, boolean solid) {
		super(p, shape, solid);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PoleBlockEntity(pos, state);
	}
}
