package kr.rift.world;

import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 시작 도심의 도로망과 필지 배치.
 * 도로는 x=72n, z=64n 을 중심으로 폭 10, 양쪽 보도 폭 4. 그 안쪽이 필지다.
 */
public final class CityPlan {
	public static final int GROUND = 64;
	public static final int PX = 72, PZ = 64, HALF = 5, WALK = 4, EDGE = HALF + WALK;
	/** 현재 설계가 끝난 범위(중심에서 블록 수). 바깥은 다음 구역 작업 때 채운다. */
	static final int BUILT = 252;

	private CityPlan() {
	}

	static int hash(int a, int b, int c) {
		int h = a * 0x1f1f1f1f ^ b * 0x27d4eb2d ^ c * 0x165667b1;
		h = (h ^ h >>> 15) * 0x2c1b3c6d;
		h = (h ^ h >>> 12) * 0x297a2d39;
		return (h ^ h >>> 15) & 0x7fffffff;
	}

	/** 가장 가까운 도로 중심에서의 거리. 도로는 -5..4 이므로 대칭 거리로 바꾼다. */
	static int off(int v, int period) {
		int m = Math.floorMod(v, period);
		return m >= period / 2 ? m - period : m;
	}

	static int dist(int off) {
		return off >= 0 ? off : -off - 1;
	}

	public static void build(Canvas c) {
		for (int x = c.x0; x < c.x0 + 16; x++) {
			for (int z = c.z0; z < c.z0 + 16; z++) {
				ground(c, x, z);
			}
		}
		if (Math.abs(c.x0) > BUILT || Math.abs(c.z0) > BUILT) {
			return;
		}
		for (int i = Math.floorDiv(c.x0 - 12, PX); i <= Math.floorDiv(c.x0 + 28, PX); i++) {
			for (int j = Math.floorDiv(c.z0 - 12, PZ); j <= Math.floorDiv(c.z0 + 28, PZ); j++) {
				Streets.crossing(c, i, j);
				lots(c, i, j);
			}
		}
		Erosion.build(c);
	}

	private static void ground(Canvas c, int x, int z) {
		BlockState deep = Blocks.STONE.defaultBlockState();
		c.set(x, -64, z, Blocks.BEDROCK.defaultBlockState());
		for (int y = 40; y < GROUND; y++) {
			c.set(x, y, z, deep);
		}
		if (Math.abs(x) > BUILT || Math.abs(z) > BUILT) {
			c.set(x, GROUND, z, Blocks.GRASS_BLOCK.defaultBlockState());
			return;
		}
		int ox = off(x, PX), oz = off(z, PZ), dx = dist(ox), dz = dist(oz);
		boolean roadX = dz < HALF, roadZ = dx < HALF;      // roadX: 동서 도로, roadZ: 남북 도로
		if (roadX || roadZ) {
			c.set(x, GROUND, z, hash(Math.floorDiv(x, 7), Math.floorDiv(z, 5), 3) % 11 == 0 ? "asphalt_patch" : "asphalt");
			Streets.marking(c, x, z, ox, oz);
			return;
		}
		if (dx < EDGE || dz < EDGE) {
			boolean corner = dx < EDGE && dz < EDGE;
			if (corner && dx == HALF && dz == HALF) {       // 모서리를 한 칸 깎아 회전 반경을 만든다
				c.set(x, GROUND, z, "asphalt");
				return;
			}
			int d = Math.min(dx, dz);
			String b = d == HALF || corner && dx + dz == 2 * HALF + 1 ? "curb" : "paving";
			if (!b.equals("curb")) {
				boolean guideX = dz == HALF + 2 && !corner, guideZ = dx == HALF + 2 && !corner;
				if (corner && (dx == HALF + 2 || dz == HALF + 2)) {
					b = "tactile_dot";
				} else if (guideX || guideZ) {
					b = "tactile_line";
				}
			}
			c.set(x, GROUND, z, b);
			return;
		}
		int in = Math.floorMod(z, PZ);
		if (in >= 31 && in <= 33) {
			c.set(x, GROUND, z, "asphalt");                 // 뒷골목
		} else {
			c.set(x, GROUND, z, "concrete_dark");
		}
	}

	/** 한 블록(가로 54 × 세로 46)을 필지로 나눈다. 앞줄은 북쪽 도로, 뒷줄은 남쪽 도로를 본다. */
	private static void lots(Canvas c, int i, int j) {
		int x0 = i * PX + EDGE, x1 = (i + 1) * PX - EDGE - 1;
		int z0 = j * PZ + EDGE, z1 = (j + 1) * PZ - EDGE - 1;
		row(c, i, j, 0, x0, x1, z0, Direction.NORTH, 31 - EDGE);
		row(c, i, j, 1, x0, x1, z1, Direction.SOUTH, PZ - EDGE - 34);
		Streets.alley(c, x0, x1, j * PZ + 31, hash(i, j, 77));
	}

	private static void row(Canvas c, int i, int j, int side, int x0, int x1, int z, Direction front, int depth) {
		int x = x0, n = 0;
		while (x <= x1) {
			int left = x1 - x + 1;
			int w = 10 + hash(i, j * 2 + side, n) % 5;
			if (left - w < 10) {
				w = left;
			}
			if (n == 0 && Erosion.isLot(i, j, side)) {
				w = Erosion.LOT_W;
				if (c.touches(x - 2, z - Erosion.LOT_D - 2, x + w + 2, z + 2)) {
					Buildings.ruin(c.new Frame(x, z, front), w, Erosion.LOT_D, Erosion.FLOORS);
				}
				x += w;
				n++;
				continue;
			}
			// 사거리 편의점: 원점 북서쪽 모서리
			if (i == -1 && j == -1 && side == 1 && x + w > x1) {
				Buildings.cornerStore(c, x1, z);
				w = left;
				int rest = left - 14;
				if (rest > 0) {
					lot(c, x, z, front, rest, depth, i, j, side, n, x == x0, false);
				}
			} else if (w > 15) {
				lot(c, x, z, front, w / 2, depth, i, j, side, n, x == x0, false);
				lot(c, x + w / 2, z, front, w - w / 2, depth, i, j, side, n + 20, false, true);
			} else {
				lot(c, x, z, front, w, depth, i, j, side, n, x == x0, x + w > x1);
			}
			x += w;
			n++;
		}
	}

	private static void lot(Canvas c, int x, int z, Direction front, int w, int depth, int i, int j, int side, int n, boolean west, boolean east) {
		if (!c.touches(x - 2, z - depth - 2, x + w + 2, z + depth + 2)) {
			return;
		}
		// u=0 이 정면에서 본 왼쪽 끝이 되도록 원점을 잡는다
		boolean south = front == Direction.SOUTH;
		Frame f = c.new Frame(south ? x : x + w - 1, z, front);
		boolean openLeft = south ? west : east, openRight = south ? east : west;
		int h = hash(i * 31 + n, j * 17 + side, 5);
		Buildings.build(f, w, depth - 1 - h % 3, h, openLeft, openRight);
	}
}
