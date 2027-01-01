package kr.rift.world;

/** 균열의 생김새. 마인크래프트에 의존하지 않아 그대로 단위 시험한다. */
public final class RiftShape {
	/** 땅 균열의 중심선 {x, z, 반폭, 깊이}. 건물 밑에서 시작해 차도를 비스듬히 가르고 사거리 모퉁이에서 얕아지며 끝난다. */
	private static final double[][] TRUNK = {{90.5, 48, 1.6, 5}, {90.5, 58, 1.9, 5}, {86, 62, 2.1, 5}, {80, 64, 1.7, 4}, {74.5, 67, 1.5, 3}, {69, 67.5, 1.1, 2}, {63.5, 71, 0.8, 1}};
	private static final double[][] BRANCH = {{87, 61.5, 1.6, 4}, {93, 64.5, 1.3, 3}, {98.5, 65.5, 1.0, 2}, {104, 69.5, 0.7, 1}};
	/** 벽 균열의 {높이, 중심 u, 반폭}. 위로 갈수록 벌어진다. */
	private static final double[][] WALL = {{65, 9.5, 1.7}, {68, 10.4, 1.3}, {71, 9.0, 1.9}, {74, 10.7, 1.5}, {77, 9.4, 2.2}, {80, 10.8, 2.4}, {84, 11.6, 4.4}};

	/** 땅 균열에서의 위치. out: 가장자리에서 바깥으로 떨어진 거리(음수면 안). nx,nz: 바깥 방향. */
	public record Ground(double out, double half, double depth, double nx, double nz) {
		/** 파인 깊이(칸). 0 이면 멀쩡한 땅. 가장자리일수록 얕아 걸어 나올 수 있다. */
		public int dug() {
			return out >= 0 ? 0 : (int) Math.max(1, Math.round(depth * Math.min(1, 0.45 - out / half)));
		}
	}

	/** 도시 침식 경보의 균열. 사거리 가운데를 원점으로, 북쪽 길 안으로 뻗는다. */
	private static final double[][][] SCAR = {{{5, 18, 0.5, 1}, {4, 12, 1.2, 3}, {2.2, 6, 1.9, 5}, {-1, 0, 2.2, 6}, {0.8, -6.5, 1.7, 5}, {2.6, -12, 1.2, 3}, {1.4, -18, 0.5, 1}},
		{{-1, -0.5, 2, 5}, {-6, 1.6, 1.4, 3}, {-11, 0.2, 1, 2}, {-15.5, 1.8, 0.5, 1}}, {{1.6, 3.6, 1.6, 4}, {6.5, 2.2, 1.1, 2}, {11.5, 3.2, 0.5, 1}}};

	public static Ground scar(int x, int z) {
		Ground best = null;
		for (double[][] path : SCAR) {
			Ground g = along(path, x + 0.5, z + 0.5);
			best = best == null || g.out < best.out ? g : best;
		}
		return best;
	}

	public static Ground ground(int x, int z) {
		Ground a = along(TRUNK, x + 0.5, z + 0.5), b = along(BRANCH, x + 0.5, z + 0.5);
		return a.out < b.out ? a : b;
	}

	private static Ground along(double[][] path, double x, double z) {
		Ground best = null;
		for (int i = 0; i + 1 < path.length; i++) {
			double[] p = path[i], q = path[i + 1];
			double dx = q[0] - p[0], dz = q[1] - p[1], t = Math.clamp(((x - p[0]) * dx + (z - p[1]) * dz) / (dx * dx + dz * dz), 0, 1);
			double ox = x - p[0] - dx * t, oz = z - p[1] - dz * t, d = Math.hypot(ox, oz), half = p[2] + (q[2] - p[2]) * t;
			if (best == null || d - half < best.out) {
				double k = d < 1e-6 ? 1 : d;
				best = new Ground(d - half, half, p[3] + (q[3] - p[3]) * t, ox / k, oz / k);
			}
		}
		return best;
	}

	/** 벽 균열: 높이 y 에서 {중심, 반폭}. 층마다 조금씩 어긋나 매끈한 곡선이 되지 않는다. */
	public static double[] wall(int y) {
		int i = 0;
		while (i + 2 < WALL.length && y >= WALL[i + 1][0]) {
			i++;
		}
		double[] p = WALL[i], q = WALL[i + 1];
		double t = Math.clamp((y - p[0]) / (q[0] - p[0]), 0, 1), jag = new double[] {0, 0.45, -0.3, 0.2, -0.5}[Math.floorMod(y, 5)];
		return new double[] {p[1] + (q[1] - p[1]) * t + jag, p[2] + (q[2] - p[2]) * t};
	}

	private RiftShape() {
	}
}
