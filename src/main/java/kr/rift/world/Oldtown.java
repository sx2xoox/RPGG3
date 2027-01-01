package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;

/** 시장과 골목 주택가. 칸마다 시장 아케이드, 골목집, 빌라 골목 가운데 하나를 고른다. */
final class Oldtown {
	private static final int Y = GROUND + 1;
	/** 아케이드 지붕 각 칸이 시작하는 높이(에셋 빌드의 곡선과 같다). */
	private static final int[] VAULT = {0, 0, 1, 1, 2, 2, 2};
	private static final int ROOF = Y + 6;
	private static final String[] SHOPS = {"produce", "banchan", "meat", "fish", "rice", "mill", "bowl", "side"};
	private static final String[] STALLS = {"stall_fruit", "stall_veg", "stall_fruit2", "stall_veg2", "stall_fish", "stall_fruit", "stall_veg"};

	/** 시장 북쪽 줄에서 공방이 들어서는 자리와 너비. */
	private static final int SHOP_AT = 20, SHOP_W = 12;

	private Oldtown() {
	}

	/** 이 칸의 시장에 있는 공방 모루 자리. 시장이 아니면 null. */
	static net.minecraft.core.BlockPos anvil(int i, int j) {
		if (!isMarket(i, j)) {
			return null;
		}
		Zones.Lot l = Zones.lot(i, j);
		return new net.minecraft.core.BlockPos(l.x0() + SHOP_AT + SHOP_W - 1 - SHOP_W / 2, Y, l.z0() + 2);
	}

	/** 0 시장, 1 골목집, 2 빌라 골목 */
	static int kind(int i, int j) {
		if (i == -8 && j == 0) {
			return 0;          // 도심 서쪽 끝에서 바로 이어지는 큰 시장
		}
		int h = hash(i, j, 151) % 10;
		return h < 2 ? 0 : h < 7 ? 1 : 2;
	}

	/** 이 칸이 아케이드 시장인가. 어귀에는 가로수나 전봇대를 세우지 않는다. */
	static boolean isMarket(int i, int j) {
		return Zones.lot(i, j).zone() == Zones.Zone.OLDTOWN && kind(i, j) == 0;
	}

	static void column(Canvas c, Zones.Lot l, int x, int z) {
		int v = z - l.z0(), u = x - l.x0(), kind = kind(l.i(), l.j());
		boolean lane = kind == 0 ? v >= 16 && v < 30 : v >= 21 && v <= 24 || kind == 1 && (u == 26 || u == 27);
		c.set(x, GROUND, z, lane ? kind == 0 && (v == 16 || v == 29) ? "granite" : kind == 0 ? "asphalt_patch" : "asphalt" : "concrete_dark");
		if (kind == 0 && lane) {
			c.set(x, GROUND, z, v <= 17 || v >= 28 ? "granite" : "paving");
		}
	}

	static void build(Canvas c, Zones.Lot l) {
		int s = l.seed();
		switch (kind(l.i(), l.j())) {
			case 0 -> market(c, l, s);
			case 1 -> {
				int z0 = l.z0(), z1 = l.z1();
				houses(c, l.x0(), l.x0() + 25, z0, Direction.NORTH, 20, s);
				houses(c, l.x0() + 28, l.x1(), z0, Direction.NORTH, 20, s + 1);
				houses(c, l.x0(), l.x0() + 25, z1, Direction.SOUTH, 20, s + 2);
				houses(c, l.x0() + 28, l.x1(), z1, Direction.SOUTH, 20, s + 3);
				lane(c, l, s);
			}
			default -> {
				villas(c, l, Direction.NORTH, s);
				villas(c, l, Direction.SOUTH, s + 5);
				lane(c, l, s);
			}
		}
	}

	// ---------------------------------------------------------------- 시장

	private static void market(Canvas c, Zones.Lot l, int s) {
		int x0 = l.x0(), x1 = l.x1(), z0 = l.z0();
		if (!c.touches(x0 - 4, z0 - 4, x1 + 4, z0 + 50)) {
			return;
		}
		// 바깥 줄: 길을 보는 낮은 상가. 안 줄: 아케이드를 보는 점포
		for (int row = 0; row < 4; row++) {
			boolean south = row == 1 || row == 3;
			int z = row == 0 ? z0 : row == 1 ? z0 + 15 : row == 2 ? z0 + 30 : z0 + 45;
			int x = x0, n = 0;
			while (x <= x1) {
				if (row == 0 && x == x0 + SHOP_AT) {
					Buildings.workshop(c.new Frame(x + SHOP_W - 1, z, Direction.NORTH), SHOP_W, s);
					x += SHOP_W;
					continue;
				}
				int h = hash(s + row, n, 152), left = (row == 0 && x < x0 + SHOP_AT ? x0 + SHOP_AT - 1 : x1) - x + 1, w = 8 + h % 4;
				w = left - w < 8 ? left : w;
				if (w > 13) {
					w /= 2;
				}
				Frame f = c.new Frame(south ? x : x + w - 1, z, south ? Direction.SOUTH : Direction.NORTH);
				boolean inner = row == 1 || row == 2;
				Buildings.low(f, w, 8, h, inner ? 2 : 2 + h / 5 % 2, inner ? SHOPS[h / 9 % SHOPS.length] : null, south ? x == x0 : x + w > x1, south ? x + w > x1 : x == x0);
				if (inner) {
					stall(f, w, h);
				}
				x += w;
				n++;
			}
		}
		for (int x = Math.max(c.x0, x0 - 1); x <= Math.min(c.x0 + 15, x1 + 1); x++) {
			boolean rib = Math.floorMod(x - x0, 6) == 0;
			for (int k = 0; k < 7; k++) {
				String m = (rib ? "arcade_rib_" : "arcade_") + k;
				c.prop(x, ROOF + VAULT[k], z0 + 16 + k, m, Direction.EAST);
				c.prop(x, ROOF + VAULT[k], z0 + 29 - k, m, Direction.WEST);
			}
			if (rib && x > x0 && x < x1) {
				for (int z = z0 + 18; z <= z0 + 27; z += 3) {
					c.prop(x, ROOF - 1, z, "bulbs", Direction.EAST);
				}
			}
			if ((x == x0 || x == x1) && x >= x0) {
				for (int z : new int[] {z0 + 16, z0 + 29}) {
					for (int y = Y; y < ROOF; y++) {
						c.prop(x, y, z, "steel_post", Direction.NORTH);
					}
				}
				for (int z = z0 + 17; z <= z0 + 28; z++) {
					c.prop(x, ROOF - 1, z, "steel_beam", Direction.EAST);
				}
				c.prop(x == x0 ? x - 1 : x + 1, ROOF - 1, z0 + 22, "sign_market", x == x0 ? Direction.WEST : Direction.EAST);
			}
		}
	}

	private static void stall(Frame f, int w, int h) {
		String goods = STALLS[h / 9 % STALLS.length];
		if (h % 4 == 0) {
			f.prop(w / 2, Y, -1, "crates_a", f.front);
			f.prop(w / 2 - 2, Y, -1, "boxes", f.front);
			return;
		}
		for (int u = 2; u + 1 < w; u += 3) {
			f.prop(u, Y, -2, goods, f.front);
		}
		f.prop(0, Y, -1, h % 3 == 0 ? "crates_b" : "crates_c", f.front);
		if (h % 3 == 1) {
			f.prop(w - 1, Y, -3, "basins", f.front);
		}
	}

	// ---------------------------------------------------------------- 골목집

	/** 담장과 철대문이 있는 붉은 벽돌집. 바깥 줄은 큰길, 안 줄은 골목을 본다. */
	private static void houses(Canvas c, int x0, int x1, int z, Direction out, int depth, int s) {
		int h = hash(s, z, 153), w = 11 + h % 5, inner = depth / 2;
		boolean south = out == Direction.SOUTH;
		int[][] parts = {{x0, w}, {x0 + w, x1 - x0 + 1 - w}};
		for (int k = 0; k < 2; k++) {
			int q = hash(h, k, 154), pw = parts[k][1], px = parts[k][0];
			if (q % 3 == 0) {
				// 길에서 골목까지 통으로 쓰는 다세대
				Buildings.low(c.new Frame(south ? px : px + pw - 1, z, out), pw, depth, q, 3 + q / 7 % 2, null, south ? k == 0 : k == 1, south ? k == 1 : k == 0);
				continue;
			}
			Buildings.house(c.new Frame(south ? px : px + pw - 1, z, out), pw, inner, q, south ? k == 0 : k == 1, south ? k == 1 : k == 0);
			Direction in = out.getOpposite();
			int back = south ? z - depth + 1 : z + depth - 1;
			Buildings.house(c.new Frame(south ? px + pw - 1 : px, back, in), pw, inner, hash(q, 1, 155), south ? k == 1 : k == 0, south ? k == 0 : k == 1);
		}
	}

	private static void villas(Canvas c, Zones.Lot l, Direction out, int s) {
		int x = l.x0(), n = 0, z = out == Direction.SOUTH ? l.z1() : l.z0();
		while (x <= l.x1()) {
			int h = hash(s, n, 156), left = l.x1() - x + 1, w = 10 + h % 4;
			w = left - w < 10 ? left : w;
			if (w > 15) {
				w /= 2;
			}
			Frame f = c.new Frame(out == Direction.SOUTH ? x : x + w - 1, z, out);
			boolean first = x == l.x0(), last = x + w > l.x1(), so = out == Direction.SOUTH;
			if (h % 3 == 0 || w > 13) {
				Buildings.low(f, w, 19, h, 3 + h % 2, null, so ? first : last, so ? last : first);
			} else {
				Buildings.villa(f, w, 19, h, so ? first : last, so ? last : first);
			}
			x += w;
			n++;
		}
	}

	/** 골목 살림: 화분, 스쿠터, 전봇대, 상자. */
	private static void lane(Canvas c, Zones.Lot l, int s) {
		int z = l.z0() + 21;
		if (!c.touches(l.x0(), z - 2, l.x1(), z + 6)) {
			return;
		}
		for (int k = 0, x = l.x0() + 3; x < l.x1() - 2; x += 6, k++) {
			int h = hash(s, k, 157);
			boolean near = h % 2 == 0;
			int zz = near ? z : z + 3;
			Direction d = near ? Direction.SOUTH : Direction.NORTH;
			if (k % 4 == 1) {
				c.prop(x, Y, z, "pole_base", Direction.EAST);
				for (int y = 1; y < 8; y++) {
					c.prop(x, Y + y, z, "pole", Direction.EAST);
				}
				c.prop(x, Y + 8, z, "pole_cross", Direction.EAST);
				c.prop(x, Y + 5, z, "lamp_head", Direction.SOUTH);
				continue;
			}
			switch (h / 2 % 6) {
				case 0, 1 -> c.prop(x, Y, zz, "pots", d);
				case 2 -> c.prop(x, Y, zz, "scooter", Direction.EAST);
				case 3 -> c.prop(x, Y, zz, "crates_b", d);
				case 4 -> c.prop(x, Y, zz, "trash_bin", d);
				default -> c.prop(x, Y, zz, "boxes", d);
			}
		}
	}
}
