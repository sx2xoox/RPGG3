package kr.rift.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 블록 모델로는 못 그리는 큰 메시(결정, 떠 있는 잔해)의 자리. 그림은 클라이언트의 MeshRenderer 가 맡는다. */
public class MeshBlock extends PropBlock implements EntityBlock {
	public final String mesh;

	public MeshBlock(Properties p, VoxelShape shape, boolean solid, String mesh) {
		super(p, shape, solid);
		this.mesh = mesh;
	}

	@Override
	protected RenderShape getRenderShape(BlockState s) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new Entity(pos, state);
	}

	public static final class Entity extends BlockEntity {
		public Entity(BlockPos pos, BlockState state) {
			super(RiftBlocks.MESH, pos, state);
		}
	}
}
