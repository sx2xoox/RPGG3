package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 서 있으면 실어 나르는 계단. FACING 은 올라가는 쪽. */
public final class EscalatorBlock extends PropBlock {
	private static final double PUSH = 0.055;
	private final int way;

	public EscalatorBlock(Properties p, VoxelShape shape, int way) {
		super(p, shape, true);
		this.way = way;
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity e) {
		Vec3 d = state.getValue(FACING).getUnitVec3().scale(PUSH * way);
		e.setDeltaMovement(e.getDeltaMovement().add(d));
		super.stepOn(level, pos, state, e);
	}
}
