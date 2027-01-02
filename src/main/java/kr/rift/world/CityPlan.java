package kr.rift.world;

import java.util.HashSet;
import java.util.Set;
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

	/** 가까운 시장 공방의 모루. 이 자리 둘레 아홉 칸에 없으면 null. */
	public static net.minecraft.core.BlockPos anvil(double x, double z) {
		int i = Math.floorDiv((int) Math.floor(x), PX), j = Math.floorDiv((int) Math.floor(z), PZ);
		net.minecraft.core.BlockPos best = null;
		for (int k = 0; k < 9; k++) {
			var at = Oldtown.anvil(i + k % 3 - 1, j + k / 3 - 1);
			if (at != null && (best == null || at.distToCenterSqr(x, at.getY(), z) < best.distToCenterSqr(x, best.getY(), z))) {
				best = at;
			}
		}
		return best;
	}

	/** 둘레 세 구간 안에서 가장 가까운 한강 낚시 자리. 없으면 null. */
	public static net.minecraft.core.BlockPos fishing(double x, double z) {
		net.minecraft.core.BlockPos best = null;
		int s = Math.floorDiv((int) Math.floor(x), PX);
		for (int k = -3; k <= 3; k++) {
			for (boolean north : new boolean[] {true, false}) {
				var at = River.spot(s + k, north);
				if (at != null && (best == null || at.distToCenterSqr(x, at.getY(), z) < best.distToCenterSqr(x, best.getY(), z))) {
					best = at;
				}
			}
		}
		return best;
	}

	public static void build(Canvas c) {
		for (int x = c.x0; x < c.x0 + 16; x++) {
			for (int z = c.z0; z < c.z0 + 16; z++) {
				ground(c, x, z);
			}
		}
		// 길가 시설물이 이웃 칸까지 뻗으므로 한 칸 넓게 본다
		Set<Zones.Lot> done = new HashSet<>();
		boolean hill = false;
		for (int i = Math.floorDiv(c.x0 - 12, PX); i <= Math.floorDiv(c.x0 + 28, PX); i++) {
			for (int j = Math.floorDiv(c.z0 - 12, PZ); j <= Math.floorDiv(c.z0 + 28, PZ); j++) {
				Streets.crossing(c, i, j);
				Zones.Lot l = Zones.lot(i, j);
				hill |= l.zone() == Zones.Zone.HILL;
				if (!done.add(l)) {
					continue;
				}
				switch (l.zone()) {
					case DOWNTOWN -> {
						if (Mall.isLot(i, j)) {
							Mall.build(c);
						} else {
							lots(c, i, j);
						}
					}
					case OLDTOWN -> Oldtown.build(c, l);
					case APT -> Apartments.build(c, l);
					case INDUSTRY -> Harbor.plant(c, l);
					default -> {
					}
				}
			}
		}
		Harbor.build(c);
		if (c.touches(Integer.MIN_VALUE, River.TOP, Integer.MAX_VALUE, River.END)) {
			River.dress(c);
		}
		if (hill) {
			Hills.dress(c);
		}
		Erosion.build(c);
		Subway.build(c);
		Ruin.build(c);
		Tunnel.build(c);
		Park.build(c);
		Sky.build(c);
	}

	private static void ground(Canvas c, int x, int z) {
		BlockState deep = Blocks.STONE.defaultBlockState();
		c.set(x, -64, z, Blocks.BEDROCK.defaultBlockState());
		for (int y = 40; y < GROUND; y++) {
			c.set(x, y, z, deep);
		}
		int i = Math.floorDiv(x, PX), j = Math.floorDiv(z, PZ), ox = off(x, PX), oz = off(z, PZ), dx = dist(ox), dz = dist(oz);
		int ni = Math.floorDiv(x - ox, PX), nj = Math.floorDiv(z - oz, PZ);
		boolean nearX = dx < EDGE, nearZ = dz < EDGE;
		if (nearX || nearZ) {
			int arms = nearX && nearZ ? Zones.arms(ni, nj) : 0;
			// 이 지점이 닿아 있는 길: 남북(ns), 동서(ew)
			boolean ns = nearX && Zones.ns(ni, j), ew = nearZ && Zones.ew(i, nj);
			boolean roadZ, roadX, walk;
			if (nearX && nearZ) {
				boolean core = dx < HALF && dz < HALF && arms != 0;
				roadZ = core || dx < HALF && ns;
				roadX = core || dz < HALF && ew;
				walk = arms != 0;
			} else {
				roadZ = ns && dx < HALF;
				roadX = ew && dz < HALF;
				walk = ns || ew;
			}
			if (Zones.cell(i, j) == Zones.Zone.RIVER && nearX && !nearZ) {
				walk = roadZ = River.approach(x, z);
				roadZ &= dx < HALF;
			}
			if (roadX || roadZ) {
				c.set(x, GROUND, z, hash(Math.floorDiv(x, 7), Math.floorDiv(z, 5), 3) % 11 == 0 ? "asphalt_patch" : "asphalt");
				Streets.marking(c, x, z, ox, oz, ni, nj, roadX, roadZ);
				return;
			}
			if (walk) {
				sidewalk(c, x, z, dx, dz, nearX && nearZ, arms, ns, ew);
				return;
			}
		}
		switch (Zones.cell(i, j)) {
			case SEA -> River.water(c, x, z);
			case RIVER -> River.column(c, x, z);
			case HILL -> Hills.column(c, x, z);
			case PORT -> Harbor.column(c, x, z);
			default -> {
				Zones.Lot l = Zones.lot(i, j);
				switch (l.zone()) {
					case OLDTOWN -> Oldtown.column(c, l, x, z);
					case APT -> Apartments.column(c, l, x, z);
					case PARK -> Park.column(c, x, z);
					case INDUSTRY -> Harbor.plantColumn(c, l, x, z);
					default -> {
						int in = Math.floorMod(z, PZ);
						c.set(x, GROUND, z, in >= 31 && in <= 33 ? "asphalt" : "concrete_dark");   // 뒷골목
					}
				}
			}
		}
	}

	private static void sidewalk(Canvas c, int x, int z, int dx, int dz, boolean square, int arms, boolean ns, boolean ew) {
		boolean corner = square && ns && ew;
		if (corner && dx == HALF && dz == HALF) {       // 모서리를 한 칸 깎아 회전 반경을 만든다
			c.set(x, GROUND, z, "asphalt");
			return;
		}
		// 길이 끊긴 쪽에서는 남은 길을 따라 이어진다
		int d = corner ? Math.min(dx, dz) : square && !ns && !ew ? Math.max(dx, dz) : ns ? dx : ew ? dz : Math.max(dx, dz);
		String b = d == HALF || corner && dx + dz == 2 * HALF + 1 ? "curb" : "paving";
		if (!b.equals("curb")) {
			if (corner && (dx == HALF + 2 || dz == HALF + 2)) {
				b = "tactile_dot";
			} else if (!corner && d == HALF + 2) {
				b = "tactile_line";
			}
		}
		c.set(x, GROUND, z, b);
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
			if (n == 0 && Ruin.isLot(i, j, side)) {
				w = Erosion.LOT_W;
				if (c.touches(x - 2, z - Erosion.LOT_D - 2, x + w + 2, z + 2)) {
					Ruin.lot(c, x, z, w, Erosion.LOT_D);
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

	/** 산지의 땅 높이. 그 밖의 곳은 길 높이다. */
	public static int height(int x, int z) {
		return Zones.cell(Math.floorDiv(x, PX), Math.floorDiv(z, PZ)) == Zones.Zone.HILL ? (int) Hills.height(x, z) : GROUND;
	}
}
