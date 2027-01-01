package kr.rift.world;

import static kr.rift.world.CityPlan.EDGE;
import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayList;
import java.util.List;
import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 항만과 공단. 안벽 크레인, 컨테이너 야적장, 창고, 저장 탱크, 굴뚝. */
final class Harbor {
	private static final int Y = GROUND + 1;
	/** 안벽 끝선. 이 서쪽은 바다. */
	static final int QUAY = Zones.PORT_I0 * PX + 18;
	private static final int Z0 = Zones.PORT_J0 * PZ + EDGE, Z1 = (Zones.PORT_J1 + 1) * PZ - EDGE - 1, X1 = (Zones.PORT_I1 + 1) * PX - EDGE - 1;
	private static final int YARD0 = 28, YARD1 = 148, SHED = 168;
	private static final String[] BOX = {"red", "blue", "green", "yellow", "white", "orange", "blue", "red"};
	private static final BlockState SOLID = Blocks.BARRIER.defaultBlockState();

	private Harbor() {
	}

	static void column(Canvas c, int x, int z) {
		int d = x - QUAY;
		if (d < 0) {
			River.water(c, x, z);
			return;
		}
		boolean lane = d >= 20 && d < YARD0 || d >= YARD1 && d < SHED || d > SHED && (d - SHED) % 74 >= 50 || Math.floorMod(z, 118) < 9 && d >= YARD0;
		// 물이 고인 자리는 크게 이어진 얼룩으로만 둔다
		boolean wet = Dock.inside(x, z) && Zones.noise(x / 9.0, z / 6.0, 191) > 0.69;
		c.set(x, GROUND, z, lane ? "asphalt" : wet ? "quay_wet" : "quay");
		if (d == 4 || d == 19) {
			c.prop(x, Y, z, "mark_rail", Direction.NORTH);
		} else if (lane && (d == 23 || d == YARD1 + 9) && Math.floorMod(z, 8) < 4 && Math.floorMod(z, 118) >= 12) {
			c.prop(x, Y, z, "mark_dash", Direction.NORTH);
		}
	}

	static void build(Canvas c) {
		if (!c.touches(QUAY - 60, Z0 - 60, X1 + 3, Z1 + 60)) {
			return;
		}
		quay(c);
		yard(c);
		arena(c);
		sheds(c);
		// 울타리: 도로를 따라. 나들목은 비운다
		for (int z = Math.max(c.z0, Z0); z <= Math.min(c.z0 + 15, Z1); z++) {
			if (Math.floorMod(z, 118) >= 10 || z < Z0 + 3) {
				fence(c, X1, z, Direction.EAST);
			}
		}
		for (int x = Math.max(c.x0, QUAY + 1); x <= Math.min(c.x0 + 15, X1); x++) {
			fence(c, x, Z0, Direction.NORTH);
			fence(c, x, Z1, Direction.SOUTH);
		}
	}

	private static void fence(Canvas c, int x, int z, Direction d) {
		c.prop(x, Y, z, "chain_fence", d);
		c.prop(x, Y + 1, z, "chain_top", d);
	}

	private static void quay(Canvas c) {
		if (c.touches(QUAY - 2, Z0, QUAY + 3, Z1)) {
			for (int z = Math.max(c.z0, Z0); z <= Math.min(c.z0 + 15, Z1); z++) {
				int m = Math.floorMod(z, 12);
				if (m == 0) {
					c.prop(QUAY + 1, Y, z, "mooring", Direction.WEST);
				} else if (m == 4 || m == 8) {
					c.prop(QUAY, Y, z, "quay_curb", Direction.WEST);
				}
				if (z % 6 == 0) {
					c.prop(QUAY - 1, 63, z, "fender", Direction.WEST);
				}
			}
		}
		int[] berths = {-420, -110, 210};
		for (int k = 0; k < berths.length; k++) {
			int z = berths[k];
			ship(c, QUAY - 12, z, k == 1 ? Direction.SOUTH : Direction.NORTH);
			crane(c, z - 26 - k * 4);
			crane(c, z + 22 + k * 5);
		}
		crane(c, 420);
		crane(c, -260);
		for (int z = Z0 + 30; z < Z1; z += 88) {
			mast(c, QUAY + 24, z);
			mast(c, QUAY + YARD1 + 3, z + 40);
		}
	}

	private static void crane(Canvas c, int z) {
		int x = QUAY + 19;
		c.prop(x, Y, z, "gantry", Direction.WEST);
		// 다리의 부딪힘: 보이지 않는 벽
		for (int side = -7; side <= 7; side += 14) {
			for (int back = 0; back <= 15; back += 15) {
				for (int y = 0; y < 8; y++) {
					solid(c, x - back, Y + y, z + side);
				}
			}
		}
	}

	private static void solid(Canvas c, int x, int y, int z) {
		BlockState s = c.at(x, y, z);
		if (s != null && !(s.getBlock() instanceof kr.rift.block.MeshBlock)) {
			c.set(x, y, z, SOLID);
		}
	}

	private static void ship(Canvas c, int x, int z, Direction bow) {
		if (!c.touches(x - 12, z - 54, x + 12, z + 54)) {
			return;
		}
		c.prop(x, River.WATER + 1, z, "ship", bow);
		int sign = bow == Direction.NORTH ? 1 : -1;
		for (int a = -46; a <= 45; a++) {
			int half = a < -40 ? 4 : a < -33 ? 7 : 8;
			for (int b = -half; b <= half; b++) {
				// 갑판 위를 걸을 수 있게
				solid(c, x + b, River.WATER + 9, z + a * sign);
			}
		}
	}

	private static void mast(Canvas c, int x, int z) {
		for (int y = 0; y < 18; y++) {
			c.prop(x, Y + y, z, "mast", Direction.NORTH);
		}
		c.prop(x, Y + 18, z, "flood_head", Direction.EAST);
		c.set(x, GROUND, z, "concrete");
	}

	/** 컨테이너 하나: 가로 3, 높이 3, 길이 12. 문은 남쪽 끝. */
	private static void container(Canvas c, int x, int y, int z, String color) {
		if (!c.touches(x, z, x + 2, z + 12)) {
			return;
		}
		for (int a = 0; a < 3; a++) {
			for (int b = 0; b < 12; b++) {
				for (int k = 0; k < 3; k++) {
					c.set(x + a, y + k, z + b, "cont_" + color + (k == 0 ? "_b" : k == 2 ? "_t" : ""));
				}
			}
		}
		c.prop(x + 1, y + 1, z + 12, "cont_" + color + "_door", Direction.SOUTH);
	}

	private static void yard(Canvas c) {
		int gx = 0;
		for (int d = YARD0 + 2; d + 14 < YARD1; d += 20, gx++) {
			for (int n = Math.floorDiv(Z0, 14); n * 14 + 13 < Z1; n++) {
				int z = n * 14 + 2, m = Math.floorMod(z, 118);
				if (z < Z0 + 3 || m < 10 || m > 103) {
					continue;
				}
				if (Dock.inside(QUAY + d + 2, z) || !c.touches(QUAY + d, z, QUAY + d + 15, z + 14)) {
					continue;
				}
				double fill = Zones.noise(gx / 1.7, n / 2.3, 161);
				for (int k = 0; k < 4; k++) {
					int h = hash(gx * 4 + k, n, 162), tall = (int) Math.round(fill * 4.4 + 0.3 + h % 3 * 0.5 - (k == 0 || k == 3 ? 0.5 : 0));
					for (int t = 0; t < Math.min(4, tall); t++) {
						container(c, QUAY + d + k * 4 - k, Y + t * 3, z, BOX[hash(h, t / 2, 163) % BOX.length]);
					}
				}
			}
		}
	}

	/** 가장자리의 낮은 더미. {중심에서 떨어진 x, z, 나란히 놓인 수, 층마다 높이} */
	private static final int[][] STACKS = {{-36, -42, 3, 221}, {-36, 26, 2, 12}, {-12, -45, 2, 12}, {6, 31, 3, 132}, {27, -44, 3, 213}, {31, -14, 2, 21}, {30, 22, 3, 231}, {-20, 12, 1, 1}, {14, -24, 1, 1}, {-22, -20, 2, 11}};

	/** 좌초선이 잠든 자리. 컨테이너는 몸을 숨길 만큼만 남기고 가운데를 비운다. */
	private static void arena(Canvas c) {
		if (!c.touches(Dock.X0 - 2, Dock.Z0 - 2, Dock.X1 + 2, Dock.Z1 + 2)) {
			return;
		}
		int cx = (Dock.X0 + Dock.X1) / 2, cz = (Dock.Z0 + Dock.Z1) / 2;
		for (int i = 0; i < STACKS.length; i++) {
			int[] s = STACKS[i];
			for (int k = 0, t = s[3]; k < s[2]; k++, t /= 10) {
				for (int y = 0; y < t % 10; y++) {
					container(c, cx + s[0] + k * 3, Y + y * 3, cz + s[1], BOX[hash(i * 7 + k, y, 192) % BOX.length]);
				}
			}
		}
		// 결정이 뚫고 나온 금
		int[][] scars = {{0, 0}, {-17, -6}, {12, 10}, {-6, 24}, {20, -8}};
		for (int i = 0; i < scars.length; i++) {
			int x = cx + scars[i][0], z = cz + scars[i][1];
			if (i > 0) {
				c.prop(x, Y, z, i % 2 == 0 ? "crystal_small" : "crystal_ground", Direction.from2DDataValue(i & 3));
			}
			for (int k = 0; k < 4; k++) {
				Direction d = Direction.from2DDataValue(k);
				c.prop(x + d.getStepX() * 2, Y, z + d.getStepZ() * 2, "crack_walk" + (i + k) % 3, d);
			}
		}
		c.prop(Dock.HORN.getX(), Y, Dock.HORN.getZ(), "dock_horn", Direction.WEST);
		for (int k = -1; k <= 1; k += 2) {
			c.prop(Dock.HORN.getX(), Y, Dock.HORN.getZ() + k * 3, "jersey", Direction.EAST);
			mast(c, Dock.X0 + 1, cz + k * 36);
			mast(c, Dock.X1 - 1, cz + k * 30);
		}
		int[][] crates = {{-30, -10}, {-28, 20}, {22, 18}, {24, -26}, {2, -38}, {-8, 38}};
		for (int[] k : crates) {
			c.prop(cx + k[0], Y, cz + k[1], "pallet", k[0] % 4 == 0 ? Direction.NORTH : Direction.EAST);
		}
	}

	private static void sheds(Canvas c) {
		int number = 0;
		for (int z = Math.floorDiv(Z0, 118) * 118; z < Z1; z += 118) {
			for (int k = 0; k < 2; k++) {
				int a = z + 14 + k * 53, x = QUAY + SHED + 2;
				if (a < Z0 + 4 || a + 46 > Z1) {
					continue;
				}
				int h = hash(z, k, 164);
				number++;
				Direction west = Direction.WEST;
				warehouse(c.new Frame(x, a, west), 42, 44, 9, h, number == 5 ? "sign_dock" : k == 0 ? "sign_cargo" : "sign_safety");
				if (h % 3 == 0) {
					for (int q = 0; q < 2; q++) {
						tank(c, x + 84, a + 11 + q * 20);
					}
				} else {
					warehouse(c.new Frame(x + 74, a, west), 42, 40, 8, hash(h, 1, 165), "sign_safety");
				}
				apron(c, x, a, h);
			}
		}
	}

	/** 창고 앞 하역장: 트럭과 팔레트. */
	private static void apron(Canvas c, int x, int z, int h) {
		if (!c.touches(x - 18, z, x, z + 44)) {
			return;
		}
		for (int k = 0; k < 4; k++) {
			int q = hash(h, k, 166), zz = z + 5 + k * 10;
			if (q % 3 == 0) {
				c.prop(x - 7, Y, zz, "truck_front", Direction.WEST);
				c.prop(x - 5, Y, zz, "truck_rear", Direction.WEST);
			} else if (q % 3 == 1) {
				c.prop(x - 2, Y, zz + 3, "pallet", Direction.WEST);
				c.prop(x - 4, Y, zz + 4, "pallet", Direction.NORTH);
			}
		}
	}

	static void tank(Canvas c, int x, int z) {
		if (!c.touches(x - 9, z - 9, x + 9, z + 9)) {
			return;
		}
		cylinder(c, x, z, 6.2, 9);
		c.prop(x, Y, z, "tank", Direction.NORTH);
		for (int a = -8; a <= 8; a++) {
			for (int b = -8; b <= 8; b++) {
				if (Math.max(Math.abs(a), Math.abs(b)) == 8) {
					c.set(x + a, Y, z + b, "concrete_low");
				}
			}
		}
	}

	private static void cylinder(Canvas c, int x, int z, double r, int h) {
		int n = (int) Math.ceil(r);
		for (int a = -n; a <= n; a++) {
			for (int b = -n; b <= n; b++) {
				double d = Math.hypot(a, b);
				if (d <= r && d > r - 1.5) {
					for (int y = 0; y < h; y++) {
						solid(c, x + a, Y + y, z + b);
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- 창고와 공장

	private static final String[] SKIN = {"sheet_grey", "sheet_grey", "sheet_rust", "sheet_green"}, LID = {"sheet_roof", "sheet_blue", "sheet_roof", "sheet_green"};

	/** 박공지붕 골판 창고. 속은 트여 있고 정면과 옆에 셔터가 있다. */
	static void warehouse(Frame f, int w, int dep, int tall, int h, String sign) {
		if (!f.touches(-3, -4, w + 3, dep + 3)) {
			return;
		}
		String skin = SKIN[h % SKIN.length], lid = LID[h / 4 % LID.length];
		for (int u = 0; u < w; u++) {
			int rise = Math.min(u, w - 1 - u) / 2;               // 두 칸에 반 칸씩 오른다
			int top = Y + tall + rise / 2;
			boolean half = rise % 2 == 1;
			for (int v = 0; v < dep; v++) {
				boolean gable = v == 0 || v == dep - 1, side = u == 0 || u == w - 1;
				f.set(u, GROUND, v, "quay");
				if (gable || side) {
					for (int y = Y; y < top; y++) {
						int k = y - Y;
						boolean pane = k == tall - 3 && (side ? v % 8 >= 2 && v % 8 < 6 : u % 8 >= 2 && u % 8 < 6);
						if (pane) {
							Direction out = side ? u == 0 ? f.right.getOpposite() : f.right : v == 0 ? f.front : f.in;
							int m = (side ? v : u) % 8;
							boolean a = m == 2 || m == 4, b = m == 3 || m == 5;
							boolean flip = side ? u == 0 : v != 0;
							f.set(u, y, v, Canvas.pane("window_dark_frame", out, hash(h, m > 3 ? u + v : 3, 171) % 6 == 0, flip ? b : a, flip ? a : b, true, true));
						} else {
							f.set(u, y, v, k == 0 ? "concrete" : skin);
						}
					}
				} else if (u % 10 == 4 && v % 12 == 6) {
					f.prop(u, top - 1, v, "steel_beam", f.right);
				}
				// 지붕: 채광판 두 줄
				boolean sky = rise > 2 && rise < 5 && v % 12 > 4 && v % 12 < 10;
				if (half) {
					f.set(u, top, v, lid);
				}
				f.set(u, half ? top + 1 : top, v, half ? lid + "_low" : lid);
				if (!half) {
					f.set(u, top, v, sky ? "tile_white" : lid);
				}
			}
			if (u == w / 2) {
				for (int v = 6; v < dep; v += 12) {
					f.prop(u, top + (half ? 2 : 1), v, "roof_vent", f.front);
				}
			}
		}
		// 셔터 문: 반은 열려 있다
		for (int k = 0, u = 5; u + 5 < w; u += 12, k++) {
			door(f, u, h >> k, k);
		}
		if (sign != null) {
			f.prop(w / 2, Y + tall + 1, -1, sign, f.front);
		}
		// 안: 줄지은 팔레트와 조명
		for (int v = 7; v < dep - 3; v += 6) {
			for (int u = 4; u < w - 3; u += 5) {
				int q = hash(h + u, v, 172);
				if (u > 14 && u < 20) {
					continue;
				}
				if (q % 3 != 0) {
					f.prop(u, Y, v, q % 7 == 0 ? "boxes_tall" : "pallet", q % 2 == 0 ? f.front : f.right);
				}
			}
			if (v % 12 == 7) {
				f.set(w / 2, Y + tall + w / 8 - 2, v, "light_panel");
			}
		}
		// 정면 물받이와 외부 계단
		for (int y = 0; y < tall; y++) {
			f.prop(1, Y + y, -1, "drain_pipe", f.front);
			f.prop(w - 2, Y + y, -1, "drain_pipe", f.front);
		}
	}

	private static void door(Frame f, int u, int h, int k) {
		boolean open = h % 2 == 0;
		for (int a = 0; a < 5; a++) {
			for (int y = 0; y < 5; y++) {
				if (open && y < 4) {
					f.set(u + a, Y + y, 0, Blocks.AIR.defaultBlockState());
				} else {
					f.prop(u + a, Y + y, 0, "shutter", f.front);
				}
			}
		}
		f.prop(u + 2, Y + 6, -1, "lamp_head", f.front);
		for (int a = -1; a < 6; a++) {
			f.prop(u + a, Y + 5, -1, "awning_stripe", f.front);
		}
		f.prop(u - 1, Y, -1, "bollard", f.front);
		f.prop(u + 5, Y, -1, "bollard", f.front);
	}

	// ---------------------------------------------------------------- 공단 필지

	static void plantColumn(Canvas c, Zones.Lot l, int x, int z) {
		boolean rim = x == l.x0() || x == l.x1() || z == l.z0() || z == l.z1();
		c.set(x, GROUND, z, rim ? "concrete" : hash(Math.floorDiv(x, 9), Math.floorDiv(z, 7), 181) % 6 == 0 ? "asphalt_patch" : "asphalt");
	}

	/** 14 × 12 빈터 하나의 쓰임. */
	private static void patch(Canvas c, int x, int z, int h) {
		if (!c.touches(x - 2, z - 2, x + 17, z + 15)) {
			return;
		}
		switch (h % 5) {
			case 0 -> {
				for (int k = 0; k < 4; k++) {
					for (int t = 0; t < 1 + hash(h, k, 185) % 3; t++) {
						container(c, x + k * 3, Y + t * 3, z, BOX[hash(h, k + t * 5, 186) % BOX.length]);
					}
				}
			}
			case 1 -> {
				for (int k = 0; k < 5; k++) {
					for (int a = 0; a < 4; a++) {
						c.prop(x + k * 3, Y, z + 2 + a, "mark_park", Direction.NORTH);
					}
					if (hash(h, k, 187) % 3 != 0) {
						String car = "car_" + new String[] {"white", "silver", "blue"}[hash(h, k, 188) % 3];
						c.prop(x + 1 + k * 3, Y, z + 3, car + "_front", Direction.NORTH);
						c.prop(x + 1 + k * 3, Y, z + 5, car + "_rear", Direction.NORTH);
					}
				}
			}
			case 2 -> {
				for (int k = 0; k < 2; k++) {
					c.prop(x + 4, Y, z + 3 + k * 5, "truck_front", Direction.WEST);
					c.prop(x + 6, Y, z + 3 + k * 5, "truck_rear", Direction.WEST);
				}
				c.prop(x + 11, Y, z + 4, "dumpster", Direction.WEST);
				c.prop(x + 11, Y, z + 7, "dumpster", Direction.WEST);
			}
			case 3 -> {
				for (int a = 0; a < 4; a++) {
					for (int b = 0; b < 3; b++) {
						if (hash(h + a, b, 189) % 4 != 0) {
							c.prop(x + 2 + a * 3, Y, z + 2 + b * 3, "pallet", (a + b) % 2 == 0 ? Direction.NORTH : Direction.EAST);
						}
					}
				}
			}
			default -> {
				// 자재 더미: 반 칸씩 줄여 쌓은 모래
				for (int a = 0; a < 12; a++) {
					for (int b = 0; b < 10; b++) {
						int e = Math.min(Math.min(a, 11 - a), Math.min(b, 9 - b)) + (a == 0 || a == 11 ? b == 0 || b == 9 ? -1 : 0 : 0);
						for (int y = 0; y <= e / 2 && e >= 0; y++) {
							c.set(x + a, Y + y, z + b, y == e / 2 && e % 2 == 0 ? "sand_low" : "sand");
						}
					}
				}
				c.prop(x + 13, Y, z + 2, "jersey", Direction.EAST);
				c.prop(x + 13, Y, z + 3, "jersey", Direction.EAST);
			}
		}
	}

	static void plant(Canvas c, Zones.Lot l) {
		if (!c.touches(l.x0() - 3, l.z0() - 3, l.x1() + 3, l.z1() + 3)) {
			return;
		}
		int s = l.seed(), w = l.x1() - l.x0() + 1, d = l.z1() - l.z0() + 1, gate = l.x0() + w / 2;
		boolean chimney = s % 3 == 0 && l.w() >= 2;
		// 남쪽 길을 보는 공장동을 폭에 맞춰 나란히
		List<int[]> used = new ArrayList<>();
		used.add(new int[] {gate - 6, l.z1() - 13, gate + 6, l.z1()});
		int yard = 14, x = l.x0() + 4, n = 0;
		while (x + 20 < l.x1()) {
			int h = hash(s, n, 182), bw = 26 + h % 4 * 4;
			if (l.x1() - 4 - (x + bw) < 24) {
				bw = l.x1() - 4 - x;
			}
			if (chimney && n == 1) {
				bw = Math.min(34, bw);
				used.add(new int[] {x, l.z0(), x + bw, l.z0() + (l.h() > 1 ? 54 : 18)});
				int z = l.z1() - yard, depth = Math.min(44, z - l.z0() - (l.h() > 1 ? 56 : 18));
				if (depth >= 10) {
					warehouse(c.new Frame(x, z, Direction.SOUTH), bw, depth, 9, h, null);
					used.add(new int[] {x, z - depth, x + bw, z + 2});
				}
				for (int k = 0; k < 2; k++) {
					int cx = x + 10 + k * 14, cz = l.z0() + 12;
					cylinder(c, cx, cz, 2.2, 20);
					c.prop(cx, Y, cz, "chimney", Direction.NORTH);
				}
				for (int k = 0; k < 2 && l.h() > 1; k++) {
					tank(c, x + 10 + k * 18, l.z0() + 42);
				}
			} else if (bw >= 20) {
				bw = Math.min(bw, 46);
				int rows = d > 70 ? 2 : 1, depth = rows == 2 ? 40 : d - yard - 5;
				for (int r = 0; r < rows; r++) {
					int z = l.z1() - yard - r * (depth + 14);
					if (z - depth > l.z0() + 1) {
						used.add(new int[] {x, z - depth, x + bw, z + 2});
						warehouse(c.new Frame(x, z, Direction.SOUTH), bw, depth, 7 + h % 3, hash(h, r, 183), n == 0 && r == 0 ? "sign_safety" : null);
					}
				}
			}
			x += bw + 7;
			n++;
		}
		// 건물 사이 빈터: 야적, 주차, 적재물로 채운다
		for (int a = 0, px = l.x0() + 3; px + 14 < l.x1(); px += 16, a++) {
			for (int b = 0, pz = l.z0() + 3; pz + 11 < l.z1(); pz += 13, b++) {
				int x0 = px, z0 = pz;
				if (used.stream().noneMatch(r -> x0 <= r[2] && x0 + 14 >= r[0] && z0 <= r[3] && z0 + 11 >= r[1])) {
					patch(c, px, pz, hash(s + a, b, 184));
					used.add(new int[] {x0, z0, x0 + 14, z0 + 11});
				}
			}
		}
		for (int a = 0, px = l.x0() + 3; px + 6 < l.x1(); px += 7, a++) {
			for (int b = 0, pz = l.z0() + 3; pz + 5 < l.z1(); pz += 6, b++) {
				int x0 = px, z0 = pz, h = hash(s + a, b, 190);
				if (h % 4 == 0 || used.stream().anyMatch(r -> x0 <= r[2] && x0 + 5 >= r[0] && z0 <= r[3] && z0 + 4 >= r[1])) {
					continue;
				}
				Direction face = Direction.from2DDataValue(h / 8 & 3);
				switch (h / 32 % 5) {
					case 0 -> {
						c.prop(px + 3, Y, pz + 1, "truck_front", Direction.NORTH);
						c.prop(px + 3, Y, pz + 3, "truck_rear", Direction.NORTH);
					}
					case 1 -> c.prop(px + 2, Y, pz + 2, "dumpster", face);
					case 2 -> c.prop(px + 2, Y, pz + 2, "crates_a", face);
					default -> {
						c.prop(px + 1, Y, pz + 1, "pallet", face);
						c.prop(px + 4, Y, pz + 2, "pallet", face.getClockWise());
					}
				}
			}
		}
		for (int a = Math.max(c.x0, l.x0()); a <= Math.min(c.x0 + 15, l.x1()); a++) {
			fence(c, a, l.z0(), Direction.NORTH);
			if (Math.abs(a - gate) > 5) {
				fence(c, a, l.z1(), Direction.SOUTH);
			}
		}
		for (int b = Math.max(c.z0, l.z0() + 1); b <= Math.min(c.z0 + 15, l.z1() - 1); b++) {
			fence(c, l.x0(), b, Direction.WEST);
			fence(c, l.x1(), b, Direction.EAST);
		}
	}
}
