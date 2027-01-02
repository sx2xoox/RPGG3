package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.hash;

import java.util.List;
import kr.rift.world.Site.Exit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 하늘 교차로. 북서쪽 산지 위로 네거리 하나가 통째로 떠올라 있고, 함께 뜯겨 올라간 건물들이 둘레를 돈다.
 * 아래 모퉁이의 떠 있는 석판에 서면 올라간다. 떨어지면 처음 자리로 되돌아온다.
 */
public final class Sky {
	/** 네거리 한가운데와 길바닥 높이. */
	public static final int CX = -1800, CZ = -1700, TOP = 213;
	static final int Y = TOP + 1;
	private static final double R = 25;
	/** 올라타는 석판이 놓인 길모퉁이. */
	private static final int LX = -22 * CityPlan.PX - 7, LZ = -26 * CityPlan.PZ - 7;
	private static final int FAR = 128;
	public static final AABB INSIDE = new AABB(CX - 60, 150, CZ - 60, CX + 61, 318, CZ + 61);
	public static final Vec3 DOOR = new Vec3(LX + 0.5, GROUND + 1.5, LZ + 0.5), START = at(0, 19), MOUTH = new Vec3(LX + 2.5, GROUND + 1, LZ + 2.5), ARENA = at(0, 0);
	/** 침식 몇 단계부터 석판이 사람을 받아들이는가. */
	public static final int STAGE = 5;

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	private static Vec3 at(double x, double z) {
		return new Vec3(CX + 0.5 + x, Y, CZ + 0.5 + z);
	}

	private static Exit exit(String name, int x, int z, String shut, String open) {
		Vec3 v = at(x, z);
		return new Exit(name, new AABB(v.x - 1.5, Y - 1, v.z - 1.5, v.x + 1.5, Y + 3, v.z + 1.5), v, MOUTH, 135, new BlockPos(CX + x, Y, CZ + z), shut, open, S);
	}

	public static final List<Exit> EXITS = List.of(exit("남쪽 와이어", 7, 21, "bollard", "exit_light"), exit("서쪽 와이어", -21, 6, "bollard", "exit_light"), exit("돌아가는 석판", 0, -18, "crystal_small", "exit_light"));

	public static final Site SITE = new Site("sky", "하늘 교차로", INSIDE, DOOR, START, 180, MOUTH, 135, "archon", ARENA, EXITS, List.of(), List.of(), List.of());

	/** 갈라진 판의 씨앗. 판과 판 사이에 금이 간다. */
	private static final double[][] SLABS = {{-1, -2}, {-15, -13}, {13, -15}, {19, 2}, {12, 15}, {-6, 17}, {-18, 5}};
	/** 함께 떠오른 건물: 방향(도), 거리, 너비, 깊이, 꼭대기, 밑, 겉. */
	private static final int[][] TOWERS = {
		{338, 64, 17, 13, 250, 186, 0}, {22, 70, 15, 15, 244, 190, 2}, {52, 58, 19, 13, 258, 180, 1}, {84, 66, 15, 17, 238, 192, 3}, {112, 60, 17, 15, 252, 184, 0}, {146, 72, 15, 13, 236, 188, 2},
		{212, 72, 17, 13, 240, 186, 1}, {246, 60, 15, 17, 256, 182, 2}, {276, 66, 19, 13, 236, 190, 3}, {306, 58, 15, 15, 262, 178, 0},
		{5, 104, 21, 15, 262, 176, 1}, {36, 102, 17, 17, 240, 184, 0}, {70, 100, 17, 15, 268, 176, 2}, {98, 106, 19, 13, 246, 182, 1}, {262, 104, 17, 15, 270, 174, 0}, {292, 102, 21, 15, 246, 180, 2}, {322, 106, 17, 17, 256, 178, 1}, {180, 108, 21, 15, 244, 182, 0}};
	private static final String[][] SKINS = {{"concrete", "concrete_stain", "concrete_panel"}, {"apt_grey", "concrete_stain", "concrete"}, {"concrete_panel", "concrete", "concrete_stain"}, {"brick_beige", "brick_beige", "concrete_stain"}};

	private Sky() {
	}

	/** 석판이 놓인 모퉁이. 가로수와 전봇대를 비켜 세운다. */
	static boolean entrance(int x, int z) {
		return Math.abs(x - LX) <= 4 && Math.abs(z - LZ) <= 4;
	}

	/** 네거리 위나 그 둘레의 하늘에 있는가. */
	public static boolean aloft(Vec3 p) {
		return INSIDE.inflate(FAR, 0, FAR).contains(p);
	}

	/** 떨어졌거나 너무 멀리 나갔는가. */
	public static boolean lost(Vec3 p) {
		return p.y < TOP - 9 || Math.hypot(p.x - CX - 0.5, p.z - CZ - 0.5) > 42;
	}

	static void build(Canvas c) {
		lift(c);
		if (!c.touches(CX - FAR, CZ - FAR, CX + FAR, CZ + FAR)) {
			return;
		}
		for (int x = c.x0; x < c.x0 + 16; x++) {
			for (int z = c.z0; z < c.z0 + 16; z++) {
				column(c, x, z);
			}
		}
		dress(c);
		for (int[] t : TOWERS) {
			double a = Math.toRadians(t[0]);
			tower(c, CX + (int) Math.round(Math.sin(a) * t[1]), CZ - (int) Math.round(Math.cos(a) * t[1]), t[2], t[3], t[4], t[5], t[6]);
		}
		rocks(c);
	}

	// ---------------------------------------------------------------- 올라가는 길

	/** 모퉁이에 떠 있는 석판과, 네거리까지 띄엄띄엄 이어진 길 조각. */
	private static void lift(Canvas c) {
		if (c.touches(LX - 4, LZ - 4, LX + 4, LZ + 4)) {
			for (int x = LX - 3; x <= LX + 3; x++) {
				for (int z = LZ - 3; z <= LZ + 3; z++) {
					int d = Math.max(Math.abs(x - LX), Math.abs(z - LZ));
					boolean corner = Math.abs(x - LX) == d && Math.abs(z - LZ) == d;
					c.set(x, GROUND, z, d <= 1 ? "rift_ember" : d == 2 || hash(x, z, 801) % 3 > 0 ? "asphalt_broken" : "paving");
					for (int y = GROUND + 1; y < GROUND + 7; y++) {
						c.set(x, y, z, Blocks.AIR.defaultBlockState());
					}
					if (d <= 1) {
						c.set(x, GROUND + 1, z, "concrete_low");
					} else if (d == 3 && corner) {
						c.prop(x, GROUND + 1, z, "crystal_small", Direction.from2DDataValue(x + z & 3));
					}
				}
			}
		}
		for (int k = 1; k <= 15; k++) {
			double t = k / 16.0;
			int x = (int) Math.round(LX + (CX + 24 - LX) * t) + hash(k, 1, 802) % 7 - 3, z = (int) Math.round(LZ + (CZ + 10 - LZ) * t) + hash(k, 2, 802) % 7 - 3, y = (int) Math.round(GROUND + 22 + (TOP - GROUND - 26) * t), r = 1 + hash(k, 3, 802) % 2;
			if (!c.touches(x - 3, z - 3, x + 3, z + 3)) {
				continue;
			}
			for (int a = -r; a <= r; a++) {
				for (int b = -r - 1; b <= r + 1; b++) {
					int h = hash(x + a, z + b, 803);
					if (Math.abs(a) == r && Math.abs(b) == r + 1 && h % 2 == 0) {
						continue;
					}
					c.set(x + a, y, z + b, h % 4 == 0 ? "asphalt_broken" : "asphalt");
					int deep = 1 + (r + 1 - Math.max(Math.abs(a), Math.abs(b))) + h % 2;
					for (int d = 1; d <= deep; d++) {
						c.set(x + a, y - d, z + b, d == 1 ? "road_slab" : "crag");
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- 네거리

	/** 가운데에서 가장자리까지의 비율. 1 을 넘으면 허공이다. 길이 나가는 쪽으로 조금 더 나가고 이가 빠져 있다. */
	private static double edge(int x, int z) {
		double a = Math.abs(x), b = Math.abs(z), d = Math.pow(a * a * a + b * b * b, 1 / 3.0);
		return (d + (Zones.noise(x / 4.0 + 50, z / 4.0 + 50, 810) - 0.5) * 7) / R;
	}

	/** 가장 가까운 두 판까지 거리의 차. 작을수록 금 한가운데다. */
	private static double seam(int x, int z) {
		double u = x + (Zones.noise(x / 5.0, z / 5.0, 811) - 0.5) * 7, v = z + (Zones.noise(x / 5.0, z / 5.0, 812) - 0.5) * 7, one = 1e9, two = 1e9;
		for (double[] s : SLABS) {
			double d = Math.hypot(u - s[0], v - s[1]);
			if (d < one) {
				two = one;
				one = d;
			} else if (d < two) {
				two = d;
			}
		}
		return two - one;
	}

	/** 금의 너비. 가장자리로 갈수록 벌어진다. */
	private static double wide(double e) {
		return 1.2 + 2.6 * Math.max(0, e - 0.4);
	}

	/** 금을 따라 불길이 오르는 자리. */
	public static final List<Vec3> FIRES = fires();

	private static List<Vec3> fires() {
		List<Vec3> out = new java.util.ArrayList<>();
		for (int k = 0; k < 2400 && out.size() < 22; k++) {
			int x = hash(k, 1, 840) % 49 - 24, z = hash(k, 2, 840) % 49 - 24;
			double e = edge(x, z);
			Vec3 v = at(x, z).add(0, -1, 0);
			if (e > 0.42 && e < 0.94 && seam(x, z) < 0.7 && out.stream().allMatch(o -> o.distanceTo(v) > 5)) {
				out.add(v);
			}
		}
		return List.copyOf(out);
	}

	private static boolean solid(int x, int z) {
		return edge(x, z) < 1;
	}

	private static void column(Canvas c, int wx, int wz) {
		int x = wx - CX, z = wz - CZ;
		double e = edge(x, z);
		if (e >= 1) {
			return;
		}
		double seam = seam(x, z), wide = wide(e);
		int dug = seam < wide * 0.4 && e > 0.6 ? 2 : seam < wide ? 1 : 0, top = TOP - dug;
		// 밑은 가운데가 깊고, 판마다 길이가 다른 바위 이빨이 늘어진다
		double n = Zones.noise(x / 3.0, z / 3.0, 813), big = Zones.noise(x / 7.0, z / 7.0, 814);
		int low = TOP - 3 - (int) Math.round((1 - e * e) * 9 + Math.max(0, big - 0.35) * 22 * (1.1 - e) + n * 5);
		for (int y = low; y <= top; y++) {
			int d = TOP - y;
			double vein = Math.abs(Zones.noise((x + z) / 6.0 + y / 9.0, y / 5.0 + x / 11.0, 815) - 0.5);
			c.set(wx, y, wz, dug > 0 && y == top ? "rift_ember" : vein < 0.022 && d > 2 ? "rift_ember" : d == 0 ? floor(x, z, seam, wide) : d <= 1 ? "road_slab" : d <= 3 ? "old_concrete_b" : d <= 5 + (int) (n * 3) ? "soil" : Zones.noise((x + z) / 5.0, y / 4.0, 816) > 0.5 ? "crag" : "crag_b");
		}
		if (dug == 0) {
			mark(c, wx, wz, x, z, seam);
		}
	}

	private static boolean road(int x, int z) {
		return Math.abs(x) <= 7 || Math.abs(z) <= 7;
	}

	private static String floor(int x, int z, double seam, double wide) {
		if (!road(x, z)) {
			return Math.abs(x) == 8 || Math.abs(z) == 8 ? "curb" : "paving";
		}
		double n = Zones.noise(x / 5.0, z / 5.0, 817);
		return seam < wide + 1.1 || n > 0.66 ? "asphalt_broken" : n < 0.25 ? "asphalt_patch" : "asphalt";
	}

	/** 횡단보도와 차선. 금이 간 자리에서는 끊긴다. */
	private static void mark(Canvas c, int wx, int wz, int x, int z, double seam) {
		if (seam < 2.2) {
			return;
		}
		int a = Math.abs(x), b = Math.abs(z);
		if (a <= 6 && b >= 10 && b <= 12) {
			c.prop(wx, Y, wz, "mark_cross", z < 0 ? N : S);
		} else if (b <= 6 && a >= 10 && a <= 12) {
			c.prop(wx, Y, wz, "mark_cross", x < 0 ? W : E);
		} else if (a <= 6 && b == 14 && (z < 0 ? x < 0 : x > 0)) {
			c.prop(wx, Y, wz, "mark_stop", z < 0 ? N : S);
		} else if (b <= 6 && a == 14 && (x < 0 ? z > 0 : z < 0)) {
			c.prop(wx, Y, wz, "mark_stop", x < 0 ? W : E);
		} else if (b > 15 && (x == 0 || x == -1)) {
			c.prop(wx, Y, wz, "mark_center", x == 0 ? N : S);
		} else if (a > 15 && (z == 0 || z == -1)) {
			c.prop(wx, Y, wz, "mark_center", z == 0 ? E : W);
		}
	}

	private static void dress(Canvas c) {
		// 끊긴 가장자리를 따라 남은 난간. 여기저기 떨어져 나갔다
		for (int x = -28; x <= 28; x++) {
			for (int z = -28; z <= 28; z++) {
				if (!c.touches(CX + x, CZ + z, CX + x, CZ + z) || !solid(x, z) || seam(x, z) < 2.4 || Zones.noise(x / 6.0, z / 6.0, 818) < 0.42) {
					continue;
				}
				Direction out = Math.abs(x) > Math.abs(z) ? x < 0 ? W : E : z < 0 ? N : S;
				if (!solid(x + out.getStepX(), z + out.getStepZ()) && edge(x, z) > 0.8) {
					c.prop(CX + x, Y, CZ + z, hash(x / 3, z / 3, 819) % 4 == 0 ? "guardrail_b" : "guardrail", out.getOpposite());
				}
			}
		}
		Object[][] props = {
			{-16, -16, "crystal_large", S}, {17, -13, "crystal_crown", W}, {-19, 13, "crystal_ground", E}, {16, 17, "crystal_large", N}, {4, 20, "crystal_ground", N}, {-8, -20, "crystal_ground", S}, {21, -2, "crystal_small", W}, {-12, 19, "crystal_small", N},
			{11, -17, "barricade", S}, {14, -18, "barricade", S}, {-14, 10, "debris_0", S}, {13, 11, "debris_1", W}, {-11, -12, "debris_2", E}, {18, 9, "rubble_low", S}, {-17, -9, "rubble", E}, {9, 17, "rubble_low", N},
			{-10, 15, "cone", S}, {10, -14, "cone", S}};
		for (Object[] k : props) {
			int x = (int) k[0], z = (int) k[1];
			if (solid(x, z)) {
				double seam = seam(x, z), wide = wide(edge(x, z));
				c.prop(CX + x, Y - (seam < wide ? 1 : 0), CZ + z, (String) k[2], (Direction) k[3]);
			}
		}
		// 모퉁이에 남은 전봇대 둘과 꺾인 가로등
		for (int[] k : new int[][] {{-14, -19}, {19, -11}}) {
			if (solid(k[0], k[1]) && seam(k[0], k[1]) > 2) {
				c.prop(CX + k[0], Y, CZ + k[1], "pole_base", E);
				for (int y = 1; y <= 9; y++) {
					c.prop(CX + k[0], Y + y, CZ + k[1], "pole", E);
				}
				c.prop(CX + k[0], Y + 9, CZ + k[1], "pole_cross", E);
			}
		}
		for (int k = 0; k < 9; k++) {
			double a = k * 2.4, r = 6 + k * 1.7;
			int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
			if (c.at(CX + x, TOP, CZ + z) != null) {
				int y = TOP;
				while (y > TOP - 50 && !c.at(CX + x, y - 1, CZ + z).isAir()) {
					y--;
				}
				c.prop(CX + x, y - 1, CZ + z, k % 2 == 0 ? "crystal_hang" : "old_rebar", Direction.from2DDataValue(k & 3));
			}
		}
	}

	/** 네거리와 건물 사이를 떠도는 길 조각과 바위. 위로 갈수록 작다. */
	private static void rocks(Canvas c) {
		for (int k = 0; k < 46; k++) {
			int h = hash(k, 5, 820), g = hash(k, 6, 821), high = h / 64 % 62 - 26, s = high > 14 ? 1 : 1 + g % 3;
			double a = k * 2.399, r = 33 + h % 22;
			int x = CX + (int) Math.round(Math.cos(a) * r), z = CZ + (int) Math.round(Math.sin(a) * r), y = TOP + high;
			if (!c.touches(x, z, x + s, z + s)) {
				continue;
			}
			for (int i = 0; i < s; i++) {
				for (int j = 0; j < s; j++) {
					for (int q = 0; q < s; q++) {
						if (s == 3 && hash(i + k, j * 3 + q, 822) % 7 == 0 && i != 1 && j != 1) {
							continue;
						}
						c.set(x + i, y + q, z + j, g / 8 % 3 == 0 ? q == s - 1 ? "asphalt_broken" : "road_slab" : g / 8 % 3 == 1 ? "crag" : "old_concrete_b");
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- 건물

	/** 창이 모두 빠진 건물 한 채. 모서리 하나가 뜯겨 나가 층이 드러난다. */
	private static void tower(Canvas c, int cx, int cz, int w, int d, int top, int base, int skin) {
		int x0 = cx - w / 2, z0 = cz - d / 2, x1 = x0 + w - 1, z1 = z0 + d - 1, seed = hash(cx, cz, 830);
		if (!c.touches(x0 - 1, z0 - 1, x1 + 1, z1 + 1)) {
			return;
		}
		int bx = seed % 2 == 0 ? x0 : x1, bz = seed / 2 % 2 == 0 ? z0 : z1, bite = 8 + seed / 4 % 9;
		String[] look = SKINS[skin];
		for (int x = Math.max(x0, c.x0); x <= Math.min(x1, c.x0 + 15); x++) {
			for (int z = Math.max(z0, c.z0); z <= Math.min(z1, c.z0 + 15); z++) {
				int in = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
				boolean side = x == x0 || x == x1;
				int u = side ? z - z0 : x - x0, len = side ? d : w;
				double gone = bite * 1.25 - Math.hypot(x - bx, z - bz) * 1.35 + (Zones.noise(x / 2.5, z / 2.5, 831) - 0.5) * 7;
				// 밑은 찢겨 나간 자리라 들쭉날쭉하다
				int from = base + (int) (Zones.noise(x / 3.0, z / 3.0, 832) * 14) + (3 - Math.min(3, in)) * 2;
				for (int y = from; y <= top; y++) {
					int f = Math.floorMod(y - top, 4), cut = (int) Math.round(gone - (top - y) * 0.75);
					if (cut > 0 && !(f == 0 && cut < 3)) {
						continue;
					}
					if (f == 0) {
						c.set(x, y, z, in == 0 ? cut > 0 ? "old_concrete_c" : look[0] : y == top ? "concrete_dark" : "old_concrete_b");
						continue;
					}
					if (in > 0) {
						if (in == 4) {
							c.set(x, y, z, "concrete_dark");
						}
						continue;
					}
					// 기둥 하나에 창 두 칸. 허리 벽 한 칸 위로 창이 두 칸 높다
					boolean pier = u == 0 || u == len - 1 || Math.floorMod(u - 1, 3) == 0;
					double worn = Zones.noise((x + z) / 4.0, y / 4.0, 833);
					if (!pier && f >= 2) {
						continue;
					}
					if (worn > 0.8 && !pier) {
						continue;
					}
					c.set(x, y, z, worn > 0.62 ? look[1] : pier ? look[0] : look[2]);
				}
				if (in == 0 && gone < 0) {
					c.set(x, top + 1, z, "concrete_low");
				}
			}
		}
		int rx = bx == x0 ? x1 - 3 : x0 + 3, rz = bz == z0 ? z1 - 3 : z0 + 3;
		c.prop(rx, top + 1, rz, seed % 3 == 0 ? "water_tank_blue" : "roof_vent", S);
		c.prop(rx, top + 1, rz + (bz == z0 ? -4 : 4), "antenna", S);
		c.prop((x0 + x1) / 2, top + 1, (z0 + z1) / 2, "ac_unit", E);
	}
}
