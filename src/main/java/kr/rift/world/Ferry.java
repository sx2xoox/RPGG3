package kr.rift.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** 한강 유람선의 선착장과 시간표. 배는 남쪽 물길로 동쪽, 북쪽 물길로 서쪽으로 돌고, 위치는 언제나 세계의 시각에서 나온다. */
public final class Ferry {
	/** 북쪽 둔치의 선착장. cell 은 72m 구간 번호, edge 는 부두 끝의 z. */
	public record Pier(String name, int cell, int x, int edge) {
		/** 배가 대는 자리의 한가운데. */
		double berth() {
			return edge + 5.2;
		}

		/** 배다리 위: 여기 서면 탄다. */
		public Vec3 gangway() {
			return new Vec3(x + 0.5, WATER + 2, edge + 1.5);
		}

		/** 내려서 서는 자리. */
		public Vec3 quay() {
			return new Vec3(x + 0.5, WATER + 2, edge - 2.5);
		}
	}

	/** 지금 배의 자리. stop: 서 있거나 다음에 설 차례(Ferry.STOPS), since: 대고 지난 틱(가는 중이면 -1), left: 닿거나 떠나기까지 남은 틱. */
	public record Boat(Vec3 at, float yaw, double speed, int stop, double since, double left) {
		public boolean open() {
			return since > 20 && left > 24;
		}
	}

	private record Stop(int pier, int dir, double at, double come, double go) {
	}

	/** 물 윗면 블록의 높이. */
	static final int WATER = 60;
	public static final double SURFACE = WATER + 0.89;
	public static final int BOATS = 6, FARE = 2000;
	public static final int DWELL = 260;
	/** 동쪽 끝과 서쪽 끝에서 더 기다리는 틱. 두 방향의 배가 선착장 앞에서 마주치지 않게 맞춘 값이다. */
	private static final int REST_E = 200, REST_W = 320;
	/** 물길: 다리 기둥 사이를 지나도록 한가운데에서 벌어진 거리. */
	private static final double EAST = 16, WEST = -14, TOP = 0.85, ACCEL = 0.006;
	private static final int[] CELLS = {-24, -14, -4, 5, 14, 26};
	private static final String[] NAMES = {"갈대", "은모래", "도심", "솔밭", "버들", "물안개"};
	public static final List<Pier> PIERS = new ArrayList<>();
	public static final List<Integer> STOPS = new ArrayList<>();
	private static final List<Stop> TABLE = new ArrayList<>();
	/** 물길을 따라 한 블록 남짓마다 찍은 점과 거기까지의 거리. */
	private static final double[] PX, PZ, FAR;
	private static final double WHOLE;
	/** 한 바퀴에 걸리는 틱. */
	public static final double LAP;

	static {
		for (int k = 0; k < CELLS.length; k++) {
			int x = CELLS[k] * CityPlan.PX + 36;
			PIERS.add(new Pier(NAMES[k] + " 선착장", CELLS[k], x, (int) Math.round(middle(x)) - 74));
		}
		List<double[]> way = new ArrayList<>();
		List<double[]> marks = new ArrayList<>();      // 선착장, 방향, 점 번호
		Pier first = PIERS.getFirst(), last = PIERS.getLast();
		for (int x = first.x - 20; x <= last.x + 16; x++) {
			mark(marks, way, x, 1);
			way.add(new double[] {x, lane(x, 1)});
		}
		turn(way, last.x + 16, last.berth(), middle(last.x + 16) + WEST, 1);
		for (int x = last.x + 15; x >= first.x - 16; x--) {
			mark(marks, way, x, -1);
			way.add(new double[] {x, lane(x, -1)});
		}
		turn(way, first.x - 16, first.berth(), middle(first.x - 16) + EAST, -1);
		for (int k = 0; k < 3; k++) {
			way.removeLast();
		}
		int n = way.size();
		PX = new double[n + 1];
		PZ = new double[n + 1];
		FAR = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			PX[i] = way.get(i % n)[0];
			PZ[i] = way.get(i % n)[1];
			FAR[i] = i == 0 ? 0 : FAR[i - 1] + Math.hypot(PX[i] - PX[i - 1], PZ[i] - PZ[i - 1]);
		}
		WHOLE = FAR[n];
		double t = 0;
		for (int k = 0; k < marks.size(); k++) {
			double[] m = marks.get(k);
			double at = FAR[(int) m[2]];
			int stay = DWELL + (m[0] == 0 ? REST_W : m[0] == PIERS.size() - 1 ? REST_E : 0);
			TABLE.add(new Stop((int) m[0], (int) m[1], at, t, t + stay));
			STOPS.add((int) m[0]);
			double next = k + 1 < marks.size() ? FAR[(int) marks.get(k + 1)[2]] : WHOLE + FAR[(int) marks.getFirst()[2]];
			t += stay + Math.ceil(time(next - at));
		}
		LAP = Math.ceil(t / BOATS) * BOATS;
	}

	private Ferry() {
	}

	/** 강 한가운데의 z. */
	static double middle(int x) {
		return 832 + 20 * Math.sin(x / 310.0) + 7 * Math.sin(x / 113.0 + 2);
	}

	private static void mark(List<double[]> marks, List<double[]> way, int x, int dir) {
		for (int k = 0; k < PIERS.size(); k++) {
			// 동쪽 끝은 갈 때, 서쪽 끝은 올 때만 선다
			if (PIERS.get(k).x == x && !(k == PIERS.size() - 1 && dir < 0) && !(k == 0 && dir > 0)) {
				marks.add(new double[] {k, dir, way.size()});
			}
		}
	}

	private static double lane(double x, int dir) {
		double z = middle((int) x) + (dir > 0 ? EAST : WEST);
		for (int k = 0; k < PIERS.size(); k++) {
			Pier p = PIERS.get(k);
			boolean end = k == PIERS.size() - 1 && dir < 0 || k == 0 && dir > 0;
			double t = Math.clamp((Math.abs(x - p.x) - 20) / 120, 0, 1), w = 1 - t * t * (3 - 2 * t);
			if (!end) {
				z += (p.berth() - z) * w;
			}
		}
		return z;
	}

	/** 끝 선착장을 떠나 반 바퀴 돌아 반대쪽 물길로 든다. */
	private static void turn(List<double[]> way, double x, double z0, double z1, int dir) {
		double r = (z1 - z0) / 2, c = z0 + r;
		for (int a = 2; a <= 178; a += 2) {
			double t = Math.toRadians(a);
			way.add(new double[] {x + dir * Math.sin(t) * r, c - Math.cos(t) * r});
		}
	}

	private static double time(double d) {
		double ramp = TOP * TOP / ACCEL;
		return d >= ramp ? d / TOP + TOP / ACCEL : 2 * Math.sqrt(d / ACCEL);
	}

	private static double[] ride(double d, double t) {
		double all = time(d), top = Math.min(TOP, Math.sqrt(d * ACCEL)), up = top / ACCEL;
		t = Math.clamp(t, 0, all);
		if (t < up) {
			return new double[] {ACCEL * t * t / 2, ACCEL * t};
		}
		if (t > all - up) {
			double r = all - t;
			return new double[] {d - ACCEL * r * r / 2, ACCEL * r};
		}
		return new double[] {top * up / 2 + top * (t - up), top};
	}

	private static double[] point(double far) {
		double f = ((far % WHOLE) + WHOLE) % WHOLE;
		int lo = 0, hi = FAR.length - 1;
		while (hi - lo > 1) {
			int m = (lo + hi) / 2;
			if (FAR[m] <= f) {
				lo = m;
			} else {
				hi = m;
			}
		}
		double k = (f - FAR[lo]) / (FAR[hi] - FAR[lo]);
		return new double[] {PX[lo] + (PX[hi] - PX[lo]) * k, PZ[lo] + (PZ[hi] - PZ[lo]) * k};
	}

	/** 배 i 의 지금. */
	public static Boat boat(int i, double time) {
		double t = (((time + i * LAP / BOATS) % LAP) + LAP) % LAP;
		for (int k = 0; k < TABLE.size(); k++) {
			Stop s = TABLE.get(k);
			if (t < s.go) {
				return at(s.at, 0, k, t - s.come, s.go - t);
			}
			boolean end = k == TABLE.size() - 1;
			double come = end ? LAP : TABLE.get(k + 1).come;
			if (t < come) {
				double far = (end ? WHOLE + TABLE.getFirst().at : TABLE.get(k + 1).at) - s.at;
				double[] m = ride(far, t - s.go);
				return at(s.at + m[0], m[1], (k + 1) % TABLE.size(), -1, come - t);
			}
		}
		throw new IllegalStateException();
	}

	private static Boat at(double far, double speed, int stop, double since, double left) {
		double[] p = point(far), a = point(far - 6), b = point(far + 6);
		return new Boat(new Vec3(p[0], SURFACE, p[1]), (float) Math.toDegrees(Math.atan2(a[0] - b[0], b[1] - a[1])), speed, stop, since, left);
	}

	public static int dir(int stop) {
		return TABLE.get(stop).dir;
	}

	/** 선착장 k 에서 dir 쪽으로 가는 다음 배까지 남은 틱. 타는 중이면 0, 그쪽으로 가는 배가 없으면 -1. */
	public static double wait(int pier, int dir, double time) {
		double best = -1;
		for (Stop s : TABLE) {
			if (s.pier != pier || s.dir != dir) {
				continue;
			}
			double gap = LAP / BOATS, u = (((time - s.come) % gap) + gap) % gap;
			best = u < s.go - s.come - 24 ? 0 : gap - u;
		}
		return best;
	}

	/** 이 선착장에 대고 문을 연 배. 없으면 -1. */
	public static int docked(int pier, double time) {
		for (int i = 0; i < BOATS; i++) {
			Boat b = boat(i, time);
			if (b.open() && STOPS.get(b.stop) == pier) {
				return i;
			}
		}
		return -1;
	}

	/** 배에 부딪히는 자리인가. */
	public static boolean hits(double x, double z, double reach, double time) {
		for (int i = 0; i < BOATS; i++) {
			Boat b = boat(i, time);
			double dx = x - b.at.x, dz = z - b.at.z;
			if (dx * dx + dz * dz > 400) {
				continue;
			}
			double a = Math.toRadians(b.yaw), f = -Math.sin(a) * dx + Math.cos(a) * dz, r = Math.cos(a) * dx + Math.sin(a) * dz;
			if (Math.abs(f) < 11 + reach && Math.abs(r) < 3.5 + reach) {
				return true;
			}
		}
		return false;
	}

	/** 가까운 선착장 번호. 둔치와 부두 위가 아니면 -1. */
	public static int near(double x, double y, double z) {
		for (int k = 0; k < PIERS.size(); k++) {
			Pier p = PIERS.get(k);
			if (Math.abs(x - p.x) < 27 && z > p.edge - 20 && z < p.edge + 3 && y > 59 && y < 68) {
				return k;
			}
		}
		return -1;
	}

	static Pier at(int cell, boolean north) {
		return north ? PIERS.stream().filter(p -> p.cell == cell).findFirst().orElse(null) : null;
	}
}
