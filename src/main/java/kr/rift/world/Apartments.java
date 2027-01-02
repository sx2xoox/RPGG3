package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayList;
import java.util.List;
import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** 아파트 단지. 남향 판상형 동을 줄지어 세우고, 사이에 주차장·놀이터·녹지를, 길가에 상가를 둔다. */
final class Apartments {
	private static final int Y = GROUND + 1, DEP = 12, PITCH = 41;
	/** 세대-계단실-세대 한 묶음의 폭. */
	static final int UNIT = 21;

	private Apartments() {
	}

	/** 단지마다 하나씩 갖는 도장 배색. */
	private record Paint(String wall, String side, String base, String accent) {
	}

	private static final Paint[] PAINTS = {
		new Paint("apt_white", "apt_rib", "apt_brown", "apt_ochre"), new Paint("apt_beige", "apt_beige", "apt_brown", "apt_white"),
		new Paint("apt_white", "apt_blue", "apt_blue", "apt_blue"), new Paint("apt_grey", "apt_rib", "apt_blue", "apt_ochre"),
		new Paint("apt_white", "apt_green", "apt_green", "apt_beige"), new Paint("apt_grey", "apt_white", "apt_brown", "apt_green"),
	};

	/** 단지 가운데를 남북으로 지나는 진입로의 x. 폭 6 (x-3..x+2). */
	static int gate(Zones.Lot l) {
		int m = (l.x0() + l.x1()) / 2;
		return m + l.seed() % 9 - 4;
	}

	/** 동서 도로를 따라 가로수나 차를 두면 안 되는 진입로 앞인가. */
	static boolean gateNear(int x, int i, int j) {
		Zones.Lot a = Zones.lot(i, j), b = Zones.lot(i, j - 1);
		return a.zone() == Zones.Zone.APT && a.j() == j && Math.abs(x - gate(a)) < 8 || b.zone() == Zones.Zone.APT && b.j() + b.h() == j && Math.abs(x - gate(b)) < 8;
	}

	private static int rows(Zones.Lot l) {
		return Math.max(1, (l.z1() - l.z0() - 24) / PITCH);
	}

	static void column(Canvas c, Zones.Lot l, int x, int z) {
		int g = gate(l), dx = x - g;
		String top;
		if (dx >= -3 && dx < 3) {
			top = "asphalt";
		} else if (dx == -4 || dx == 3) {
			top = "curb";
		} else if (dx == -5 || dx == -6 || dx == 4 || dx == 5) {
			top = "paving";
		} else {
			top = "turf";
			for (int r = 0; r < rows(l); r++) {
				int v = z - front(l, r);             // 동 남쪽 벽에서 남쪽으로
				if (v >= 5 && v <= 20) {
					top = v == 5 || v == 20 ? "curb" : play(l, r, x) ? v < 8 || v > 17 ? "paving" : "sand" : "asphalt";
				} else if (v < -DEP && v >= -DEP - 3) {
					top = "paving";                    // 현관 앞길
				} else if (v == 3 || v == 4 || v == 21) {
					top = v == 4 ? "paving" : "turf";
				}
			}
		}
		if (top.equals("turf") && Math.abs(dx) > 8 && (x == l.x0() + 1 || x == l.x1() - 1 || z == l.z0() + 1 || z == l.z1() - 1)) {
			c.set(x, Y, z, "hedge");
		}
		if (x == l.x0() || x == l.x1() || z == l.z0() || z == l.z1()) {
			top = dx >= -3 && dx < 3 ? "asphalt" : "concrete";
		}
		c.set(x, GROUND, z, top);
	}

	/** r 번째 줄 동들의 남쪽 벽 z. */
	private static int front(Zones.Lot l, int r) {
		int n = rows(l), spare = l.z1() - l.z0() - 24 - n * PITCH;
		return l.z0() + 17 + DEP + r * (PITCH + Math.max(0, spare) / n);
	}

	private static boolean play(Zones.Lot l, int r, int x) {
		int s = l.seed(), row = s % rows(l);
		boolean right = s / 7 % 2 == 0;
		int g = gate(l);
		return r == row && (right ? x > g + 8 && x < g + 40 : x < g - 9 && x > g - 41);
	}

	/** 동 하나. (x, z) 는 남쪽 벽의 서쪽 끝, row 와 half 는 단지 안의 자리. */
	record Tower(int x, int z, int units, int floors, int number, int seed, int row, int half) {
	}

	static List<Tower> towers(Zones.Lot l) {
		List<Tower> out = new ArrayList<>();
		int s = l.seed(), g = gate(l), number = 100 * (1 + s % 3) + 1, base = 10 + s / 11 % 5;
		for (int r = 0; r < rows(l); r++) {
			int z = front(l, r);
			for (int half = 0; half < 2; half++) {
				int a = half == 0 ? l.x0() + 6 : g + 9, b = half == 0 ? g - 10 : l.x1() - 6;
				int room = b - a + 1, h = hash(s, r * 2 + half, 121);
				// 남는 길이에 맞춰 두세 묶음짜리 동으로 채운다
				int n = room / (UNIT * 2 + 1) >= 2 ? 2 : 1;
				int gap = 11, each = (room - gap * (n - 1)) / n;
				for (int k = 0; k < n; k++) {
					int units = Math.min(3, (each - 1) / UNIT);
					if (units == 0) {
						continue;
					}
					if (units > 1 && hash(h, k, 122) % 5 == 0) {
						units--;
					}
					int w = units * UNIT + 1, x = a + k * (each + gap) + (each - w) * (hash(h, k, 123) % 3) / 2;
					int floors = base + hash(h, k, 124) % 3 - (r == rows(l) - 1 ? 1 : 0);
					out.add(new Tower(x, z, units, floors, number++, hash(h, k, 125), r, half));
				}
			}
		}
		return out;
	}

	static void build(Canvas c, Zones.Lot l) {
		if (!c.touches(l.x0() - 6, l.z0() - 6, l.x1() + 6, l.z1() + 6)) {
			return;
		}
		int s = l.seed(), g = gate(l);
		Paint p = PAINTS[s / 5 % PAINTS.length];
		List<Tower> towers = towers(l);
		boolean lived = Flats.lots().contains(l);
		for (int r = 0; r < rows(l); r++) {
			int z = front(l, r);
			for (int half = 0; half < 2; half++) {
				for (Tower t : towers) {
					if (t.row == r && t.half == half) {
						Frame f = c.new Frame(t.x, t.z, Direction.SOUTH);
						tower(f, t.units, t.floors, p, t.number, t.seed);
						if (lived && f.touches(-3, -3, t.units * UNIT + 4, DEP + 4)) {
							Flats.build(c, f, t);
						}
					}
				}
				yard(c, l, r, half == 0 ? l.x0() + 6 : g + 9, half == 0 ? g - 10 : l.x1() - 6, z, hash(s, r * 2 + half, 121));
			}
		}
		edge(c, l, g, s);
		belt(c, l, g);
		// 길가 상가: 남쪽 길을 보는 단층 건물. 마지막 줄 앞 녹지에 들어간다
		int sz = l.z1() - 1;
		if (sz - front(l, rows(l) - 1) >= 22 + 11 && l.x1() - g > 50) {
			Buildings.strip(c.new Frame(g + 14, sz, Direction.SOUTH), Math.min(34, l.x1() - g - 20), 10, hash(s, 9, 126));
		}
	}

	// ---------------------------------------------------------------- 동

	private static void tower(Frame f, int units, int floors, Paint p, int number, int h) {
		int w = units * UNIT + 1, top = Y + floors * 3;
		if (!f.touches(-3, -3, w + 3, DEP + 4)) {
			return;
		}
		for (int y = Y; y < top; y++) {
			int k = (y - Y) / 3;
			String wall = k < 2 ? p.base : p.wall, side = k < 2 ? p.base : p.side;
			for (int u = 0; u < w; u++) {
				int m = u % UNIT;
				boolean core = m >= 9 && m <= 12, end = u == 0 || u == w - 1;
				// 세대는 한 칸 나오고 계단실은 들어간다
				f.set(u, y, core ? 2 : 1, end ? side : wall);
				if (!core && m != 0 || end) {
					f.set(u, y, 0, end ? side : wall);
				}
				f.set(u, y, DEP - 1, end ? side : wall);
				if ((y - Y) % 3 == 2 && !end) {
					for (int v = 2; v < DEP - 1; v++) {
						f.set(u, y, v, "concrete");
					}
				}
			}
			for (int v = 0; v < DEP; v++) {
				f.set(0, y, v, side);
				f.set(w - 1, y, v, side);
			}
		}
		for (int k = 0; k < floors; k++) {
			int y = Y + k * 3;
			for (int q = 0; q < units; q++) {
				int o = q * UNIT;
				for (int side = 0; side < 2; side++) {
					int b = side == 0 ? o + 1 : o + 13;               // 세대 폭 8
					boolean lit = hash(h + k, q * 2 + side, 131) % 100 < 34;
					int bal = side == 0 ? b + 3 : b, room = side == 0 ? b : b + 6;
					window(f, bal, y, 0, 5, 2, lit);                 // 거실 발코니
					for (int u = bal; u < bal + 5; u++) {
						f.prop(u, y, -1, "balcony_rail", f.front);
					}
					window(f, room, y + 1, 0, 2, 1, hash(h + k, q * 2 + side, 132) % 100 < 20);
					if (hash(h, k * 9 + q * 2 + side, 133) % 3 != 0) {
						f.prop(side == 0 ? b + 1 : b + 6, y, -1, "ac_unit", f.front);
					}
					// 북쪽: 작은 방 창
					Frame r = f.turned(w - 1, DEP - 1, f.in);
					int ru = w - 1 - (b + 5);
					window(r, ru, y + 1, 0, 2, 1, hash(h + k, q * 2 + side, 134) % 4 == 0);
					window(r, ru + 4, y + 1, 0, 2, 1, hash(h + k, q * 2 + side, 135) % 5 == 0);
				}
				window(f, o + 10, y + 1, 2, 2, 1, k % 3 == 1);        // 계단실
			}
		}
		// 현관: 북쪽
		Frame r = f.turned(w - 1, DEP - 1, f.in);
		for (int q = 0; q < units; q++) {
			int u = w - 1 - (q * UNIT + 11);
			for (int y = 0; y < 3; y++) {
				r.set(u, Y + y, 0, Canvas.pane("shop_glass", r.front, true, true, false, y == 2, y == 0));
				r.set(u + 1, Y + y, 0, Canvas.pane("shop_glass", r.front, true, false, true, y == 2, y == 0));
			}
			// 공동 현관 안쪽: 타일 바닥과 벽
			r.fill(u - 1, GROUND, 1, u + 2, GROUND, 3, "home_tile");
			r.fill(u - 1, Y, 1, u - 1, Y + 2, 3, "home_wall");
			r.fill(u + 2, Y, 1, u + 2, Y + 2, 3, "home_wall");
			r.fill(u, Y, 3, u + 1, Y + 2, 3, "home_wall");
			r.set(u, Y + 3, 1, "light_panel");
			r.fill(u - 1, Y + 3, -2, u + 2, Y + 3, -1, "concrete");
			r.prop(u - 2, Y, -1, "planter", r.front);
			for (int y = Y; y < top; y++) {
				r.prop(u + 6, y, -1, y == Y + 1 ? "gas_meter" : "drain_pipe", r.front);
			}
		}
		// 옥상
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < DEP; v++) {
				int m = u % UNIT;
				boolean core = m >= 9 && m <= 12, out = v == 0 && core && u > 0 && u < w - 1;
				if (out) {
					continue;
				}
				boolean rim = u == 0 || v == 0 || u == w - 1 || v == DEP - 1 || v == 1 && core;
				f.set(u, top, v, rim ? "concrete" : "roof_green");
				if (rim) {
					f.set(u, top + 1, v, p.wall);
				}
			}
		}
		for (int q = 0; q < units; q++) {
			int o = q * UNIT;
			f.fill(o + 9, top + 1, 2, o + 12, top + 4, 7, p.wall);
			f.fill(o + 9, top + 5, 2, o + 12, top + 5, 7, "concrete");
			window(f, o + 10, top + 2, 2, 2, 1, hash(h, q, 136) % 2 == 0);
			f.prop(o + 10, top + 6, 4, "antenna", f.front);
			if (q == units / 2) {
				f.prop(o + 3, top + 1, 5, "dish", f.front);
			}
			if (hash(h, q, 137) % 2 == 0) {
				f.prop(o + 16, top + 1, 6, h % 2 == 0 ? "water_tank_blue" : "water_tank_yellow", Direction.NORTH);
			}
		}
		// 양 측벽의 동 번호와 색 띠
		for (int s = 0; s < 2; s++) {
			Frame g = s == 0 ? f.turned(0, DEP - 1, f.right.getOpposite()) : f.turned(w - 1, 0, f.right);
			int y = top - 6;
			g.prop(3, y, -1, "num_" + number / 100, g.front);
			g.prop(5, y, -1, "num_" + number / 10 % 10, g.front);
			g.prop(7, y, -1, "num_" + number % 10, g.front);
			g.fill(4, y - 8, 0, 5, y - 5, 0, p.accent);
			g.fill(7, y - 8, 0, 8, y - 5, 0, p.accent);
			for (int k = 3; k < floors - 5; k++) {
				window(g, 5, Y + k * 3 + 1, 0, 1, 1, hash(h + s, k, 138) % 4 == 0);
			}
		}
	}

	private static void window(Frame f, int u, int y, int v, int w, int h, boolean lit) {
		for (int i = 0; i < w; i++) {
			for (int k = 0; k < h; k++) {
				f.set(u + i, y + k, v, Canvas.pane("window_white_frame", f.front, lit, i == 0 || i == 3, i == w - 1 || i == 2 && w > 3, k == h - 1, k == 0));
			}
		}
	}

	// ---------------------------------------------------------------- 마당

	private static void yard(Canvas c, Zones.Lot l, int r, int a, int b, int z, int h) {
		if (!c.touches(a - 6, z - DEP - 8, b + 6, z + 30)) {
			return;
		}
		Direction n = Direction.NORTH, s = Direction.SOUTH;
		// 화단
		for (int x = a; x <= b; x++) {
			int k = Math.floorMod(x - a, 13);
			if (k < 9) {
				c.set(x, Y, z + 3, "hedge");
			}
			if (k == 11) {
				tree(c, x, z + 2, hash(x, z, 141));
			}
		}
		// 주차 구획: 폭 2.5m 대신 3칸, 앞뒤 두 줄. 가운데 여섯 칸이 차로
		String[] colors = {"white", "silver", "blue"};
		for (int x = a; x + 2 <= b; x += 3) {
			if (play(l, r, x) || play(l, r, x + 2) || play(l, r, x + 4)) {
				continue;
			}
			for (int side = 0; side < 2; side++) {
				int near = side == 0 ? z + 6 : z + 19, in = side == 0 ? 1 : -1, q = hash(x, near, 142);
				for (int k = 0; k < 4; k++) {
					c.prop(x, Y, near + in * k, "mark_park", side == 0 ? n : n);
				}
				c.prop(x + 1, Y, near, "wheel_stop", s);
				if (q % 100 < 42) {
					Direction d = q / 100 % 4 == 0 ? side == 0 ? s : n : side == 0 ? n : s;
					int front = d == (side == 0 ? n : s) ? near + in : near + in * 3;
					String car = q % 23 == 0 ? "truck" : "car_" + colors[q / 7 % 3];
					c.prop(x + 1, Y, front, car + "_front", d);
					c.prop(x + 1, Y, front + (d == n ? 2 : -2), car + "_rear", d);
				}
			}
		}
		for (int x = a + 7; x < b; x += 24) {
			lamp(c, x, z + 21, n);
			c.prop(x + 9, Y, z + 4, "bench", s);
			tree(c, x + 6, z + 23, hash(x, z, 143));
			tree(c, x + 14, z + 24, hash(x, z, 144));
		}
		// 동 뒤편: 현관 앞길 옆 자전거와 나무
		for (int x = a + 4; x < b - 2; x += 17) {
			int q = hash(x, z, 145), zz = z - DEP - 5;
			if (q % 3 == 0) {
				c.prop(x, Y, z - DEP - 4, "bikes", n);
			} else {
				tree(c, x, zz, q);
			}
			if (q % 4 == 1) {
				c.prop(x + 6, Y, z - DEP - 4, "trash_bin", s);
			}
		}
		int g = gate(l), row = l.seed() % rows(l);
		if (r == row && (l.seed() / 7 % 2 == 0) == (a > g)) {
			int x = l.seed() / 7 % 2 == 0 ? g + 9 : g - 40;
			c.prop(x + 7, Y, z + 13, "play_tower", n);
			c.prop(x + 17, Y, z + 12, "swing", n);
			c.prop(x + 25, Y, z + 12, "seesaw", Direction.EAST);
			for (int k = 0; k < 3; k++) {
				c.prop(x + 5 + k * 10, Y, z + 7, "bench", s);
				c.prop(x + 1 + k * 13, Y, z + 18, "park_pole", n);
				c.prop(x + 1 + k * 13, Y + 1, z + 18, "park_pole", n);
				c.prop(x + 1 + k * 13, Y + 2, z + 18, "park_lamp", n);
			}
		}
	}

	private static void tree(Canvas c, int x, int z, int h) {
		if (h % 5 < 2) {
			Trees.ginkgo(c, x, Y, z, h);
		} else {
			Trees.round(c, x, Y, z, h);
		}
	}

	private static void lamp(Canvas c, int x, int z, Direction d) {
		for (int y = 0; y < 5; y++) {
			c.prop(x, Y + y, z, y == 0 ? "lamp_base" : "lamp_pole", d);
		}
		c.prop(x, Y + 5, z, "lamp_head", d);
	}

	/** 단지 둘레의 울타리와 남북 출입구. */
	private static void edge(Canvas c, Zones.Lot l, int g, int s) {
		for (int x = Math.max(c.x0, l.x0()); x <= Math.min(c.x0 + 15, l.x1()); x++) {
			if (Math.abs(x - g + 0.5) > 6) {
				fence(c, x, l.z0(), Direction.NORTH);
				if (l.z1() - 1 - front(l, rows(l) - 1) < 33 || l.x1() - g <= 50 || x < g + 13 || x > g + 14 + Math.min(34, l.x1() - g - 20)) {
					fence(c, x, l.z1(), Direction.SOUTH);
				}
			}
		}
		for (int z = Math.max(c.z0, l.z0() + 1); z <= Math.min(c.z0 + 15, l.z1() - 1); z++) {
			fence(c, l.x0(), z, Direction.WEST);
			fence(c, l.x1(), z, Direction.EAST);
		}
		for (int side = 0; side < 2; side++) {
			boolean south = side == 0;
			int z = south ? l.z1() : l.z0(), in = south ? -1 : 1;
			Direction out = south ? Direction.SOUTH : Direction.NORTH;
			for (int x = g - 3; x < g + 3; x++) {
				for (int k = 1; k <= 4; k++) {
					c.set(x, GROUND, z - in * k, "asphalt");
				}
			}
			// 드나드는 차로마다 차단기 하나
			c.prop(g, Y, z + in * 4, "gate_bar", out);
			c.prop(g, Y, z + in * 5, "ticket_post", out);
			if (south) {
				guard(c.new Frame(g - 11, z - 3, Direction.EAST));
			}
			for (int k = 0; k < 6; k++) {
				c.prop(g - 3 + k, Y, z + in * 7, "speed_bump", out);
			}
		}
	}

	/** 울타리 안쪽을 따라 도는 생울타리와 나무. */
	private static void belt(Canvas c, Zones.Lot l, int g) {
		for (int k = 0, x = l.x0() + 3; x < l.x1() - 2; x += 7, k++) {
			for (int z : new int[] {l.z0() + 3, l.z1() - 3}) {
				int h = hash(x, z, 146);
				boolean shops = z > l.z0() + 3 && l.x1() - g > 50 && x > g + 10 && x < g + 52;
				if (Math.abs(x - g) > 13 && !shops) {
					tree(c, x + h % 3, z, h);
				}
			}
		}
		for (int z = l.z0() + 9; z < l.z1() - 8; z += 8) {
			tree(c, l.x0() + 3, z + hash(z, 1, 147) % 3, hash(z, l.i(), 148));
			tree(c, l.x1() - 3, z + hash(z, 2, 147) % 3, hash(z, l.i(), 149));
		}
	}

	private static void fence(Canvas c, int x, int z, Direction d) {
		c.prop(x, Y, z, "guard_fence", d);
	}

	private static void guard(Frame f) {
		// 정면 4 × 깊이 4 의 작은 경비실. 진입로를 본다
		for (int u = 0; u < 5; u++) {
			for (int v = 0; v < 4; v++) {
				boolean rim = u == 0 || u == 4 || v == 0 || v == 3;
				f.set(u, GROUND, v, "concrete");
				for (int y = 0; y < 3; y++) {
					if (rim) {
						f.set(u, Y + y, v, v == 0 && u > 0 && u < 4 && y == 1 ? Canvas.pane("window_dark_frame", f.front, true, u == 1, u == 3, true, true) : Canvas.block(y == 0 ? "apt_brown" : "plaster_white"));
					} else {
						f.set(u, Y + y, v, Blocks.AIR.defaultBlockState());
					}
				}
				f.set(u, Y + 3, v, "concrete");
				f.set(u, Y + 4, v, "concrete_dark");
			}
		}
		f.prop(2, Y + 2, -1, "sign_guard", f.front);
		f.prop(5, Y, 2, "ac_unit", f.right);
	}
}
