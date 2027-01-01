package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import kr.rift.world.Canvas.Frame;
import net.minecraft.core.Direction;

/** 건물 유형. 한 필지의 해시 하나에서 외장, 층수, 창 나눔, 업종, 옥상 구성이 모두 갈라진다. */
final class Buildings {
	/** 1층 바닥 바로 위. 1층 층고 4, 위층 3. */
	private static final int Y = GROUND + 1, UP = Y + 4;

	private Buildings() {
	}

	private record Style(String wall, String band, String frame, String cap) {
	}

	private static final Style[] COMMERCIAL = {
		new Style("brick_grey", "concrete", "window_dark_frame", "concrete"),
		new Style("concrete_panel", "concrete_dark", "window_dark_frame", "concrete_dark"),
		new Style("tile_white", "tile_white", "window_dark_frame", "concrete"),
		new Style("brick_dark", "concrete", "window_dark_frame", "concrete"),
		new Style("plaster", "concrete_dark", "window_white_frame", "concrete_dark"),
		new Style("brick_beige", "concrete", "window_dark_frame", "concrete"),
	};
	private static final Style[] VILLA = {
		new Style("brick_red", "concrete", "window_white_frame", "concrete"),
		new Style("brick_red", "brick_red", "window_dark_frame", "concrete"),
		new Style("brick_beige", "concrete", "window_white_frame", "concrete"),
		new Style("tile_teal", "concrete", "window_white_frame", "concrete"),
	};
	private static final Style[] LOW = {
		new Style("brick_red", "concrete", "window_white_frame", "concrete"), new Style("brick_red", "brick_red", "window_dark_frame", "concrete"),
		new Style("brick_red", "concrete_dark", "window_dark_frame", "concrete"), new Style("brick_beige", "concrete", "window_white_frame", "concrete"),
		new Style("brick_grey", "concrete", "window_white_frame", "concrete"), new Style("plaster", "concrete", "window_dark_frame", "concrete_dark"),
	};
	private static final String[] SHOPS = {"cafe", "diner", "hair", "pharm", "print", "laundry", "hardware", "chicken", "realty", "leather", "academy"};
	private static final String[] BLADES = {"b_noodle", "b_pc", "b_clinic", "b_karaoke", "b_billiard", "b_inn"};
	private static final String[] AWNINGS = {"green", "red", "stripe", "orange"};

	private static int pick(int h, int salt, int n) {
		return hash(h, salt, 91) % n;
	}

	static void build(Frame f, int w, int dep, int h, boolean openL, boolean openR) {
		if (!f.touches(-3, -4, w + 2, dep + 2)) {
			return;
		}
		int type = pick(h, 1, 10);
		if (type >= 7 && w <= 13) {
			villa(f, w, dep, h, openL, openR);
		} else {
			commercial(f, w, dep, h, openL, openR, type == 0 ? 2 : 3 + pick(h, 2, 3), COMMERCIAL[pick(h, 3, COMMERCIAL.length)], null);
		}
	}

	/** 침식 거리에서 갈라질 건물. 금이 잘 보이는 밝은 미장 외벽. */
	static void ruin(Frame f, int w, int dep, int floors) {
		commercial(f, w, dep, 6, true, false, floors, new Style("plaster", "concrete", "window_dark_frame", "concrete"), null);
	}

	/** 시장과 골목의 낮은 건물. sign 이 있으면 그 업종의 점포, 없으면 다세대 주택. */
	static void low(Frame f, int w, int dep, int h, int floors, String sign, boolean openL, boolean openR) {
		Style s = LOW[pick(h, 3, LOW.length)];
		if (!f.touches(-3, -4, w + 2, dep + 2)) {
			return;
		}
		if (sign == null && h % 5 < 3) {
			body(f, w, dep, floors, s, h);
			flank(f, w, dep, floors, s, h, openL, openR);
		} else {
			commercial(f, w, dep, h, false, false, floors, s, sign);
			flank(f, w, dep, floors, s, h, openL, openR);
		}
	}

	/** 셔터를 걷어 올린 골목 공방. 안쪽 벽을 따라 작업대와 선반, 가운데에 모루. */
	static void workshop(Frame f, int w, int h) {
		int dep = 8, top = UP + 3;
		if (!f.touches(-3, -4, w + 2, dep + 2)) {
			return;
		}
		Style s = LOW[1];
		shell(f, w, dep, 2, s, h);
		facade(f, w, 2, s, h, 0, true);
		rear(f, w, dep, 2, s, h);
		roof(f, w, dep, top, s, h);
		clear(f, 1, Y, 0, w - 2, UP - 1, dep - 2);
		f.fill(1, Y - 1, 0, w - 2, Y - 1, dep - 2, "granite");
		Direction in = f.in, left = f.right.getOpposite();
		for (int y = Y; y < UP - 1; y++) {
			f.prop(1, y, 0, "ws_post", f.right);
			f.prop(w - 2, y, 0, "ws_post", f.right);
		}
		for (int u = 1; u <= w - 2; u++) {
			f.prop(u, UP - 1, 0, "ws_roller", f.front);
			f.prop(u, UP - 1, 4, "ws_beam", f.front);
		}
		f.prop(w / 2, UP, -1, "sign_workshop", f.front);
		// 안쪽 벽: 드릴, 단말기, 공구, 서랍
		String[] back = {"ws_bench", "ws_bench_drill", "ws_bench", "ws_bench_crt", "ws_bench", "ws_bench_tool", "ws_bench", "ws_drawers"};
		for (int k = 0; k < w - 2; k++) {
			f.prop(1 + k, Y, dep - 2, k < back.length ? back[k] : "ws_drawers", f.front);
		}
		f.prop(w - 2, Y + 1, dep - 2, "ws_drawers", f.front);
		String[] shelf = {"ws_shelf_a", "ws_shelf_b", "ws_shelf_c"};
		for (int k = 0; k < 3; k++) {
			f.prop(1 + k, Y + 2, dep - 2, shelf[k], f.front);
		}
		f.prop(6, Y + 2, dep - 2, "ws_vest_a", f.front);
		f.prop(8, Y + 2, dep - 2, "ws_vest_b", f.front);
		f.prop(7, Y + 1, dep - 2, "ws_pegboard", f.front);
		f.prop(w - 2, Y + 2, dep - 2, "ws_shelf_a", f.front);
		// 왼쪽 벽: 꺾여 나온 작업대와 선반
		for (int v = 3; v < dep - 2; v++) {
			f.prop(1, Y, v, v == 4 ? "ws_bench_tool" : "ws_bench", f.right);
		}
		f.prop(1, Y + 1, 4, "ws_pegboard", f.right);
		f.prop(1, Y + 2, 3, "ws_shelf_c", f.right);
		f.prop(1, Y + 2, 5, "ws_shelf_b", f.right);
		f.prop(w - 2, Y, 4, "boxes_tall", left);
		f.prop(w - 2, Y, 3, "crates_b", left);
		f.prop(w - 2, Y + 1, 2, "ws_notes", left);
		f.prop(4, UP - 1, 3, "ws_lamp", f.front);
		f.prop(w - 4, UP - 1, 3, "ws_lamp", f.front);
		f.prop(w / 2, Y, 2, "ws_anvil", f.front);
		f.prop(w / 2, Y + 1, 2, "ws_hammer", f.front);
		// 가게 앞
		f.prop(0, Y, -1, "crates_a", f.front);
		f.prop(w - 1, Y, -2, "stall_fruit", f.front);
		f.prop(w - 2, Y, -1, "crates_c", f.front);
	}

	/** 단지 상가: 길가의 단층 점포 줄. */
	static void strip(Frame f, int w, int dep, int h) {
		if (f.touches(-3, -4, w + 2, dep + 2)) {
			commercial(f, w, dep, h, false, false, 1 + h % 2, COMMERCIAL[1 + h / 2 % 2 * 3], null);
		}
	}

	/** 담장과 철대문, 바깥 계단이 있는 단독주택. */
	static void house(Frame f, int w, int dep, int h, boolean openL, boolean openR) {
		if (!f.touches(-3, -3, w + 2, dep + 2)) {
			return;
		}
		Style s = LOW[pick(h, 3, LOW.length)];
		int gate = pick(h, 31, 2) == 0 ? 1 : w - 3, floors = 1 + pick(h, 32, 3);
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < 3; v++) {
				boolean wall = v == 0 || u == 0 || u == w - 1;
				f.set(u, GROUND, v, "concrete");
				if (wall && !(v == 0 && (u == gate || u == gate + 1))) {
					f.set(u, Y, v, s.wall);
					f.set(u, Y + 1, v, s.wall);
					f.set(u, Y + 2, v, "concrete_low");
				}
			}
		}
		f.prop(gate + 1, Y, 0, "iron_gate", f.front);
		int far = gate == 1 ? w - 2 : 1;
		f.prop(far, Y, 1, "pots", f.front);
		f.prop(gate == 1 ? far - 2 : far + 2, Y + 3, 0, "planter", f.front);
		Frame g = f.turned(0, 3, f.front);
		body(g, w, dep - 3, floors, s, h);
		flank(g, w, dep - 3, floors, s, h, openL, openR);
		if (floors > 1 && w >= 11) {
			// 2층 세입자용 바깥 계단
			int u0 = gate == 1 ? 3 : 1;
			for (int k = 0; k < 4; k++) {
				g.prop(u0 + k, Y + k, -1, "metal_stair", g.right.getOpposite());
			}
			for (int k = 4; k < 7; k++) {
				g.prop(u0 + k, UP - 1, -1, "metal_deck", g.front);
				g.prop(u0 + k, UP, -1, "metal_rail", g.front);
			}
		}
	}

	/** 옆이 트인 집의 옆벽: 층마다 창, 우수관과 가스 배관. */
	private static void flank(Frame f, int w, int dep, int floors, Style s, int h, boolean openL, boolean openR) {
		for (int side = 0; side < 2; side++) {
			if (!(side == 0 ? openL : openR)) {
				continue;
			}
			Frame g = side == 0 ? f.turned(0, dep - 1, f.right.getOpposite()) : f.turned(w - 1, 0, f.right);
			for (int fl = 0; fl < floors; fl++) {
				int y = fl == 0 ? Y + 1 : UP + fl * 3 - 2;
				for (int u = 1 + pick(h, 35, 2), k = 0; u + 1 < dep - 1; u += 4, k++) {
					window(g, u, y, 0, 2, fl == 0 ? 1 : 2, s.frame, hash(h + fl, k, 36 + side) % 4 == 0, 0);
					if (fl > 0 && hash(h, fl * 5 + k, 37) % 3 == 0) {
						g.prop(u + 2, y, -1, "ac_unit", g.front);
					}
				}
			}
			for (int y = Y; y < UP + (floors - 1) * 3; y++) {
				g.prop(side == 0 ? 0 : dep - 1, y, -1, y == Y + 1 ? "gas_meter" : "drain_pipe", g.front);
			}
		}
	}

	/** 다세대·단독 공통 몸체: 1층부터 살림집 창이 난다. */
	private static void body(Frame f, int w, int dep, int floors, Style s, int h) {
		int top = UP + (floors - 1) * 3, door = 1 + pick(h, 33, Math.max(1, w - 4));
		shell(f, w, dep, floors, s, h);
		for (int u = 1, k = 0; u + 1 < w - 1; u += 3, k++) {
			if (Math.abs(u - door) > 1) {
				window(f, u, Y + 1, 0, 2, 2, s.frame, hash(h, k, 34) % 3 == 0, 0);
			}
		}
		for (int y = 0; y < 3; y++) {
			f.prop(door, Y + y, 0, "shutter", f.front);
		}
		f.prop(door, Y + 3, -1, "awning_green", f.front);
		facade(f, w, floors, s, h, pick(h, 7, 2) == 0 ? 3 : 0, true);
		rear(f, w, dep, floors, s, h);
		roof(f, w, dep, top, s, h);
	}

	// ---------------------------------------------------------------- 유형

	private static void commercial(Frame f, int w, int dep, int h, boolean openL, boolean openR, int floors, Style s, String sign) {
		int top = UP + (floors - 1) * 3;
		shell(f, w, dep, floors, s, h);
		// 1층은 한 칸 물러나고 위층이 덮는다
		clear(f, 0, Y, 0, w - 1, UP - 1, 0);
		f.fill(0, Y, 0, 0, UP - 1, 0, s.wall);
		f.fill(w - 1, Y, 0, w - 1, UP - 1, 0, s.wall);
		f.fill(0, Y, 1, w - 1, UP - 1, 1, s.band);
		int entry = pick(h, 4, 2) == 0 ? 1 : w - 3;          // 위층 출입구
		stairEntry(f, entry, s);
		int a = entry == 1 ? 3 : 1, b = entry == 1 ? w - 2 : w - 4, units = b - a + 1 >= 10 ? 2 : 1;
		for (int k = 0; k < units; k++) {
			int u0 = a + (b - a + 1) * k / units, u1 = a + (b - a + 1) * (k + 1) / units - 1;
			shop(f, u0, u1, hash(h, k, 6), sign);
		}
		facade(f, w, floors, s, h, pick(h, 7, 3), true);
		rear(f, w, dep, floors, s, h);
		sides(f, w, dep, floors, s, h, openL, openR);
		if (floors >= 3 && pick(h, 8, 3) != 0) {
			f.prop(w - 1, UP + 4, -1, "sign_" + BLADES[pick(h, 9, BLADES.length)], f.front);
		}
		roof(f, w, dep, top, s, h);
	}

	static void villa(Frame f, int w, int dep, int h, boolean openL, boolean openR) {
		Style s = VILLA[pick(h, 3, VILLA.length)];
		int floors = 4 + pick(h, 2, 2), top = UP + (floors - 1) * 3;
		shell(f, w, dep, floors, s, h);
		// 필로티 주차장
		clear(f, 0, Y, 0, w - 1, UP - 2, 6);
		f.fill(0, UP - 1, 0, w - 1, UP - 1, 6, "concrete");
		f.fill(0, Y, 7, w - 1, UP - 1, 7, s.wall);
		for (int u : new int[] {0, w / 2, w - 1}) {
			f.fill(u, Y, 0, u, UP - 2, 0, "concrete");
			f.fill(u, Y, 6, u, UP - 2, 6, "concrete");
		}
		f.set(w / 4 + 1, UP - 1, 3, "light_panel");
		f.set(w - 1 - w / 4, UP - 1, 3, "light_panel");
		if (pick(h, 11, 3) != 0) {
			int u = w / 4;
			String color = new String[] {"white", "silver", "blue"}[pick(h, 12, 3)];
			f.prop(u, Y, 2, "car_" + color + "_front", f.front);
			f.prop(u, Y, 4, "car_" + color + "_rear", f.front);
		}
		f.prop(w - 2, Y, 5, "boxes", f.front);
		facade(f, w, floors, s, h, 3, false);
		for (int y = Y; y < top; y++) {
			f.prop(0, y, -1, y == Y + 1 ? "gas_meter" : "drain_pipe", f.front);
		}
		rear(f, w, dep, floors, s, h);
		sides(f, w, dep, floors, s, h, openL, openR);
		roof(f, w, dep, top, s, h);
	}

	// ---------------------------------------------------------------- 구성 요소

	private static void clear(Frame f, int u0, int y0, int v0, int u1, int y1, int v1) {
		var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
		for (int u = u0; u <= u1; u++) {
			for (int v = v0; v <= v1; v++) {
				for (int y = y0; y <= y1; y++) {
					f.set(u, y, v, air);
				}
			}
		}
	}

	private static void shell(Frame f, int w, int dep, int floors, Style s, int h) {
		int top = UP + (floors - 1) * 3;
		f.fill(0, Y - 1, 0, w - 1, Y - 1, dep - 1, "concrete");
		for (int y = Y; y < top; y++) {
			boolean slab = y >= UP && (y - UP) % 3 == 0;
			for (int u = 0; u < w; u++) {
				for (int v = 0; v < dep; v++) {
					boolean edge = u == 0 || v == 0 || u == w - 1 || v == dep - 1;
					if (edge) {
						f.set(u, y, v, slab && (v == 0 || v == dep - 1) ? s.band : s.wall);
					} else if (slab || y == Y) {
						f.set(u, y, v, "concrete");
					}
				}
			}
		}
	}

	private static void stairEntry(Frame f, int u, Style s) {
		f.set(u, Y + 3, 1, s.wall);
		for (int y = 0; y < 3; y++) {
			f.set(u, Y + y, 1, Canvas.pane("shop_glass", f.front, false, true, false, y == 2, y == 0));
			f.set(u + 1, Y + y, 1, Canvas.pane("shop_glass", f.front, false, false, true, y == 2, y == 0));
		}
		clear(f, u, Y, 2, u + 1, Y + 2, 3);
		f.fill(u, Y, 4, u + 1, Y + 2, 4, "plaster_white");
		f.set(u, Y + 3, 2, "light_panel");
	}

	/** 점포 한 칸. 간판, 차양, 유리 전면, 얕은 실내. 넷 중 하나는 셔터를 내렸다. */
	private static void shop(Frame f, int u0, int u1, int h, String sign) {
		boolean open = h % 4 != 0 || sign != null;
		int n = u1 - u0 + 1, mid = (u0 + u1) / 2;
		for (int u = u0; u <= u1; u++) {
			boolean pier = u == u1 && n > 4;
			for (int y = 0; y < 3; y++) {
				if (pier) {
					f.set(u, Y + y, 1, "concrete");
				} else if (open) {
					f.set(u, Y + y, 1, Canvas.pane("shop_glass", f.front, false, u == u0 || (u - u0) % 2 == 0, u == u1 - 1 || (u - u0) % 2 == 1, y == 2, y == 0));
				} else {
					f.prop(u, Y + y, 1, "shutter", f.front);
				}
			}
		}
		if (n >= 3) {
			f.prop(mid, Y + 3, 0, "sign_" + (sign != null ? sign : open || h % 8 == 0 ? SHOPS[h / 8 % SHOPS.length] : "blank"), f.front);
		}
		if (!open) {
			return;
		}
		clear(f, u0, Y, 2, u1 - 1, Y + 2, 5);
		f.fill(u0, Y - 1, 2, u1 - 1, Y - 1, 5, h % 3 == 0 ? "wood_plank" : "shop_floor");
		f.fill(u0, Y, 6, u1 - 1, Y + 2, 6, h % 2 == 0 ? "plaster_white" : "wood_plank");
		f.fill(u0, Y + 3, 2, u1 - 1, Y + 3, 5, "plaster_white");
		f.set(mid, Y + 3, 3, "light_panel");
		f.prop(u0, Y, 5, "counter", f.front);
		f.prop(u0 + 1, Y, 5, "counter", f.front);
		if (n >= 5) {
			f.prop(u1 - 2, Y, 4, "cafe_table", f.front);
			f.prop(u1 - 2, Y, 5, "cafe_chair", f.front);
		}
		f.prop(u1 - 1, Y, 5, "shelf_" + h % 2, f.front);
		if (h % 3 != 1) {
			String aw = "awning_" + AWNINGS[h / 5 % AWNINGS.length];
			for (int u = u0; u < u1; u++) {
				f.prop(u, Y + 2, 0, aw, f.front);
			}
		}
		if (h % 5 == 0) {
			f.prop(u0, Y, -1, "menu_board", f.front);
		} else if (h % 5 == 1) {
			f.prop(u0, Y, 0, "vending_lo", f.front);
			f.prop(u0, Y + 1, 0, "vending_hi", f.front);
		} else if (h % 5 == 2) {
			f.prop(u0, Y, 0, "planter", f.front);
		}
	}

	/** 창 나눔. mode 0: 두 칸 창, 1: 세 칸 창, 2: 가로로 긴 띠창, 3: 주택(큰 창+작은 창). */
	private static void facade(Frame f, int w, int floors, Style s, int h, int mode, boolean street) {
		for (int fl = 0; fl < floors - 1; fl++) {
			int y = UP + fl * 3 + 1, u = 1, k = 0;
			while (u < w - 1) {
				int size = switch (mode) {
					case 0 -> 2;
					case 1 -> 3;
					case 2 -> w - 2;
					default -> k % 2 == 0 ? 3 : 1;
				};
				size = Math.min(size, w - 1 - u);
				boolean lit = hash(h + fl, k, 13) % 100 < 28;
				boolean small = mode == 3 && size == 1;
				window(f, u, y, 0, size, small ? 1 : 2, s.frame, lit, mode == 2 ? 2 : 0);
				u += size + 1;
				if (street && u < w - 1 && hash(h, fl * 7 + k, 14) % 5 == 0) {
					f.prop(u - 1, y, -1, "ac_unit", f.front);
				}
				k++;
			}
		}
	}

	private static void window(Frame f, int u, int y, int v, int w, int height, String frame, boolean lit, int split) {
		for (int i = 0; i < w; i++) {
			for (int k = 0; k < height; k++) {
				boolean l = i == 0 || split > 0 && i % split == 0, r = i == w - 1 || split > 0 && i % split == split - 1;
				f.set(u + i, y + k, v, Canvas.pane(frame, f.front, lit, l, r, k == height - 1, k == 0));
			}
		}
	}

	private static void rear(Frame f, int w, int dep, int floors, Style s, int h) {
		Frame r = f.turned(w - 1, dep - 1, f.in);
		for (int fl = 0; fl < floors - 1; fl++) {
			int y = UP + fl * 3 + 1;
			for (int u = 2, k = 0; u + 1 < w - 1; u += 4, k++) {
				window(r, u, y, 0, 2, 2, s.frame, hash(h + fl, k, 15) % 4 == 0, 0);
				if (hash(h, fl * 5 + k, 16) % 2 == 0) {
					r.prop(u + 2 < w ? u + 2 : u - 1, y, -1, "ac_unit", r.front);
				}
			}
		}
		for (int y = Y; y < UP + (floors - 1) * 3; y++) {
			r.prop(0, y, -1, "drain_pipe", r.front);
		}
	}

	private static void sides(Frame f, int w, int dep, int floors, Style s, int h, boolean openL, boolean openR) {
		Frame l = f.turned(0, dep - 1, f.right.getOpposite()), r = f.turned(w - 1, 0, f.right);
		for (int side = 0; side < 2; side++) {
			Frame g = side == 0 ? l : r;
			if (!(side == 0 ? openL : openR)) {
				// 맞벽: 창 없이 물 자국만 세로로
				int u = 2 + hash(h, side, 17) % Math.max(1, dep - 4);
				for (int y = UP + 1; y < UP + (floors - 1) * 3; y++) {
					if (s.wall.startsWith("concrete")) {
						g.set(u, y, 0, "concrete_stain");
					}
				}
				continue;
			}
			// 옆길 쪽 1층 점포: 벽면을 기준으로 한 칸 당긴 좌표계를 쓴다
			int back = side == 0 ? 2 : dep - 9;
			shop(g.turned(0, -1, g.front), back, back + 6, hash(h, side, 23), null);
			for (int fl = 0; fl < floors - 1; fl++) {
				int y = UP + fl * 3 + 1;
				for (int u = 2, k = 0; u + 2 < dep - 1; u += 5, k++) {
					window(g, u, y, 0, 3, 2, s.frame, hash(h + fl, k, 18 + side) % 3 == 0, 0);
					if (hash(h, fl * 3 + k, 19) % 3 == 0) {
						g.prop(u + 3, y, -1, "ac_unit", g.front);
					}
				}
			}
			for (int y = Y; y < UP + (floors - 1) * 3; y++) {
				g.prop(side == 0 ? 0 : dep - 1, y, -1, y == Y + 1 ? "gas_meter" : "drain_pipe", g.front);
			}
			if (floors == 3) {
				fireStair(g, dep, floors);
			}
		}
	}

	/** 측면 철제 계단. 한 층 3m 를 계단 세 칸과 참으로 오른다. */
	private static void fireStair(Frame g, int dep, int floors) {
		int u = Math.max(3, dep - 8);
		for (int fl = 0; fl < floors - 1; fl++) {
			int y = UP - 1 + fl * 3;
			for (int k = 0; k < 6; k++) {
				g.prop(u + k, y, -1, "metal_deck", g.front);
				g.prop(u + k, y + 1, -1, "metal_rail", g.front);
			}
			if (fl < floors - 2) {
				for (int k = 0; k < 3; k++) {
					g.prop(u + 1 + k, y + 1 + k, -1, "metal_stair", g.right.getOpposite());
				}
			}
		}
	}

	private static void roof(Frame f, int w, int dep, int top, Style s, int h) {
		f.fill(0, top, 0, w - 1, top, dep - 1, "roof_green");
		boolean rail = pick(h, 20, 3) == 0;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < dep; v++) {
				if (u == 0 || v == 0 || u == w - 1 || v == dep - 1) {
					f.set(u, top, v, s.cap);
					if (rail) {
						Direction d = v == 0 ? f.front : v == dep - 1 ? f.in : u == 0 ? f.right.getOpposite() : f.right;
						f.prop(u, top + 1, v, "roof_rail", d);
					} else {
						f.set(u, top + 1, v, s.wall);
					}
				}
			}
		}
		// 옥탑: 계단실
		int bu = pick(h, 21, 2) == 0 ? 2 : w - 6, bv = Math.max(1, dep - 7), y = top + 1;
		f.fill(bu, y, bv, bu + 3, y + 2, bv + 4, s.wall);
		f.fill(bu, y + 3, bv, bu + 3, y + 3, bv + 4, s.cap);
		window(f, bu + 1, y + 1, bv, 2, 1, s.frame, hash(h, 3, 22) % 2 == 0, 0);
		if (pick(h, 26, 5) == 0) {
			// 기지국 철탑: 멀리서도 보여 와이어를 걸 표적이 된다
			for (int k = 0; k < 7; k++) {
				f.prop(bu + 1, y + 4 + k, bv + 2, k < 6 ? "tower_" + k : "tower_head", f.front);
			}
		} else {
			f.prop(bu, y + 4, bv + 1, "antenna", f.front);
		}
		int ou = bu == 2 ? w - 4 : 2;
		if (pick(h, 23, 3) != 0) {
			f.prop(ou, y, dep - 5, pick(h, 24, 2) == 0 ? "water_tank_blue" : "water_tank_yellow", Direction.NORTH);
		}
		if (pick(h, 25, 2) == 0) {
			f.prop(ou, y, 3, "dish", f.front);
		}
		f.prop(ou + 1, y, dep - 2, "ac_unit", f.front);
	}

	// ---------------------------------------------------------------- 사거리 편의점

	/** 남동쪽 모서리를 45°로 깎은 24시 편의점. (cx, cz) 는 깎기 전 모서리 칸. */
	static void cornerStore(Canvas c, int cx, int cz) {
		final int n = 13, cut = 4;
		if (!c.touches(cx - n - 1, cz - 22, cx + 2, cz + 2)) {
			return;
		}
		Direction s = Direction.SOUTH, e = Direction.EAST;
		for (int a = 0; a < n; a++) {
			for (int b = 0; b < n; b++) {
				int x = cx - a, z = cz - b, d = a + b;
				if (d < cut) {
					c.set(x, GROUND, z, "paving");
					continue;
				}
				boolean diag = d == cut, south = b == 0 && !diag, east = a == 0 && !diag, back = a == n - 1 || b == n - 1;
				boolean wall = diag || south || east || back;
				c.set(x, GROUND, z, "shop_floor");
				for (int y = Y; y <= Y + 9; y++) {
					int k = y - Y;
					if (diag) {
						String m = k < 3 ? "shop_glass_diag" : k == 3 ? a == b ? "cvs_24_diag" : "cvs_band_diag" : k == 5 || k == 6 ? "window_diag_" + (a < b ? "dark" : "lit") : "brick_grey_diag";
						c.prop(x, y, z, m, e);
					} else if (back && !south && !east) {
						c.set(x, y, z, k < 4 ? "plaster_white" : "brick_grey");
					} else if (wall) {
						front(c, x, y, z, k, south ? s : e, south ? a : b, n);
					} else if (k == 3) {
						c.set(x, y, z, a % 3 == 1 && b % 3 != 0 ? "light_panel" : "plaster_white");
					} else if (k == 7) {
						c.set(x, y, z, "concrete");
					} else if (k == 8) {
						c.set(x, y, z, "roof_green");
					}
				}
			}
		}
		// 실내
		for (int a = 2; a < n - 2; a++) {
			for (int y = 0; y < 2; y++) {
				c.prop(cx - a, Y + y, cz - n + 2, "fridge", s);
			}
		}
		for (int b = 6; b < n - 3; b += 2) {
			for (int a = 5; a < n - 3; a++) {
				for (int y = 0; y < 2; y++) {
					c.prop(cx - a, Y + y, cz - b, "shelf_" + b / 2 % 2, b % 4 == 0 ? s : Direction.NORTH);
				}
			}
		}
		for (int b = 2; b < 5; b++) {
			c.prop(cx - n + 3, Y, cz - b, "counter", e);
		}
		// 바깥 소품
		c.prop(cx - 8, Y, cz + 1, "vending_lo", s);
		c.prop(cx - 8, Y + 1, cz + 1, "vending_hi", s);
		c.prop(cx - 10, Y, cz + 1, "trash_bin", s);
		c.prop(cx + 1, Y, cz - 9, "boxes_tall", e);
		c.prop(cx + 1, Y, cz - 10, "boxes", e);
		// 옥상
		c.prop(cx - 9, Y + 9, cz - 9, "water_tank_blue", Direction.NORTH);
		c.prop(cx - 5, Y + 9, cz - 8, "ac_unit", s);
		c.prop(cx - 7, Y + 9, cz - 8, "ac_unit", s);
		c.prop(cx - 10, Y + 9, cz - 3, "dish", s);
		// 편의점 뒤, 동쪽 도로를 보는 건물
		Buildings.build(c.new Frame(cx, cz - n, e), 8, 13, 41, false, true);
	}

	/** 편의점 직선 벽. i: 깎인 모서리 쪽에서의 칸 번호. */
	private static void front(Canvas c, int x, int y, int z, int k, Direction face, int i, int n) {
		int t = i - 5;
		boolean pier = i == n - 1;
		if (pier && k != 3) {
			c.set(x, y, z, "brick_grey");
		} else if (k < 3) {
			c.set(x, y, z, Canvas.pane("shop_glass", face, true, t % 2 == (face == Direction.SOUTH ? 1 : 0), t % 2 == (face == Direction.SOUTH ? 0 : 1), k == 2, k == 0));
		} else if (k == 3) {
			c.prop(x, y, z, t == 3 ? "cvs_name" : "cvs_band", face);
		} else if ((k == 5 || k == 6) && t != 3 && t != 0) {
			boolean l = t == 2 || t == 6, r = t == 1 || t == 4;
			c.set(x, y, z, Canvas.pane("window_dark_frame", face, i > 8, face == Direction.SOUTH ? l : r, face == Direction.SOUTH ? r : l, k == 6, k == 5));
		} else {
			c.set(x, y, z, k == 9 ? "concrete" : "brick_grey");
		}
	}
}
