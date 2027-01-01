package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import java.util.List;
import kr.rift.world.Canvas.Frame;
import kr.rift.world.Site.Box;
import kr.rift.world.Site.Exit;
import kr.rift.world.Site.Lair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 폐역. 길에서 대합실, 승강장, 무너진 구간을 지나 깊은 곳까지 이어진다.
 * 역무실 뒤 정비 통로로 가면 기계실 위층으로 바로 들어갈 수 있다. 안에서 밖으로 걸어 나오는 길은 없고, 출구에 서 있어야 나온다.
 * x 는 월드 좌표 그대로, s 는 길 가운데(z=192)에서 남쪽으로 잰 거리.
 */
public final class Ruin {
	public static final int Z = 192;
	/** 바닥 블록의 높이: 대합실, 승강장, 깊은 곳, 기계실 아래층과 위층. */
	static final int HALL = 57, PLATFORM = 50, DEEP = 38, LOWER = 43, UPPER = 50;
	/** 깊은 곳의 가운데와 반지름. */
	static final double CX = 450, RX = 28, RS = 30;
	/** 지하 전체가 차지하는 상자. */
	public static final AABB INSIDE = new AABB(289, 30, Z - 34, 480, 63.5, Z + 34);
	/** 길 모퉁이의 갈라진 건물. */
	private static final int LOT_X = 297, LOT_FRONT = 182;

	/** 들어가는 곳: 셔터 앞에 서는 자리와 안에서 나타나는 자리. */
	public static final Vec3 DOOR = new Vec3(320.8, 58, Z - 6.5), START = new Vec3(326.5, 58, Z - 6.5);
	public static final Vec3 MOUTH = new Vec3(311.5, 65, Z - 6.5);
	public static final Vec3 ARENA = new Vec3(CX, DEEP + 1, Z);

	public static final List<Exit> EXITS = List.of(
		new Exit("2번 출구", new AABB(367.2, 58, Z + 5, 371, 64, Z + 8), new Vec3(368.5, 59, Z + 6.5), new Vec3(377.5, 65, Z + 6.5), -90, new BlockPos(367, 59, Z + 6), "old_shutter", null, Direction.WEST),
		new Exit("4번 출구", new AABB(292.6, 51, Z - 3, 296, 54, Z + 2), new Vec3(294, 51, Z - 0.5), new Vec3(304.5, 65, Z + 5.5), 180, new BlockPos(295, 52, Z - 1), "old_shutter", null, Direction.EAST),
		new Exit("환기구 승강기", new AABB(467.5, 51, Z + 19.5, 471, 54, Z + 22.5), new Vec3(468.7, 51, Z + 21), new Vec3(440.5, 65, Z + 5.5), 180, new BlockPos(469, 52, Z + 20), "old_lift", "old_lift_on", Direction.WEST));

	private static Box box(int x, int y, int s, String kind, Direction facing, int tier) {
		return new Box(new BlockPos(x, y, Z + s), kind, facing, tier);
	}

	private static Lair lair(double x, double y, double s, String... mobs) {
		return new Lair(new Vec3(x, y, Z + s), mobs);
	}

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	public static final List<Box> BOXES = List.of(
		box(338, 58, -11, "locker", S, 1), box(341, 58, -11, "locker", S, 1), box(361, 58, 10, "locker", N, 1), box(327, 58, 8, "old_bag", E, 1),
		box(347, 58, 13, "safe", E, 2), box(352, 58, 21, "locker", N, 1), box(358, 58, -19, "crate", S, 2), box(351, 58, -14, "old_bag", N, 1),
		box(316, 51, 2, "old_bag", E, 1), box(330, 51, -3, "crate", S, 1), box(357, 51, 3, "old_bag", N, 1), box(375, 51, -3, "crate", W, 2), box(299, 51, 1, "locker", N, 1),
		box(385, 58, 22, "crate", N, 2), box(412, 58, 19, "locker", S, 2),
		box(406, 40, -9, "crate", S, 2), box(419, 40, 8, "old_bag", N, 2),
		box(436, 39, -22, "crate", S, 3), box(464, 39, -18, "crate", S, 3), box(473, 39, -3, "old_bag", W, 2), box(459, 39, 21, "locker", N, 2),
		box(469, 44, 13, "crate", W, 3), box(436, 51, 23, "safe", N, 3));

	public static final List<Lair> LAIRS = List.of(
		lair(352, 58, -4, "hound", "hound"), lair(362, 58, 0, "hound"),
		lair(320, 51, 0, "hound", "hound"), lair(350, 51, 0, "crawler"), lair(370, 51, -1, "dynamo", "hound"), lair(304, 51, 0, "hound"),
		lair(396, 58, 20, "crawler"), lair(410, 39, 0, "crawler", "hound"),
		lair(434, 39, -14, "dynamo"), lair(452, 39, 8, "dozer"), lair(462, 39, -10, "crawler"), lair(456, 51, 21, "dynamo"));

	public static final Site SITE = new Site("ruin", "폐역", INSIDE, DOOR, START, -90, MOUTH, 90, "lasttrain", ARENA, EXITS, BOXES, LAIRS, List.of());

	private Ruin() {
	}

	private static BlockState air() {
		return Blocks.AIR.defaultBlockState();
	}

	static boolean isLot(int i, int j, int side) {
		return i == 4 && j == 2 && side == 1;
	}

	/** 이 보도 칸이 폐역의 출입구 자리인가. */
	static boolean entrance(int x, int z) {
		int s = z - Z;
		return s >= -9 && s <= -6 && x >= 311 && x <= 322 || s >= 5 && s <= 8 && (x >= 366 && x <= 377 || x >= 302 && x <= 306 || x >= 438 && x <= 442);
	}

	// ---------------------------------------------------------------- 도구

	/** 한 청크에서 겹치는 칸만 돈다. */
	private static final class Pen {
		final Canvas c;

		Pen(Canvas c) {
			this.c = c;
		}

		interface Cell {
			void at(int x, int s);
		}

		void each(int x0, int s0, int x1, int s1, Cell f) {
			for (int x = Math.max(x0, c.x0); x <= Math.min(x1, c.x0 + 15); x++) {
				for (int z = Math.max(Z + s0, c.z0); z <= Math.min(Z + s1, c.z0 + 15); z++) {
					f.at(x, z - Z);
				}
			}
		}

		void set(int x, int y, int s, BlockState b) {
			c.set(x, y, Z + s, b);
		}

		void set(int x, int y, int s, String b) {
			c.set(x, y, Z + s, b);
		}

		void prop(int x, int y, int s, String b, Direction d) {
			c.prop(x, y, Z + s, b, d);
		}

		void fill(int x0, int y0, int s0, int x1, int y1, int s1, String b) {
			BlockState st = b == null ? air() : Canvas.block(b);
			each(x0, s0, x1, s1, (x, s) -> {
				for (int y = y0; y <= y1; y++) {
					set(x, y, s, st);
				}
			});
		}

		/** 벽 한 장. 자리마다 상한 정도가 다르다. */
		void wall(int x0, int y0, int s0, int x1, int y1, int s1, int band) {
			each(x0, s0, x1, s1, (x, s) -> {
				for (int y = y0; y <= y1; y++) {
					set(x, y, s, y == band ? "old_band" : tile(x + s, y));
				}
			});
		}
	}

	/** 상한 곳은 흩뿌리지 않고 덩어리로 모인다. */
	private static String tile(int u, int y) {
		double n = Zones.noise(u / 5.0, y / 3.0, 501);
		int h = hash(u, y, 502);
		return n > 0.74 ? h % 3 == 0 ? "old_concrete_c" : "old_concrete_b" : n > 0.6 ? h % 2 == 0 ? "old_tile_c" : "old_tile_b" : h % 13 == 0 ? "old_tile_d" : "old_tile";
	}

	private static String floor(int x, int s) {
		double n = Zones.noise(x / 6.0, s / 6.0, 503);
		return n > 0.72 ? "old_floor_b" : n > 0.6 || hash(x, s, 504) % 17 == 0 ? "old_floor_c" : "old_floor";
	}

	private static String rock(int x, int y, int s) {
		double n = Zones.noise(x / 7.0 + y / 5.0, s / 7.0 - y / 6.0, 505);
		return n > 0.68 ? "old_concrete" : n > 0.45 ? "cave_rock_b" : "cave_rock";
	}

	/** 물이 고이는 낮은 곳. */
	private static boolean wet(int x, int s, double k) {
		return Zones.noise(x / 9.0 + 3, s / 7.0, 506) > k;
	}

	private static void flood(Pen p, int x, int y, int s) {
		p.set(x, y, s, "flood_" + ((x & 1) + 2 * (s & 1)));
	}

	// ---------------------------------------------------------------- 짓기

	static void build(Canvas c) {
		if (!c.touches(286, Z - 36, 482, Z + 36)) {
			return;
		}
		Pen p = new Pen(c);
		surface(p);
		platform(p);
		hall(p);
		cavern(p);
		collapse(p);
		tunnel(p);
		machines(p);
		passage(p);
		west(p);
		ambience(p);
		furnish(c, SITE);
	}

	/** 상자와 출구와 배전반을 처음 모습으로 놓는다. */
	static void furnish(Canvas c, Site site) {
		for (Box b : site.boxes()) {
			BlockPos at = b.pos(), lit = at.relative(b.facing()).above();
			c.prop(at.getX(), at.getY(), at.getZ(), b.kind(), b.facing());
			// 뒤질 수 있는 것이 어둠에 묻히지 않게 앞쪽 위에 약한 빛을 둔다
			BlockState over = c.at(lit.getX(), lit.getY(), lit.getZ());
			if (over != null && over.isAir()) {
				c.set(lit.getX(), lit.getY(), lit.getZ(), Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 10));
			}
		}
		for (Exit e : site.exits()) {
			c.prop(e.seal().getX(), e.seal().getY(), e.seal().getZ(), e.shut(), e.facing());
		}
		for (Site.Breaker b : site.breakers()) {
			c.prop(b.pos().getX(), b.pos().getY(), b.pos().getZ(), "mall_power", b.facing());
		}
	}

	/** 틈과 결정에서 번지는 빛. 등이 없는 넓은 곳이 새까맣게 묻히지 않게 한다. */
	private static void ambience(Pen p) {
		p.each(290, -33, 480, 33, (x, s) -> {
			int y, level;
			if (Math.floorMod(x, 6) != 0 || Math.floorMod(s, 6) != 0) {
				return;
			}
			if (x > 418) {
				y = Math.floorMod(x + s, 2) == 0 ? DEEP + 3 : DEEP + 12;
				level = 13;
			} else if (x > 394) {
				y = DEEP + 6;
				level = 12;
			} else if (x > 378) {
				y = PLATFORM + 2;
				level = 12;
			} else {
				y = PLATFORM + 2;
				level = 10;
			}
			BlockState at = p.c.at(x, y, Z + s);
			if (at != null && at.isAir()) {
				p.set(x, y, s, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, level));
			}
		});
	}

	// ---------------------------------------------------------------- 길 위

	private static void surface(Pen p) {
		int y = GROUND + 1;
		mouth(p, 1, -7, 314, 1);
		mouth(p, 2, 6, 373, -1);
		p.fill(372, 67, 5, 372, 70, 7, "unseen");
		p.prop(372, 65, 6, "old_shutter", E);
		hut(p, 304);
		hut(p, 440);
		// 모퉁이 건물: 금과 결정
		int f = LOT_FRONT + 1 - Z;
		for (int[] k : new int[][] {{3, 70, 0}, {8, 74, 1}, {13, 71, 2}, {6, 78, 2}, {15, 77, 0}}) {
			p.prop(LOT_X + k[0], k[1], f, "crack_wall_" + (k[0] < 9 ? "l" : "r") + k[2], S);
		}
		p.prop(LOT_X + 10, 73, f, "crystal_wall", S);
		p.prop(LOT_X + 4, y, f, "crystal_small", S);
		p.prop(LOT_X + 1, y, f, "rubble", S);
		p.prop(LOT_X + 2, y, f + 1, "rubble_low", E);
		p.prop(LOT_X + 6, y, f, "rubble", W);
		p.prop(LOT_X + 13, y, f, "rubble_low", S);
		p.prop(LOT_X + 8, y, f, "rubble_low", W);
		p.prop(309, y, -5, "barricade", W);
		p.prop(310, y, -9, "cone", W);
		p.prop(379, y, 6, "barricade", E);
		p.prop(363, y, 5, "rubble_low", N);
		// 갈라진 노면. 결정이 틈을 메우고 있어 빛만 새고 사람은 빠지지 않는다
		p.each(364, -4, 384, 3, (x, s) -> {
			double mid = -0.5 + Math.sin(x * 0.55) * 1.3, half = 1.5 * (1 - Math.pow((x - 374) / 10.0, 2)), d = Math.abs(s + 0.5 - mid);
			if (d < half + 1.2 && half > 0) {
				p.set(x, GROUND + 1, s, air());
				for (int h = GROUND - 1; h > PLATFORM + 5; h--) {
					p.set(x, h, s, "cave_rock");
				}
			}
			if (d < half) {
				for (int h = GROUND; h > PLATFORM + 5; h--) {
					p.set(x, h, s, Math.abs(x - 373) <= 3 ? air() : Canvas.block(h < GROUND - 2 ? "cave_rock" : "rift_void"));
				}
				p.set(x, GROUND, s, "unseen");
				for (int h = GROUND - 1; h > GROUND - 3 && Math.abs(x - 373) > 3; h--) {
					p.set(x, h, s, air());
				}
			} else if (d < half + 1 && half > 0) {
				p.set(x, GROUND, s, "asphalt_broken");
			}
		});
		p.prop(373, GROUND - 1, 0, "crystal_ground", S);
		p.prop(378, GROUND - 1, -1, "crystal_small", W);
		p.prop(368, GROUND - 1, 0, "crystal_small", E);
		p.prop(371, y, 3, "crack_road1", S);
		p.prop(377, y, -4, "crack_road0", N);
		p.prop(384, y, 0, "crack_road2", E);
	}

	/** 폐쇄된 출입구와 그 계단. dir: 내려가며 나아가는 x 방향. */
	private static void mouth(Pen p, int no, int m, int x0, int dir) {
		Direction out = dir > 0 ? W : E;
		for (int i = 0; i < 7; i++) {
			int x = x0 + i * dir, y = GROUND - i, k = i;
			p.each(x, m - 2, x, m + 2, (a, s) -> {
				for (int h = HALL - 1; h < GROUND; h++) {
					p.set(a, h, s, tile(a + s, h));
				}
				if (Math.abs(s - m) <= 1) {
					for (int h = y + 1; h <= GROUND + 5; h++) {
						p.set(a, h, s, air());
					}
					p.prop(a, y, s, "metro_stair", out);
				}
			});
			p.prop(x, GROUND + 2, m, k == 0 ? "old_front_" + no : "old_roof_" + k, out);
		}
		int back = x0 + 7 * dir;
		p.prop(back, GROUND + 2, m, "metro_back", out);
		p.prop(x0 + 2 * dir, GROUND - 1, m + 1, "crystal_small", S);
		p.prop(x0 + 5 * dir, GROUND - 4, m - 1, "crystal_small", N);
	}

	/** 비상구와 환기탑이 길로 나오는 작은 건물. */
	private static void hut(Pen p, int x) {
		p.fill(x - 1, GROUND + 1, 6, x + 1, GROUND + 3, 8, "old_concrete");
		p.fill(x - 2, GROUND + 4, 6, x + 2, GROUND + 4, 8, "concrete");
		p.prop(x, GROUND + 2, 5, "old_door", N);
	}

	// ---------------------------------------------------------------- 대합실

	private static void hall(Pen p) {
		int x0 = 324, x1 = 366;
		p.each(x0 - 1, -12, x1 + 1, 11, (x, s) -> {
			boolean edge = x < x0 || x > x1 || s == -12 || s == 11;
			p.set(x, HALL - 1, s, "old_ceiling");
			p.set(x, HALL, s, floor(x, s));
			for (int y = HALL + 1; y <= HALL + 4; y++) {
				p.set(x, y, s, edge ? Canvas.block(y == HALL + 3 ? "old_band" : tile(x + s, y)) : air());
			}
			p.set(x, HALL + 5, s, Zones.noise(x / 5.0, s / 5.0, 507) > 0.66 ? "old_ceiling_b" : "old_ceiling");
			if (!edge) {
				if (wet(x, s, 0.42)) {
					flood(p, x, HALL + 1, s);
				}
				if ((s == -5 || s == 4) && Math.floorMod(x, 9) == 2) {
					for (int y = HALL + 1; y <= HALL + 4; y++) {
						p.set(x, y, s, y == HALL + 3 ? "old_band" : tile(x, y));
					}
				} else if ((s == -8 || s == -1 || s == 7) && Math.floorMod(x, 5) == 1) {
					int h = hash(x, s, 508) % 5;
					p.prop(x, HALL + 4, s, h < 3 ? "old_lamp" : "old_lamp_off", h % 2 == 0 ? E : W);
				} else if (s == 2 || s == -3) {
					p.prop(x, HALL + 4, s, "old_pipe", E);
				} else if (hash(x, s, 509) % 37 == 0) {
					p.prop(x, HALL + 4, s, "old_cable_" + hash(x, s, 510) % 2, hash(x, s, 511) % 2 == 0 ? E : N);
				}
			}
		});
		// 들어온 쪽: 셔터 뒤 짧은 통로
		p.fill(321, HALL, -8, 323, HALL, -6, "old_floor");
		p.fill(321, HALL + 1, -8, 323, HALL + 3, -6, null);
		p.wall(321, HALL + 1, -9, 322, HALL + 4, -9, HALL + 3);
		p.wall(321, HALL + 1, -5, 322, HALL + 4, -5, HALL + 3);
		p.fill(321, HALL + 4, -8, 323, HALL + 4, -6, "old_ceiling");
		p.prop(322, HALL + 2, -7, "old_shutter", W);
		// 2번 출구로 올라가는 자리
		p.fill(367, HALL + 1, 5, 367, HALL + 3, 7, null);
		p.prop(367, GROUND - 6, 5, "metro_stair", E);
		p.prop(367, GROUND - 6, 6, "metro_stair", E);
		p.prop(367, GROUND - 6, 7, "metro_stair", E);
		// 개찰구와 난간
		for (int s = -10; s <= 9; s++) {
			if (s >= -4 && s <= 3) {
				if (s % 2 != 0) {
					p.prop(334, HALL + 1, s, "old_gate", W);
				}
			} else if (s != -8 && s != -7 && s != 6 && s != 7) {
				p.prop(334, HALL + 1, s, "metro_fence", W);
			}
		}
		down(p);
		p.prop(330, HALL + 4, 0, "old_exit_2r", W);
		p.prop(360, HALL + 4, 6, "old_exit_2u", W);
		p.prop(344, HALL + 2, 10, "old_exit_2l", N);
		p.prop(332, HALL + 2, -11, "old_hydrant", S);
		p.prop(356, HALL + 2, 10, "old_hydrant", N);
		p.prop(326, HALL + 2, 10, "old_panel", N);
		p.prop(348, HALL + 2, -11, "metro_map", S);
		p.prop(329, HALL + 1, -11, "vending_lo", S);
		p.prop(329, HALL + 2, -11, "vending_hi", S);
		p.prop(364, HALL + 1, -9, "crystal_ground", W);
		p.prop(350, HALL + 1, 8, "crystal_small", N);
		p.prop(338, HALL + 1, 7, "rubble_low", E);
		p.prop(365, HALL + 1, 1, "rubble", W);
		p.prop(364, HALL + 1, 2, "rubble_low", S);
		p.prop(325, HALL + 1, 3, "rubble", E);
		p.prop(326, HALL + 1, 4, "rubble_low", E);
		p.prop(357, HALL + 1, -10, "rubble_low", N);
		// 역무실과 창고
		room(p, 345, 12, 357, 22);
		p.fill(350, HALL + 1, 11, 351, HALL + 3, 11, null);
		p.prop(348, HALL + 1, 17, "old_desk", E);
		p.prop(354, HALL + 1, 13, "old_desk", S);
		p.prop(346, HALL + 2, 20, "old_panel", E);
		p.prop(355, HALL + 2, 16, "metro_map", W);
		p.prop(350, HALL + 4, 16, "old_lamp", E);
		room(p, 349, -21, 361, -12);
		p.fill(354, HALL + 1, -12, 355, HALL + 3, -12, null);
		p.prop(359, HALL + 1, -14, "old_boxes", W);
		p.prop(352, HALL + 1, -19, "old_boxes", E);
		p.prop(354, HALL + 1, -20, "old_boxes", S);
		p.prop(350, HALL + 1, -18, "crystal_small", E);
		p.prop(355, HALL + 4, -16, "old_lamp", N);
	}

	private static void room(Pen p, int x0, int s0, int x1, int s1) {
		p.each(x0, s0, x1, s1, (x, s) -> {
			boolean edge = x == x0 || x == x1 || s == s0 || s == s1;
			p.set(x, HALL - 1, s, "old_concrete");
			p.set(x, HALL, s, floor(x, s));
			for (int y = HALL + 1; y <= HALL + 4; y++) {
				p.set(x, y, s, edge ? Canvas.block(y == HALL + 1 ? "old_concrete" : tile(x + s, y)) : air());
			}
			p.set(x, HALL + 5, s, "old_ceiling");
		});
	}

	/** 승강장으로 내려가는 멈춘 에스컬레이터와 계단. */
	private static void down(Pen p) {
		int x0 = 340;
		for (int k = 0; k < HALL - PLATFORM; k++) {
			int x = x0 + k, y = HALL - k;
			p.each(x, -3, x, 2, (a, s) -> {
				if (s == -3 || s == 2) {
					for (int h = PLATFORM + 1; h < HALL; h++) {
						if (h < y || h > PLATFORM + 5) {
							p.set(a, h, s, "old_tile");
						}
					}
					p.prop(a, HALL + 1, s, "metro_fence", s < 0 ? N : S);
					return;
				}
				for (int h = y + 1; h <= HALL; h++) {
					p.set(a, h, s, air());
				}
				for (int h = PLATFORM + 1; h < y; h++) {
					p.set(a, h, s, "old_tile");
				}
				p.prop(a, y, s, s == -1 || s == 0 ? "metro_stair" : "old_step", W);
			});
		}
		for (int s = -2; s <= 1; s++) {
			p.set(x0 - 1, HALL, s, "old_tactile_dot");
			p.prop(x0 + 7, HALL + 1, s, "metro_fence", E);
			p.set(x0 + 7, PLATFORM, s, "old_tactile_dot");
		}
		p.fill(x0 + 7, HALL, -2, x0 + 7, HALL, 1, "old_floor");
	}

	// ---------------------------------------------------------------- 승강장

	/** 남쪽으로 무너져 내린 승강장 끝. */
	private static int brink(int x) {
		return x < 318 ? 5 : (int) Math.round(3.4 + 2.2 * Zones.noise(x / 6.0, 0, 520) - (x > 352 ? 1 : 0));
	}

	private static void platform(Pen p) {
		int f = PLATFORM, x0 = 312, x1 = 378;
		p.each(x0 - 1, -12, x1, 17, (x, s) -> {
			boolean end = x < x0, north = s == -11, out = s == -12 || s == 17;
			int edge = brink(x);
			int bank = 13 + (int) (3 * Zones.noise(x / 5.0, 8, 521));       // 남쪽 물가의 바위벽
			for (int y = f - 6; y <= f + 6; y++) {
				if (end || out || s >= bank) {
					p.set(x, y, s, s < 6 && y > f ? tile(s, y) : rock(x, y, s));
				} else if (y == f + 6) {
					p.set(x, y, s, s > 6 ? rock(x, y, s) : Zones.noise(x / 5.0, s / 5.0, 522) > 0.62 ? "old_ceiling_b" : "old_ceiling");
				} else if (north) {
					p.set(x, y, s, y == f + 3 ? "old_band" : y < f ? "old_concrete" : tile(x, y));
				} else if (s < -5) {
					p.set(x, y, s, y < f ? Canvas.block("old_concrete") : air());
				} else if (s <= edge) {
					p.set(x, y, s, y < f ? Canvas.block("old_concrete_b") : y == f ? Canvas.block(s == -4 ? Math.floorMod(x, 5) == 0 ? "old_tactile_dot" : "old_tactile_line" : floor(x, s)) : air());
				} else {
					p.set(x, y, s, y < f - 4 ? Canvas.block(rock(x, y, s)) : y < f ? Blocks.WATER.defaultBlockState() : y == f + 5 && s > edge + 2 && Zones.noise(x / 4.0, s / 4.0, 523) > 0.55 ? Canvas.block(rock(x, y, s)) : air());
				}
			}
			if (end || out) {
				return;
			}
			if (s == -5) {
				int h = Math.floorDiv(x, 3), k = hash(h, 3, 524) % 6;
				if (k != 0) {
					p.prop(x, f + 2, s, k < 3 ? "old_psd_b" : "old_psd", N);
				}
				if (hash(h, 5, 525) % 7 != 0) {
					p.prop(x, f + 4, s, "old_head", S);
					p.set(x, f + 5, s, "old_concrete");
				}
				if (Math.floorMod(x, 14) == 8) {
					p.prop(x, f + 4, s + 1, "old_name", S);
				}
			}
			if (s == -9 && x > 312) {
				p.prop(x, f, s, "metro_track", E);
			}
			if (s > -5 && s < edge && wet(x, s, 0.36)) {
				flood(p, x, f + 1, s);
			}
			if ((s == -2 || s == 2) && Math.floorMod(x, 6) == 3 && !(x >= 337 && x <= 348)) {
				int h = hash(x, s, 526) % 5;
				p.prop(x, f + 5, s, h < 3 ? "old_lamp" : "old_lamp_off", h % 2 == 0 ? E : W);
			} else if (s == -7) {
				p.prop(x, f + 5, s, "old_pipe", E);
			} else if (s > -4 && s < edge && hash(x, s, 527) % 31 == 0 && !(x >= 338 && x <= 348)) {
				p.prop(x, f + 5, s, "old_cable_" + hash(x, s, 528) % 2, hash(x, s, 529) % 2 == 0 ? E : N);
			}
			if ((x == 324 || x == 333 || x == 356 || x == 366) && s >= 0 && s <= 1) {
				for (int y = f + 1; y <= f + 5; y++) {
					p.set(x, y, s, y == f + 3 ? "old_band" : tile(x + s, y));
				}
			}
			// 물 위로 남은 교각
			if (s == 10 && Math.floorMod(x, 13) == 5) {
				for (int y = f - 4; y <= f + 5; y++) {
					p.set(x, y, s, "old_concrete_b");
				}
			}
		});
		train(p, 326, f, -8, "wreck_blue_a", W);
		train(p, 342, f, -8, "wreck_blue_b", W);
		p.prop(319, f + 5, 0, "metro_lcd", E);
		p.prop(351, f + 5, 0, "old_exit_2u", E);
		p.prop(322, f + 5, 2, "old_exit_4u", E);
		p.prop(360, f + 1, -2, "metro_bench", S);
		p.prop(329, f + 1, 2, "metro_bench", N);
		p.prop(314, f + 1, -3, "crystal_ground", E);
		p.prop(357, f + 1, -4, "crystal_small", S);
		p.prop(367, f + 1, 3, "crystal_ground", N);
		p.prop(334, f + 1, 3, "crystal_small", N);
		p.prop(345, f + 2, 13, "crystal_wall", N);
		p.prop(321, f + 1, 12, "crystal_ground", N);
		p.prop(371, f + 2, -10, "crystal_wall", S);
		p.prop(373, f + 6, 0, "crystal_hang", S);
		for (int[] k : new int[][] {{318, -2}, {348, 3}, {363, -3}, {369, 2}, {376, -1}, {374, 3}}) {
			p.prop(k[0], f + 1, k[1], "rubble_low", Direction.from2DDataValue(k[0] & 3));
		}
		p.prop(353, f, -8, "rubble", S);
		p.prop(377, f + 1, 1, "rubble", W);
	}

	/** 부서진 전동차. 그림은 메시 한 장이고, 부딪히는 것은 보이지 않는 벽이 맡는다. */
	private static void train(Pen p, int x, int y, int s, String name, Direction d) {
		p.fill(x - 7, y, s - 2, x + 7, y + 2, s + 1, "unseen");
		p.fill(x - 7, y + 3, s - 1, x + 7, y + 3, s, "unseen");
		p.prop(x, y, s, name, d);
	}

	// ---------------------------------------------------------------- 무너진 구간과 터널

	private static void collapse(Pen p) {
		p.each(376, -15, 398, 14, (x, s) -> {
			double d = Math.pow((x - 387.5) / 12.5, 2) + Math.pow((s + 0.5) / 13.5, 2) + (Zones.noise(x / 4.0, s / 4.0, 530) - 0.5) * 0.5;
			boolean mouth = x < 380 && s >= -10 && s <= 5, far = x > 394 && Math.abs(s + 0.5) < 9;
			if (x < 379 && !mouth) {
				return;
			}
			int top = (int) (58 - 5 * Math.clamp(d, 0, 1) - 2 * Zones.noise(x / 3.0, s / 3.0, 531));
			if (mouth) {
				top = Math.min(top, PLATFORM + 5);
			}
			if (far) {
				top = DEEP + 10;
			}
			int ground = Math.clamp((int) Math.round(PLATFORM - (x - 380) * 0.8 + (Zones.noise(x / 3.0, s / 3.0, 532) - 0.5) * 2.4), DEEP, PLATFORM);
			boolean in = d < 1 || mouth || far;
			for (int y = DEEP - 4; y <= 61; y++) {
				p.set(x, y, s, in && y > ground && y <= top ? air() : Canvas.block(in && y == ground ? hash(x, s, 533) % 4 == 0 ? "old_concrete_c" : "old_concrete" : rock(x, y, s)));
			}
			int h = hash(x, s, 534);
			if (in && ground > DEEP && ground < PLATFORM) {
				if (h % 7 == 0) {
					p.prop(x, ground + 1, s, "rubble_low", Direction.from2DDataValue(h >> 4 & 3));
				} else if (h % 19 == 0) {
					p.prop(x, ground + 1, s, "rubble", Direction.from2DDataValue(h >> 4 & 3));
				}
			}
			if (in && !mouth && !far && h % 13 == 1) {
				p.prop(x, top, s, "old_rebar", Direction.from2DDataValue(h >> 4 & 3));
			}
		});
		p.prop(386, 57, -4, "crystal_hang", E);
		p.prop(391, 44, 9, "crystal_ground", W);
		p.prop(384, 49, -8, "crystal_ground", E);
	}

	private static void tunnel(Pen p) {
		p.each(394, -14, 425, 13, (x, s) -> {
			for (int y = DEEP - 4; y <= DEEP + 14; y++) {
				double r = Math.hypot(s + 0.5, Math.max(0, y + 0.5 - 38.5));
				boolean in = y > DEEP && r < 10.6;
				if (in) {
					p.set(x, y, s, air());
				} else if (y <= DEEP && Math.abs(s + 0.5) < 11 || r < 13.5) {
					p.set(x, y, s, y == DEEP ? floor(x, s) : y < DEEP ? rock(x, y, s) : "old_concrete");
				}
			}
			double a = Math.abs(s + 0.5);
			if (a > 7 && a < 10.6 && x > 396 && !(x > 412 && x < 416 && s > 0)) {
				p.set(x, DEEP + 1, s, a < 8 ? "old_tactile_line" : floor(x, s));
			}
		});
		for (int x = 398; x <= 422; x += 4) {
			p.prop(x, 49, 0, x == 414 || x == 402 ? "vault_b" : "vault", E);
		}
		p.each(397, -5, 442, 3, (x, s) -> {
			if ((s == -5 || s == 3) && hash(x / 3, s, 540) % 5 != 0) {
				p.prop(x, DEEP + 1, s, "metro_track", E);
			}
		});
		train(p, 411, DEEP + 1, -4, "wreck_red_a", E);
		train(p, 417, DEEP + 1, 4, "wreck_red_b", E);
		train(p, 402, DEEP + 1, 4, "wreck_red_c", E);
		p.prop(400, 48, -4, "crystal_hang", E);
		p.prop(414, 48, 5, "crystal_hang", N);
		p.prop(424, DEEP + 1, -8, "crystal_ground", E);
		p.prop(406, DEEP + 4, -10, "old_name", S);
		p.prop(404, DEEP + 5, -9, "old_lamp", E);
		p.prop(418, DEEP + 5, -9, "old_lamp", W);
		p.prop(410, DEEP + 5, 8, "old_lamp", E);
	}

	// ---------------------------------------------------------------- 깊은 곳

	/** 깊은 곳의 안쪽 정도. 1 보다 작으면 안. */
	static double deep(int x, int s) {
		return Math.pow((x + 0.5 - CX) / RX, 2) + Math.pow((s + 0.5) / RS, 2) + (Zones.noise(x / 5.0, s / 5.0, 550) - 0.5) * 0.28;
	}

	/** 바닥이 갈라진 곳. 0 이면 멀쩡하고, 1 이면 틈, 2 면 물. */
	static int gap(int x, int s) {
		double pool = Math.pow((x - 446) / 9.0, 2) + Math.pow((s - 0.5) / 3.6, 2) + (Zones.noise(x / 3.0, s / 3.0, 551) - 0.5) * 0.9;
		if (pool < 0.75) {
			return 2;
		}
		double a = s + 13 + Math.sin(x * 0.42) * 2.2 - (x - 450) * 0.2, b = s - 9 - Math.sin(x * 0.5) * 1.6 + (x - 450) * 0.42;
		return Math.abs(a) < 0.8 && x > 437 && x < 463 || Math.abs(b) < 0.75 && x > 452 && x < 468 ? 1 : 0;
	}

	private static void cavern(Pen p) {
		p.each(418, -34, 482, 33, (x, s) -> {
			double d = deep(x, s);
			if (d > 1.7 || x < 420) {
				return;
			}
			int top = DEEP + 3 + (int) Math.round(18 * Math.sqrt(Math.max(0, 1 - d)) + 2.5 * Zones.noise(x / 3.0, s / 3.0, 552));
			top = Math.min(top, 60);
			int gap = d < 0.86 ? gap(x, s) : 0;
			for (int y = DEEP - 6; y <= 61; y++) {
				boolean in = d < 1 && y > DEEP && y <= top;
				if (in) {
					p.set(x, y, s, air());
				} else if (gap > 0 && y > (gap == 1 ? DEEP - 1 : DEEP - 4) && y <= DEEP) {
					p.set(x, y, s, gap == 2 && y < DEEP ? Blocks.WATER.defaultBlockState() : air());
				} else if (y == DEEP && d < 1) {
					double n = Zones.noise(x / 6.0, s / 6.0, 553);
					p.set(x, y, s, n > 0.66 ? "old_concrete" : s == -8 && x < 440 ? "old_tactile_line" : floor(x, s));
				} else {
					p.set(x, y, s, gap == 1 && y == DEEP - 1 ? "rift_arc" : rock(x, y, s));
				}
			}
			int h = hash(x, s, 554);
			if (gap == 0 && d < 0.95) {
				if (h % 61 == 0) {
					p.prop(x, DEEP + 1, s, "rubble_low", Direction.from2DDataValue(h >> 5 & 3));
				} else if (d > 0.8 && h % 9 == 0) {
					p.prop(x, DEEP + 1, s, h % 2 == 0 ? "rubble" : "rubble_low", Direction.from2DDataValue(h >> 5 & 3));
				}
			}
			if (d < 0.9 && h % 71 == 3) {
				p.prop(x, top, s, "old_cable_1", Direction.from2DDataValue(h >> 5 & 3));
			}
		});
		for (int[] k : new int[][] {{440, -20, 0}, {458, -23, 1}, {431, 10, 2}, {470, -12, 3}, {436, 6, 1}}) {
			p.prop(k[0], DEEP + 1, k[1], "crystal_ground", Direction.from2DDataValue(k[2]));
		}
		p.prop(465, DEEP + 1, 4, "crystal_small", W);
		p.prop(429, DEEP + 1, -13, "crystal_small", E);
		for (int[] k : new int[][] {{448, -6}, {436, -15}, {460, -14}, {440, 8}, {462, 2}}) {
			hang(p, k[0], k[1]);
		}
		for (int[] k : new int[][] {{428, -9, 1}, {452, -18, 2}, {466, -6, 3}, {433, 14, 1}}) {
			post(p, k[0], DEEP + 1, k[1], 5, Direction.from2DDataValue(k[2]));
		}
		p.prop(430, DEEP + 1, -18, "old_boxes", E);
		p.prop(431, DEEP + 1, -19, "old_boxes", S);
		p.prop(429, DEEP + 1, -17, "old_boxes", N);
	}

	private static void hang(Pen p, int x, int s) {
		double d = deep(x, s);
		int top = Math.min(60, DEEP + 3 + (int) Math.round(18 * Math.sqrt(Math.max(0, 1 - d)) + 2.5 * Zones.noise(x / 3.0, s / 3.0, 552)));
		p.prop(x, top, s, "crystal_hang", Direction.from2DDataValue(x & 3));
	}

	private static void post(Pen p, int x, int y, int s, int h, Direction d) {
		p.prop(x, y, s, "old_post_base", d);
		for (int k = 1; k < h; k++) {
			p.prop(x, y + k, s, "old_post", d);
		}
		p.prop(x, y + h, s, "old_post_head", d);
	}

	// ---------------------------------------------------------------- 기계실

	private static void machines(Pen p) {
		p.each(430, 11, 473, 26, (x, s) -> {
			boolean edge = x == 473 || s == 26;
			for (int y = DEEP; y <= UPPER + 6; y++) {
				if (y > DEEP && !edge) {
					p.set(x, y, s, air());
				} else if (y == DEEP) {
					p.set(x, y, s, floor(x, s));
				} else {
					p.set(x, y, s, rock(x, y, s));
				}
			}
			p.set(x, UPPER + 7, s, rock(x, UPPER + 7, s));
		});
		// 아래층과 위층의 발판
		p.each(446, 12, 472, 17, (x, s) -> p.prop(x, LOWER, s, "rust_deck", N));
		p.each(430, 18, 472, 25, (x, s) -> p.prop(x, UPPER, s, "rust_deck", N));
		p.each(465, 14, 468, 17, (x, s) -> p.prop(x, UPPER, s, "rust_deck", N));
		p.each(430, 12, 472, 25, (x, s) -> {
			boolean col = Math.floorMod(x - 432, 8) == 0;
			if (col && (s == 18 || s == 25)) {
				for (int y = DEEP + 1; y < UPPER; y++) {
					p.prop(x, y, s, "rust_post", N);
				}
			} else if (col && s == 12 && x >= 446) {
				for (int y = DEEP + 1; y < LOWER; y++) {
					p.prop(x, y, s, "rust_post", N);
				}
			}
			if (s == 18) {
				if (!col) {
					p.prop(x, UPPER - 1, s, "rust_truss", N);
				}
				if (x < 465 || x > 468) {
					p.prop(x, UPPER + 1, s, "rust_rail", N);
				}
			}
			if (s == 12 && x >= 446 && (x < 456 || x > 457)) {
				p.prop(x, LOWER + 1, s, "rust_rail", N);
			}
		});
		// 철계단: 바닥 → 아래층 → 위층
		for (int k = 0; k < 5; k++) {
			for (int s = 13; s <= 14; s++) {
				p.prop(441 + k, DEEP + 1 + k, s, "rust_stair", W);
			}
		}
		for (int k = 0; k < 7; k++) {
			for (int s = 16; s <= 17; s++) {
				p.prop(458 + k, LOWER + 1 + k, s, "rust_stair", W);
			}
		}
		for (int x = 465; x <= 468; x++) {
			p.prop(x, UPPER + 1, 14, "rust_rail", N);
		}
		for (int s = 14; s <= 17; s++) {
			p.prop(468, UPPER + 1, s, "rust_rail", E);
		}
		p.prop(446, UPPER + 1, 23, "transformer", N);
		p.prop(453, UPPER + 1, 23, "transformer", N);
		p.prop(461, UPPER + 1, 23, "generator", N);
		p.prop(449, LOWER + 1, 15, "generator", N);
		p.prop(471, LOWER + 1, 16, "control_box", W);
		p.prop(470, LOWER + 1, 16, "old_panel", N);
		p.prop(450, DEEP + 1, 22, "transformer", N);
		p.prop(464, DEEP + 1, 22, "generator", N);
		p.prop(456, DEEP + 1, 24, "control_box", N);
		p.prop(457, DEEP + 1, 24, "control_box", N);
		p.prop(440, DEEP + 1, 23, "old_boxes", N);
		p.prop(441, DEEP + 1, 24, "old_boxes", W);
		post(p, 448, DEEP + 1, 11, 4, N);
		post(p, 464, LOWER + 1, 13, 3, N);
		post(p, 442, UPPER + 1, 19, 3, S);
		post(p, 458, UPPER + 1, 19, 3, S);
		p.prop(436, UPPER + 6, 21, "old_cable_1", N);
		p.prop(450, UPPER + 6, 20, "old_cable_1", N);
		p.prop(463, UPPER + 6, 21, "old_cable_1", E);
		p.prop(471, DEEP + 1, 23, "crystal_ground", W);
		p.prop(472, UPPER + 3, 24, "crystal_wall", W);
		p.fill(470, UPPER + 1, 19, 472, UPPER + 5, 19, "old_concrete");
		p.fill(470, UPPER + 1, 23, 472, UPPER + 5, 23, "old_concrete");
	}

	/** 역무실에서 기계실 위층으로 가는 정비 통로. */
	private static void passage(Pen p) {
		p.each(357, 18, 431, 23, (x, s) -> {
			int f = x < 420 ? HALL : Math.max(UPPER, HALL - (x - 419));
			boolean wide = x >= 382 && x <= 388;
			boolean edge = s == 18 || s == 23 || s == 22 && !wide;
			if (x == 357 && (s < 20 || s > 21)) {
				return;
			}
			for (int y = f - 1; y <= f + 4; y++) {
				p.set(x, y, s, y == f ? Canvas.block("old_concrete") : y > f && y < f + 4 && !edge ? air() : Canvas.block(y == f + 4 || y < f ? "old_concrete" : tile(x + s, y)));
			}
			if (edge) {
				return;
			}
			if (x >= 420 && x < 427) {
				p.prop(x, f, s, "metro_stair", W);
				p.set(x, f + 4, s, air());
				p.set(x, f + 5, s, "old_concrete");
			} else if (s == 19) {
				p.prop(x, f + 3, s, "old_pipe", E);
			}
			if (s == 20 && x < 420) {
				if (wet(x, s, 0.5)) {
					flood(p, x, f + 1, s);
				}
				if (Math.floorMod(x, 9) == 4) {
					int h = hash(x, 0, 560) % 3;
					p.prop(x, f + 3, s, h == 0 ? "old_lamp_off" : "old_lamp", E);
				} else if (hash(x, 1, 561) % 11 == 0) {
					p.prop(x, f + 3, s, "old_cable_2", N);
				}
			}
			if (s == 21 && x < 420 && wet(x, s, 0.5)) {
				flood(p, x, f + 1, s);
			}
		});
		p.prop(374, HALL + 1, 21, "crystal_small", N);
		p.prop(403, HALL + 1, 19, "crystal_small", S);
		p.prop(366, HALL + 2, 21, "old_panel", N);
		p.prop(394, HALL + 2, 21, "old_hydrant", N);
		p.prop(398, HALL + 1, 21, "rubble_low", N);
		p.fill(431, UPPER + 1, 20, 431, UPPER + 3, 21, null);
	}

	// ---------------------------------------------------------------- 서쪽 끝

	private static void west(Pen p) {
		// 막힌 선로
		p.each(296, -12, 311, -4, (x, s) -> {
			boolean edge = s == -12 || s == -11 || s == -4;
			double heap = (x - 303) * 0.9 + Zones.noise(x / 2.0, s / 2.0, 570) * 3;
			for (int y = PLATFORM - 1; y <= PLATFORM + 6; y++) {
				p.set(x, y, s, edge || y < PLATFORM || y == PLATFORM + 6 || PLATFORM + 5 - y > heap - 1 && x < 306 ? Canvas.block(x < 306 && !edge ? rock(x, y, s) : "old_concrete") : air());
			}
			if (s == -9 && x > 306) {
				p.prop(x, PLATFORM, s, "metro_track", E);
			}
		});
		p.fill(311, PLATFORM, -10, 311, PLATFORM + 5, -6, null);
		p.prop(308, PLATFORM, -7, "rubble", E);
		p.prop(310, PLATFORM, -6, "crystal_small", E);
		// 4번 출구로 가는 비상 통로
		p.each(291, -4, 311, 3, (x, s) -> {
			boolean edge = x == 291 || s == -4 || s == 3;
			for (int y = PLATFORM - 1; y <= PLATFORM + 5; y++) {
				p.set(x, y, s, y == PLATFORM ? Canvas.block(floor(x, s)) : y > PLATFORM && y < PLATFORM + 4 && !edge ? air() : Canvas.block(y == PLATFORM + 3 ? "old_band" : y > PLATFORM ? tile(x + s, y) : "old_concrete"));
			}
			if (!edge && x > 296 && wet(x, s, 0.45)) {
				flood(p, x, PLATFORM + 1, s);
			}
		});
		p.wall(311, PLATFORM + 1, -5, 311, PLATFORM + 5, 5, PLATFORM + 3);
		p.fill(311, PLATFORM + 1, -2, 311, PLATFORM + 3, 1, null);
		// 셔터가 닫히는 문틀
		p.fill(295, PLATFORM + 1, 1, 295, PLATFORM + 3, 2, "old_concrete");
		p.fill(295, PLATFORM + 1, -3, 295, PLATFORM + 3, -3, "old_concrete");
		p.prop(292, PLATFORM + 2, -1, "old_door", E);
		p.prop(306, PLATFORM + 3, -1, "old_lamp", E);
		p.prop(300, PLATFORM + 3, -1, "old_lamp_off", W);
		p.prop(309, PLATFORM + 2, 2, "old_exit_4r", N);
		p.prop(303, PLATFORM + 2, -3, "old_panel", S);
		p.prop(301, PLATFORM + 1, 0, "rubble_low", E);
	}

	/** 길에서 보는 갈라진 건물. */
	static void lot(Canvas c, int x, int z, int w, int dep) {
		Frame f = c.new Frame(x, z, Direction.SOUTH);
		Buildings.ruin(f, w, dep, 4);
		int top = GROUND + 1 + 4 + 9;
		for (int u = -1; u <= w; u++) {
			for (int v = -2; v <= dep; v++) {
				// 왼쪽 위 모서리는 무너져 내렸다
				double bite = Math.hypot(Math.hypot(u - 1.5, v - 2), 0);
				for (int y = GROUND + 1; y <= top + 5; y++) {
					BlockState b = c.at(f.x(u, v), y, f.z(u, v));
					if (b == null || b.isAir()) {
						continue;
					}
					double d = Math.hypot(bite, (y - top) * 0.8) + (Zones.noise((u + v) / 2.0, y / 2.0, 590) - 0.5) * 3;
					String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
					if (d < 5.5 || y > top + 1 && u < 9) {
						f.set(u, y, v, air());
					} else if (d < 6.8 && !id.contains("window")) {
						f.set(u, y, v, "old_concrete_c");
					} else if (id.contains("window")) {
						Direction to = b.hasProperty(kr.rift.block.PropBlock.FACING) ? b.getValue(kr.rift.block.PropBlock.FACING) : f.front;
						if (hash(u / 3, y / 3, v / 3 + 591) % 4 == 0) {
							f.set(u, y, v, air());
						} else {
							f.prop(u, y, v, "old_window", to);
						}
					} else if (id.startsWith("shop_glass")) {
						f.prop(u, y, v, "old_window", f.front);
					} else if (id.startsWith("sign_") || id.startsWith("awning") || id.startsWith("aircon") || id.startsWith("light_panel") || id.startsWith("vending") || id.startsWith("menu") || id.startsWith("planter") || id.startsWith("cafe")) {
						f.set(u, y, v, air());
					} else if (id.startsWith("plaster") && Zones.noise((u + v) / 3.0, y / 3.0, 592) > 0.68) {
						f.set(u, y, v, hash(u + v, y, 593) % 3 == 0 ? "old_concrete_c" : "old_concrete_b");
					}
				}
			}
		}
		for (int y = top; y > GROUND + 2; y--) {
			BlockState b = c.at(f.x(3, 3), y - 1, f.z(3, 3));
			if (b != null && !b.isAir()) {
				f.prop(3, y, 3, "crystal_ground", f.front);
				break;
			}
		}
	}
}
