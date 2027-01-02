package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import java.util.List;
import kr.rift.world.Site.Box;
import kr.rift.world.Site.Breaker;
import kr.rift.world.Site.Exit;
import kr.rift.world.Site.Lair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 침식된 백화점. 도심 한 블록을 통째로 쓰는 지하 1층, 지상 4층 건물이고 가운데가 천창까지 뚫려 있다.
 * 층은 -1(지하)부터 3(4층)까지 센다. 층 사이는 여섯 칸이고, 멈춘 에스컬레이터와 양쪽 계단으로 오르내린다.
 */
public final class Mall {
	/** 건물이 서는 도로 블록과 그 바깥벽. */
	static final int I = 3, J = 3, X0 = 225, X1 = 278, Z0 = 201, Z1 = 246;
	/** 뚫린 자리의 가운데와 반지름. */
	static final double CX = 252, CZ = 224, RX = 14, RZ = 12;
	static final int ROOF = GROUND + 24, TOP = 3;
	public static final AABB INSIDE = new AABB(X0 + 1, 50, Z0 + 1, X1, ROOF + 0.9, Z1);
	/** 4층 행사장. 이 위로는 지붕을 한 층 반 높인다. */
	static final int HX0 = 231, HX1 = 272, HZ0 = 231, HTOP = ROOF + 8;
	public static final AABB HALL = new AABB(HX0 + 1, ROOF, HZ0 + 1, HX1, HTOP - 1, Z1);
	public static final Vec3 ARENA = new Vec3(251.5, GROUND + 19, 238.5);
	public static final Vec3 DOOR = new Vec3(251.5, GROUND + 1, 199.8), START = new Vec3(251.5, GROUND + 1, 205.5), MOUTH = new Vec3(251.5, GROUND + 1, 198.5);

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
	/** 매장 칸막이. 그 사이가 칸이고 왼쪽부터 0~6 번이다. */
	private static final int[] WALLS = {226, 233, 240, 247, 256, 263, 270, 277};
	/** 층마다 문이 열린 칸(북쪽은 0~6, 남쪽은 10~16, 서쪽 20, 동쪽 21). */
	private static final List<List<Integer>> OPEN = List.of(List.of(1, 5, 12, 14, 21), List.of(1, 4, 11, 15, 20), List.of(0, 2, 5, 10, 13, 21), List.of(1, 3, 6, 12, 15, 20), List.of(2, 4, 11, 14, 16));
	private static final String[] SIGNS = {"food", "cafe", "kitchen", "makeup", "bag", "watch", "shoe", "wear", "kids", "suit", "sports", "book"};

	/** 그 층 바닥 블록의 높이. 지하는 한 칸 더 깊다. */
	static int floor(int k) {
		return k < 0 ? GROUND - 7 : GROUND + 6 * k;
	}

	private static Box box(int x, int k, int z, String kind, Direction facing, int tier) {
		return new Box(new BlockPos(x, floor(k) + 1, z), kind, facing, tier);
	}

	private static Lair lair(double x, int k, double z, String... mobs) {
		return new Lair(new Vec3(x, floor(k) + 1, z), mobs);
	}

	private static Breaker power(int x, int k, int z, Direction facing, double fx, double fz, String... mobs) {
		return new Breaker(new BlockPos(x, floor(k) + 1, z), facing, new Vec3(fx, floor(k) + 1, fz), mobs);
	}

	public static final List<Exit> EXITS = List.of(
		new Exit("남문", new AABB(250, 65, 241.8, 253, 69, 245), new Vec3(251.5, 65, 243.5), new Vec3(251.5, 65, 249.5), 0, new BlockPos(251, 66, 241), "mall_gate", null, N),
		new Exit("지하 하역장", new AABB(227, 58, 222, 230.8, 62, 227), new Vec3(229, 58, 224.5), new Vec3(221.5, 65, 224.5), 90, new BlockPos(231, 59, 224), "mall_gate", null, E),
		new Exit("화물 승강기", new AABB(273.6, 83, 221.5, 277, 87, 225.5), new Vec3(275, 83, 223.5), new Vec3(282.5, 65, 224.5), -90, new BlockPos(276, 84, 223), "old_lift", "old_lift_on", W));

	public static final List<Box> BOXES = List.of(
		box(235, -1, 203, "crate", S, 2), box(266, -1, 203, "locker", S, 2), box(244, -1, 244, "old_bag", N, 1), box(261, -1, 244, "crate", N, 2), box(276, -1, 227, "safe", W, 3),
		box(237, 0, 203, "locker", S, 1), box(259, 0, 203, "old_bag", S, 1), box(236, 0, 244, "crate", N, 1), box(268, 0, 244, "locker", N, 1), box(227, 0, 226, "old_bag", E, 1),
		box(228, 1, 203, "locker", S, 1), box(244, 1, 203, "crate", S, 2), box(266, 1, 203, "old_bag", S, 1), box(251, 1, 244, "safe", N, 2), box(276, 1, 221, "crate", W, 2),
		box(235, 2, 203, "crate", S, 2), box(253, 2, 203, "locker", S, 1), box(275, 2, 203, "safe", S, 3), box(242, 2, 244, "old_bag", N, 2), box(266, 2, 244, "crate", N, 2), box(227, 2, 222, "locker", E, 2),
		box(260, 3, 203, "crate", S, 3), box(237, 3, 244, "safe", N, 3), box(258, 3, 244, "crate", N, 3), box(274, 3, 244, "old_bag", N, 2));

	public static final List<Lair> LAIRS = List.of(
		lair(262, -1, 236, "crawler"), lair(236, -1, 211, "hound", "hound"), lair(246, -1, 233, "dozer"),
		lair(235.5, 0, 232, "hound", "hound"), lair(268, 0, 216, "hound"),
		lair(268, 1, 214, "crawler"), lair(244, 1, 238, "hound", "hound"), lair(236, 1, 222, "dynamo"),
		lair(235.5, 2, 234, "crawler", "hound"), lair(260, 2, 209.5, "hound", "hound"),
		lair(236, 3, 226, "dynamo", "hound"), lair(258, 3, 209.5, "crawler"), lair(268, 3, 232, "hound", "hound"));

	public static final List<Breaker> BREAKERS = List.of(
		power(274, -1, 219, S, 267, 231, "hound", "hound", "crawler"), power(228, 1, 244, N, 236, 234, "dynamo", "hound", "hound"), power(245, 3, 203, S, 257, 209.5, "crawler", "hound", "dynamo"));

	public static final Site SITE = new Site("mall", "백화점", INSIDE, DOOR, START, 0, MOUTH, 180, "manager", ARENA, EXITS, BOXES, LAIRS, BREAKERS);

	private Mall() {
	}

	static boolean isLot(int i, int j) {
		return i == I && j == J;
	}

	/** 드나드는 자리 앞의 보도. 가로수와 전봇대를 비켜 세운다. */
	static boolean entrance(int x, int z) {
		return x >= 246 && x <= 257 && z >= 197 && z <= 200 || x >= 249 && x <= 253 && z >= 247 && z <= 251 || z >= 222 && z <= 226 && (x >= 221 && x <= 224 || x >= 279 && x <= 283);
	}

	// ---------------------------------------------------------------- 평면

	/** 가운데 빈 곳의 안쪽 정도. 1 보다 작으면 비어 있다. */
	private static double well(double x, double z, double rx, double rz) {
		return Math.pow(Math.abs(x + 0.5 - CX) / rx, 2.6) + Math.pow(Math.abs(z + 0.5 - CZ) / rz, 2.6);
	}

	/** 에스컬레이터가 닿는 발코니의 튀어나온 자리. 홀수 층은 동쪽, 짝수 층은 서쪽. */
	private static boolean tongue(int k, int x, int z) {
		return z >= 220 && z <= 227 && (k % 2 == 0 ? x <= 245 : x >= 258);
	}

	/** 이 층 바닥이 떨어져 나간 자리. 복도가 끊기지 않을 만큼만 문다. */
	private static boolean bite(int k, int x, int z) {
		return Zones.noise(x / 4.0 + k * 9, z / 4.0, 610 + k) > 0.73;
	}

	static boolean hole(int k, int x, int z) {
		if (x < 233 || x > 270 || z < 208 || z > 239 || k == TOP && z >= HZ0) {
			return false;
		}
		double d = well(x, z, RX, RZ);
		return !tongue(k, x, z) && (d < 1 || d < 1.3 && bite(k, x, z) && !pillar(x, z));
	}

	private static boolean pillar(int x, int z) {
		boolean corner = (x == 239 || x == 240 || x == 263 || x == 264) && (z == 212 || z == 213 || z == 234 || z == 235);
		return corner || (x == 246 || x == 257) && (z == 211 || z == 236);
	}

	private static String wall(int u, int y) {
		double n = Zones.noise(u / 5.0, y / 3.0, 620);
		return n > 0.72 ? "mall_wall_c" : n > 0.56 ? "mall_wall_b" : "mall_wall";
	}

	private static String tile(int x, int z, int k) {
		double n = Zones.noise(x / 6.0, z / 6.0 + k * 7, 621);
		// 깨진 자리는 가운데일수록 잦되, 한 장씩 따로 놓여 같은 무늬가 줄지어 서지 않게 한다
		int h = hash(x, z, 623 + k) % 100;
		return n > 0.62 && h < (n - 0.62) * 180 ? "mall_floor_c" : n > 0.56 && h % 7 < 3 ? "mall_floor_b" : Math.floorMod(x + z, 2) == 0 ? "mall_floor" : "mall_floor_d";
	}

	private static String fascia(int u, int k) {
		double n = Zones.noise(u / 3.0, k * 5, 622);
		return n > 0.68 ? "mall_fascia_c" : n > 0.5 ? "mall_fascia_b" : "mall_fascia";
	}

	private static Direction any(int h) {
		return Direction.from2DDataValue(h & 3);
	}

	// ---------------------------------------------------------------- 짓기

	private interface Cell {
		void at(int x, int z);
	}

	private static void each(Canvas c, int ax, int az, int bx, int bz, Cell f) {
		for (int x = Math.max(ax, c.x0); x <= Math.min(bx, c.x0 + 15); x++) {
			for (int z = Math.max(az, c.z0); z <= Math.min(bz, c.z0 + 15); z++) {
				f.at(x, z);
			}
		}
	}

	private static void fill(Canvas c, int ax, int ay, int az, int bx, int by, int bz, String b) {
		BlockState s = b == null ? Blocks.AIR.defaultBlockState() : Canvas.block(b);
		each(c, ax, az, bx, bz, (x, z) -> {
			for (int y = ay; y <= by; y++) {
				c.set(x, y, z, s);
			}
		});
	}

	static void build(Canvas c) {
		if (!c.touches(X0 - 3, Z0 - 4, X1 + 4, Z1 + 4)) {
			return;
		}
		shell(c);
		for (int k = -1; k <= TOP; k++) {
			storey(c, k);
		}
		pool(c);
		for (int k = -1; k <= TOP; k++) {
			shops(c, k);
			rails(c, k);
			dress(c, k);
		}
		stairs(c);
		escalators(c);
		scaffold(c);
		doors(c);
		roof(c);
		hall(c);
		facade(c);
		crystals(c);
		light(c);
		Ruin.furnish(c, SITE);
	}

	/** 바깥벽과 안쪽 벽 두 겹. */
	private static void shell(Canvas c) {
		each(c, X0, Z0, X1, Z1, (x, z) -> {
			boolean out = x == X0 || x == X1 || z == Z0 || z == Z1, in = x == X0 + 1 || x == X1 - 1 || z == Z0 + 1 || z == Z1 - 1;
			for (int y = GROUND - 11; y <= ROOF; y++) {
				if (y < GROUND - 7) {
					c.set(x, y, z, "old_concrete");
				} else if (out) {
					c.set(x, y, z, y <= GROUND ? "old_concrete" : y == GROUND + 1 ? "mall_base" : Zones.noise((x + z) / 4.0, y / 5.0, 630) > 0.66 ? "mall_stone_b" : "mall_stone");
				} else if (in) {
					c.set(x, y, z, wall(x + z, y));
				} else {
					c.set(x, y, z, Blocks.AIR.defaultBlockState());
				}
			}
		});
	}

	/** 한 층의 바닥과 천장. */
	private static void storey(Canvas c, int k) {
		int f = floor(k);
		each(c, X0 + 2, Z0 + 2, X1 - 2, Z1 - 2, (x, z) -> {
			if (k < 0) {
				c.set(x, f, z, tile(x, z, k));
				return;
			}
			if (hole(k, x, z)) {
				return;
			}
			boolean rim = hole(k, x - 1, z) || hole(k, x + 1, z) || hole(k, x, z - 1) || hole(k, x, z + 1);
			c.set(x, f, z, rim ? fascia(x + z, k) : tile(x, z, k));
			c.set(x, f - 1, z, rim ? fascia(x + z + 40, k) : Zones.noise(x / 5.0, z / 5.0 + k * 11, 623) > 0.64 ? "old_ceiling_b" : "old_ceiling");
		});
		each(c, 239, 211, 264, 236, (x, z) -> {
			if (pillar(x, z)) {
				for (int y = f + 1; y < (k < 0 ? GROUND - 1 : f + 5); y++) {
					c.set(x, y, z, y == f + 1 ? "mall_base" : wall(x * 3 + z, y));
				}
			}
		});
	}

	/** 지하 바닥이 꺼져 물이 찬 자리. 깨진 판과 결정이 가장자리를 두른다. */
	private static void pool(Canvas c) {
		int f = floor(-1);
		each(c, 238, 209, 266, 234, (x, z) -> {
			double d = Math.pow((x - 250) / 9.5, 2) + Math.pow((z - 216) / 4.8, 2) + (Zones.noise(x / 3.0, z / 3.0, 640) - 0.5) * 0.7;
			if (pillar(x, z)) {
				return;
			}
			if (d < 0.9) {
				c.set(x, f, z, Blocks.WATER.defaultBlockState());
				c.set(x, f - 1, z, d < 0.5 ? Blocks.WATER.defaultBlockState() : Canvas.block("old_concrete_c"));
				c.set(x, f - 2, z, "old_concrete_b");
			} else if (d < 1.35) {
				c.set(x, f, z, hash(x, z, 641) % 3 == 0 ? "old_concrete_c" : "mall_floor_c");
				int h = hash(x, z, 642);
				if (h % 4 == 0) {
					c.prop(x, f + 1, z, h % 3 == 0 ? "rubble" : "rubble_low", any(h >> 4));
				}
			}
		});
	}

	// ---------------------------------------------------------------- 매장

	private static boolean open(int k, int id) {
		return OPEN.get(k + 1).contains(id);
	}

	private static String sign(int k, int id) {
		return "mall_sign_" + SIGNS[(k + 1) * 2 + hash(k, id, 650) % (k == TOP ? 2 : 4)];
	}

	private static void shops(Canvas c, int k) {
		for (int b = 0; b < 7; b++) {
			int a = WALLS[b] + 1, e = WALLS[b + 1] - 1;
			// 1층 가운데 칸은 정문과 남문의 통로다
			if (k != 0 || b != 3) {
				bay(c, k, b, a, e, 207, N);
				if (k != TOP) {
					bay(c, k, 10 + b, a, e, 240, S);
				}
			}
		}
		if (k >= 0) {
			side(c, k, 20, 232, 219, 229, E);
		}
		if (k != TOP) {
			side(c, k, 21, 271, 218, 228, W);
		}
	}

	/** 북쪽(back=N)이나 남쪽 벽에 붙은 매장 한 칸. 너비 a~e, 앞 줄은 z. */
	private static void bay(Canvas c, int k, int id, int a, int e, int z, Direction back) {
		int f = floor(k), d = back.getStepZ(), deep = z + d * 4, h = hash(k, id, 651);
		boolean open = open(k, id);
		Direction front = back.getOpposite();
		fill(c, a - 1, f + 1, Math.min(z, deep), a - 1, f + 4, Math.max(z, deep), "mall_wall");
		for (int x = a; x <= e; x++) {
			c.set(x, f + 4, z, "mall_wall");
			if (!open) {
				for (int y = f + 1; y <= f + 3; y++) {
					c.prop(x, y, z, (x + y * 2 + h) % 7 < 2 ? "mall_shutter_b" : "mall_shutter", front);
				}
			} else if (h % 3 == 0 || x == a || x == e) {
				c.prop(x, f + 3, z, "mall_shutter_up", front);
			}
		}
		// 칸 모서리의 기둥은 벽보다 한 톤 짙다
		for (int y = f + 1; y <= f + 4; y++) {
			c.set(a - 1, y, z, y == f + 1 ? "mall_base" : wall(a * 5, y));
		}
		int mid = (a + e) / 2;
		c.prop(mid, f + 4, z - d, sign(k, id), front);
		if (open) {
			goods(c, k, id, a, e, z + d, d, front, h);
		}
	}

	/** 열린 매장의 집기. 상자가 놓이는 안쪽 벽은 비워 둔다. */
	private static void goods(Canvas c, int k, int id, int a, int e, int z, int d, Direction front, int h) {
		int y = floor(k) + 1, mid = (a + e) / 2;
		c.prop(mid, y + 3, z + d, h % 4 == 0 ? "old_lamp_off" : "old_lamp", E);
		boolean cloth = k == 1 || k == 2 || k == 0 && h % 2 == 0;
		if (cloth) {
			c.prop(a + 1, y, z + d, h % 2 == 0 ? "mall_rack_a" : "mall_rack_b", front);
			c.prop(e, y, z, h % 2 == 0 ? "mall_dummy_a" : "mall_dummy_b", front);
			if (e - a > 4) {
				c.prop(e - 1, y, z + d * 2, h % 2 == 0 ? "mall_rack_b" : "mall_rack_a", h % 3 == 0 ? E : front);
			}
		} else {
			c.prop(a + 1, y, z, "mall_case", front);
			c.prop(e - 1, y, z + d * 2, h % 2 == 0 ? "old_boxes" : "mall_case", front);
			c.prop(a, y, z + d * 3, "old_boxes", any(h));
		}
		c.prop(mid, y, z + (h % 2 == 0 ? 0 : d), "rubble_low", any(h >> 3));
	}

	/** 동쪽과 서쪽 끝의 매장. x 는 앞 줄, out 은 바라보는 쪽. */
	private static void side(Canvas c, int k, int id, int x, int z0, int z1, Direction out) {
		int f = floor(k), d = -out.getStepX(), h = hash(k, id, 652);
		boolean open = open(k, id);
		for (int u = 0; u <= 4; u++) {
			for (int y = f + 1; y <= f + 4; y++) {
				c.set(x + d * u, y, z0, wall(x + u, y));
				c.set(x + d * u, y, z1, wall(x + u + 9, y));
			}
		}
		for (int z = z0 + 1; z < z1; z++) {
			c.set(x, f + 4, z, "mall_wall");
			for (int y = f + 1; y <= f + 3 && !open; y++) {
				c.prop(x, y, z, (z + y * 2 + h) % 7 < 2 ? "mall_shutter_b" : "mall_shutter", out);
			}
			if (open && (z < z0 + 3 || z > z1 - 3)) {
				c.prop(x, f + 3, z, "mall_shutter_up", out);
			}
		}
		int mid = (z0 + z1) / 2;
		c.prop(x - d, f + 4, mid, sign(k, id), out);
		if (open) {
			c.prop(x + d * 2, f + 4, mid, "old_lamp", N);
			c.prop(x + d, f + 1, mid - 3, k == 2 ? "mall_rack_a" : "mall_case", out);
			c.prop(x + d * 2, f + 1, mid + 2, k == 2 ? "mall_rack_b" : "old_boxes", out);
			c.prop(x + d, f + 1, mid, k == 2 ? "mall_dummy_a" : "rubble_low", out);
		}
	}

	// ---------------------------------------------------------------- 난간과 소품

	private static void rails(Canvas c, int k) {
		if (k < 0) {
			return;
		}
		int y = floor(k) + 1;
		each(c, 233, 208, 270, 239, (x, z) -> {
			if (hole(k, x, z) || pillar(x, z)) {
				return;
			}
			boolean n = hole(k, x, z - 1), s = hole(k, x, z + 1), e = hole(k, x + 1, z), w = hole(k, x - 1, z);
			if (!n && !s && !e && !w || well(x, z, RX, RZ) > 1 && bite(k, x, z) && hash(x, z, 660 + k) % 3 > 0) {
				return;
			}
			// 에스컬레이터를 타고 내리는 자리는 트여 있다
			if (tongue(k, x, z) && (e || w) && x >= 245 && x <= 258 && lane(k, z)) {
				return;
			}
			boolean broken = Zones.noise(x / 3.0 + k * 5, z / 3.0, 661) > 0.56;
			boolean bent = (n || s) && (e || w);
			Direction to = bent ? n ? w ? N : E : e ? S : W : n ? N : s ? S : e ? E : W;
			c.prop(x, y, z, "mall_rail" + (bent ? broken ? "_db" : "_d" : broken ? "_b" : ""), to);
		});
	}

	/** 이 층의 발코니 끝에서 에스컬레이터와 만나는 줄. 내려오는 것과 올라가는 것이 한 줄씩이다. */
	private static boolean lane(int k, int z) {
		return z >= 220 && z <= 222 || z >= 225 && z <= 227 && k != TOP;
	}

	private static void dress(Canvas c, int k) {
		int f = floor(k);
		each(c, 233, 208, 270, 239, (x, z) -> {
			if (k >= 0 && hole(k, x, z) || pillar(x, z)) {
				return;
			}
			int h = hash(x, z, 670 + k);
			BlockState at = c.at(x, f + 1, z);
			if (at == null || !at.isAir() || k < 0 && well(x, z, RX, RZ) < 1 && z < 224) {
				return;
			}
			boolean near = well(x, z, RX, RZ) < 1.7;
			if (Zones.noise(x / 5.0, z / 5.0 + k * 13, 671) > 0.72) {
				c.set(x, f + 1, z, "flood_" + ((x & 1) + 2 * (z & 1)));
			} else if (h % (near ? 17 : 41) == 0 && !(k == 0 && z < 212 && x > 246 && x < 257)) {
				c.prop(x, f + 1, z, "rubble_low", any(h >> 6));
			}
			if (k < TOP + 1 && !hole(k + 1, x, z) && h % 29 == 3) {
				c.prop(x, (k < 0 ? GROUND : f + 6) - 2, z, "old_cable_" + (h >> 8) % 2, (h >> 9) % 2 == 0 ? E : N);
			} else if (h % 47 == 5 && !hole(k + 1, x, z)) {
				c.prop(x, (k < 0 ? GROUND : f + 6) - 2, z, "old_rebar", any(h >> 7));
			}
		});
		// 뜯긴 자리 밑으로 늘어진 전선
		if (k >= 1) {
			for (int[] p : new int[][] {{241, 213}, {262, 234}, {250, 212}, {254, 235}}) {
				if (!hole(k, p[0] - 1, p[1])) {
					c.prop(p[0] - 1, f - 2, p[1], "old_cable_1", p[1] < 224 ? N : E);
				}
			}
		}
		// 계단 쪽의 비상구 표시등
		c.prop(233, f + 4, 213, "mall_exit", E);
		c.prop(270, f + 4, k == TOP ? 230 : 234, "mall_exit", W);
		c.prop(229, f + 4, 209, "mall_exit", S);
		c.prop(275, f + 4, 238, "mall_exit", N);
		if (k >= 0) {
			c.prop(k % 2 == 0 ? 237 : 266, f + 1, k % 2 == 0 ? 218 : 230, "mall_guide", k % 2 == 0 ? E : W);
			c.prop(k % 2 == 0 ? 266 : 237, f + 1, 219, "metro_bench", k % 2 == 0 ? E : W);
		}
	}

	// ---------------------------------------------------------------- 오르내리는 길

	/** 양 끝의 계단. 층마다 같은 자리에서 한 번에 올라간다. */
	private static void stairs(Canvas c) {
		for (int k = -1; k < TOP; k++) {
			flight(c, k, 227, 211, 1);
			if (k >= 0) {
				flight(c, k, 274, 236, -1);
			}
		}
		for (int i = 2; i < 5; i++) {
			c.prop(230, floor(TOP) + 1, 211 + i, "mall_rail", W);
			c.prop(273, floor(TOP) + 1, 236 - i, "mall_rail", E);
		}
	}

	private static void flight(Canvas c, int k, int x0, int z0, int d) {
		int f = floor(k), steps = floor(k + 1) - f;
		// 지하는 한 칸 더 깊어 한 단이 많다. 늘어난 단은 앞으로 내민다
		for (int i = 0; i < steps; i++) {
			int z = z0 + d * (i - (steps - 6));
			for (int x = x0; x <= x0 + 2; x++) {
				for (int y = f + 2 + i; y <= f + 5 + i; y++) {
					c.set(x, y, z, Blocks.AIR.defaultBlockState());
				}
				c.prop(x, f + 1 + i, z, "metro_stair", d > 0 ? S : N);
				if (i > 0) {
					c.set(x, f + i, z, "mall_wall_b");
				}
			}
		}
	}

	/** 멈춘 에스컬레이터 네 대. 지하에서 4층까지 동서로 꺾어 오른다. */
	private static void escalators(Canvas c) {
		escalator(c, -1, 257, 226, W, "mall_esc_b");
		escalator(c, 0, 246, 221, E, "mall_esc_a");
		escalator(c, 1, 257, 226, W, "mall_esc_c");
		escalator(c, 2, 246, 221, E, "mall_esc_b");
	}

	/** x 는 첫 단이 놓이는 칸. 한 칸에 반 칸씩 올라 열두 칸이면 다음 층이다. */
	private static void escalator(Canvas c, int k, int x, int z, Direction to, String mesh) {
		int d = to.getStepX(), base = floor(k + 1) + 1 - 6;
		if (k < 0) {
			// 지하에서는 한 칸 높은 받침 위에서 출발한다
			for (int s = -1; s <= 1; s++) {
				fill(c, Math.min(x - d, x + 11 * d), base - 1, z + s, Math.max(x - d, x + 11 * d), base - 1, z + s, "mall_wall_b");
				c.prop(x - d * 2, base - 1, z + s, "metro_stair", to);
			}
		}
		c.prop(x - d, base, z, mesh, to);
		for (int j = 0; j < 12; j++) {
			for (int s = -1; s <= 1; s++) {
				int y = base + j / 2;
				c.set(x + d * j, y, z + s, j % 2 == 0 ? "unseen_low" : "unseen");
				if (s != 0) {
					c.set(x + d * j, y + 1, z + s, j % 2 == 0 ? "unseen_low" : "unseen");
				}
			}
		}
	}

	private static void scaffold(Canvas c) {
		for (int y = floor(-1) + 1; y < floor(2) + 2; y++) {
			for (int x = 234; x <= 236; x += 2) {
				for (int z = 228; z <= 230; z += 2) {
					BlockState at = c.at(x, y, z);
					if (at != null && at.isAir()) {
						c.prop(x, y, z, "rust_post", N);
					}
				}
			}
		}
		each(c, 234, 228, 236, 230, (x, z) -> {
			if (x == 235 || z == 229) {
				c.prop(x, floor(0) + 3, z, "rust_deck", N);
				c.prop(x, floor(1) + 3, z, "rust_deck", N);
			}
		});
	}

	private static void doors(Canvas c) {
		int y = GROUND + 1;
		// 정문: 안쪽 통로와 반쯤 내려온 셔터
		fill(c, 250, y, Z0, 252, y + 2, Z0 + 1, null);
		fill(c, 247, y, 203, 247, y + 3, 207, "mall_wall");
		fill(c, 256, y, 203, 256, y + 3, 207, "mall_wall");
		c.prop(251, y + 1, Z0, "mall_gate", N);
		c.prop(251, y + 4, 208, "mall_sign_makeup", S);
		c.prop(249, y, 203, "mall_guide", S);
		c.prop(254, y, 204, "mall_case", S);
		c.prop(251, y + 3, 205, "old_lamp", E);
		// 남문
		for (int x = 248; x <= 255; x++) {
			if (x < 250 || x > 252) {
				fill(c, x, y, 241, x, y + 3, 244, "mall_wall");
			}
		}
		fill(c, 250, y + 3, 241, 252, y + 3, 244, "mall_wall_b");
		fill(c, 247, y, 240, 247, y + 3, 244, "mall_wall");
		fill(c, 256, y, 240, 256, y + 3, 244, "mall_wall");
		c.prop(251, y + 3, 239, "mall_exit", N);
		c.prop(251, y + 1, 245, "old_door", N);
		// 지하 하역장
		int b = floor(-1) + 1;
		fill(c, 227, b, 218, 231, b + 4, 222, "old_concrete");
		fill(c, 227, b, 226, 231, b + 4, 230, "old_concrete");
		fill(c, 227, b + 3, 223, 231, b + 4, 225, "old_concrete_b");
		c.prop(232, b + 3, 224, "mall_exit", E);
		c.prop(227, b + 1, 224, "old_door", E);
		// 화물 승강기
		int t = floor(TOP) + 1;
		fill(c, 275, t, 219, 276, t + 3, 221, "mall_wall_b");
		fill(c, 275, t, 225, 276, t + 3, 227, "mall_wall_b");
		c.prop(273, t, 219, "old_boxes", W);
		c.prop(273, t, 227, "pallet", W);
		c.prop(272, t, 228, "crates_b", W);
	}

	// ---------------------------------------------------------------- 지붕과 바깥

	private static void roof(Canvas c) {
		each(c, X0, Z0, X1, Z1, (x, z) -> {
			boolean sky = well(x, z, 11, 10) + (Zones.noise(x / 2.5, z / 2.5, 680) - 0.5) * 0.3 < 1;
			boolean rim = !sky && well(x, z, 11, 10) < 1.35;
			c.set(x, ROOF, z, sky ? Blocks.AIR.defaultBlockState() : Canvas.block(rim ? "old_concrete_c" : "concrete"));
			if (x > X0 + 1 && x < X1 - 1 && z > Z0 + 1 && z < Z1 - 1) {
				c.set(x, ROOF - 1, z, sky ? Blocks.AIR.defaultBlockState() : Canvas.block(rim ? "old_concrete_b" : Zones.noise(x / 5.0, z / 5.0, 681) > 0.6 ? "old_ceiling_b" : "old_ceiling"));
			}
			if (sky) {
				c.set(x, ROOF + 1, z, "unseen");
			} else if (x <= X0 || x >= X1 || z <= Z0 || z >= Z1) {
				c.set(x, ROOF + 1, z, "mall_fascia");
				c.set(x, ROOF + 2, z, "mall_stone");
			} else if (rim && hash(x, z, 682) % 5 == 0) {
				c.prop(x, ROOF + 1, z, "rubble_low", any(x + z));
			}
		});
		c.prop(251, ROOF, 223, "mall_truss", N);
		c.prop(232, ROOF + 1, 207, "water_tank_blue", N);
		for (int x = 266; x <= 272; x += 3) {
			c.prop(x, ROOF + 1, 208, "ac_unit", N);
		}
		fill(c, 230, ROOF + 1, 215, 235, ROOF + 3, 221, "mall_stone");
		fill(c, 229, ROOF + 4, 214, 236, ROOF + 4, 222, "concrete");
		c.prop(233, ROOF + 2, 222, "old_door", S);
	}

	/** 4층 남쪽을 차지한 행사장. 천장이 높고, 상설 할인전을 하던 집기가 벽으로 밀려나 있다. */
	private static void hall(Canvas c) {
		int f = floor(TOP);
		each(c, HX0, HZ0, HX1, Z1, (x, z) -> {
			boolean edge = x == HX0 || x == HX1 || z == HZ0 || z == Z1;
			for (int y = ROOF - 1; y < HTOP; y++) {
				if (!edge) {
					c.set(x, y, z, z == Z1 - 1 ? Canvas.block(wall(x + z, y)) : Blocks.AIR.defaultBlockState());
				} else if (y >= ROOF || z == HZ0) {
					int u = z == HZ0 || z == Z1 ? x - HX0 : z - HZ0;
					boolean pier = u % 7 < 2;
					// 위쪽에 띠창을 둘러 낮에는 빛이 비껴든다
					if (!pier && y >= ROOF + 3 && y <= ROOF + 5 && (x > HX0 && x < HX1 || z > HZ0 && z < Z1)) {
						c.prop(x, y, z, Zones.noise(u / 3.0, y / 2.0 + z, 695) > 0.55 ? "old_window" : "window_dark_frame", z == HZ0 ? N : z == Z1 ? S : x == HX0 ? W : E);
						continue;
					}
					c.set(x, y, z, y == ROOF - 1 ? fascia(x + z, TOP) : pier ? "mall_stone_b" : "mall_stone");
				}
			}
			c.set(x, HTOP - 1, z, edge ? "mall_fascia" : Zones.noise(x / 5.0, z / 5.0, 696) > 0.62 ? "old_ceiling_b" : "old_ceiling");
			c.set(x, HTOP, z, "concrete");
			if (edge) {
				c.set(x, HTOP + 1, z, "mall_fascia");
			}
		});
		// 기둥 머리마다 결정과 죽은 등
		for (int x = 236; x <= 268; x += 8) {
			c.prop(x, HTOP - 2, 238, "old_lamp_off", N);
			c.prop(x + 3, HTOP - 2, x % 16 == 12 ? 235 : 242, "old_cable_" + x / 8 % 2, E);
		}
		for (int[] p : new int[][] {{234, 234}, {246, 241}, {259, 234}, {269, 242}}) {
			c.prop(p[0], HTOP - 3, p[1], "crystal_drop", any(p[0]));
		}
		c.prop(251, f + 8, Z1 - 2, "mall_event", N);
		// 집기는 남쪽 벽과 양 끝으로 밀려 있다
		String[] goods = {"mall_rack_a", "mall_dummy_a", "mall_case", "old_boxes", "mall_dummy_b", "mall_rack_b"};
		for (int x = 233; x <= 270; x++) {
			int h = hash(x, 244, 697);
			if (x != 236 && x != 237 && x != 238 && x != 257 && x != 258 && x != 259 && (x < 246 || x > 256) && h % 5 < 3) {
				c.prop(x, f + 1, 244, goods[(h >> 4) % goods.length], N);
			}
		}
		c.prop(232, f + 1, 240, "crystal_ground", E);
		c.prop(270, f + 1, 242, "crystal_spire", W);
		for (int x = 235; x <= 268; x += 11) {
			c.set(x, f + 7, 238, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 9));
		}
	}

	/** 배전반 셋을 모두 올리면 행사장의 등이 켜진다. */
	public static void hallLights(net.minecraft.world.level.Level level, boolean on) {
		for (int x = 236; x <= 268; x += 8) {
			level.setBlock(new BlockPos(x, HTOP - 2, 238), Canvas.block(on ? "old_lamp" : "old_lamp_off").setValue(kr.rift.block.PropBlock.FACING, N), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
		for (int x = 235; x <= 268; x += 11) {
			level.setBlock(new BlockPos(x, floor(TOP) + 7, 238), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, on ? 15 : 9), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
	}

	private static void facade(Canvas c) {
		Canvas.Frame[] sides = {c.new Frame(X1, Z0, N), c.new Frame(X0, Z1, S), c.new Frame(X0, Z0, W), c.new Frame(X1, Z1, E)};
		for (int n = 0; n < 4; n++) {
			Canvas.Frame f = sides[n];
			int w = n < 2 ? X1 - X0 + 1 : Z1 - Z0 + 1, half = w / 2;
			for (int u = 0; u < w; u++) {
				int m = Math.min(u, w - 1 - u) % 7;      // 양 끝에서 가운데로 같은 간격
				boolean post = m < 2 || u < 2 || u >= w - 2, door = n < 2 && Math.abs(u - half + 0.5) < 4;
				for (int y = GROUND + 1; y < ROOF; y++) {
					int s = y - GROUND - 1;
					if (s % 6 == 5) {
						f.set(u, y, 0, fascia(u + n * 31, s));
					} else if (!post && !door && s < 4 && s > 0) {
						f.prop(u, y, 0, (u / 7 + n) % 3 == 0 ? "old_window" : hash(u / 2, y, 690 + n) % 4 == 0 ? "mall_shutter_b" : "mall_shutter", f.front);
					} else if (!post && s > 6 && s < 17 && s % 6 > 0 && (n < 2 || m > 3)) {
						boolean gone = Zones.noise(u / 3.0 + n * 17, y / 3.0, 691) > 0.6;
						f.prop(u, y, 0, gone ? "old_window" : "window_dark_frame", f.front);
					}
				}
			}
			int lit = ROOF - 5;
			if (n < 2) {
				f.prop(half - 1 + n, lit, -1, "mall_name", f.front);
				for (int u = half - 6; u < half + 6; u++) {
					for (int v = 1; v <= 2; v++) {
						f.set(u, GROUND + 6, -v, v == 2 ? "mall_fascia" : "mall_stone");
					}
				}
				f.prop(half - 8, GROUND + 15, -1, "mall_banner", f.front);
				f.prop(half + 7, GROUND + 15, -1, "mall_banner", f.front);
			} else {
				f.prop(half, GROUND + 3, 0, "old_door", f.front);
			}
			for (int[] k : new int[][] {{5, 12, 0}, {12, 17, 1}, {w - 9, 10, 2}, {w - 15, 20, 0}}) {
				f.prop(k[0], GROUND + k[1], -1, "crack_wall_" + (k[0] < half ? "l" : "r") + k[2], f.front);
			}
			f.prop(n % 2 == 0 ? 9 : w - 12, GROUND + 19, -1, "crystal_wall", f.front);
		}
		// 북동쪽 위 모서리는 무너져 내리고 결정이 자랐다
		each(c, X1 - 8, Z0, X1, Z0 + 8, (x, z) -> {
			for (int y = ROOF - 8; y <= ROOF + 2; y++) {
				double d = Math.hypot(Math.hypot(x - X1, z - Z0), (y - ROOF - 1) * 0.9) + (Zones.noise((x + z) / 2.0, y / 2.0, 692) - 0.5) * 3;
				boolean out = x == X1 || z == Z0;
				if (d < 5 && (out || y > ROOF)) {
					c.set(x, y, z, Blocks.AIR.defaultBlockState());
				} else if (d < 6.4 && (out || x == X1 - 1 || z == Z0 + 1)) {
					c.set(x, y, z, "old_concrete_c");
				}
			}
		});
		c.prop(X1 - 4, ROOF + 1, Z0 + 4, "crystal_crown", N);
		c.prop(X1 + 2, GROUND + 1, Z0 - 2, "rubble", N);
		c.prop(X1 - 1, GROUND + 1, Z0 - 1, "rubble_low", E);
		c.prop(245, GROUND + 1, Z0 - 1, "barricade", N);
		c.prop(258, GROUND + 1, Z0 - 1, "barricade", N);
	}

	private static void crystals(Canvas c) {
		int f = floor(-1) + 1;
		c.prop(244, f, 222, "crystal_spire", N);
		c.prop(258, f, 211, "crystal_spire", E);
		c.prop(241, f, 211 + 3, "crystal_ground", W);
		c.prop(260, f, 219, "crystal_ground", S);
		c.prop(254, f, 231, "crystal_ground", E);
		c.prop(248, f, 235, "crystal_small", N);
		c.prop(238, GROUND + 1, 209, "crystal_ground", S);
		c.prop(265, GROUND + 1, 237, "crystal_small", W);
		c.prop(238, floor(2) + 1, 236, "crystal_ground", N);
		c.prop(266, floor(3) + 1, 211, "crystal_ground", W);
		for (int[] p : new int[][] {{241, 219, 0}, {262, 229, 1}, {255, 213, 2}, {246, 234, 3}}) {
			c.prop(p[0], ROOF - 2, p[1], "crystal_drop", any(p[2]));
		}
		c.prop(264, floor(1) - 2, 233, "crystal_hang", N);
		c.prop(241, floor(2) + 2, 235, "crystal_wall", E);
	}

	/** 등이 죽은 복도와 매장이 새까맣게 묻히지 않게 하는 약한 빛. */
	private static void light(Canvas c) {
		for (int k = -1; k <= TOP; k++) {
			int y = floor(k) + 3, level = k < 0 ? 10 : 8;
			each(c, X0 + 2, Z0 + 2, X1 - 2, Z1 - 2, (x, z) -> {
				BlockState at = c.at(x, y, z);
				if (Math.floorMod(x, 6) == 2 && Math.floorMod(z, 6) == 4 && at != null && at.isAir()) {
					c.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
				}
			});
		}
	}
}
