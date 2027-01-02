package kr.rift.world;

import static kr.rift.world.CityPlan.HALF;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;

/** 길의 모양을 차와 사람이 다닐 수 있는 값으로 바꾼다. 방향 번호는 0 북, 1 동, 2 남, 3 서. */
public final class Roads {
	public static final int Y = CityPlan.GROUND + 1;
	public static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final int[] BIT = {1, 8, 2, 4};
	/** 차로 가운데와, 교차로 가운데에서 정지선·횡단보도까지의 거리. */
	public static final double LANE = 1.3, STOP = 14.6, CROSS = 11;

	/** 교차로 (i, j) 에서 d 쪽으로 난 길이 있는가. */
	public static boolean arm(int i, int j, int d) {
		return (Zones.arms(i, j) & BIT[d]) != 0;
	}

	public static boolean junction(int i, int j) {
		return Zones.junction(i, j);
	}

	public static int x(int i) {
		return i * PX;
	}

	public static int z(int j) {
		return j * PZ;
	}

	public static int near(double v, boolean x) {
		return (int) Math.round(v / (x ? PX : PZ));
	}

	public static int length(int d) {
		return DX[d] != 0 ? PX : PZ;
	}

	/** 침식 경보로 갈라진 교차로. 메울 때까지 그리로 난 길은 막힌다. 없으면 null. */
	static int[] shut;
	/** 정예가 자리 잡은 교차로. 없으면 null. */
	static int[] hunted;

	/** 갈라진 교차로에 닿은 구간인가. */
	public static boolean blocked(int i, int j, int d) {
		return closed(shut, i, j, d) || closed(hunted, i, j, d);
	}

	private static boolean closed(int[] s, int i, int j, int d) {
		return s != null && (i == s[0] && j == s[1] || i + DX[d] == s[0] && j + DZ[d] == s[1]);
	}

	/** 차와 시민이 다니는 구간인가. 다리와 산길, 침식 거리는 빼 둔다. */
	public static boolean open(int i, int j, int d) {
		if (!arm(i, j, d) || blocked(i, j, d)) {
			return false;
		}
		int ci = d == 3 ? i - 1 : i, cj = d == 0 ? j - 1 : j;
		Zones.Zone here = Zones.cell(ci, cj), side = DX[d] != 0 ? Zones.cell(ci, cj - 1) : Zones.cell(ci - 1, cj);
		if (here.open() && side.open()) {
			return false;
		}
		double mx = (i + DX[d] * 0.5) * PX, mz = (j + DZ[d] * 0.5) * PZ;
		return Math.abs(mx - Nest.CENTER.x) > 50 || Math.abs(mz - Nest.CENTER.z) > 46;
	}

	/** 이 구간에 들어선 동네. */
	public static Zones.Zone zone(int i, int j, int d) {
		int ci = d == 3 ? i - 1 : i, cj = d == 0 ? j - 1 : j;
		Zones.Zone a = Zones.lot(ci, cj).zone();
		return a.open() ? DX[d] != 0 ? Zones.lot(ci, cj - 1).zone() : Zones.lot(ci - 1, cj).zone() : a;
	}

	/** 동쪽으로 가는 차로의 정류장까지 거리. 없으면 -1. */
	public static int stop(int i, int j, int d) {
		return d == 1 && Streets.hasStop(i, j) ? 26 : -1;
	}

	// ---------------------------------------------------------------- 신호

	private static final int CYCLE = 480;

	/** 그 방향 차로의 등: 0 빨강, 1 노랑, 2 초록. 삼거리보다 작은 곳은 늘 초록이다. */
	public static int light(int i, int j, int d, long time) {
		if (!Zones.junction(i, j)) {
			return 2;
		}
		long t = Math.floorMod(time + hash(i, j, 77) % 4 * 120L + (DX[d] != 0 ? 0 : CYCLE / 2), (long) CYCLE);
		return t < 185 ? 2 : t < 215 ? 1 : 0;
	}

	/** d 쪽으로 걷는 사람이 지금 길을 건너기 시작해도 되는가. 같은 쪽으로 가는 차의 등이 켜진 지 얼마 안 됐을 때다. */
	public static boolean walk(int i, int j, int d, long time) {
		return light(i, j, d, time) == 2 && light(i, j, d, time + 105) == 2;
	}

	/** 신호등 머리. d: 이 등을 보고 달리는 방향, 보행등이면 걷는 방향. */
	public record Head(int x, int y, int z, Direction face, int d, boolean walk) {
	}

	public static List<Head> heads(int i, int j) {
		int arms = Zones.arms(i, j), cx = i * PX, cz = j * PZ, a = HALF + 1, b = -HALF - 2;
		List<Head> out = new ArrayList<>();
		if (Integer.bitCount(arms) < 3) {
			return out;
		}
		boolean n = (arms & 1) != 0, s = (arms & 2) != 0, w = (arms & 4) != 0, e = (arms & 8) != 0;
		// 진입 차로마다 건너편 모서리 기둥에서 팔을 뻗는다. 건너편 길이 없으면 막힌 쪽 보도에 세운다
		if (s) {
			out.add(new Head(cx + a, Y + 5, n ? cz - 13 : cz + b, Direction.SOUTH, 0, false));
		}
		if (n) {
			out.add(new Head(cx + b, Y + 5, s ? cz + 12 : cz + a, Direction.NORTH, 2, false));
		}
		if (w) {
			out.add(new Head(e ? cx + 12 : cx + a, Y + 5, cz + a, Direction.WEST, 1, false));
		}
		if (e) {
			out.add(new Head(w ? cx - 13 : cx + b, Y + 5, cz + b, Direction.EAST, 3, false));
		}
		if (arms == 15) {
			out.add(new Head(cx + a, Y + 1, cz + 9, Direction.WEST, 1, true));
			out.add(new Head(cx + b, Y + 1, cz - 10, Direction.EAST, 3, true));
		}
		return out;
	}

	// ---------------------------------------------------------------- 걷는 길

	/** 걸어갈 점. gate 가 0 이상이면 그 방향 보행 신호를 기다렸다가 나선다. */
	public record Step(double x, double z, int gate) {
	}

	/** 교차로를 지나는 한 가지 방법: 지날 점들과, 그다음 걸을 구간의 방향과 길 쪽에서 본 옆. */
	public record Turn(List<Step> path, int d, int side) {
	}

	/** 보도 한가운데에서 길 가운데까지. */
	public static final double WALK = 7.8;

	/**
	 * d 방향으로 걷다가 교차로 (i, j) 에 닿은 사람이 갈 수 있는 길. side 는 길 가운데에서 본 보도의 방향.
	 * 첫째 것은 길을 건너지 않고 모퉁이를 도는 길이다.
	 */
	public static List<Turn> turns(int i, int j, int d, int side) {
		List<Turn> out = new ArrayList<>();
		List<Step> path = new ArrayList<>();
		walk(i, j, d, side, path, out, 0);
		return out;
	}

	private static Step corner(int i, int j, int a, int b) {
		return new Step(i * PX + (DX[a] + DX[b]) * WALK, j * PZ + (DZ[a] + DZ[b]) * WALK, -1);
	}

	private static void walk(int i, int j, int d, int side, List<Step> path, List<Turn> out, int depth) {
		int back = (d + 2) % 4;
		path.add(corner(i, j, back, side));
		if (arm(i, j, side)) {
			if (depth > 0 || out.isEmpty()) {
				out.add(new Turn(List.copyOf(path), side, back));
			}
			if (depth > 0) {
				return;
			}
			double sx = i * PX + DX[side] * CROSS, sz = j * PZ + DZ[side] * CROSS;
			path.add(new Step(sx + DX[back] * WALK, sz + DZ[back] * WALK, -1));
			path.add(new Step(sx + DX[d] * WALK, sz + DZ[d] * WALK, d));
		}
		path.add(corner(i, j, d, side));
		if (arm(i, j, d)) {
			out.add(new Turn(List.copyOf(path), d, side));
		} else if (depth < 2) {
			// 앞이 막힌 모퉁이는 보도를 따라 돌아 나간다
			walk(i, j, (side + 2) % 4, d, path, out, depth + 1);
		}
	}

	private Roads() {
	}
}
