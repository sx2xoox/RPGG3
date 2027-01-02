package kr.rift.world;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import kr.rift.block.FramedBlock;
import kr.rift.block.PropBlock;
import kr.rift.block.RiftBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** 한 청크만 잘라서 쓰는 도화지. 건물 코드는 청크 경계를 신경 쓰지 않는다. */
public class Canvas {
	private static final Map<String, BlockState> CACHE = new ConcurrentHashMap<>();
	private final ChunkAccess chunk;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	public final int x0, z0;

	public Canvas(ChunkAccess chunk) {
		this.chunk = chunk;
		this.x0 = chunk.getPos().getMinBlockX();
		this.z0 = chunk.getPos().getMinBlockZ();
	}

	/** 실제 청크 없이 짓는 도화지. 지도를 그릴 때 물려받아 쓴다. */
	protected Canvas(int cx, int cz) {
		this.chunk = null;
		this.x0 = cx * 16;
		this.z0 = cz * 16;
	}

	public boolean touches(int ax, int az, int bx, int bz) {
		return Math.max(ax, bx) >= x0 && Math.min(ax, bx) < x0 + 16 && Math.max(az, bz) >= z0 && Math.min(az, bz) < z0 + 16;
	}

	public void set(int x, int y, int z, BlockState s) {
		if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) {
			return;
		}
		pos.set(x, y, z);
		if (!(s.getBlock() instanceof EntityBlock) && chunk.getBlockState(pos).getBlock() instanceof EntityBlock) {
			chunk.removeBlockEntity(pos);      // 먼저 놓았던 것의 모델 정보가 남지 않게
		}
		chunk.setBlockState(pos, s);
		if (s.getBlock() instanceof EntityBlock e) {
			chunk.setBlockEntity(e.newBlockEntity(pos.immutable(), s));
		}
	}

	/** 이 청크 밖이면 null. */
	public BlockState at(int x, int y, int z) {
		return x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16 ? null : chunk.getBlockState(pos.set(x, y, z));
	}

	public void set(int x, int y, int z, String name) {
		set(x, y, z, block(name));
	}

	public void prop(int x, int y, int z, String name, Direction facing) {
		set(x, y, z, block(name).setValue(PropBlock.FACING, facing));
	}

	public static synchronized BlockState block(String name) {
		return CACHE.computeIfAbsent(name, n -> RiftBlocks.get(n).defaultBlockState());
	}

	public static BlockState pane(String name, Direction facing, boolean lit, boolean left, boolean right, boolean top, boolean bottom) {
		return block(name).setValue(PropBlock.FACING, facing).setValue(FramedBlock.LIT, lit).setValue(FramedBlock.LEFT, left)
			.setValue(FramedBlock.RIGHT, right).setValue(FramedBlock.TOP, top).setValue(FramedBlock.BOTTOM, bottom);
	}

	/** 건물 정면을 기준으로 한 좌표계. u: 보는 사람의 오른쪽, v: 건물 안쪽, y: 높이. */
	public final class Frame {
		public final int ox, oz;
		public final Direction front, right, in;

		public Frame(int ox, int oz, Direction front) {
			this.ox = ox;
			this.oz = oz;
			this.front = front;
			this.right = front.getCounterClockWise();
			this.in = front.getOpposite();
		}

		/** 이 좌표계의 (u,v) 를 원점으로 하고 다른 방향을 정면으로 보는 좌표계. */
		public Frame turned(int u, int v, Direction newFront) {
			return new Frame(x(u, v), z(u, v), newFront);
		}

		public boolean touches(int u0, int v0, int u1, int v1) {
			return Canvas.this.touches(x(u0, v0), z(u0, v0), x(u1, v1), z(u1, v1));
		}

		public int x(int u, int v) {
			return ox + right.getStepX() * u + in.getStepX() * v;
		}

		public int z(int u, int v) {
			return oz + right.getStepZ() * u + in.getStepZ() * v;
		}

		public void set(int u, int y, int v, BlockState s) {
			Canvas.this.set(x(u, v), y, z(u, v), s);
		}

		public void set(int u, int y, int v, String name) {
			Canvas.this.set(x(u, v), y, z(u, v), name);
		}

		public void prop(int u, int y, int v, String name, Direction facing) {
			Canvas.this.prop(x(u, v), y, z(u, v), name, facing);
		}

		public void fill(int u0, int y0, int v0, int u1, int y1, int v1, String name) {
			BlockState s = block(name);
			for (int u = u0; u <= u1; u++) {
				for (int v = v0; v <= v1; v++) {
					for (int y = y0; y <= y1; y++) {
						set(u, y, v, s);
					}
				}
			}
		}
	}
}
