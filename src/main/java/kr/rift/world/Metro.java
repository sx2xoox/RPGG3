package kr.rift.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 지하철 노선과 시간표. 열차의 위치는 게임 시각만으로 정해지므로 서버와 모든 화면이 따로 맞추지 않아도 같다.
 * 노선 좌표: a 는 노선을 따라가는 방향(동 또는 남), s 는 노선 가운데에서 옆으로 벗어난 거리(남 또는 동).
 */
public final class Metro {
	/** 선로 중심까지의 거리, 승강장 끝, 칸 길이, 칸 수, 승강장 반길이. */
	public static final double TRACK = 7, EDGE = 5;
	public static final int CAR = 15, CARS = 3, HALF = 24;
	/** 문이 있는 자리(열차 가운데 기준). */
	public static final int[] DOORS = {-20, -15, -10, -5, 0, 5, 10, 15, 20};
	/** 천장에 매단 안내 화면 자리(역 가운데 기준). 뒤의 것은 얕은 역에만 있다. */
	public static final int[] SCREENS = {-12, 11};
	/** 틱: 정차, 배차 간격. 블록/틱: 최고 속도, 가속. */
	public static final int DWELL = 180, HEADWAY = 900;
	static final double TOP = 1.3, ACCEL = 0.02;
	/** 종점 밖으로 더 뻗은 터널. */
	public static final int LEAD = 80;

	public record Stop(String name, int cell, double at) {
	}

	/** 한 방향의 시간표. at: 달리는 순서대로 멈추는 곳(양 끝 터널 포함), come: 도착 시각, go: 출발 시각. */
	private record Run(double[] at, double[] come, double[] go, int offset) {
		double length() {
			return come[come.length - 1];
		}
	}

	public static final class Line {
		public final int index, floor, color;
		public final String name;
		public final boolean ew;
		public final List<Stop> stops = new ArrayList<>();
		private final Run[] runs = new Run[2];

		private Line(int index, JsonObject o) {
			this.index = index;
			name = o.get("name").getAsString();
			color = Integer.parseInt(o.get("color").getAsString().substring(1), 16);
			ew = o.get("ew").getAsBoolean();
			floor = o.get("floor").getAsInt();
			int step = ew ? CityPlan.PX : CityPlan.PZ;
			for (JsonElement e : o.getAsJsonArray("stops")) {
				JsonArray s = e.getAsJsonArray();
				int cell = s.get(1).getAsInt();
				stops.add(new Stop(s.get(0).getAsString(), cell, cell * step + step / 2));
			}
			runs[0] = run(-1);
			runs[1] = run(1);
		}

		private Run run(int dir) {
			int n = stops.size();
			double[] at = new double[n + 2], come = new double[n + 2], go = new double[n + 2];
			for (int k = 0; k < n; k++) {
				at[k + 1] = stops.get(dir > 0 ? k : n - 1 - k).at;
			}
			at[0] = at[1] - dir * LEAD;
			at[n + 1] = at[n] + dir * LEAD;
			for (int k = 1; k < n + 2; k++) {
				come[k] = go[k - 1] + Math.ceil(time(Math.abs(at[k] - at[k - 1])));
				go[k] = come[k] + DWELL;
			}
			// 두 방향과 두 노선이 한꺼번에 들어오지 않게 엇갈린다
			return new Run(at, come, go, (dir > 0 ? 0 : HEADWAY / 2) + index * 220);
		}

		private Run run0(int dir) {
			return runs[dir > 0 ? 1 : 0];
		}

		public double along(double x, double z) {
			return ew ? x : z;
		}

		public double across(double x, double z) {
			return ew ? z : x;
		}

		public double x(double a, double s) {
			return ew ? a : s;
		}

		public double z(double a, double s) {
			return ew ? s : a;
		}

		/** 우측통행: dir 방향 열차가 다니는 쪽. */
		public int side(int dir) {
			return ew ? dir : -dir;
		}

		public int dir(int side) {
			return ew ? side : -side;
		}

		public String end(int dir) {
			return stops.get(dir > 0 ? stops.size() - 1 : 0).name;
		}

		public double from() {
			return stops.getFirst().at - LEAD;
		}

		public double to() {
			return stops.getLast().at + LEAD;
		}

		/** 승강장 안이면 그 역 번호, 아니면 -1. */
		public int station(double a) {
			for (int k = 0; k < stops.size(); k++) {
				if (Math.abs(a - stops.get(k).at) <= HALF) {
					return k;
				}
			}
			return -1;
		}

		public int nearest(double a) {
			int best = 0;
			for (int k = 1; k < stops.size(); k++) {
				if (Math.abs(a - stops.get(k).at) < Math.abs(a - stops.get(best).at)) {
					best = k;
				}
			}
			return best;
		}
	}

	/** 한 열차의 지금. stop: 서 있는(또는 다음에 설) 역, left: 도착까지 남은 틱(서 있으면 0), since: 도착하고 지난 틱(달리면 -1). */
	public record Train(double at, double speed, int stop, double left, double since) {
		public boolean open() {
			return since >= 0 && doors(since) > 0.6;
		}
	}

	public static final List<Line> LINES = new ArrayList<>();

	static {
		try (var in = new InputStreamReader(Metro.class.getResourceAsStream("/rift_metro.json"), StandardCharsets.UTF_8)) {
			for (JsonElement e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("lines")) {
				LINES.add(new Line(LINES.size(), e.getAsJsonObject()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** 거리 d 를 서서 출발해 다시 설 때까지 걸리는 틱. */
	static double time(double d) {
		double ramp = TOP * TOP / ACCEL;
		return d >= ramp ? d / TOP + TOP / ACCEL : 2 * Math.sqrt(d / ACCEL);
	}

	/** 거리 d 구간을 출발하고 t 틱 뒤에 간 거리와 속도. */
	static double[] ride(double d, double t) {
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

	/** 도착하고 u 틱 뒤에 문이 열린 정도 0..1. */
	public static double doors(double u) {
		return u < 0 || u > DWELL ? 0 : Math.clamp(Math.min((u - 14) / 14, (DWELL - 16 - u) / 14), 0, 1);
	}

	/** n 번째 열차의 상태. 아직 없거나 이미 떠났으면 null. */
	public static Train train(Line l, int dir, long n, double time) {
		Run r = l.run0(dir);
		double t = time - n * HEADWAY - r.offset;
		if (t < 0 || t >= r.length()) {
			return null;
		}
		int last = l.stops.size();
		for (int k = 1; k < r.at.length; k++) {
			if (t < r.come[k]) {
				double[] m = ride(Math.abs(r.at[k] - r.at[k - 1]), t - r.go[k - 1]);
				return new Train(r.at[k - 1] + dir * m[0], m[1], k > last ? -1 : dir > 0 ? k - 1 : last - k, r.come[k] - t, -1);
			}
			if (t < r.go[k]) {
				return new Train(r.at[k], 0, dir > 0 ? k - 1 : last - k, 0, t - r.come[k]);
			}
		}
		return null;
	}

	/** 지금 다니고 있을 수 있는 열차 번호의 처음과 끝. */
	public static long[] range(Line l, int dir, double time) {
		Run r = l.run0(dir);
		double t = time - r.offset;
		return new long[] {(long) Math.floor((t - r.length()) / HEADWAY) + 1, (long) Math.floor(t / HEADWAY)};
	}

	/** 역 k 에 마지막 열차가 들어온 뒤 지난 틱. */
	public static double since(Line l, int dir, int k, double time) {
		Run r = l.run0(dir);
		double t = time - r.offset - r.come[dir > 0 ? k + 1 : l.stops.size() - k];
		return t - Math.floor(t / HEADWAY) * HEADWAY;
	}

	/** 다음 열차가 들어올 때까지 남은 틱. 타는 중이면 0. */
	public static double wait(Line l, int dir, int k, double time) {
		double u = since(l, dir, k, time);
		return u < DWELL - 30 ? 0 : HEADWAY - u;
	}

	/** 역 k 에 서 있는 열차 번호. */
	public static long standing(Line l, int dir, int k, double time) {
		Run r = l.run0(dir);
		return (long) Math.floor((time - r.offset - r.come[dir > 0 ? k + 1 : l.stops.size() - k]) / HEADWAY);
	}

	/** 높이가 맞고 선로에서 가까운 노선. */
	public static Line line(double x, double y, double z) {
		for (Line l : LINES) {
			double a = l.along(x, z);
			if (y > l.floor - 1.5 && y < l.floor + 6 && Math.abs(l.across(x, z)) < 9 && a > l.from() && a < l.to()) {
				return l;
			}
		}
		return null;
	}

	/** 이 자리의 스크린도어가 열린 정도. */
	public static double open(double x, double z, double y, double time) {
		Line l = line(x, y, z);
		int k = l == null ? -1 : l.station(l.along(x, z));
		return k < 0 ? 0 : doors(since(l, l.dir(l.across(x, z) > 0 ? 1 : -1), k, time));
	}

	private Metro() {
	}
}
