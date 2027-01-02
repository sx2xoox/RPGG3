package kr.rift.world;

import static kr.rift.world.CityPlan.EDGE;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * 5,000 × 5,000 전체의 구역 지도. 도로 격자 한 칸(72 × 64)이 단위다.
 * 구역마다 칸을 묶는 방식이 달라서 단지 안쪽에는 길이 없고, 시장통에는 골목이 촘촘하다.
 */
public final class Zones {
	public enum Zone {
		DOWNTOWN("도심"), OLDTOWN("시장 골목"), APT("아파트 단지"), INDUSTRY("공단"), PORT("항만"), RIVER("한강"), HILL("외곽 산지"), SEA("바다"), PARK("무지개동산");

		public final String label;

		Zone(String label) {
			this.label = label;
		}

		/** 자기들끼리도, 서로도 길로 나누지 않는 자연 지형. */
		boolean open() {
			return this == RIVER || this == HILL || this == SEA;
		}
	}

	/** 한 덩어리로 짓는 땅. 칸 (i, j) 에서 가로 w, 세로 h 칸. */
	public record Lot(int i, int j, int w, int h, Zone zone) {
		int x0() {
			return i * PX + EDGE;
		}

		int x1() {
			return (i + w) * PX - EDGE - 1;
		}

		int z0() {
			return j * PZ + EDGE;
		}

		int z1() {
			return (j + h) * PZ - EDGE - 1;
		}

		int seed() {
			return hash(i, j, 301);
		}
	}

	/** 월드 경계(중심에서 블록 수). */
	public static final int LIMIT = 2500;
	static final int I0 = -38, I1 = 37, J0 = -42, J1 = 41;
	static final int PORT_I0 = -31, PORT_I1 = -27, PORT_J0 = -9, PORT_J1 = 8;
	static final int RIVER_J0 = 10, RIVER_J1 = 15;
	/** 다리가 놓이는 남북 도로. */
	static final int[] BRIDGES = {-19, -8, 0, 9, 21};
	private static final Zone[][] MAP = new Zone[I1 - I0 + 1][J1 - J0 + 1];
	private static final Map<Long, Lot> LOTS = new HashMap<>();

	private Zones() {
	}

	static {
		for (int i = I0; i <= I1; i++) {
			for (int j = J0; j <= J1; j++) {
				MAP[i - I0][j - J0] = plan(i, j);
			}
		}
		drown();
		for (int i = I0; i <= I1; i++) {
			for (int j = J0; j <= J1; j++) {
				if (!LOTS.containsKey(key(i, j))) {
					group(i, j);
				}
			}
		}
		// 놀이공원은 단지 하나를 통째로 쓴다. 이웃 필지는 그대로 둔다
		Lot park = new Lot(Park.I, Park.J, Park.WI, Park.HJ, Zone.PARK);
		for (int i = Park.I; i < Park.I + Park.WI; i++) {
			for (int j = Park.J; j < Park.J + Park.HJ; j++) {
				MAP[i - I0][j - J0] = Zone.PARK;
				LOTS.put(key(i, j), park);
			}
		}
	}

	/** 도심과 이어지지 않은 외딴 시가지는 산으로 되돌린다. */
	private static void drown() {
		boolean[][] seen = new boolean[MAP.length][MAP[0].length];
		ArrayDeque<int[]> open = new ArrayDeque<>();
		open.add(new int[] {0, 0});
		while (!open.isEmpty()) {
			int[] n = open.poll();
			int i = n[0], j = n[1];
			if (i < I0 || i > I1 || j < J0 || j > J1 || seen[i - I0][j - J0]) {
				continue;
			}
			Zone z = MAP[i - I0][j - J0];
			boolean over = z == Zone.RIVER && (bridge(i) || bridge(i + 1));
			if (z.open() && !over) {
				continue;
			}
			seen[i - I0][j - J0] = true;
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					if (!over || a == 0) {
						open.add(new int[] {i + a, j + b});
					}
				}
			}
		}
		for (int i = I0; i <= I1; i++) {
			for (int j = J0; j <= J1; j++) {
				if (!seen[i - I0][j - J0] && !MAP[i - I0][j - J0].open()) {
					MAP[i - I0][j - J0] = Zone.HILL;
				}
			}
		}
	}

	private static long key(int i, int j) {
		return (long) i << 32 | j & 0xffffffffL;
	}

	/** 0..1 의 매끄러운 값 잡음. */
	static double noise(double x, double z, int salt) {
		int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
		double fx = x - ix, fz = z - iz;
		fx = fx * fx * (3 - 2 * fx);
		fz = fz * fz * (3 - 2 * fz);
		double a = h01(ix, iz, salt), b = h01(ix + 1, iz, salt), c = h01(ix, iz + 1, salt), d = h01(ix + 1, iz + 1, salt);
		return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
	}

	private static double h01(int a, int b, int c) {
		return hash(a, b, c) / (double) 0x7fffffff;
	}

	private static Zone plan(int i, int j) {
		if (i < PORT_I0) {
			return Zone.SEA;
		}
		if (j >= RIVER_J0 && j <= RIVER_J1) {
			return Zone.RIVER;
		}
		if (i <= PORT_I1 && j >= PORT_J0 && j <= PORT_J1) {
			return Zone.PORT;
		}
		if (i >= PORT_I0 && i <= -20 && j >= PORT_J0 && j <= 9) {
			return Zone.INDUSTRY;
		}
		if (i >= -7 && i <= 6 && j >= -6 && j <= 5 || i >= 2 && i <= 6 && j >= 19 && j <= 23 || i >= 15 && i <= 18 && j >= -4 && j <= -1) {
			return Zone.DOWNTOWN;
		}
		double e = Math.pow((i + 0.5) / 33, 2) + Math.pow((j + 0.5) / 38, 2) + (noise(i / 4.0, j / 4.0, 71) - 0.5) * 0.6;
		if (e >= 1) {
			return Zone.HILL;
		}
		if (i >= -18 && i <= -8 && j >= -8 && j <= 9 || i >= -7 && i <= 6 && j >= 6 && j <= 9) {
			return Zone.OLDTOWN;
		}
		return noise(i / 5.0 + 40, j / 5.0 + 9, 72) > 0.6 ? Zone.OLDTOWN : Zone.APT;
	}

	/** 아파트와 공장은 여러 칸을 묶는다. 묶는 모양이 자리마다 달라 같은 단지가 반복되지 않는다. */
	private static void group(int i, int j) {
		Zone z = MAP[i - I0][j - J0];
		int[][] sizes = z == Zone.APT ? new int[][] {{3, 2}, {2, 3}, {2, 2}, {3, 3}, {2, 1}} : z == Zone.INDUSTRY ? new int[][] {{2, 2}, {2, 1}, {3, 1}, {1, 2}} : new int[0][];
		int h = hash(i, j, 73), w = 1, d = 1;
		for (int k = 0; k < sizes.length; k++) {
			int[] s = sizes[(k + h) % sizes.length];
			if (fits(i, j, s[0], s[1], z)) {
				w = s[0];
				d = s[1];
				break;
			}
		}
		// 단지로 묶이지 못한 자투리는 상가와 골목으로 채운다
		Zone use = z == Zone.APT && w * d == 1 ? Zone.OLDTOWN : z;
		Lot lot = new Lot(i, j, w, d, use);
		for (int a = 0; a < w; a++) {
			for (int b = 0; b < d; b++) {
				LOTS.put(key(i + a, j + b), lot);
			}
		}
	}

	private static boolean fits(int i, int j, int w, int d, Zone z) {
		for (int a = 0; a < w; a++) {
			for (int b = 0; b < d; b++) {
				if (i + a > I1 || j + b > J1 || MAP[i + a - I0][j + b - J0] != z || LOTS.containsKey(key(i + a, j + b))) {
					return false;
				}
			}
		}
		return true;
	}

	public static Zone cell(int i, int j) {
		return i < I0 ? Zone.SEA : i > I1 || j < J0 || j > J1 ? Zone.HILL : MAP[i - I0][j - J0];
	}

	public static Lot lot(int i, int j) {
		Lot l = LOTS.get(key(i, j));
		return l != null ? l : new Lot(i, j, 1, 1, cell(i, j));
	}

	/** 이 좌표가 속한 구역. 화면 표시와 의뢰 위치에 쓴다. */
	public static Zone at(double x, double z) {
		return lot(Math.floorDiv((int) Math.floor(x), PX), Math.floorDiv((int) Math.floor(z), PZ)).zone;
	}

	private static boolean split(int i, int j, int i2, int j2) {
		Zone a = cell(i, j), b = cell(i2, j2);
		if (a.open() && b.open() || a == Zone.PORT && b == Zone.PORT || a == Zone.PORT && b == Zone.SEA || a == Zone.SEA && b == Zone.PORT) {
			return false;
		}
		return !lot(i, j).equals(lot(i2, j2));
	}

	public static boolean bridge(int i) {
		for (int b : BRIDGES) {
			if (b == i) {
				return true;
			}
		}
		return false;
	}

	/** x = 72i 를 따라 칸 j 옆을 지나는 남북 도로가 있는가. */
	public static boolean ns(int i, int j) {
		return split(i - 1, j, i, j) || (j == RIVER_J0 || j == RIVER_J1) && bridge(i);
	}

	/** z = 64j 를 따라 칸 i 옆을 지나는 동서 도로가 있는가. */
	public static boolean ew(int i, int j) {
		return split(i, j - 1, i, j);
	}

	/** 교차점 (i, j) 에 모이는 길: 북 1, 남 2, 서 4, 동 8. */
	static int arms(int i, int j) {
		return (ns(i, j - 1) ? 1 : 0) | (ns(i, j) ? 2 : 0) | (ew(i - 1, j) ? 4 : 0) | (ew(i, j) ? 8 : 0);
	}

	static boolean junction(int i, int j) {
		return Integer.bitCount(arms(i, j)) >= 3;
	}
}
