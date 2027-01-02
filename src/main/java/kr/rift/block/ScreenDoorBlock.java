package kr.rift.block;

import kr.rift.world.Metro;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 승강장 문. 열차가 서 있는 동안만 지나갈 수 있다. 움직이는 문짝은 클라이언트가 그린다. */
public final class ScreenDoorBlock extends PropBlock {
	public ScreenDoorBlock(Properties p, VoxelShape shape) {
		super(p, shape, true);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState s, BlockGetter in, BlockPos pos, CollisionContext context) {
		Level level = in instanceof Level l ? l : in instanceof LevelChunk c ? c.getLevel() : null;
		return level != null && Metro.open(pos.getX() + 0.5, pos.getZ() + 0.5, pos.getY(), level.getGameTime()) > 0.6 ? Shapes.empty() : super.getCollisionShape(s, in, pos, context);
	}
}
