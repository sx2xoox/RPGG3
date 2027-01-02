package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.HALF;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 한강. 물길, 계단 호안, 자전거길과 둔치, 그리고 모양이 다른 다리 다섯. */
final class River {
	static final int WATER = Ferry.WATER, BED = 50;
	static final int TOP = Zones.RIVER_J0 * PZ, END = (Zones.RIVER_J1 + 1) * PZ;
	private static final int Y = GROUND + 1, RAMP = 21, DECK = 74, RUN = (DECK - GROUND) * 8;

	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private River() {
	}

	private static double middle(int x) {
		return Ferry.middle(x);
	}

	/** 물가에서 뭍 쪽으로의 거리. 음수면 물. */
	private static int shore(int x, int z) {
		return (int) Math.floor(Math.abs(z - middle(x)) - 86);
	}

	/** 가까운 낚시 자리의 도구함. */
	static net.minecraft.core.BlockPos spot(int s, boolean north) {
		int x = s * PX + 35;
		return Zones.cell(s, Zones.RIVER_J0) != Zones.Zone.RIVER || use(s, north) != 0 || underBridge(x + 1) ? null : new net.minecraft.core.BlockPos(x, 62, line(x + 1, north, 2));
	}

	private static int seg(int x) {
		return Math.floorDiv(x, PX);
	}

	/** 한 구간(72m)의 둔치 쓰임새. 0 계단 광장, 1 편의점, 2 놀이터, 3 숲, 4 잔디, 5 선착장 */
	private static int use(int s, boolean north) {
		// 사장교가 보이는 낚시 자리와 그 옆 편의점
		if (north && (s == -2 || s == -1)) {
			return s + 2;
		}
		return Ferry.at(s, north) != null ? 5 : hash(s, north ? 1 : 2, 91) % 5;
	}

	static void column(Canvas c, int x, int z) {
		int d = shore(x, z);
		boolean north = z < 832;
		int s = seg(x), u = x - s * PX, use = use(s, north), h = hash(x, z, 92);
		for (int y = 62; y < GROUND; y++) {
			c.set(x, y, z, AIR);
		}
		if (use == 5 && d <= 5 && quay(c, Ferry.at(s, north), x, z)) {
			return;
		}
		if (d < 0) {
			water(c, x, z);
			return;
		}
		boolean stairs = use == 5 && u >= 12 && u < 60 || use == 0 && u >= 16 && u < 56 || use == 1 && u >= 28 && u < 44;
		if (d <= 5) {
			c.set(x, 61, z, "granite");
			if (d == 0 && !(use == 0 && u >= 30 && u < 42)) {
				c.prop(x, 62, z, "guard_fence", north ? Direction.SOUTH : Direction.NORTH);
			}
			return;
		}
		if (d <= 11) {
			int k = d - 5;
			String m = stairs ? "granite" : "turf";
			for (int y = 61; y <= 61 + k / 2; y++) {
				c.set(x, y, z, y == 61 + k / 2 ? m : "soil");
			}
			if (k % 2 == 1) {
				c.set(x, 62 + k / 2, z, m + "_low");
			}
			return;
		}
		for (int y = 60; y < GROUND; y++) {
			c.set(x, y, z, "soil");
		}
		String top;
		if (d <= 15) {
			top = d == 14 ? "tactile_line" : "paving";
		} else if (d <= 19) {
			top = "path_green";
		} else if (d <= 23) {
			top = "path_red";
			if (d == 21) {
				c.prop(x, Y, z, "mark_lane_yellow", north ? Direction.EAST : Direction.WEST);
			} else if (d == 23 && u % 36 == 10) {
				c.prop(x, Y, z, "mark_bike", Direction.WEST);
			}
		} else if (d == 24) {
			top = "curb";
		} else if (u >= 34 && u <= 37 || use == 5 && d < 34 && u >= 14 && u < 58 || use == 1 && d < 44 && u >= 14 && u < 60) {
			top = "paving";
		} else if (use == 2 && d >= 30 && d < 50 && u >= 8 && u < 32) {
			top = "sand";
		} else {
			int e = Math.min(z - TOP, END - 1 - z);
			boolean lot = use == 4 && e >= 12 && e < 28 && u >= 6 && u < 66;
			top = lot ? "asphalt" : d == 45 || d == 46 ? "paving" : Hills.trail(x * 2, z * 2) ? "trail" : "turf";
			if (top.equals("turf") && !underBridge(x) && (d == 27 && u % 12 < 7 || Zones.noise(x / 6.0, z / 6.0, 96) > 0.78)) {
				c.set(x, Y, z, "hedge");
			}
		}
		c.set(x, GROUND, z, top);
	}

	static void water(Canvas c, int x, int z) {
		for (int y = WATER + 1; y < GROUND; y++) {
			c.set(x, y, z, AIR);
		}
		for (int y = 40; y <= WATER; y++) {
			c.set(x, y, z, y < BED ? Blocks.STONE.defaultBlockState() : y == BED ? Canvas.block("sand") : Blocks.WATER.defaultBlockState());
		}
	}

	/** 물가에서 거리 d 인 z. */
	private static int line(int x, boolean north, int d) {
		int z = (int) Math.round(middle(x)) + (north ? -86 - d : 86 + d);
		for (int k = -2; k <= 2; k++) {
			if (shore(x, z + k) == d) {
				return z + k;
			}
		}
		return z;
	}

	static void dress(Canvas c) {
		for (int s = seg(c.x0 - 24); s <= seg(c.x0 + 40); s++) {
			if (Zones.cell(s, Zones.RIVER_J0) == Zones.Zone.RIVER) {
				park(c, s, true);
				park(c, s, false);
			}
		}
		for (int b : Zones.BRIDGES) {
			if (c.touches(b * PX - 12, TOP, b * PX + 12, END)) {
				bridge(c, b * PX, hash(b, 0, 93), b == 0 || b == 21 ? 0 : b == -8 || b == 9 ? 1 : 2);
			}
		}
	}

	private static boolean underBridge(int x) {
		int i = Math.round(x / (float) PX);
		return Zones.bridge(i) && Math.abs(x - i * PX) < 13;
	}

	private static void park(Canvas c, int s, boolean north) {
		int x0 = s * PX, use = use(s, north);
		Direction water = north ? Direction.SOUTH : Direction.NORTH, land = water.getOpposite();
		int away = north ? -1 : 1;
		for (int u = 4; u < PX; u += 12) {
			int x = x0 + u;
			if (underBridge(x)) {
				continue;
			}
			int z = line(x, north, 25);
			for (int y = 0; y < 5; y++) {
				c.prop(x, Y + y, z, y == 0 ? "lamp_base" : "lamp_pole", water);
			}
			c.prop(x, Y + 5, z, "lamp_head", water);
			c.prop(x + 6, Y, line(x + 6, north, 12), use == 5 ? u % 24 == 4 ? "bench" : "bollard" : u % 24 == 4 ? "bench" : u % 36 == 16 ? "trash_bin" : "bollard", land);
			if (use == 5) {
				continue;
			}
			c.prop(x + 3, 62, line(x + 3, north, 4), u % 24 == 16 ? "bench" : "bollard", land);
		}
		if (use == 0 && !underBridge(x0 + 36)) {
			int z = line(x0 + 36, north, 2);
			c.prop(x0 + 33, 62, z, "fish_chair", water);
			c.prop(x0 + 35, 62, z, "fish_box", land);
			c.prop(x0 + 37, 62, z, "fish_lantern", land);
		}
		// 자전거길과 잔디 사이 나무 줄, 안쪽 숲
		for (int a = 0; a < 9; a++) {
			for (int r = 0; r < 7; r++) {
				int h = hash(s * 9 + a, r + (north ? 0 : 50), 94), x = x0 + a * 8 + 2 + h % 4, d = 28 + r * 9 + h / 5 % 4;
				boolean facility = use == 4 && Math.min(line(x, north, d) - TOP, END - 1 - line(x, north, d)) < 31 || use == 1 && x - x0 >= 11 && x - x0 < 63 && d < 47 || use == 2 && x - x0 > 4 && x - x0 < 36 && d < 53;
				int z = line(x, north, d);
				if (facility || underBridge(x) || north && z < TOP + 13 || !north && z > END - 14 || x - x0 >= 32 && x - x0 <= 39 || r > 0 && h % 10 > (use == 3 ? 9 : use == 4 ? 4 : 7)) {
					continue;
				}
				if (h % 4 == 0) {
					Trees.ginkgo(c, x, Y, z, h);
				} else {
					Trees.round(c, x, Y, z, h);
				}
			}
		}
		if (use == 5) {
			pier(c, Ferry.at(s, north));
		}
		if (use == 4) {
			for (int k = 0; k < 19; k++) {
				int h = hash(s, k + (north ? 0 : 40), 97), x = x0 + 7 + k * 3, z = north ? TOP + 13 : END - 14;
				if (underBridge(x)) {
					continue;
				}
				for (int a = 0; a < 4; a++) {
					c.prop(x, Y, z - away * a, "mark_park", Direction.NORTH);
				}
				if (h % 5 < 2) {
					String car = "car_" + new String[] {"white", "silver", "blue"}[h / 5 % 3];
					c.prop(x + 1, Y, z - away, car + "_front", land);
					c.prop(x + 1, Y, z - away * 3, car + "_rear", land);
				}
			}
		}
		if (use == 1 && !underBridge(x0 + 30)) {
			int z = line(x0 + 36, north, 30);
			store(c.new Frame(north ? x0 + 28 : x0 + 45, z, water));
			for (int k = 0; k < 3; k++) {
				c.prop(x0 + 48 + k * 4, Y, z + away * (k % 2 * 4), "picnic", water);
			}
			c.prop(x0 + 20, Y, z, "bikes", water);
			c.prop(x0 + 17, Y, z, "bikes", water);
		} else if (use == 2) {
			int z = line(x0 + 20, north, 40);
			c.prop(x0 + 14, Y, z, "play_tower", water);
			c.prop(x0 + 24, Y, z, "swing", Direction.EAST);
			c.prop(x0 + 18, Y, z + 6, "seesaw", water);
			c.prop(x0 + 11, Y, z - 7, "bench", Direction.SOUTH);
			c.prop(x0 + 24, Y, z - 7, "bench", Direction.SOUTH);
			c.prop(x0 + 28, Y, z + 7, "park_lamp", water);
		}
	}

	/** 부두의 땅: 물로 내민 돌바닥과 젖은 안벽, 물가로 내려서는 계단. 부두 밖이면 false. */
	private static boolean quay(Canvas c, Ferry.Pier p, int x, int z) {
		int u = x - p.x(), edge = p.edge();
		if (Math.abs(u) > 26 || z > edge) {
			return false;
		}
		boolean side = Math.abs(u) == 26, rim = z == edge || side, step = u >= 17 && u <= 21 && z > edge - 3;
		for (int y = 44; y <= 61; y++) {
			c.set(x, y, z, y == 61 ? rim ? "granite" : "paving" : y > 56 && rim ? "quay_wet" : "concrete");
		}
		if (step) {
			int k = z - edge + 3;      // 1, 2, 3: 한 단씩 내려간다
			c.set(x, 61, z, k == 1 ? "granite_low" : "granite");
			if (k > 1) {
				c.set(x, 61, z, AIR);
				c.set(x, 60, z, k == 2 ? "granite" : "granite_low");
			}
		}
		return true;
	}

	/** 선착장의 시설: 난간과 경계등, 말뚝과 타이어, 매표소, 기다리는 자리. */
	private static void pier(Canvas c, Ferry.Pier p) {
		int x0 = p.x(), edge = p.edge(), y = 62;
		for (int u = -26; u <= 26; u++) {
			int x = x0 + u;
			boolean gate = Math.abs(u) <= 1, step = u >= 17 && u <= 21;
			if (Math.floorMod(u, 13) == 0 && !gate) {
				for (int k = 54; k <= 62; k++) {
					c.set(x, k, edge + 1, "pier_pile");
				}
			}
			if (Math.floorMod(u, 13) == 6 && !step) {
				c.prop(x, 61, edge + 1, "pier_tire", Direction.SOUTH);
			}
			if (gate || step) {
				continue;
			}
			c.prop(x, y, edge, u == -2 || u == 2 || Math.floorMod(u, 8) == 2 ? Math.floorMod(u, 16) == 2 ? "pier_light_cyan" : "pier_light_amber" : "pier_rail", Direction.SOUTH);
		}
		for (int z = line(x0, true, 5); z < edge; z++) {
			c.prop(x0 - 26, y, z, "pier_rail", Direction.WEST);
			c.prop(x0 + 26, y, z, "pier_rail", Direction.EAST);
		}
		c.prop(x0 - 26, y, edge, "pier_light_cyan", Direction.SOUTH);
		c.prop(x0 + 26, y, edge, "pier_light_amber", Direction.SOUTH);
		// 배다리
		for (int u = -1; u <= 1; u++) {
			c.set(x0 + u, 61, edge + 1, "wood_plank");
		}
		c.prop(x0 - 2, y, edge + 1, "pier_rail", Direction.WEST);
		c.prop(x0 + 2, y, edge + 1, "pier_rail", Direction.EAST);
		for (int u : new int[] {-20, -9, 9, 24}) {
			c.prop(x0 + u, y, edge - 1, "pier_cleat", Direction.SOUTH);
		}
		c.prop(x0 - 13, y, edge - 6, "pier_booth", Direction.SOUTH);
		for (int a = -2; a <= 2; a++) {
			for (int b = -1; b <= 1; b++) {
				for (int k = 0; k < 4; k++) {
					if (c.at(x0 - 13 + a, y + k, edge - 6 + b) == null || c.at(x0 - 13 + a, y + k, edge - 6 + b).isAir()) {
						c.set(x0 - 13 + a, y + k, edge - 6 + b, Blocks.BARRIER.defaultBlockState());
					}
				}
			}
		}
		for (int u : new int[] {-19, 6, 15}) {
			c.prop(x0 + u, y, edge - 5, "park_lantern", Direction.NORTH);
			c.set(x0 + u, y + 5, edge - 5, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15));
		}
		for (int u : new int[] {-5, 10, 21}) {
			c.prop(x0 + u, y, edge - 9, "bench", Direction.SOUTH);
		}
		c.prop(x0 - 23, y, edge - 8, "crates_b", Direction.EAST);
		c.prop(x0 - 17, y, edge - 5, "trash_bin", Direction.SOUTH);
		c.prop(x0 + 24, y, edge - 5, "fish_chair", Direction.SOUTH);
	}

	/** 한강 편의점: 통유리 단층. */
	private static void store(Frame f) {
		int w = 18, d = 10;
		f.fill(0, GROUND, 0, w - 1, GROUND, d - 1, "shop_floor");
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				boolean front = v == 0, side = u == 0 || u == w - 1, back = v == d - 1;
				for (int y = 0; y < 3; y++) {
					if (front && u % 6 != 5 && !side) {
						f.set(u, Y + y, v, Canvas.pane("shop_glass", f.front, true, u % 2 == 1, u % 2 == 0, y == 2, y == 0));
					} else if (side && v > 0 && v < 6) {
						f.set(u, Y + y, v, Canvas.pane("shop_glass", u == 0 ? f.right.getOpposite() : f.right, true, v % 2 == 1, v % 2 == 0, y == 2, y == 0));
					} else if (front || side || back) {
						f.set(u, Y + y, v, "tile_white");
					}
				}
				if (front) {
					f.prop(u, Y + 3, v, "cvs_band", f.front);
				} else {
					f.set(u, Y + 3, v, side || back ? "tile_white" : u % 4 == 2 && v % 3 == 1 ? "light_panel" : "plaster_white");
				}
				f.set(u, Y + 4, v, front || side || back ? "concrete" : "roof_green");
			}
		}
		f.prop(9, Y + 3, 0, "cvs_name", f.front);
		for (int u = 2; u < w - 2; u++) {
			f.prop(u, Y, d - 2, "fridge", f.front);
			f.prop(u, Y + 1, d - 2, "fridge", f.front);
			if (u > 5) {
				f.prop(u, Y, 4, "shelf_" + u % 2, f.front);
			}
		}
		f.prop(2, Y, 4, "counter", f.front);
		f.prop(3, Y, 4, "counter", f.front);
		for (int u = 1; u < 5; u++) {
			f.prop(u, Y + 2, -1, "awning_green", f.front);
		}
		f.prop(14, Y, -1, "vending_lo", f.front);
		f.prop(14, Y + 1, -1, "vending_hi", f.front);
		f.prop(16, Y, -1, "trash_bin", f.front);
		f.prop(4, Y + 5, 5, "ac_unit", f.front);
		f.prop(6, Y + 5, 5, "ac_unit", f.front);
	}

	// ---------------------------------------------------------------- 다리

	/** 다리 진입로가 시작되는 거리 안쪽인가. 평지 구간은 도로 코드가 그린다. */
	static boolean approach(int x, int z) {
		int i = Math.round(x / (float) PX);
		int e = Math.min(z - TOP, END - 1 - z);
		return Zones.bridge(i) && e < RAMP && CityPlan.dist(x - i * PX) < CityPlan.EDGE;
	}

	/** 상판 윗면 높이 ×8. 진입로 밖이면 -1. */
	private static int deck8(int z) {
		int e = Math.min(z - TOP, END - 1 - z) - RAMP;
		return e < 0 ? -1 : e >= RUN ? DECK * 8 : GROUND * 8 + e;
	}

	private static void bridge(Canvas c, int cx, int h, int kind) {
		int mid = (int) Math.round(middle(cx));
		for (int x = Math.max(c.x0, cx - 8); x < Math.min(c.x0 + 16, cx + 8); x++) {
			for (int z = Math.max(c.z0, TOP); z < Math.min(c.z0 + 16, END); z++) {
				int q = deck8(z);
				if (q < 0) {
					continue;
				}
				int ox = x - cx, dx = CityPlan.dist(ox), y = Math.floorDiv(q, 8), part = q % 8;
				boolean flat = part == 0;
				int top = flat ? y : y + 1;
				if (dx >= 7) {
					// 바깥 거더
					for (int k = Math.max(GROUND + 1, top - 2); k <= top; k++) {
						c.set(x, k, z, "girder");
					}
					if (top <= GROUND + 5) {
						for (int k = GROUND; k < top - 2; k++) {
							c.set(x, k, z, "concrete");
						}
					}
					continue;
				}
				if (top <= GROUND + 5) {
					for (int k = GROUND; k <= y; k++) {
						c.set(x, k, z, "concrete");
					}
				} else {
					c.set(x, y - 1, z, "concrete");
					c.set(x, y, z, "concrete");
				}
				boolean road = dx < HALF;
				if (flat) {
					c.set(x, y, z, road ? "asphalt" : "concrete_dark");
				} else {
					c.set(x, y + 1, z, "asphalt_" + part * 2);
				}
				if (road) {
					String suffix = flat ? "" : "_" + part * 2;
					if (ox == 0 || ox == -1) {
						c.prop(x, top + 1, z, "mark_center" + suffix, ox == 0 ? Direction.NORTH : Direction.SOUTH);
					} else if (ox == 4 || ox == -5) {
						c.prop(x, top + 1, z, "mark_side" + suffix, ox == 4 ? Direction.SOUTH : Direction.NORTH);
					}
				} else if (dx == 6) {
					c.prop(x, top + 1, z, "bridge_rail", ox < 0 ? Direction.EAST : Direction.WEST);
				}
			}
		}
		// 가로등과 교각
		for (int z = TOP + RAMP + 8; z < END - RAMP; z += 16) {
			int top = (deck8(z) + 7) / 8;
			for (int side = -1; side <= 1; side += 2) {
				Direction in = side < 0 ? Direction.EAST : Direction.WEST;
				int x = side < 0 ? cx - 8 : cx + 7;
				for (int k = 1; k <= 6; k++) {
					c.prop(x, top + k, z, k == 1 ? "lamp_base" : "lamp_pole", in);
				}
				c.prop(x, top + 7, z, "lamp_head", in);
			}
		}
		int span = kind == 0 ? 60 : kind == 1 ? 46 : 0;
		for (int k = -6; k <= 6; k++) {
			int z = mid + k * 30;
			if (z < TOP + RAMP + 44 || z > END - RAMP - 44 || span > 0 && Math.abs(z - mid) < span - 8) {
				continue;
			}
			pier(c, cx, z, false);
		}
		if (span > 0) {
			pier(c, cx, mid - span, true);
			pier(c, cx, mid + span, true);
		}
		if (kind == 0) {
			tower(c, cx, mid);
			c.prop(cx, DECK + 1, mid, "bridge_cable", Direction.NORTH);
		} else if (kind == 1) {
			c.prop(cx, DECK + 1, mid, "bridge_arch", Direction.NORTH);
		}
	}

	private static void pier(Canvas c, int cx, int z, boolean wide) {
		int t = wide ? 3 : 2;
		int top = Math.floorDiv(deck8(z), 8) - 2;
		for (int side = -1; side <= 1; side += 2) {
			int x = side < 0 ? cx - 6 : cx + 2;
			for (int a = 0; a < 4; a++) {
				for (int b = 0; b < t; b++) {
					for (int y = 45; y < top - 1; y++) {
						c.set(x + a, y, z + b, "concrete");
					}
				}
			}
		}
		for (int a = -8; a < 8; a++) {
			for (int b = 0; b < t; b++) {
				c.set(cx + a, top, z + b, "concrete");
				if (a >= -7 && a < 7) {
					c.set(cx + a, top - 1, z + b, "concrete");
				}
			}
		}
		// 물막이 기초
		if (shore(cx, z) < 0) {
			for (int a = -8; a < 8; a++) {
				for (int b = -2; b < t + 2; b++) {
					for (int y = 45; y <= WATER + 1; y++) {
						c.set(cx + a, y, z + b, y > WATER ? "concrete_dark" : "concrete");
					}
				}
			}
		}
	}

	/** 사장교 주탑: 위로 갈수록 안으로 모이는 두 기둥. */
	private static void tower(Canvas c, int cx, int z) {
		pier(c, cx, z - 1, true);
		for (int side = -1; side <= 1; side += 2) {
			for (int y = WATER - 10; y <= DECK + 47; y++) {
				int lean = y > DECK ? (y - DECK) / 16 : 0;
				int x = side < 0 ? cx - 11 + lean : cx + 8 - lean;
				for (int a = 0; a < 3; a++) {
					for (int b = -2; b <= 2; b++) {
						c.set(x + a, y, z + b, (y - DECK) % 12 == 0 ? "concrete_dark" : "concrete");
					}
				}
			}
		}
		for (int y0 : new int[] {DECK - 3, DECK + 26, DECK + 43}) {
			for (int x = cx - 11; x < cx + 11; x++) {
				for (int b = -1; b <= 1; b++) {
					for (int k = 0; k < 3; k++) {
						if (y0 > DECK && Math.abs(x + 0.5 - cx) > 10.5 - (y0 - DECK) / 16) {
							continue;
						}
						c.set(x, y0 + k, z + b, "concrete");
					}
				}
			}
		}
	}
}
