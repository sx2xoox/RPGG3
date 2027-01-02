package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import kr.rift.block.RiftBlocks;
import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 침식 거리. 멀쩡한 거리를 먼저 다 지은 뒤 그 위를 가른다. 그래서 단면에 층 바닥과 빈 방이 그대로 드러난다. */
public final class Erosion {
	/** 갈라진 건물: 북서쪽 모서리 필지. 남쪽(차도)을 본다. */
	static final int LOT_X = 81, LOT_Z = 54, LOT_W = 18, LOT_D = 20, FLOORS = 5;
	private static final int Y = GROUND + 1, ROOF = Y + 4 + (FLOORS - 1) * 3;
	private static final int X0 = 52, X1 = 142, Z0 = 28, Z1 = 84;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private Erosion() {
	}

	static boolean isLot(int i, int j, int side) {
		return i == 1 && j == 0 && side == 1;
	}

	static void build(Canvas c) {
		if (!c.touches(X0, Z0, X1, Z1)) {
			return;
		}
		clearFront(c);
		wall(c);
		ground(c);
		dress(c);
	}

	/** 균열 앞의 가로수와 가로등은 쓰러지고 없다. */
	private static void clearFront(Canvas c) {
		var gone = java.util.List.of("trunk", "trunk_base", "leaves", "lamp_base", "lamp_pole", "lamp_head", "guard_fence");
		for (int x = 84; x <= 106; x++) {
			for (int z = LOT_Z + 1; z <= LOT_Z + 9; z++) {
				for (int y = Y; y < Y + 12; y++) {
					BlockState s = c.at(x, y, z);
					if (s != null && !s.isAir() && gone.stream().anyMatch(n -> s.is(RiftBlocks.get(n)))) {
						c.set(x, y, z, AIR);
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- 건물

	private static void wall(Canvas c) {
		Frame f = c.new Frame(LOT_X, LOT_Z, Direction.SOUTH);
		if (!c.touches(LOT_X - 1, LOT_Z - LOT_D, LOT_X + LOT_W, LOT_Z + 2)) {
			return;
		}
		for (int y = Y; y <= ROOF + 5; y++) {
			double[] r = RiftShape.wall(y);
			int depth = y >= ROOF - 1 ? 11 : 7;
			for (int v = -1; v <= depth + 1; v++) {
				double half = r[1] * (1 - Math.max(0, v) / (depth + 6.0));
				for (int u = 1; u < LOT_W - 1; u++) {
					double off = u - r[0], out = Math.abs(off) - half;
					if (v < 0) {
						if (out < 1.2) {
							f.set(u, y, v, AIR);     // 틈 앞에 걸린 실외기나 간판 조각을 치운다
						}
					} else if (out < 0) {
						f.set(u, y, v, v > depth && y < ROOF ? Canvas.block("rift_void") : AIR);
					} else if (out < 1 && v <= depth && y <= ROOF + 1) {
						edge(c, f, u, y, v, off < 0);
					}
				}
			}
		}
	}

	private static void edge(Canvas c, Frame f, int u, int y, int v, boolean left) {
		BlockState old = c.at(f.x(u, v), y, f.z(u, v));
		if (old == null || y > ROOF && old.isAir()) {
			return;
		}
		int h = hash(u, y, v + 3);
		if (v == 0) {
			f.prop(u, y, v, "rim_plaster_" + (left ? "l" : "r") + h % 3, f.front);
		} else if (y > ROOF) {
			f.set(u, y, v, AIR);
		} else {
			// 달아오른 곳은 틈 입구 가까이에 띠로만 둔다
			f.set(u, y, v, v <= 2 && hash(y / 3, left ? 1 : 2, 8) % 3 == 0 ? "rift_ember" : "rift_rock");
		}
	}

	// ---------------------------------------------------------------- 땅

	private static void ground(Canvas c) {
		for (int x = c.x0; x < c.x0 + 16; x++) {
			for (int z = c.z0; z < c.z0 + 16; z++) {
				if (x < X0 || x > X1 || z < LOT_Z - 6 || z > Z1) {
					continue;
				}
				RiftShape.Ground g = RiftShape.ground(x, z);
				int dug = g.dug();
				if (dug > 0) {
					int top = z > LOT_Z ? Y + 8 : Y;
					for (int y = GROUND - dug + 1; y <= top; y++) {
						c.set(x, y, z, AIR);
					}
					boolean core = g.out() < -g.half() * 0.62 && g.depth() > 2;
					for (int y = GROUND - 9; y <= GROUND - dug; y++) {
						c.set(x, y, z, core && y == GROUND - dug ? "rift_ember" : "rift_rock");
					}
				} else if (g.out() < 2) {
					for (int y = GROUND - 9; y < GROUND; y++) {
						c.set(x, y, z, "rift_rock");
					}
					lip(c, x, z, g);
				}
			}
		}
	}

	/** 가장자리: 들린 노면과 바깥으로 뻗는 금. */
	private static void lip(Canvas c, int x, int z, RiftShape.Ground g) {
		BlockState under = c.at(x, GROUND, z);
		boolean road = under.is(Canvas.block("asphalt").getBlock()) || under.is(Canvas.block("asphalt_patch").getBlock());
		if (z <= LOT_Z) {
			return;
		}
		if (g.out() < 1.1 && road) {
			c.set(x, GROUND, z, "asphalt_broken");
		}
		int h = hash(x, z, 21);
		// 모델의 앞(북)이 균열 쪽을 보게 돌린다
		Direction out = Direction.getApproximateNearest(g.nx(), 0, g.nz());
		if (g.out() < 0.9 && road && h % 5 < 2) {
			c.prop(x, Y, z, h % 2 == 0 ? "slab_a" : "slab_b", out.getOpposite());
		}
	}

	// ---------------------------------------------------------------- 결정, 잔해, 통제 시설

	private static void put(Canvas c, int x, int y, int z, String name, Direction d) {
		c.prop(x, y, z, name, d);
	}

	private static void crack(Canvas c, int x, int z, Direction out, int i) {
		BlockState under = c.at(x, GROUND, z);
		if (under == null) {
			return;
		}
		boolean road = under.is(Canvas.block("asphalt").getBlock()) || under.is(Canvas.block("asphalt_patch").getBlock());
		c.prop(x, Y, z, (road ? "crack_road" : "crack_walk") + i, out);
	}

	private static void dress(Canvas c) {
		Direction n = Direction.NORTH, s = Direction.SOUTH, e = Direction.EAST, w = Direction.WEST;
		int front = LOT_Z + 1;
		// 벽의 금은 틈 양쪽에서 바깥으로
		int[][] cracks = {{5, 70, 0, 0}, {14, 73, 1, 1}, {5, 77, 0, 2}, {15, 78, 1, 0}, {14, 68, 1, 2}};
		for (int[] k : cracks) {
			put(c, LOT_X + k[0], k[1], front, "crack_wall_" + (k[2] == 0 ? "l" : "r") + k[3], s);
		}
		put(c, LOT_X + 7, 74, front, "crystal_wall", s);
		put(c, LOT_X + 12, 71, front, "crystal_small", s);
		put(c, LOT_X + 14, ROOF + 1, LOT_Z - 3, "crystal_crown", s);
		put(c, LOT_X + 6, ROOF + 1, LOT_Z - 4, "crystal_ground", s);
		put(c, LOT_X + 7, ROOF + 4, LOT_Z + 1, "rift_debris", s);
		put(c, LOT_X + 12, ROOF + 9, LOT_Z - 6, "rift_debris", n);
		put(c, 86, Y, 56, "crystal_ground", s);
		put(c, 95, Y, 56, "crystal_ground", w);
		// 길 위: 균열을 따라 작아진다
		put(c, 79, Y, 67, "crystal_small", e);
		put(c, 99, Y, 62, "crystal_ground", n);
		put(c, 106, Y, 71, "crystal_small", s);
		put(c, 66, Y, 73, "crystal_small", w);
		put(c, 112, Y, 56, "crystal_small", s);
		put(c, 104, 72, 72, "crystal_wall", n);
		put(c, 118, 70, 55, "crystal_wall", s);
		// 틈 바닥에서 새어 나오는 빛
		for (int[] k : new int[][] {{90, 57}, {85, 62}, {79, 64}, {73, 67}, {95, 64}}) {
			put(c, k[0], GROUND - RiftShape.ground(k[0], k[1]).dug() + 1, k[1], "crystal_small", Direction.from2DDataValue(k[0] & 3));
		}
		crack(c, 82, 59, w, 0);
		crack(c, 95, 60, e, 1);
		crack(c, 77, 61, n, 2);
		crack(c, 85, 67, s, 0);
		crack(c, 72, 71, s, 1);
		crack(c, 101, 71, s, 2);
		crack(c, 105, 65, e, 0);
		crack(c, 69, 63, n, 1);
		put(c, 88, Y, 55, "rubble", s);
		put(c, 93, Y, 55, "rubble", w);
		put(c, 93, Y, 57, "rubble_low", n);
		put(c, 87, Y, 58, "rubble_low", e);
		put(c, 83, Y, 61, "rubble_low", s);
		put(c, 91, Y, 66, "rubble_low", w);
		put(c, 96, Y, 63, "rubble_low", s);
		put(c, 100, Y, 69, "rubble", s);
		// 통제선: 세 갈래 진입로. 사이로 지나갈 수 있다
		for (int k = 0; k < 2; k++) {
			put(c, 54, Y, 61 + k * 5, "barricade", w);
			put(c, 70 + k * 5, Y, 82, "barricade", s);
			put(c, 70 + k * 5, Y, 45, "barricade", n);
			put(c, 138, Y, 61 + k * 5, "barricade", e);
		}
		for (int[] k : new int[][] {{55, 64}, {56, 59}, {55, 68}, {68, 81}, {73, 82}, {77, 81}, {72, 46}, {137, 64}, {138, 59}}) {
			put(c, k[0], Y, k[1], "cone", n);
		}
	}
}
