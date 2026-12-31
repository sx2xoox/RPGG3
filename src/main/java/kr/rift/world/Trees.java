package kr.rift.world;

import static kr.rift.world.CityPlan.hash;

import net.minecraft.core.Direction;

/** 나무. 줄기 높이와 층마다 다른 수관 반경으로 수종을 나눈다. */
final class Trees {
	private static final double[] ROUND = {1.2, 1.9, 2.0, 1.6, 0.9}, TALL = {1.0, 1.8, 2.1, 2.0, 1.7, 1.2, 0.6}, PINE = {1.9, 2.1, 1.4, 1.7, 1.0, 0.5};

	private Trees() {
	}

	static void round(Canvas c, int x, int y, int z, int h) {
		put(c, x, y, z, h, 3 + h % 2, ROUND, "leaves", false);
	}

	static void ginkgo(Canvas c, int x, int y, int z, int h) {
		put(c, x, y, z, h, 3 + h % 3, TALL, "leaves_gold", false);
	}

	/** 숲에서는 속을 비워 그릴 것을 줄인다. */
	static void wood(Canvas c, int x, int y, int z, int h) {
		boolean pine = h % 3 == 0;
		put(c, x, y, z, h, 3 + h / 3 % 4, pine ? PINE : TALL, pine ? "leaves_pine" : "leaves_deep", true);
	}

	private static void put(Canvas c, int x, int y, int z, int h, int t, double[] r, String leaf, boolean hollow) {
		if (!c.touches(x - 3, z - 3, x + 3, z + 3)) {
			return;
		}
		c.prop(x, y, z, hollow ? "trunk" : "trunk_base", Direction.NORTH);
		for (int k = 1; k < t; k++) {
			c.prop(x, y + k, z, "trunk", Direction.NORTH);
		}
		double lean = (h >> 3) % 2 == 0 ? 0.25 : -0.25;
		for (int k = 0; k < r.length; k++) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					double d = Math.hypot(dx + lean, dz - lean);
					if (d <= r[k] && !(hollow && k > 0 && k < r.length - 2 && d < r[k] - 1.1)) {
						c.prop(x + dx, y + t + k, z + dz, leaf, Direction.from2DDataValue(hash(dx, dz + k, h) & 3));
					}
				}
			}
		}
	}
}
