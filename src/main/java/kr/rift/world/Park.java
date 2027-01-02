package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * 무지개동산. 아파트 단지 세 칸 크기의 버려진 놀이공원이다. 남쪽 정문으로 들어가면 갈라진 광장 너머로 회전목마와 관람차가 보이고,
 * 청룡열차가 북쪽 가장자리를 한 바퀴 돈다. 좌표는 모두 월드 좌표다.
 */
public final class Park {
	/** 공원이 차지하는 칸과 담장 자리. */
	static final int I = 8, J = -13, WI = 3, HJ = 2;
	static final int X0 = 585, X1 = 782, Z0 = -823, Z1 = -714;
	private static final int Y = GROUND + 1, GATE = 684;
	/** 놀이 기구와 광장의 가운데. */
	private static final int WX = 648, WZ = -785, CX = 708, CZ = -752, PX = 690, PZ = -784, HX = 629, HZ = -773;
	public static final AABB INSIDE = new AABB(X0, 48, Z0 - 1, X1 + 1, 130, Z1 - 2);
	public static final Vec3 DOOR = at(GATE, Z1 + 2), START = at(GATE, -721), MOUTH = at(GATE - 7, Z1 + 2), ARENA = at(PX, PZ);

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	private static Vec3 at(double x, double z) {
		return new Vec3(x + 0.5, Y, z + 0.5);
	}

	private static Box box(int x, int z, String kind, Direction facing, int tier) {
		return new Box(new BlockPos(x, Y, z), kind, facing, tier);
	}

	private static Lair lair(int x, int z, String... mobs) {
		return new Lair(at(x, z), mobs);
	}

	public static final List<Exit> EXITS = List.of(
		new Exit("정문 개찰구", new AABB(GATE - 1.5, Y - 1, -720, GATE + 2.5, Y + 3, -716.9), at(GATE, -718), at(GATE + 7, Z1 + 2), 0, new BlockPos(GATE, Y, -717), "barricade", "exit_light", N),
		new Exit("화물 출입구", new AABB(X0 + 0.5, Y - 1, -772, X0 + 4, Y + 3, -767), at(X0 + 2, -770), at(X0 - 3, -770), 90, new BlockPos(X0 + 1, Y + 1, -770), "mall_gate", null, E),
		new Exit("직원 통로", new AABB(663, Y - 1, Z0 + 0.5, 668, Y + 3, Z0 + 4), at(665, Z0 + 2), at(665, Z0 - 3), 180, new BlockPos(665, Y + 1, Z0 + 1), "mall_gate", null, S));

	public static final List<Box> BOXES = List.of(
		box(662, -738, "old_bag", S, 1), box(653, -737, "locker", S, 1), box(700, -727, "old_bag", W, 1), box(757, -724, "crate", E, 1), box(757, -737, "crate", N, 2),
		box(740, -720, "locker", S, 1), box(713, -761, "old_bag", N, 1), box(700, -744, "old_bag", W, 1), box(626, -769, "safe", S, 2), box(641, -793, "crate", N, 2),
		box(657, -777, "old_bag", E, 1), new Box(new BlockPos(763, Y + 2, -763), "safe", S, 3), new Box(new BlockPos(762, Y + 2, -747), "crate", N, 2), box(736, -810, "crate", S, 3), box(711, -811, "safe", S, 3),
		box(600, -770, "crate", E, 2), box(598, -812, "locker", S, 2), box(617, -798, "old_bag", S, 1), box(776, -815, "crate", W, 3), box(776, -775, "locker", W, 2),
		box(620, -728, "old_bag", S, 1), box(600, -736, "crate", E, 2));

	public static final List<Lair> LAIRS = List.of(
		lair(666, -752, "hound", "hound"), lair(722, -734, "hound", "hound"), lair(744, -727, "dynamo"), lair(716, -766, "hound", "sentinel"), lair(636, -768, "crawler"),
		lair(604, -782, "hound_elite"), lair(734, -792, "bulwark"), lair(752, -758, "sentinel", "hound"), lair(620, -811, "crawler", "hound"), lair(700, -811, "hound", "crawler"),
		lair(614, -735, "sentinel"), lair(774, -790, "dynamo", "hound"));

	public static final List<Breaker> BREAKERS = List.of(
		new Breaker(new BlockPos(762, Y + 2, -765), S, at(750, -754), "hound", "hound", "crawler"),
		new Breaker(new BlockPos(HX, Y, HZ + 3), S, at(640, -764), "sentinel", "hound", "hound"),
		new Breaker(new BlockPos(754, Y, -730), E, at(741, -734), "dynamo", "crawler", "hound"));

	public static final Site SITE = new Site("park", "무지개동산", INSIDE, DOOR, START, 180, MOUTH, 0, "teller", ARENA, EXITS, BOXES, LAIRS, BREAKERS);

	/** 배전반을 모두 올리면 켜지는 광장 둘레의 가로등. */
	private static final int[][] RING = {{675, -767}, {705, -768}, {672, -784}, {709, -785}, {676, -801}, {705, -800}};
	private static final int[][] LAMPS = {{677, -727}, {697, -727}, {659, -754}, {724, -766}, {744, -744}, {637, -744}, {612, -745}};
	/** 금: x, z, 반너비. */
	private static final double[][] CRACK = {{669, -733, 0.6}, {676, -738, 2.2}, {684, -742, 3.6}, {692, -741, 2.8}, {698, -736, 1.2}, {701, -732, 0.3}}, BRANCH = {{684, -742, 1.6}, {680, -750, 1.4}, {672, -756, 0.3}};
	/** 포장된 길: 두 끝과 반너비. */
	private static final double[][] PATHS = {{684, -714, 684, -734, 11}, {684, -738, 690, -784, 13}, {690, -742, 708, -752, 13}, {660, -744, 648, -766, 8}, {676, -736, 656, -742, 9}, {700, -730, 746, -730, 7}, {746, -722, 746, -758, 5},
		{712, -762, 746, -757, 4}, {648, -768, 676, -782, 7}, {640, -768, 587, -770, 3.5}, {690, -800, 666, -820, 4}, {656, -742, 612, -742, 3}, {612, -742, 604, -768, 3}, {690, -800, 736, -806, 3}, {746, -757, 760, -752, 3}};

	private static final Map<String, int[]> TRACKS = new HashMap<>();
	private static final int[][] POSTS;

	static {
		try (var in = new InputStreamReader(Park.class.getResourceAsStream("/data/rift/park.json"), StandardCharsets.UTF_8)) {
			JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("tracks").entrySet()) {
				JsonArray a = e.getValue().getAsJsonArray();
				TRACKS.put(e.getKey(), new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()});
			}
			JsonArray p = o.getAsJsonArray("posts");
			POSTS = new int[p.size()][];
			for (int i = 0; i < POSTS.length; i++) {
				JsonArray a = p.get(i).getAsJsonArray();
				POSTS[i] = new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private Park() {
	}

	static boolean covers(int i, int j) {
		return i >= I && i < I + WI && j >= J && j < J + HJ;
	}

	/** 정문 앞 보도. 가로수와 전봇대를 비켜 세운다. */
	static boolean entrance(int x, int z) {
		return Math.abs(x - GATE) <= 12 && z > Z1 - 1 && z <= Z1 + 6 || x >= X0 - 7 && x < X0 && Math.abs(z + 770) <= 4 || z < Z0 && z >= Z0 - 7 && Math.abs(x - 665) <= 4;
	}

	// ---------------------------------------------------------------- 땅

	private static double away(double x, double z, double ax, double az, double bx, double bz) {
		double dx = bx - ax, dz = bz - az, t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0, 1);
		return Math.hypot(x - ax - dx * t, z - az - dz * t);
	}

	/** 금의 가장자리까지의 거리. 안쪽이면 음수. */
	private static double gap(int x, int z) {
		double best = 99, wave = (Zones.noise(x / 2.2, z / 2.2, 901) - 0.5) * 1.9;
		for (double[][] line : new double[][][] {CRACK, BRANCH}) {
			for (int i = 0; i + 1 < line.length; i++) {
				double[] a = line[i], b = line[i + 1];
				double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz), 0, 1);
				best = Math.min(best, Math.hypot(x - a[0] - dx * t, z - a[1] - dz * t) - (a[2] + (b[2] - a[2]) * t));
			}
		}
		return best + wave;
	}

	/** 금의 깊이. 가장자리에서 한 단씩 내려가 다시 걸어 나올 수 있다. */
	private static int deep(int x, int z) {
		double g = gap(x, z);
		return g >= 0 ? 0 : Math.min(5, 1 + (int) (-g * 1.25));
	}

	private static boolean paved(int x, int z) {
		double n = (Zones.noise(x / 4.0, z / 4.0, 902) - 0.5) * 3.4;
		for (double[] p : PATHS) {
			if (away(x, z, p[0], p[1], p[2], p[3]) + n < p[4]) {
				return true;
			}
		}
		return Math.hypot(x - PX, z - PZ) < 19 || Math.hypot(x - CX, z - CZ) + n < 12 || Math.abs(x - WX) < 13 && Math.abs(z - WZ) < 9 || Math.abs(x - HX) < 5 && Math.abs(z - HZ) < 5;
	}

	static void column(Canvas c, int x, int z) {
		BlockState air = Blocks.AIR.defaultBlockState();
		double g = gap(x, z);
		if (g < 2.5) {
			for (int y = GROUND - 7; y < GROUND; y++) {
				c.set(x, y, z, y >= GROUND - 1 ? "soil" : "park_cut");
			}
		}
		if (g < 0) {
			int d = deep(x, z);
			for (int y = GROUND - d + 1; y <= GROUND; y++) {
				c.set(x, y, z, air);
			}
			c.set(x, GROUND - d, z, d < 2 ? "park_stone_b" : "park_cut");
			return;
		}
		if (!paved(x, z)) {
			c.set(x, GROUND, z, Zones.noise(x / 5.0, z / 5.0, 903) > 0.68 ? "soil" : "turf");
			return;
		}
		double r = Math.hypot(x - PX, z - PZ);
		if (r >= 13.5 && r < 15 || r >= 5 && r < 6) {
			c.set(x, GROUND, z, "granite");
			return;
		}
		c.set(x, GROUND, z, g < 3 || Zones.noise(x / 4.0, z / 4.0, 904) > 0.63 ? "park_stone_b" : "park_stone");
	}

	// ---------------------------------------------------------------- 시설

	private static void wall(Canvas c, int x, int y0, int y1, int z) {
		for (int y = y0; y <= y1; y++) {
			if (c.at(x, y, z) == null || c.at(x, y, z).isAir()) {
				c.set(x, y, z, Blocks.BARRIER.defaultBlockState());
			}
		}
	}

	/** 그 안은 보이지 않는 벽으로 채운다. */
	private static void solid(Canvas c, int x0, int z0, int x1, int z1, int high) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				wall(c, x, Y, Y + high - 1, z);
			}
		}
	}

	private static void disk(Canvas c, int cx, int cz, double r, int y0, int y1) {
		for (int x = (int) -r; x <= r; x++) {
			for (int z = (int) -r; z <= r; z++) {
				if (x * x + z * z <= r * r) {
					wall(c, cx + x, y0, y1, cz + z);
				}
			}
		}
	}

	private static void glow(Canvas c, int x, int y, int z, int level) {
		c.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
	}

	static void build(Canvas c) {
		if (!c.touches(X0 - 1, Z0 - 1, X1 + 1, Z1 + 1)) {
			return;
		}
		fence(c);
		gate(c);
		c.prop(WX, Y, WZ, "park_wheel", N);
		for (int a = -1; a <= 1; a += 2) {
			for (int b = -1; b <= 1; b += 2) {
				solid(c, WX + a * 9 - 1, WZ + b * 5 - 1, WX + a * 9 + 1, WZ + b * 5 + 1, 3);
			}
		}
		solid(c, WX - 5, WZ - 3, WX + 4, WZ + 2, 2);
		c.prop(HX, Y, HZ, "park_hut", S);
		solid(c, HX - 2, HZ - 1, HX + 2, HZ + 1, 3);
		c.prop(CX, Y, CZ, "park_carousel", N);
		disk(c, CX, CZ, 7.6, Y, Y);
		disk(c, CX, CZ, 2.2, Y + 1, Y + 6);
		for (int k = 0; k < 6; k++) {
			double a = k * Math.PI / 3;
			glow(c, CX + (int) Math.round(Math.cos(a) * 6), Y + 4, CZ + (int) Math.round(Math.sin(a) * 6), 14);
		}
		c.prop(664, Y, -742, "park_booth_a", S);
		solid(c, 662, -743, 666, -741, 4);
		c.prop(656, Y, -740, "park_booth_b", S);
		solid(c, 654, -741, 658, -739, 4);
		c.prop(673, Y, -729, "park_board", S);
		solid(c, 671, -729, 675, -729, 3);
		String[] kinds = {"park_stall_a", "park_stall_b", "park_stall_a"};
		for (int k = 0; k < 3; k++) {
			c.prop(752, Y, -722 - k * 8, kinds[k], W);
			solid(c, 751, -724 - k * 8, 753, -720 - k * 8, 3);
		}
		c.prop(735, Y, -718, "park_stall_b", N);
		solid(c, 733, -719, 737, -717, 3);
		for (int[] l : LAMPS) {
			lantern(c, l[0], l[1], true);
		}
		for (int[] l : RING) {
			lantern(c, l[0], l[1], false);
		}
		rails(c);
		crystals(c);
		small(c);
		green(c);
	}

	private static void lantern(Canvas c, int x, int z, boolean on) {
		c.prop(x, Y, z, on ? "park_lantern" : "park_lantern_off", N);
		wall(c, x, Y + 1, Y + 4, z);
		if (on) {
			glow(c, x, Y + 5, z, 15);
		}
	}

	private static void fence(Canvas c) {
		for (int x = X0; x <= X1; x++) {
			post(c, x, Z0, x < 663 || x > 667);
			post(c, x, Z1, Math.abs(x - GATE) > 7);
		}
		for (int z = Z0; z <= Z1; z++) {
			post(c, X0, z, Math.abs(z + 770) > 2);
			post(c, X1, z, true);
		}
	}

	/** 담장 한 칸: 돌담 위의 철망. 그 위로는 보이지 않는 벽이 넘나들지 못하게 막는다. */
	private static void post(Canvas c, int x, int z, boolean closed) {
		if (x < c.x0 || x > c.x0 + 15 || z < c.z0 || z > c.z0 + 15) {
			return;
		}
		if (closed) {
			boolean side = x == X0 || x == X1, pillar = Math.floorMod(side ? z : x, 6) == 0;
			c.set(x, Y, z, "stone_wall");
			if (pillar) {
				c.set(x, Y + 1, z, "stone_wall");
				c.set(x, Y + 2, z, "stone_wall");
				c.set(x, Y + 3, z, "concrete_low");
			} else {
				Direction d = side ? x == X0 ? W : E : z == Z0 ? N : S;
				c.prop(x, Y + 1, z, "chain_fence", d);
				c.prop(x, Y + 2, z, "chain_top", d);
			}
		}
		wall(c, x, Y + (closed ? 1 : z == Z1 ? 99 : 0), Y + 20, z);
		if (z == Z1 && !closed) {
			wall(c, x, Y + 5, Y + 20, z);
		}
	}

	private static void gate(Canvas c) {
		c.prop(GATE, Y, Z1, "park_arch", S);
		for (int s = -1; s <= 1; s += 2) {
			solid(c, GATE + s * 7 - (s < 0 ? 1 : 0), Z1, GATE + s * 7 + (s > 0 ? 1 : 0), Z1, 5);
			// 아치에서 개찰구까지 이어지는 난간
			for (int z = Z1 - 2; z < Z1; z++) {
				c.prop(GATE + s * 7, Y, z, "park_fence", s < 0 ? W : E);
				wall(c, GATE + s * 7, Y + 1, Y + 20, z);
			}
		}
		for (int x = GATE - 7; x <= GATE + 7; x++) {
			int k = Math.floorMod(x - GATE + 1, 4);
			if (x != GATE) {
				c.prop(x, Y, -717, Math.abs(x - GATE) == 7 ? "park_fence" : k == 3 ? "park_turnstile" : Math.abs(x - GATE) > 5 ? "park_fence" : "park_lane", S);
			}
			wall(c, x, x == GATE ? Y + 2 : Y + 1, Y + 20, -717);
		}
	}

	/** 선로 토막과 받침, 승강장, 무너진 자리. */
	private static void rails(Canvas c) {
		TRACKS.forEach((name, p) -> c.prop(p[0], Y, p[1], name, N));
		for (int[] p : POSTS) {
			wall(c, p[0], Y, Y + Math.min(3, p[2]), p[1]);
		}
		solid(c, 717, -818, 729, -813, 2);
		// 승강장: 두 칸 높이의 마루와 낮은 계단, 녹슨 지붕
		for (int x = 760; x <= 765; x++) {
			for (int z = -767; z <= -746; z++) {
				c.set(x, Y, z, "concrete_dark");
				c.set(x, Y + 1, z, "wood_plank");
				if (x < 765 || z % 7 != 0) {
					c.set(x, Y + 7, z, "sheet_rust");
				}
				if ((x == 760 || x == 765) && Math.floorMod(z, 7) == 3) {
					for (int y = Y + 2; y < Y + 7; y++) {
						c.prop(x, y, z, "steel_post", N);
					}
				}
			}
		}
		for (int z = -755; z <= -753; z++) {
			c.set(759, Y, z, "concrete_dark");
			c.set(759, Y + 1, z, "concrete_low");
			c.set(758, Y, z, "concrete_dark");
			c.set(757, Y, z, "concrete_low");
			for (int x = 757; x <= 759; x++) {
				for (int y = x == 759 ? Y + 2 : Y + 1; y < Y + 5; y++) {
					c.set(x, y, z, Blocks.AIR.defaultBlockState());
				}
			}
		}
		for (int z = -767; z <= -746; z++) {
			if (z < -755 || z > -753) {
				c.prop(760, Y + 2, z, "park_fence", W);
			}
		}
		c.prop(762, Y + 2, -749, "bench", W);
		glow(c, 762, Y + 5, -757, 12);
	}

	private static void crystals(Canvas c) {
		Object[][] all = {{684, -742, "crystal_crown", S}, {676, -738, "crystal_large", S}, {691, -741, "crystal_ground", W}, {680, -750, "crystal_ground", N}, {667, -734, "crystal_ground", S}, {698, -762, "crystal_small", E}, {719, -744, "crystal_ground", E},
			{671, -763, "crystal_small", N}, {661, -770, "crystal_ground", E}, {634, -791, "crystal_ground", W}, {740, -740, "crystal_ground", W}, {728, -772, "crystal_large", S}, {712, -800, "crystal_ground", N}, {732, -811, "crystal_large", S},
			{604, -756, "crystal_ground", E}, {594, -790, "crystal_large", E}, {622, -806, "crystal_ground", N}, {772, -770, "crystal_ground", W}, {770, -806, "crystal_crown", S}, {748, -808, "crystal_ground", S}, {630, -738, "crystal_small", S}};
		for (Object[] k : all) {
			int x = (int) k[0], z = (int) k[1];
			c.prop(x, Y - deep(x, z), z, (String) k[2], (Direction) k[3]);
		}
		// 떠오른 바위와 부서진 조각
		int[][] rocks = {{700, 84, -776, 0}, {716, 80, -782, 1}, {668, 92, -760, 0}, {742, 88, -770, 1}, {626, 86, -758, 0}, {664, 96, -800, 1}, {760, 97, -780, 0}, {694, 98, -798, 1}, {730, 94, -752, 0}, {612, 82, -770, 1}, {682, 78, -754, 1}};
		for (int[] r : rocks) {
			c.prop(r[0], r[1], r[2], r[3] == 0 ? "sky_rock_a" : "sky_rock_b", N);
		}
	}

	private static void small(Canvas c) {
		c.prop(694, Y, -733 + 3, "park_puddle_b", S);
		c.prop(677, Y, -723, "park_puddle_a", S);
		c.prop(728, Y, -730, "park_puddle_a", E);
		c.prop(668, Y, -774, "park_puddle_b", N);
		c.prop(716, Y, -737, "park_puddle_b", E);
		c.prop(651, Y, -754, "park_puddle_a", N);
		Object[][] props = {{669, -745, "trash_bin", S}, {748, -726, "trash_bin", W}, {748, -734, "boxes", W}, {757, -728, "crates_a", E}, {757, -732, "crates_b", E}, {755, -740, "dumpster", E}, {660, -736, "bench", S}, {701, -722, "bench", W}, {667, -722, "bench", E},
			{720, -759, "bench", N}, {652, -766, "bench", S}, {630, -766, "crates_c", S}, {714, -808, "rubble", N}, {731, -808, "rubble_low", S}, {726, -810, "debris_1", S}, {718, -809, "debris_2", W}, {735, -813, "debris_0", E}, {668, -756, "debris_0", S}, {688, -749, "rubble_low", E},
			{704, -737, "debris_2", S}, {594, -766, "crates_b", E}, {594, -774, "crates_a", E}, {603, -814, "cone", S}, {672, -818, "cone", S}, {659, -819, "crates_c", S}, {741, -722, "cafe_table", S}, {742, -727, "cafe_chair", E}, {740, -730, "cafe_table", S}, {768, -735, "generator", S}};
		for (Object[] k : props) {
			c.prop((int) k[0], Y, (int) k[1], (String) k[2], (Direction) k[3]);
		}
		for (int x = 655; x <= 671; x++) {
			if (x < 660 || x > 663) {
				c.prop(x, Y, -732, "park_fence", S);
			}
		}
		for (int z = -731; z <= -718; z++) {
			c.prop(697, Y, z, z == -727 ? "park_lantern" : "park_fence", E);
			if (z > -729) {
				c.prop(671, Y, z, "park_fence", W);
			}
		}
	}

	/** 아무것도 없는 풀밭: 나무, 덤불, 웃자란 풀. */
	private static void green(Canvas c) {
		for (int a = X0 / 9; a <= X1 / 9; a++) {
			for (int b = Math.floorDiv(Z0, 9); b <= Math.floorDiv(Z1, 9); b++) {
				int h = hash(a, b, 905), x = a * 9 + h % 6, z = b * 9 + h / 8 % 6;
				if (h / 64 % 5 == 0 || x < X0 + 4 || x > X1 - 4 || z < Z0 + 4 || z > Z1 - 3 || !clear(x, z, 3) || !c.touches(x - 4, z - 4, x + 4, z + 4)) {
					continue;
				}
				if (h / 512 % 4 == 0) {
					Trees.ginkgo(c, x, Y, z, h);
				} else {
					Trees.round(c, x, Y, z, h);
				}
			}
		}
		for (int x = Math.max(X0 + 1, c.x0); x <= Math.min(X1 - 1, c.x0 + 15); x++) {
			for (int z = Math.max(Z0 + 1, c.z0); z <= Math.min(Z1 - 1, c.z0 + 15); z++) {
				if (c.at(x, Y, z) != null && !c.at(x, Y, z).isAir() || gap(x, z) < 0.4) {
					continue;
				}
				boolean grass = !paved(x, z), edge = !grass && !(paved(x + 1, z) && paved(x - 1, z) && paved(x, z + 1) && paved(x, z - 1));
				double n = Zones.noise(x / 3.5, z / 3.5, 906);
				int h = hash(x, z, 907);
				if (grass && (x < X0 + 3 || z > Z1 - 3 && Math.abs(x - GATE) > 9) && Zones.noise(x / 8.0, z / 8.0, 908) > 0.4) {
					c.set(x, Y, z, "hedge");
				} else if (grass ? n > 0.6 && h % 3 > 0 : edge && h % 4 == 0) {
					c.prop(x, Y, z, n > 0.74 && h % 2 == 0 ? "tuft_tall" : "tuft", Direction.from2DDataValue(h & 3));
				} else if (!grass && Math.hypot(x - PX, z - PZ) > 20 && h % 37 == 0) {
					c.prop(x, Y, z, "crack_walk" + h / 64 % 3, Direction.from2DDataValue(h & 3));
				}
			}
		}
	}

	/** 나무를 심어도 되는 빈터인가. */
	private static boolean clear(int x, int z, int r) {
		for (int a = -r; a <= r; a++) {
			for (int b = -r; b <= r; b++) {
				if (paved(x + a, z + b)) {
					return false;
				}
			}
		}
		for (int[] p : POSTS) {
			if (Math.hypot(p[0] - x, p[1] - z) < 4.5) {
				return false;
			}
		}
		return !(x > 754 && x < 772 && z > -772 && z < -732) && Math.hypot(x - WX, z - WZ) > 20;
	}

	// ---------------------------------------------------------------- 전기

	/** 광장 둘레의 가로등을 켜고 끈다. */
	public static void power(Level level, boolean on) {
		for (int[] l : RING) {
			level.setBlock(new BlockPos(l[0], Y, l[1]), Canvas.block(on ? "park_lantern" : "park_lantern_off").setValue(kr.rift.block.PropBlock.FACING, N), Block.UPDATE_CLIENTS);
			level.setBlock(new BlockPos(l[0], Y + 5, l[1]), on ? Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15) : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}
}
