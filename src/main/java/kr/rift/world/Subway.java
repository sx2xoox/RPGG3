package kr.rift.world;

import java.util.ArrayList;
import java.util.List;
import static kr.rift.world.CityPlan.GROUND;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 지하철 터널과 역. 역은 길 한 구간 밑에 있고, 양쪽 보도의 출입구 → 대합실 → 승강장으로 내려간다. */
public final class Subway {
	/** 대합실 바닥, 출입구 계단이 시작하는 자리(역 가운데에서), 계단 칸 수, 대합실 반길이. */
	private static final int HALL = 57, MOUTH = 16, STEPS = GROUND - HALL, ROOM = 9;

	private Subway() {
	}

	private static BlockState air() {
		return Blocks.AIR.defaultBlockState();
	}

	/** 북서쪽 끝과 남동쪽 끝에 하나씩. 모퉁이 편의점 앞은 비켜서 반대로 놓는다. */
	private static boolean flip(Metro.Line l, int k) {
		return !l.ew && l.stops.get(k).cell() == -1 || CityPlan.hash(l.index, k, 411) % 2 == 0 && !(l.ew && l.stops.get(k).cell() == 0);
	}

	/** 출입구가 놓이는 끝: 1번은 s- 쪽, 2번은 s+ 쪽. */
	static int end(Metro.Line l, int k, int side) {
		return flip(l, k) ? -side : side;
	}

	/** 길에서 보이는 출입구. 레이더와 지도가 쓴다. */
	public record Gate(Metro.Line line, double x, double z) {
	}

	private static List<Gate> gates;

	public static List<Gate> gates() {
		if (gates == null) {
			List<Gate> out = new ArrayList<>();
			for (Metro.Line l : Metro.LINES) {
				for (int k = 0; k < l.stops.size(); k++) {
					for (int side = -1; side <= 1; side += 2) {
						double a = l.stops.get(k).at() + end(l, k, side) * MOUTH, s = side > 0 ? 7 : -6;
						out.add(new Gate(l, l.x(a, s), l.z(a, s)));
					}
				}
			}
			gates = List.copyOf(out);
		}
		return gates;
	}

	/** 이 보도 칸이 출입구 자리나 그 바로 앞인가. */
	static boolean entrance(int x, int z) {
		for (Metro.Line l : Metro.LINES) {
			int a = l.ew ? x : z, s = l.ew ? z : x;
			if (s < -9 || s > 8 || s > -6 && s < 5) {
				continue;
			}
			for (int k = 0; k < l.stops.size(); k++) {
				int t = a - (int) l.stops.get(k).at();
				if (Math.abs(t) > MOUTH + 4) {
					continue;
				}
				int e = end(l, k, s > 0 ? 1 : -1), out = e < 0 ? -t - 1 : t;
				if (out >= MOUTH - STEPS - 1 && out <= MOUTH + 2) {
					return true;
				}
			}
		}
		return false;
	}

	/** 노선 좌표로 짓는 도구. t 는 노선을 따라, s 는 옆으로. */
	private record Rig(Canvas c, Metro.Line l) {
		void set(int a, int y, int s, BlockState b) {
			c.set(l.ew ? a : s, y, l.ew ? s : a, b);
		}

		void set(int a, int y, int s, String b) {
			set(a, y, s, Canvas.block(b));
		}

		void prop(int a, int y, int s, String b, Direction d) {
			c.prop(l.ew ? a : s, y, l.ew ? s : a, b, d);
		}

		/** 노선을 따라가는 쪽(+1/-1). */
		Direction along(int sign) {
			Direction d = l.ew ? Direction.EAST : Direction.SOUTH;
			return sign > 0 ? d : d.getOpposite();
		}

		/** 옆쪽(+1/-1). */
		Direction side(int sign) {
			Direction d = l.ew ? Direction.SOUTH : Direction.EAST;
			return sign > 0 ? d : d.getOpposite();
		}

		boolean touches(int a0, int a1) {
			return l.ew ? c.touches(a0, -14, a1, 14) : c.touches(-14, a0, 14, a1);
		}

		/** 이 청크가 덮는 구간. */
		int from(int a) {
			return Math.max(a, l.ew ? c.x0 : c.z0);
		}

		int to(int a) {
			return Math.min(a, (l.ew ? c.x0 : c.z0) + 15);
		}

		void fill(int a0, int y0, int s0, int a1, int y1, int s1, BlockState b) {
			for (int a = from(a0); a <= to(a1); a++) {
				for (int s = s0; s <= s1; s++) {
					for (int y = y0; y <= y1; y++) {
						set(a, y, s, b);
					}
				}
			}
		}

		void fill(int a0, int y0, int s0, int a1, int y1, int s1, String b) {
			fill(a0, y0, s0, a1, y1, s1, Canvas.block(b));
		}
	}

	static void build(Canvas c) {
		for (Metro.Line l : Metro.LINES) {
			Rig r = new Rig(c, l);
			int a0 = (int) l.from() - Metro.CAR * 2, a1 = (int) l.to() + Metro.CAR * 2;
			if (!r.touches(a0, a1)) {
				continue;
			}
			for (int a = r.from(a0); a <= r.to(a1); a++) {
				if (l.station(a + 0.5) < 0) {
					tunnel(r, a, a == a0 || a == a1);
				}
			}
			for (int k = 0; k < l.stops.size(); k++) {
				int t = (int) l.stops.get(k).at();
				if (r.touches(t - Metro.HALF - 2, t + Metro.HALF + 2)) {
					platform(r, k, t);
					hall(r, k, t);
				}
			}
		}
	}

	private static void tunnel(Rig r, int a, boolean end) {
		int f = r.l.floor;
		for (int side = -1; side <= 1; side += 2) {
			for (int n = 4; n <= 9; n++) {
				int s = side > 0 ? n : -n - 1;
				boolean wall = n == 4 || n == 9 || end;
				r.set(a, f - 1, s, "concrete_dark");
				r.set(a, f + 6, s, "metro_tunnel");
				for (int y = f; y < f + 6; y++) {
					r.set(a, y, s, wall ? Canvas.block("metro_tunnel") : air());
				}
			}
			if (!end) {
				track(r, a, side);
				int in = side > 0 ? 8 : -9;
				if (Math.floorMod(a, 12) == 0) {
					r.prop(a, f + 3, in, "metro_lamp", r.side(-side));
				}
				r.prop(a, f + 1, in, "metro_cable", r.side(-side));
			}
		}
	}

	/** 궤도 중심은 s=±7. 모형은 정면에서 볼 때 원점의 -x 쪽으로 반 칸 옮겨 둔다. */
	private static void track(Rig r, int a, int side) {
		Direction d = r.along(1);
		// 정면(-z)이 d 일 때 모형의 +x 는 d 의 오른쪽
		int right = d.getClockWise() == r.side(1) ? 1 : -1;
		int center = side * 7;                       // 블록 경계
		int s = right > 0 ? center - 1 : center;       // 경계가 +8 자리에 오도록
		r.prop(a, r.l.floor, s, "metro_track", d);
	}

	private static void platform(Rig r, int k, int t) {
		int f = r.l.floor, n = r.l.index + 1, a0 = t - Metro.HALF, a1 = t + Metro.HALF - 1;
		r.fill(a0 - 1, f - 1, -10, a1 + 1, f - 1, 9, "concrete_dark");
		r.fill(a0, f, -10, a1, f + 5, 9, air());
		r.fill(a0, f + 6, -10, a1, f + 6, 9, "metro_ceiling");
		r.fill(a0, f, -5, a1, f, 4, "metro_floor");
		// 승강장 양 끝 벽. 선로 쪽은 터널로 뚫려 있다
		for (int a : new int[] {a0 - 1, a1 + 1}) {
			r.fill(a, f, -5, a, f + 5, 4, "metro_tile");
		}
		for (int a = r.from(a0); a <= r.to(a1); a++) {
			int u = a - t;
			for (int side = -1; side <= 1; side += 2) {
				int wall = side > 0 ? 9 : -10, edge = side > 0 ? 4 : -5;
				for (int y = f; y < f + 6; y++) {
					r.set(a, y, wall, y == f + 3 ? "metro_stripe_" + n : y == f || y == f + 5 ? "metro_tunnel" : "metro_panel");
				}
				track(r, a, side);
				int m = Math.floorMod(u, 5);
				boolean door = (m == 4 || m == 0) && u >= -21 && u <= 20;
				Direction out = r.side(side);
				r.prop(a, f + 2, edge, door ? "psd_door" : "psd_fix", out);
				r.prop(a, f + 4, edge, "metro_head_" + n, out.getOpposite());
				r.set(a, f + 5, edge, "metro_tunnel");
				r.prop(a, f + 5, side > 0 ? 7 : -8, "metro_pipe", r.along(1));
				r.set(a, f, side > 0 ? 3 : -4, door ? "tactile_dot" : "tactile_line");
				if (Math.floorMod(u, 4) != 3) {
					r.prop(a, f + 5, side > 0 ? 2 : -3, "metro_light", r.along(1));
				}
				if (Math.floorMod(u, 10) == 2) {
					r.prop(a, f + 4, side > 0 ? 3 : -4, "metro_name_" + n + "_" + k, r.side(-side));
				}
				if (Math.floorMod(u, 15) == 7) {
					r.prop(a, f + 2, side > 0 ? 8 : -9, "metro_name_" + n + "_" + k, r.side(-side));
				}
			}
			if (Math.floorMod(u, 10) == 2 || Math.floorMod(u, 10) == 7) {
				r.fill(a, f, -3, a, f, 2, "metro_floor_d");
			}
		}
	}

	/** 승강장으로 내려가는 계단이 시작하는 자리. */
	private static int flight(Metro.Line l) {
		return l.floor > 45 ? -3 : -5;
	}

	private static void hall(Rig r, int k, int t) {
		int f = r.l.floor, n = r.l.index + 1, a0 = t - ROOM, a1 = t + ROOM - 1, top = HALL + 5;
		r.fill(a0 - 1, HALL - 1, -9, a1 + 1, HALL - 1, 8, "metro_ceiling");
		r.fill(a0 - 1, HALL, -9, a1 + 1, HALL, 8, "metro_floor");
		r.fill(a0 - 1, HALL + 1, -9, a1 + 1, top - 1, 8, "metro_panel");
		r.fill(a0 - 1, HALL + 3, -9, a1 + 1, HALL + 3, 8, "metro_stripe_" + n);
		r.fill(a0, HALL + 1, -8, a1, top - 1, 7, air());
		r.fill(a0 - 1, top, -9, a1 + 1, top, 8, "metro_ceiling");
		for (int a = r.from(a0); a <= r.to(a1); a++) {
			for (int s : new int[] {-6, -1, 4}) {
				if (Math.floorMod(a - t, 4) != 3) {
					r.prop(a, top - 1, s, "metro_light", r.along(1));
				}
			}
		}
		// 출입구로 이어지는 점자 띠
		for (int side = -1; side <= 1; side += 2) {
			mouth(r, k, t, side, end(r.l, k, side));
		}
		stairs(r, t, f, n);
		r.prop(t + 3, HALL + 2, -8, "metro_map", r.side(1));
		r.prop(t - 3, HALL + 2, 7, "metro_map", r.side(-1));
		r.prop(t + 5, HALL + 1, 7, "vending_lo", r.side(-1));
		r.prop(t + 5, HALL + 2, 7, "vending_hi", r.side(-1));
		r.prop(t - 6, HALL + 1, -8, "trash_bin", r.side(1));
		r.prop(t - 8, top - 1, -1, "metro_way_" + n, r.along(-1));
	}

	/** 승강장 가운데의 에스컬레이터와 계단. s=-2 오르막, -1..0 계단, 1 내리막. */
	private static void stairs(Rig r, int t, int f, int n) {
		int drop = HALL - f, s0 = t + flight(r.l);
		Direction up = r.along(-1);
		r.fill(s0 - 1, HALL, -2, s0 - 1, HALL, 1, "tactile_dot");
		for (int k = 0; k < drop; k++) {
			int a = s0 + k, y = HALL - k;
			if (a < r.from(a) || a > r.to(a)) {
				continue;
			}
			for (int h = y + 1; h <= y + 4; h++) {
				for (int s = -2; s <= 1; s++) {
					if (h < HALL + 1) {
						r.set(a, h, s, air());
					}
				}
			}
			if (y + 5 < HALL && y + 5 > f + 5) {
				r.fill(a, y + 5, -3, a, y + 5, 2, "metro_ceiling");
			}
			for (int s : new int[] {-3, 2}) {
				for (int h = Math.max(f + 1, y - 1); h <= Math.min(HALL - 1, y + 5); h++) {
					// 승강장 안에서는 난간 높이까지만, 그 위는 벽으로 막는다
					if (h > f + 5 || h <= y) {
						r.set(a, h, s, "metro_tile");
					}
				}
			}
			r.prop(a, y, -2, "metro_esc_up", up);
			r.prop(a, y, -1, "metro_stair", up);
			r.prop(a, y, 0, "metro_stair", up);
			r.prop(a, y, 1, "metro_esc_down", up);
			// 계단 밑은 채운다
			for (int h = Math.max(f + 1, y - 2); h < y; h++) {
				r.fill(a, h, -2, a, h, 1, "metro_tile");
			}
			if (y - 3 <= f + 5) {
				for (int h = f + 1; h < Math.min(y, f + 6); h++) {
					r.fill(a, h, -3, a, h, 2, "metro_tile");
				}
			}
			if (k % 4 == 1 && y + 4 < HALL - 1 && y + 4 > f + 5) {
				r.prop(a, y + 4, -1, "metro_light", r.along(1));
			}
			// 대합실 바닥에 뚫린 구멍 둘레의 난간
			if (y + 4 >= HALL) {
				r.prop(a, HALL + 1, -3, "metro_fence", r.side(-1));
				r.prop(a, HALL + 1, 2, "metro_fence", r.side(1));
			}
		}
		for (int s = -3; s <= 2; s++) {
			if (s > -3 && s < 2) {
				r.prop(s0 + 5, HALL + 1, s, "metro_fence", r.along(1));
			}
			if (s % 2 != 0) {
				r.prop(s0 - 3, HALL + 1, s, "metro_gate", r.along(-1));
			}
		}
		for (int a = s0 - 3; a < s0; a++) {
			r.prop(a, HALL + 1, -4, "metro_fence", r.side(-1));
			r.prop(a, HALL + 1, 3, "metro_fence", r.side(1));
		}
		int land = s0 + drop;
		r.fill(land, f, -2, land, f, 1, "tactile_dot");
		r.prop(land + 2, f + 5, -1, "metro_dir_" + n, r.side(-1));
		for (int a : new int[] {t - 19, t - 9}) {
			r.prop(a, f + 1, -1, "metro_bench", r.side(-1));
			r.prop(a, f + 1, 0, "metro_bench", r.side(1));
		}
		r.prop(t - 12, f + 5, -1, "metro_lcd", r.along(1));
		if (r.l.floor > 45) {
			r.prop(t + 11, f + 5, -1, "metro_lcd", r.along(1));
		}
		for (int a : new int[] {t - 15, t + 20}) {
			r.fill(a, f + 1, -1, a, f + 5, 0, "metro_tile");
			r.prop(a, f + 2, 1, "metro_map", r.side(1));
			r.prop(a, f + 2, -2, "metro_map", r.side(-1));
		}
	}

	/** 보도의 출입구. e: 역 가운데에서 어느 끝인가. 입구는 바깥(교차로) 쪽을 본다. */
	private static void mouth(Rig r, int k, int t, int side, int e) {
		int m = side > 0 ? 6 : -7, ex = side > 0 ? 2 : 1, n = r.l.index + 1;
		Direction out = r.along(e);
		for (int i = -1; i <= STEPS; i++) {
			int a = e < 0 ? t - MOUTH + i : t + MOUTH - 1 - i;
			if (a != r.from(a) || a != r.to(a)) {
				continue;
			}
			if (i < 0) {
				r.set(a, GROUND, m - 1, "tactile_dot");
				r.set(a, GROUND, m, "tactile_dot");
				r.set(a, GROUND, m + 1, "tactile_dot");
				continue;
			}
			if (i == STEPS) {
				// 뒷벽은 막힌 보도 위에
				r.prop(a, GROUND + 2, m, "metro_back", out);
				r.fill(a, HALL + 1, m - 1, a, HALL + 4, m + 1, air());
				continue;
			}
			int y = GROUND - i;
			r.fill(a, HALL - 1, m - 2, a, GROUND - 1, m + 2, "metro_tile");
			r.fill(a, y + 1, m - 1, a, GROUND + 5, m + 1, air());
			for (int s = m - 1; s <= m + 1; s++) {
				r.prop(a, y, s, "metro_stair", out);
			}
			r.prop(a, GROUND + 2, m, i == 0 ? "metro_front_" + n + "_" + k + "_" + ex : "metro_roof_" + i, out);
			if (i == 3 || i == 6) {
				r.prop(a, y + 3, m - 1, "metro_lamp", r.side(1));
			}
		}
		int post = e < 0 ? t - MOUTH - 2 : t + MOUTH + 1;
		r.prop(post, GROUND + 2, side > 0 ? 7 : -8, "metro_pole_" + n + "_" + k, out);
	}
}
