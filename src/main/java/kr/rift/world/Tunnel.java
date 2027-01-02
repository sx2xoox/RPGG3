package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayList;
import java.util.List;
import kr.rift.world.Site.Box;
import kr.rift.world.Site.Breaker;
import kr.rift.world.Site.Exit;
import kr.rift.world.Site.Lair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 갈마재터널. 도시 동쪽 끝에서 산으로 들어가는 버려진 고속도로다: 요금소, 터널, 노면이 꺼져 드러난 동굴, 나란히 뚫린 피난통로.
 * x 는 월드 좌표 그대로, s 는 길 가운데(z=-192)에서 남쪽으로 잰 거리.
 */
public final class Tunnel {
	public static final int Z = -192;
	/** 길이 시작되는 교차로, 요금소, 터널 입구, 막힌 끝. */
	static final int ROAD = 2166, TOLL = 2190, FACE = 2226, END = 2394;
	/** 꺼진 자리의 가운데와 동굴 바닥, 환기탑이 선 평지. */
	static final int CX = 2314, CAVE = 51, VENT = 2383, PAD = GROUND + 30;
	private static final int Y = GROUND + 1;
	/** 하늘로 뚫린 구멍의 반지름과 그 자리 땅 높이. */
	private static final int CRATER = 9, LID = GROUND + 19;
	public static final AABB INSIDE = new AABB(FACE + 4, 48, Z - 26, END + 6, GROUND + 15, Z + 34);
	public static final Vec3 DOOR = at(FACE + 0.5, Y, 0.5), START = at(FACE + 8.5, Y, 0.5), MOUTH = at(FACE - 5.5, Y, 0.5);

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	private static Vec3 at(double x, double y, double s) {
		return new Vec3(x, y, Z + s);
	}

	private static BlockPos pos(int x, int y, int s) {
		return new BlockPos(x, y, Z + s);
	}

	private static Box box(int x, int y, int s, String kind, Direction facing, int tier) {
		return new Box(pos(x, y, s), kind, facing, tier);
	}

	private static Lair lair(double x, double y, double s, String... mobs) {
		return new Lair(at(x, y, s), mobs);
	}

	public static final List<Exit> EXITS = List.of(
		new Exit("피난통로", new AABB(2246, Y, Z + 18, 2249.5, Y + 4, Z + 23), at(2248, Y, 20.5), at(2214.5, Y, 15.5), 90, pos(2246, Y + 1, 20), "mall_gate", null, E),
		new Exit("배수로", new AABB(2270, CAVE + 1, Z - 17, 2274, CAVE + 5, Z - 12), at(2272, CAVE + 1, -13.5), at(2206.5, Y, -15.5), 90, pos(2270, CAVE + 2, -14), "mall_gate", null, E),
		new Exit("환기탑 승강기", new AABB(2385, Y, Z + 18, 2388.5, Y + 4, Z + 23), at(2386.5, Y, 20.5), at(VENT - 8.5, PAD + 1, 20.5), 90, pos(2388, Y + 1, 20), "old_lift", "old_lift_on", W));

	public static final List<Box> BOXES = List.of(
		box(2240, Y, -9, "old_bag", S, 1), box(2257, Y, 9, "crate", N, 1), box(2270, Y, -9, "locker", S, 1), box(2288, Y, 9, "old_bag", N, 1),
		box(2247, Y, 31, "locker", N, 1), box(2250, Y, 31, "safe", N, 2), box(2255, Y, 31, "crate", N, 2),
		box(2270, Y, 22, "old_bag", N, 1), box(2298, Y, 32, "crate", N, 2), box(2311, Y, 32, "locker", N, 2), box(2326, Y, 22, "crate", N, 1), box(2358, Y, 18, "locker", S, 2),
		box(2303, CAVE + 1, -19, "crate", S, 2), box(2327, CAVE + 1, -17, "safe", S, 3), box(2280, CAVE + 1, -13, "old_bag", N, 2),
		box(2338, Y, -9, "crate", S, 2), box(2352, Y, 9, "old_bag", N, 2), box(2366, Y, -9, "locker", S, 2), box(2370, Y, 9, "crate", N, 3),
		box(2384, Y, 3, "crate", W, 3), box(2383, Y, -6, "safe", W, 3), box(2379, Y, 16, "old_bag", S, 2));

	public static final List<Lair> LAIRS = List.of(
		lair(2258, Y, -3, "hound", "hound"), lair(2274, Y, 4, "hound"), lair(2252, Y, 28, "crawler"),
		lair(2286, Y, 20, "hound", "hound"), lair(2330, Y, 20, "crawler"),
		lair(2306, CAVE + 1, -12, "crawler", "hound"), lair(2324, CAVE + 1, -10, "dynamo"), lair(2314, CAVE + 1, 1, "hound", "hound"),
		lair(2342, Y, 0, "dozer"), lair(2354, Y, 4, "hound", "hound"), lair(2364, Y, -4, "dynamo", "hound"), lair(2376, Y, 2, "dozer", "hound"));

	public static final List<Breaker> BREAKERS = List.of(
		new Breaker(pos(2281, Y, -10), S, at(2264, Y, 0), "hound", "hound", "crawler"),
		new Breaker(pos(2304, Y, 32), N, at(2304, Y, 20.5), "dynamo", "hound", "hound"),
		new Breaker(pos(2378, Y, -10), S, at(2360, Y, 0), "dozer", "crawler", "hound"));

	public static final Site SITE = new Site("tunnel", "갈마재터널", INSIDE, DOOR, START, -90, MOUTH, 90, "", ARENA(), EXITS, BOXES, LAIRS, BREAKERS);

	private static Vec3 ARENA() {
		return at(CX, CAVE + 1, -6);
	}

	/** 안벽 한 토막은 네 칸이다. 가로 통로가 뚫리는 자리. */
	private static final int[] CROSS = {2261, 2341, 2373};

	private Tunnel() {
	}

	// ---------------------------------------------------------------- 산 모양

	static boolean near(int x, int z) {
		return x >= ROAD - 20 && x <= 2440 && Math.abs(z - Z) < 80;
	}

	private static double rise(double d, double r, double h) {
		return d >= r ? 0 : h * (1 - d / r * d / r);
	}

	/** 바위가 솟은 봉우리의 높이. 모난 단으로 끊는다. */
	private static double peak(int x, int s) {
		double n = (Zones.noise(x / 3.0, s / 3.0, 701) - 0.5) * 3;
		double h = Math.max(rise(Math.hypot(x - 2266, s - 13) + n, 11, 11), Math.max(rise(Math.hypot(x - 2290, s + 20) + n, 9, 7), rise(Math.hypot(x - 2344, s - 2) + n, 13, 13)));
		return Math.floor(h / 1.5) * 1.5;
	}

	/** 산지의 높이 h 를 길과 입구와 구멍에 맞게 깎거나 돋운다. */
	static double shape(int x, int z, double h) {
		if (!near(x, z)) {
			return h;
		}
		int s = z - Z;
		double a = Math.abs(s + 0.5), jag = (Zones.noise(x / 4.0, s / 4.0, 702) - 0.5) * 3;
		if (x < FACE) {
			return a < 18 ? GROUND : Math.min(h, GROUND + Math.floor(Math.max(0, a - 18 + jag) * 1.5 / 2) * 2);
		}
		if (a < 42) {
			h = Math.max(h, GROUND + 18);
		}
		double r = Math.hypot(x + 0.5 - CX, s + 3);
		h = Math.min(h, LID + Math.floor(Math.max(0, r - CRATER - 4 + jag) * 0.9 / 2) * 2);
		h += peak(x, s);
		double v = Math.max(Math.abs(x - VENT), Math.abs(s - 20));
		if (v < 30) {
			double k = Math.max(0, v - 9);
			h = Math.clamp(h, PAD - k, PAD + k);
		}
		return h;
	}

	/** 흙이 붙어 있지 못하는 가파른 자리. */
	static boolean crag(int x, int z) {
		if (!near(x, z)) {
			return false;
		}
		if (x >= FACE && peak(x, z - Z) > 1) {
			return true;
		}
		double h = Hills.height(x, z);
		return h - Hills.height(x - 1, z) > 1.4 || h - Hills.height(x + 1, z) > 1.4 || h - Hills.height(x, z - 1) > 1.4 || h - Hills.height(x, z + 1) > 1.4;
	}

	/** 나무와 산책길을 두지 않는 자리. */
	static boolean bare(int x, int z) {
		int s = z - Z;
		return near(x, z) && (x < FACE + 4 && Math.abs(s) < 20 || Math.hypot(x - CX, s + 3) < CRATER + 5 || Math.max(Math.abs(x - VENT), Math.abs(s - 20)) < 10 || x >= FACE && peak(x, s) > 0);
	}

	/** 도시 쪽 교차로에서 길이 이어지는 자리. 가로수와 난간을 비운다. */
	static boolean entrance(int x, int z) {
		return x >= ROAD - 1 && x <= ROAD + 8 && Math.abs(z - Z) <= 10;
	}

	static String rock(int x, int y, int z) {
		return Zones.noise((x + z) / 5.0, y / 4.0 + x / 9.0, 703) > 0.5 ? "crag" : "crag_b";
	}

	// ---------------------------------------------------------------- 짓기

	/** s 를 쓰는 붓. */
	private record Pen(Canvas c) {
		void set(int x, int y, int s, String b) {
			c.set(x, y, Z + s, b);
		}

		void air(int x, int y, int s) {
			c.set(x, y, Z + s, Blocks.AIR.defaultBlockState());
		}

		void prop(int x, int y, int s, String b, Direction d) {
			c.prop(x, y, Z + s, b, d);
		}

		BlockState at(int x, int y, int s) {
			return c.at(x, y, Z + s);
		}

		boolean free(int x, int y, int s) {
			BlockState b = at(x, y, s);
			return b != null && b.isAir();
		}

		void light(int x, int y, int s, int level) {
			if (free(x, y, s)) {
				c.set(x, y, Z + s, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
			}
		}

		void each(int x0, int s0, int x1, int s1, Cell f) {
			for (int x = Math.max(x0, c.x0); x <= Math.min(x1, c.x0 + 15); x++) {
				for (int z = Math.max(Z + s0, c.z0); z <= Math.min(Z + s1, c.z0 + 15); z++) {
					f.at(x, z - Z);
				}
			}
		}

		void fill(int x0, int y0, int s0, int x1, int y1, int s1, String b) {
			each(x0, s0, x1, s1, (x, s) -> {
				for (int y = y0; y <= y1; y++) {
					if (b == null) {
						air(x, y, s);
					} else {
						set(x, y, s, b);
					}
				}
			});
		}
	}

	private interface Cell {
		void at(int x, int s);
	}

	private static Direction any(int h) {
		return Direction.from2DDataValue(h & 3);
	}

	static void build(Canvas c) {
		if (!c.touches(ROAD - 16, Z - 44, 2420, Z + 44)) {
			return;
		}
		Pen p = new Pen(c);
		approach(p);
		toll(p);
		face(p);
		bore(p);
		hollow(p);
		gallery(p);
		end(p);
		crater(p);
		vent(p);
		dress(p);
		light(p);
		Ruin.furnish(c, SITE);
	}

	private static String concrete(int u, int y) {
		// 얼룩과 금은 한 칸씩 떨어져 있다. 이어 붙이면 같은 무늬가 줄을 선다
		double n = Zones.noise(u / 6.0, y / 4.0, 704);
		int h = hash(u, y, 719) % 100;
		return n > 0.5 && h < 7 ? "tunnel_face_c" : n > 0.42 && h < 20 ? "tunnel_face_b" : "tunnel_face";
	}

	private static String deck(int x, int s) {
		return Zones.noise(x / 5.0, s / 4.0, 705) > 0.7 ? "asphalt_broken" : Zones.noise(x / 9.0, s / 6.0, 706) > 0.62 ? "asphalt_patch" : "asphalt";
	}

	/** 찻길의 반폭. 요금소에서 넓어졌다가 터널 앞에서 다시 좁아진다. */
	private static int wide(int x) {
		return x < 2172 ? 5 : x < 2182 ? 5 + (x - 2171) : x < 2200 ? 15 : Math.max(8, 15 - (x - 2199) / 2);
	}

	private static void approach(Pen p) {
		p.each(ROAD - 1, -9, 2171, 8, (x, s) -> {
			for (int y = Y; y < Y + 9; y++) {
				p.air(x, y, s);
			}
		});
		p.each(ROAD - 1, -18, FACE + 3, 17, (x, s) -> {
			double a = Math.abs(s + 0.5);
			int w = wide(x);
			if (x < 2169 && a > 5) {
				return;
			}
			if (a < w) {
				p.set(x, GROUND, s, deck(x, s));
				if (x > 2170 && x < 2180 || x > 2201) {
					if (s == 0 || s == -1) {
						p.prop(x, Y, s, "mark_center", s == 0 ? E : W);
					} else if (a > w - 1 && x < FACE) {
						p.prop(x, Y, s, "mark_side", s > 0 ? W : E);
					} else if (x > 2210 && (s == 4 || s == -5) && x % 4 < 2) {
						p.prop(x, Y, s, "mark_dash", E);
					}
				}
				return;
			}
			if (x >= FACE) {
				return;
			}
			p.set(x, GROUND, s, a < w + 1 ? "curb" : Zones.noise(x / 6.0, s / 6.0, 707) > 0.45 ? "woodland" : "turf");
			if (a > w && a < w + 1 && x > 2171 && !(x > 2203 && x < 2209 && s < 0) && !(x > 2211 && x < 2218 && s > 0)) {
				p.prop(x, Y, s, hash(x / 3, s > 0 ? 1 : 2, 708) % 4 == 0 ? "guardrail_b" : "guardrail", s > 0 ? N : S);
			} else if (a > w + 1) {
				int h = hash(x, s, 709);
				if (h % 5 < 2) {
					p.prop(x, Y, s, h % 5 == 0 ? "tuft_tall" : "tuft", any(h >> 4));
				}
			}
		});
		// 배수로와 피난통로에서 나오는 문
		hatch(p, 2214, 18, N);
		hatch(p, 2206, -19, S);
	}

	/** 비탈에 박힌 콘크리트 출구. */
	private static void hatch(Pen p, int x, int s, Direction out) {
		int d = out.getStepZ();
		p.fill(x - 3, GROUND, Math.min(s, s - d * 3), x + 3, Y + 4, Math.max(s, s - d * 3), "tunnel_face");
		p.fill(x - 3, Y + 5, Math.min(s + d, s - d * 3), x + 3, Y + 5, Math.max(s + d, s - d * 3), "tunnel_face_b");
		p.prop(x, Y + 1, s + d, "old_door", out);
		p.prop(x + 2, Y + 1, s + d, "vine_a", out);
		p.prop(x + 2, Y + 2, s + d, "vine_b", out);
		p.prop(x - 2, Y + 3, s + d, "vine_a", out);
		p.prop(x - 2, Y + 4, s + d, "vine_a", out);
	}

	private static void toll(Pen p) {
		for (int s : new int[] {-12, -4, 4, 12}) {
			p.fill(TOLL - 6, GROUND, s - 1, TOLL + 6, GROUND, s + 1, "curb");
			for (int y = Y; y < Y + 6; y++) {
				p.prop(TOLL - 3, y, s, "toll_post", W);
				p.prop(TOLL + 3, y, s, "toll_post", W);
			}
			p.prop(TOLL, Y, s, "toll_booth", W);
			p.prop(TOLL - 6, Y, s, "toll_lamp", W);
			p.prop(TOLL + 6, Y, s, "toll_lamp", E);
			p.prop(TOLL + 5, Y, s + 1, "tuft", N);
		}
		p.prop(TOLL, Y + 6, 0, "toll_canopy", W);
		// 차로를 막은 것들. 가운데 차로는 비어 있다
		for (int[] b : new int[][] {{TOLL - 8, 7, 0}, {TOLL - 8, 9, 0}, {TOLL - 9, -8, 1}, {TOLL - 8, -7, 1}, {TOLL + 9, 7, 1}, {TOLL + 9, 8, 1}, {TOLL + 11, -9, 0}, {2214, 5, 1}, {2215, -6, 0}}) {
			p.prop(b[0], Y, b[1], b[2] == 0 ? "barricade" : "jersey", b[2] == 0 ? W : E);
		}
		for (int[] b : new int[][] {{TOLL - 10, 5}, {TOLL - 11, 2}, {TOLL - 10, -4}, {2212, 2}, {2216, -2}}) {
			p.prop(b[0], Y, b[1], "cone", N);
		}
		for (int y = 0; y < 5; y++) {
			p.prop(TOLL + 3, Y + y, -14, y % 2 == 0 ? "vine_a" : "vine_b", W);
		}
		car(p, 2207, 4, "husk_b", E, 2);
		car(p, 2179, -3, "husk_a", W, 2);
		lampPost(p, 2176, 11);
		lampPost(p, 2202, -14);
	}

	private static void lampPost(Pen p, int x, int s) {
		Direction d = s > 0 ? N : S;
		p.prop(x, Y, s, "lamp_base", d);
		for (int y = 1; y <= 5; y++) {
			p.prop(x, Y + y, s, "lamp_pole", d);
		}
		p.prop(x, Y + 6, s, "lamp_head", d);
	}

	/** 버려진 차. 그림은 가운데 한 칸이 맡고, 둘레는 보이지 않는 블록이 막는다. long 은 앞뒤로 뻗은 칸. */
	private static void car(Pen p, int x, int s, String mesh, Direction to, int reach) {
		for (int a = -reach; a <= reach; a++) {
			for (int b = -1; b <= 1; b++) {
				p.set(x + a, Y, s + b, "unseen");
				if (mesh.equals("husk_truck")) {
					p.set(x + a, Y + 1, s + b, "unseen");
				}
			}
		}
		p.prop(x, Y, s, mesh, to);
	}

	// ---------------------------------------------------------------- 터널

	/** 터널 단면 안쪽인가. */
	private static boolean tube(int y, int s, double slack) {
		double a = Math.abs(s + 0.5), h = y + 0.5 - Y;
		if (a >= 10.6 + slack || h < 0) {
			return false;
		}
		return h < 3 + (8.1 + slack) * Math.sqrt(1 - Math.pow(a / (10.6 + slack), 2));
	}

	private static void face(Pen p) {
		p.each(FACE, -19, FACE + 1, 18, (x, s) -> {
			double a = Math.abs(s + 0.5);
			int top = Y + 16 - (a > 13 ? (int) ((a - 13) / 2) * 2 : 0);
			for (int y = GROUND; y <= top; y++) {
				p.set(x, y, s, y == top ? "tunnel_face_b" : concrete(s, y));
			}
		});
		p.prop(FACE, Y + 11, 0, "tunnel_collar", W);
		p.prop(FACE - 1, Y + 13, 0, "tunnel_name", W);
		for (int s = -18; s <= 17; s++) {
			int h = hash(s, 3, 710), top = Y + 16 - (Math.abs(s + 0.5) > 13 ? (int) ((Math.abs(s + 0.5) - 13) / 2) * 2 : 0);
			if (h % 3 > 0 && Math.abs(s) > 5) {
				for (int k = 0; k < 2 + h / 5 % 6; k++) {
					if (p.free(FACE - 1, top - k, s)) {
						p.prop(FACE - 1, top - k, s, (h + k) % 2 == 0 ? "vine_a" : "vine_b", W);
					}
				}
			}
		}
		// 입구를 막은 철망. 사이로 안이 보인다
		p.each(FACE + 3, -11, FACE + 3, 10, (x, s) -> {
			for (int y = Y; y < Y + 12; y++) {
				if (tube(y, s, 0.3)) {
					p.set(x, y, s, "unseen");
				}
			}
			p.prop(x, Y, s, "chain_fence", W);
			p.prop(x, Y + 1, s, "chain_top", W);
			if (s % 3 == 0 && Math.abs(s) > 2) {
				p.prop(x - 1, Y, s, "jersey", W);
			}
		});
	}

	/** 노면이 꺼진 정도. 1 보다 작으면 비어 있다. 남쪽 끝 차로는 남았다. */
	private static double sunk(int x, int s) {
		return Math.pow((x + 0.5 - CX) / 15, 2) + Math.pow((s + 3.5) / 8.5, 2) + (Zones.noise(x / 3.0, s / 3.0, 711) - 0.5) * 0.5;
	}

	private static boolean gone(int x, int s) {
		return s < 6 && sunk(x, s) < 1;
	}

	/** 동굴로 내려가는 비탈. 북쪽 벽을 따라 반 칸씩 낮아진다. 비탈이 아니면 -1. */
	private static double ramp(int x, int s) {
		return s >= -10 && s <= -6 && x >= 2288 && x <= 2313 ? GROUND - (x - 2288) * 0.5 : -1;
	}

	private static void bore(Pen p) {
		p.each(FACE, -14, END + 5, 13, (x, s) -> {
			for (int y = GROUND - 2; y <= Y + 13; y++) {
				if (tube(y, s, 0.45)) {
					p.air(x, y, s);
				} else if (x > FACE + 1 && (y < Y ? Math.abs(s + 0.5) < 12 : tube(y, s, 2.6))) {
					p.set(x, y, s, y == GROUND && Math.abs(s + 0.5) < 10.6 ? deck(x, s) : rock(x, y, Z + s));
				}
			}
			double a = Math.abs(s + 0.5);
			if (a < 10.6) {
				// 양옆의 점검 보도
				p.set(x, GROUND, s, a > 9 ? "curb" : deck(x, s));
				if (a < 9 && x > FACE) {
					if (s == 0 || s == -1) {
						p.prop(x, Y, s, "mark_center", s == 0 ? E : W);
					} else if ((s == 4 || s == -5) && x % 5 < 3) {
						p.prop(x, Y, s, "mark_dash", E);
					} else if (a > 8) {
						p.prop(x, Y, s, "mark_side", s > 0 ? W : E);
					}
				}
			}
		});
		for (int x = FACE + 3; x < END; x += 4) {
			int d = Math.abs(x - CX - 1);
			if (d > 10) {
				boolean cross = x == CROSS[0] || x == CROSS[1] || x == CROSS[2];
				p.prop(x, Y + 10, 0, cross ? "tunnel_arch_d" : d < 18 ? "tunnel_arch_c" : d < 26 || hash(x, 1, 712) % 6 == 0 ? "tunnel_arch_b" : "tunnel_arch", d < 18 && x < CX ? W : E);
			}
			if ((x - FACE - 3) % 12 == 8 && d > 10) {
				p.prop(x + 2, Y + 10, 0, d < 22 ? "tunnel_rib_c" : "tunnel_rib", E);
			}
		}
		p.prop(2306, Y + 10, 0, "tunnel_rib_c", W);
		p.prop(2313, Y + 10, 0, "tunnel_rib_b", E);
		p.prop(2321, Y + 10, 0, "tunnel_rib_c", E);
		for (int x : new int[] {2251, 2283, 2351, 2367}) {
			for (int s : new int[] {-4, 3}) {
				p.prop(x, Y + 8, s, "jet_fan", W);
			}
		}
		car(p, 2244, -4, "husk_c", W, 2);
		car(p, 2266, 4, "husk_a", E, 2);
		car(p, 2276, -3, "husk_b", W, 2);
		car(p, 2346, -4, "husk_truck", W, 2);
		car(p, 2361, 5, "husk_truck", E, 2);
		car(p, 2370, -2, "husk_c", W, 2);
		for (int[] k : new int[][] {{2291, 7, 0}, {2292, 9, 1}, {2336, 6, 0}, {2338, 4, 1}, {2248, 5, 1}}) {
			p.prop(k[0], Y, k[1], k[2] == 0 ? "barricade" : "cone", W);
		}
	}

	private static double cave(int x, int y, int s) {
		return Math.pow((x + 0.5 - CX) / 25, 2) + Math.pow((s + 7) / 16.0, 2) + Math.pow(Math.max(0, y - 56) / 7.5, 2) + (Zones.noise(x / 4.0, s / 4.0 + y / 6.0, 713) - 0.5) * 0.4;
	}

	/** 꺼진 노면 밑의 동굴. */
	private static void hollow(Pen p) {
		p.each(2282, -25, 2346, 12, (x, s) -> {
			double r = ramp(x, s);
			boolean in = Math.abs(s + 0.5) < 10.6;
			for (int y = CAVE - 3; y <= GROUND; y++) {
				boolean open = y > CAVE && cave(x, y, s) < 1 && (y < GROUND - 2 || gone(x, s)) || y > CAVE && gone(x, s) && in;
				if (r > 0) {
					int top = (int) Math.floor(r);
					if (y > top) {
						p.air(x, y, s);
						if (y <= GROUND) {
							continue;
						}
					} else if (y == top) {
						p.set(x, y, s, r > top ? "asphalt" : "asphalt_6");
					} else {
						p.set(x, y, s, y > top - 2 ? hash(x, s, 720) % 5 == 0 ? "old_concrete_c" : "old_concrete_b" : rock(x, y, Z + s));
					}
					continue;
				}
				if (open) {
					p.air(x, y, s);
				} else if (y <= CAVE || !(in && y == GROUND)) {
					p.set(x, y, s, in && y >= GROUND - 2 && y < GROUND ? hash(x + y * 5, s, 721) % 5 == 0 ? "old_concrete_c" : "old_concrete" : rock(x, y, Z + s));
				}
			}
			if (r > 0) {
				if (r < GROUND) {
					p.air(x, Y, s);
				}
				return;
			}
			if (gone(x, s) && in) {
				p.air(x, Y, s);
			}
			if (cave(x, CAVE + 1, s) < 1) {
				floor(p, x, s);
			}
		});
		// 배수로
		p.each(2268, -18, 2294, -10, (x, s) -> {
			boolean in = s >= -15 && s <= -12 && x > 2270;
			for (int y = CAVE; y <= CAVE + 5; y++) {
				if (in && y > CAVE && y < CAVE + 4) {
					p.air(x, y, s);
				} else if (x < 2292 && (x == 2270 || s >= -16 && s <= -11) || in) {
					p.set(x, y, s, concrete(x + s, y));
				}
			}
			if (in && s == -14 && x > 2272) {
				p.set(x, CAVE + 1, s, "flood_" + ((x & 1) + 2 * (s & 1)));
			}
		});
		p.prop(2271, CAVE + 4, -14, "tunnel_exit", E);
		// 남은 차로의 난간
		for (int x = 2298; x <= 2330; x++) {
			if (gone(x, 5) && hash(x / 2, 7, 714) % 4 > 0) {
				p.prop(x, Y, 6, hash(x, 2, 715) % 3 == 0 ? "guardrail_b" : "guardrail", S);
			}
		}
	}

	private static void floor(Pen p, int x, int s) {
		double pool = Math.pow((x - 2321) / 8.5, 2) + Math.pow((s + 6) / 5.5, 2) + (Zones.noise(x / 3.0, s / 3.0, 716) - 0.5) * 0.6;
		int h = hash(x, s, 717);
		if (pool < 0.8) {
			p.c.set(x, CAVE, Z + s, Blocks.WATER.defaultBlockState());
			p.set(x, CAVE - 1, s, "old_concrete_c");
		} else if (pool < 1.3 && h % 4 == 0 || h % 17 == 0) {
			p.prop(x, CAVE + 1, s, h % 3 == 0 ? "rubble" : "rubble_low", any(h >> 5));
		} else if (h % 23 == 1) {
			p.set(x, CAVE, s, deck(x, s));
		}
	}

	/** 터널과 나란한 피난통로, 가로 통로, 관리실과 전기실. */
	private static void gallery(Pen p) {
		p.each(2244, 15, 2392, 34, (x, s) -> {
			boolean hall = x >= 2246 && x <= 2386 && s >= 18 && s <= 22, office = x >= 2246 && x <= 2256 && s >= 24 && s <= 31, power = x >= 2296 && x <= 2312 && s >= 24 && s <= 32;
			boolean shaft = x >= 2378 && x <= 2388 && s >= 16 && s <= 24;
			boolean door = s == 23 && (x >= 2250 && x <= 2252 || x >= 2303 && x <= 2305);
			boolean near = s >= 16 && s <= 24 && x < 2390 || s > 22 && (x <= 2258 || x >= 2294 && x <= 2314) || x > 2376;
			int top = shaft ? PAD - 8 : power ? Y + 4 : Y + 3;
			for (int y = GROUND; y <= (shaft || x > 2376 ? PAD - 6 : Y + 6); y++) {
				if (y >= Y && y <= top && (hall || office || power || shaft) || door && y >= Y && y < Y + 3) {
					p.air(x, y, s);
				} else if (near && y <= (x > 2376 && x < 2390 && s > 14 && s < 26 ? PAD - 6 : Y + 5)) {
					p.set(x, y, s, y == GROUND ? hash(x, s, 718) % 9 == 0 ? "old_concrete_b" : "old_concrete" : concrete(x + s * 3, y));
				}
			}
		});
		for (int a : CROSS) {
			p.each(a - 1, 10, a + 1, 17, (x, s) -> {
				for (int y = GROUND; y <= Y + 3; y++) {
					if (y == GROUND) {
						p.set(x, y, s, "old_concrete");
					} else if (y < Y + 3) {
						p.air(x, y, s);
					} else if (s > 11) {
						p.set(x, y, s, "tunnel_face_b");
					}
				}
			});
			for (int x : new int[] {a - 2, a + 2}) {
				p.fill(x, Y, 11, x, Y + 3, 17, "tunnel_face");
			}
			p.prop(a, Y + 3, 9, "tunnel_exit", N);
			p.prop(a, Y + 3, 18, "tunnel_exit", S);
		}
		for (int x = 2250; x <= 2376; x += 9) {
			p.prop(x, Y + 3, 20, hash(x, 5, 719) % 3 == 0 ? "old_lamp" : "old_lamp_off", N);
			if (hash(x, 6, 719) % 3 == 0) {
				p.prop(x + 4, Y + 3, 20, "old_cable_" + x % 2, E);
			}
		}
		for (int x = 2249; x < 2376; x += 2) {
			if (x != 2303 && x != 2305 && x != 2251 && Math.abs(x - 2261) > 2 && Math.abs(x - 2341) > 2 && Math.abs(x - 2373) > 2) {
				p.prop(x, Y + 2, 22, "old_pipe", N);
			}
		}
		// 관리실
		p.prop(2248, Y, 25, "old_desk", S);
		p.prop(2253, Y, 24, "control_box", S);
		p.prop(2255, Y, 24, "old_boxes", S);
		p.prop(2251, Y + 3, 27, "old_lamp", E);
		// 전기실
		p.prop(2298, Y, 27, "transformer", E);
		p.prop(2310, Y, 27, "transformer", W);
		p.prop(2301, Y, 24, "control_box", S);
		p.prop(2307, Y, 24, "control_box", S);
		p.prop(2304, Y + 4, 28, "old_lamp", E);
		p.prop(2309, Y + 3, 31, "old_cable_1", N);
		// 환기 수직구: 위에서 빛이 내려온다
		for (int y = Y + 5; y < PAD - 8; y += 5) {
			p.prop(2380, y, 16, "rust_deck", S);
			p.prop(2383, y, 24, "rust_deck", N);
			p.light(2383, y, 20, 11);
		}
		p.prop(2387, Y + 3, 18, "tunnel_exit", W);
	}

	/** 막힌 끝: 천장까지 쏟아진 바위. */
	private static void end(Pen p) {
		p.each(2380, -12, END + 5, 11, (x, s) -> {
			if (Math.abs(s + 0.5) > 11) {
				return;
			}
			double h = (x - 2384) * 1.15 + (Zones.noise(x / 3.0, s / 3.0, 720) - 0.5) * 4 + Math.abs(s) * 0.12;
			for (int y = Y; y < Y + 12 && y < Y + h; y++) {
				p.set(x, y, s, rock(x + y, y, Z + s));
			}
			int t = Y + (int) Math.ceil(Math.max(0, h)), k = hash(x, s, 721);
			if (h > 0 && h < 8 && k % 4 == 0 && p.free(x, t, s)) {
				p.prop(x, t, s, k % 3 == 0 ? "rubble" : "rubble_low", any(k >> 4));
			}
		});
	}

	/** 천장이 무너져 하늘이 보이는 구멍. 뚜껑은 보이지 않는 블록이다. */
	private static void crater(Pen p) {
		p.each(CX - 20, -22, CX + 20, 16, (x, s) -> {
			double r = Math.hypot(x + 0.5 - CX, s + 3) + (Zones.noise(x / 3.0, s / 3.0, 722) - 0.5) * 3;
			for (int y = Y + 7; y <= LID + 1; y++) {
				double wide = 7 + Math.max(0, y - Y - 11) * 0.45;
				if (r < wide && (y > Y + 10 || tube(y, s, 2.6))) {
					p.c.set(x, y, Z + s, y == LID ? Canvas.block("unseen") : Blocks.AIR.defaultBlockState());
				} else if (r < wide + 2 && y < LID) {
					p.set(x, y, s, rock(x, y, Z + s));
				}
			}
			int h = hash(x, s, 723);
			if (r > 10 && r < 12 && h % 3 == 0 && p.free(x, LID + 1, s)) {
				p.prop(x, LID + 1, s, "tuft_tall", any(h));
			}
		});
		p.prop(CX - 9, LID + 1, -11, "crystal_crown", E);
		p.prop(CX + 8, Y + 11, -8, "crystal_wall", W);
		p.prop(CX - 7, Y + 11, 4, "crystal_drop", E);
	}

	/** 산 위의 환기탑. 승강기가 여기로 올라온다. */
	private static void vent(Pen p) {
		p.each(VENT - 4, 15, VENT + 4, 25, (x, s) -> {
			boolean edge = x == VENT - 4 || x == VENT + 4 || s == 15 || s == 25;
			for (int y = PAD - 5; y <= PAD + 8; y++) {
				boolean slit = edge && y >= PAD + 5 && y <= PAD + 6 && (x + s) % 2 == 0;
				p.set(x, y, s, y == PAD + 8 ? "tunnel_face_b" : slit ? "girder" : concrete(x + s * 2, y));
			}
		});
		p.prop(VENT - 5, PAD + 2, 20, "old_door", W);
		p.prop(VENT - 5, PAD + 5, 20, "exit_light", W);
		p.prop(VENT - 5, PAD + 3, 23, "vine_a", W);
		p.prop(VENT - 5, PAD + 4, 23, "vine_b", W);
		p.prop(VENT - 5, PAD + 5, 23, "vine_a", W);
	}

	private static void dress(Pen p) {
		// 큰 결정
		p.prop(2296, Y, 2, "crystal_spire", E);
		p.prop(2333, Y, -3, "crystal_crown", N);
		p.prop(2310, CAVE + 1, -2, "crystal_crown", E);
		p.prop(2327, CAVE + 1, -14, "crystal_spire", W);
		p.prop(2298, CAVE + 1, -16, "crystal_ground", S);
		p.prop(2334, CAVE + 1, -6, "crystal_ground", N);
		p.prop(2316, CAVE + 1, -20, "crystal_spire", S);
		p.prop(2269, Y, -7, "crystal_ground", E);
		p.prop(2355, Y, -2, "crystal_spire", N);
		p.prop(2374, Y, 6, "crystal_crown", W);
		p.prop(2385, Y + 1, -3, "crystal_crown", W);
		p.prop(2363, Y, -8, "crystal_ground", S);
		p.prop(2287, Y + 7, -7, "crystal_hang", E);
		p.prop(2336, Y + 7, 5, "crystal_hang", W);
		p.prop(2358, Y + 8, 2, "crystal_drop", N);
		p.prop(2381, Y + 8, -4, "crystal_drop", E);
		p.prop(2320, Y, 20, "crystal_small", N);
		p.prop(2306, Y, 31, "crystal_small", N);
		// 등과 비상전화
		for (int x : LAMPS) {
			for (int k = -1; k <= 1; k += 2) {
				p.prop(x, Y + 5, k > 0 ? 9 : -10, lit(x, k) ? "tunnel_lamp_on" : "tunnel_lamp", k > 0 ? N : S);
			}
		}
		for (int x : new int[] {2249, 2289, 2349}) {
			p.prop(x, Y, -10, "tunnel_sos", S);
		}
		p.each(FACE + 5, -10, 2384, 9, (x, s) -> {
			if (!p.free(x, Y, s) || p.free(x, GROUND, s)) {
				return;
			}
			int h = hash(x, s, 724);
			if (Zones.noise(x / 5.0, s / 4.0, 725) > 0.74) {
				p.set(x, Y, s, "flood_" + ((x & 1) + 2 * (s & 1)));
			} else if (h % 43 == 0 && Math.abs(s) > 2) {
				p.prop(x, Y, s, "rubble_low", any(h >> 6));
			} else if (x < 2250 && h % 19 == 1) {
				p.prop(x, Y, s, "tuft", any(h >> 6));
			}
			if (h % 61 == 2 && Math.abs(s) < 8) {
				p.prop(x, Y + 8, s, "old_cable_" + (h >> 7) % 2, (h >> 8) % 2 == 0 ? E : N);
			}
		});
	}

	private static final List<Integer> LAMPS = new ArrayList<>();

	static {
		for (int x = FACE + 7; x < 2382; x += 8) {
			if (x < 2298 || x > 2330) {
				LAMPS.add(x);
			}
		}
	}

	/** 전기가 끊긴 뒤에도 켜져 있는 등. */
	private static boolean lit(int x, int side) {
		return hash(x, side, 726) % 4 == 0;
	}

	private static void light(Pen p) {
		p.each(FACE + 4, -24, 2388, 33, (x, s) -> {
			if (Math.floorMod(x, 6) != 2) {
				return;
			}
			if (s == -6 || s == 5) {
				p.light(x, Y + 5, s, 8);
			}
			if (s == 20 || s == 28) {
				p.light(x, Y + 2, s, 8);
			}
			if (x > 2290 && x < 2338 && (s == -18 || s == -11 || s == -3)) {
				p.light(x, CAVE + 4, s, 10);
			}
			if (s == -13 && x < 2294 && x > 2270) {
				p.light(x, CAVE + 2, s, 8);
			}
		});
	}

	/** 배전반 셋을 모두 올리면 등이 들어오고 제트팬이 돈다. */
	public static void power(Level level, boolean on) {
		for (int x : LAMPS) {
			for (int k = -1; k <= 1; k += 2) {
				put(level, pos(x, Y + 5, k > 0 ? 9 : -10), on || lit(x, k) ? "tunnel_lamp_on" : "tunnel_lamp", k > 0 ? N : S);
			}
		}
		for (int x : new int[] {2251, 2283, 2351, 2367}) {
			for (int s : new int[] {-4, 3}) {
				put(level, pos(x, Y + 8, s), on ? "jet_fan_on" : "jet_fan", W);
			}
		}
	}

	private static void put(Level level, BlockPos at, String name, Direction facing) {
		level.setBlock(at, Canvas.block(name).setValue(kr.rift.block.PropBlock.FACING, facing), Block.UPDATE_CLIENTS);
	}
}
