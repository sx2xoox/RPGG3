package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PoleBlockEntity extends BlockEntity {
	private static final int REACH = 40;
	private long nextScan;
	private BlockPos target;

	public PoleBlockEntity(BlockPos pos, BlockState state) {
		super(RiftBlocks.POLE, pos, state);
	}

	/** 정면 방향에서 가장 가까운 완철. 2초마다 다시 찾는다. */
	public BlockPos target() {
		Level level = getLevel();
		if (level != null && level.getGameTime() >= nextScan) {
			nextScan = level.getGameTime() + 40;
			target = null;
			Direction d = getBlockState().getValue(PropBlock.FACING);
			for (int i = 6; i <= REACH; i++) {
				BlockPos p = getBlockPos().relative(d, i);
				if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof PoleBlock) {
					target = p;
					break;
				}
			}
		}
		return target;
	}
}
