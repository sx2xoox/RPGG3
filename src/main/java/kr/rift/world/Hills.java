package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** 도시를 둘러싼 산지. 시가지 경계에서 옹벽으로 시작해 바깥으로 갈수록 높아진다. */
final class Hills {
	private static final int STEP = 6;

	private Hills() {
	}

	/** 가장 가까운 시가지·물가까지의 거리. */
	private static double border(int x, int z) {
		int i = Math.floorDiv(x, PX), j = Math.floorDiv(z, PZ);
		double best = 200;
		for (int a = i - 2; a <= i + 2; a++) {
			for (int b = j - 2; b <= j + 2; b++) {
				if (Zones.cell(a, b) != Zones.Zone.HILL) {
					double dx = Math.max(0, Math.max(a * PX - x, x - (a + 1) * PX + 1)), dz = Math.max(0, Math.max(b * PZ - z, z - (b + 1) * PZ + 1));
					best = Math.min(best, Math.hypot(dx, dz));
				}
			}
		}
		return best;
	}

	/** 땅 높이. 반 칸 단위. */
	static double height(int x, int z) {
		double d = border(x, z) - 9;
		if (d <= 0) {
			return GROUND;
		}
		double far = Math.clamp((Math.max(Math.abs(x), Math.abs(z)) - 1500) / 900.0, 0, 1);
		double n = Zones.noise(x / 170.0, z / 170.0, 81) * 0.62 + Zones.noise(x / 62.0, z / 62.0, 82) * 0.28 + Zones.noise(x / 23.0, z / 23.0, 83) * 0.10;
		double h = (0.25 + n) * (22 + 46 * far), rise = Math.min(1, d / 120);
		return Tunnel.shape(x, z, GROUND + Math.round(h * rise * rise * (3 - 2 * rise) * 2 + Math.min(2, d / 4)) / 2.0);
	}

	/** 등고선을 따라 도는 산책길. */
	static boolean trail(int x, int z) {
		return Math.abs(Zones.noise(x / 95.0, z / 95.0, 84) - 0.5) < 0.012;
	}

	static void column(Canvas c, int x, int z) {
		double h = height(x, z);
		int y = (int) Math.floor(h);
		boolean half = h > y, trail = trail(x, z) && !Tunnel.bare(x, z);
		if (Tunnel.crag(x, z)) {
			for (int k = GROUND; k <= y; k++) {
				c.set(x, k, z, k == y && hash(x, z, 88) % 3 == 0 ? "crag_moss" : Tunnel.rock(x, k, z));
			}
			return;
		}
		for (int k = GROUND; k < y; k++) {
			c.set(x, k, z, y - k > 3 ? Blocks.STONE.defaultBlockState() : Canvas.block("soil"));
		}
		String top = trail ? "trail" : Zones.noise(x / 14.0, z / 14.0, 85) > 0.42 ? "woodland" : "turf";
		c.set(x, y, z, half ? "soil" : top);
		if (half) {
			c.set(x, y + 1, z, top + "_low");
		}
	}

	static void dress(Canvas c) {
		for (int a = Math.floorDiv(c.x0 - 3, STEP); a <= Math.floorDiv(c.x0 + 19, STEP); a++) {
			for (int b = Math.floorDiv(c.z0 - 3, STEP); b <= Math.floorDiv(c.z0 + 19, STEP); b++) {
				int h = hash(a, b, 86), x = a * STEP + h % 5, z = b * STEP + h / 7 % 5;
				if (Zones.cell(Math.floorDiv(x, PX), Math.floorDiv(z, PZ)) != Zones.Zone.HILL || border(x, z) < 13 || Tunnel.bare(x, z)) {
					continue;
				}
				double dense = Zones.noise(x / 40.0, z / 40.0, 87);
				double top = height(x, z);
				int y = (int) Math.ceil(top) + 1;
				if (trail(x, z) || trail(x + 1, z) || trail(x, z + 1) || trail(x - 1, z) || trail(x, z - 1)) {
					if (h % 9 == 0 && top == Math.floor(top)) {
						c.prop(x, y, z, h % 2 == 0 ? "bench" : "park_lamp", Direction.from2DDataValue(h & 3));
					}
				} else if (h % 100 < 35 + dense * 60) {
					if (top > Math.floor(top)) {
						c.set(x, y - 1, z, "woodland");
					}
					Trees.wood(c, x, y, z, h);
				} else if (h % 5 == 0 && top == Math.floor(top)) {
					c.set(x, y, z, "hedge");
				}
			}
		}
		// 숲 바닥의 풀. 숲 그늘과 빈터의 경계에 무리 지어 난다
		for (int x = c.x0; x < c.x0 + 16; x++) {
			for (int z = c.z0; z < c.z0 + 16; z++) {
				int h = hash(x, z, 89);
				double thick = Zones.noise(x / 9.0, z / 9.0, 90);
				if (h % 100 > (thick - 0.5) * 150 || Zones.cell(Math.floorDiv(x, PX), Math.floorDiv(z, PZ)) != Zones.Zone.HILL || border(x, z) < 11 || trail(x, z)) {
					continue;
				}
				double top = height(x, z);
				int y = (int) Math.floor(top) + 1;
				if (top == Math.floor(top) && c.at(x, y, z).isAir() && !c.at(x, y - 1, z).isAir()) {
					c.prop(x, y, z, thick > 0.72 ? "tuft_tall" : "tuft", Direction.from2DDataValue(h >> 7 & 3));
				}
			}
		}
	}
}
