package kr.rift.world;

import static kr.rift.world.CityPlan.*;

import net.minecraft.core.Direction;

/** 차선, 횡단보도, 전봇대, 가로등, 가로수, 주차 차량 등 가로 시설물. */
final class Streets {
	private static final int Y = GROUND + 1;

	private Streets() {
	}

	static void marking(Canvas c, int x, int z, int ox, int oz, int ni, int nj, boolean roadX, boolean roadZ) {
		int dx = dist(ox), dz = dist(oz);
		if (dx < HALF && dz < HALF && roadX && roadZ) {
			if (ox == 1 && oz == 2) {
				c.prop(x, Y, z, "manhole", Direction.NORTH);
			}
			int arms = Zones.arms(ni, nj);
			if (arms != 3 && arms != 12) {
				return;
			}
			roadX = arms == 12;      // 곧게 지나는 길에서는 차선이 끊기지 않는다
		}
		boolean ns = !roadX;                    // 남북 도로
		int along = ns ? dz : dx, across = ns ? ox : oz;
		if (!Zones.junction(ni, nj)) {
			along = along < 30 ? 29 : along;
		}
		Direction d = ns ? Direction.NORTH : Direction.EAST;
		if (along >= 10 && along <= 12) {
			c.prop(x, Y, z, "mark_cross", d);
			return;
		}
		if (along < 13) {
			return;
		}
		boolean positive = (ns ? oz : ox) >= 0; // 교차로의 남쪽/동쪽 팔
		// 우측통행: 교차로로 들어오는 차로에만 정지선과 화살표
		boolean inbound = ns ? positive == across >= 0 : positive != across >= 0;
		if (along == 14) {
			if (inbound) {
				c.prop(x, Y, z, "mark_stop", d);
			}
			return;
		}
		if (along == 13) {
			return;
		}
		if (across == 0 || across == -1) {
			boolean near = across == 0;
			c.prop(x, Y, z, "mark_center", ns ? near ? Direction.NORTH : Direction.SOUTH : near ? Direction.EAST : Direction.WEST);
		} else if (across == 4 || across == -5) {
			boolean far = across == 4;
			c.prop(x, Y, z, "mark_noparking", ns ? far ? Direction.SOUTH : Direction.NORTH : far ? Direction.WEST : Direction.EAST);
		} else if (along == 18 && inbound && (across == 2 || across == -3)) {
			Direction toward = ns ? positive ? Direction.NORTH : Direction.SOUTH : positive ? Direction.WEST : Direction.EAST;
			c.prop(x, Y, z, hash(x, z, 1) % 3 == 0 ? "mark_left" : "mark_arrow", toward);
		} else if (along == 30 && across == (ns ? 1 : -3)) {
			c.prop(x, Y, z, "manhole", Direction.NORTH);
		}
	}

	/** (i,j) 교차로와 그 동쪽·남쪽으로 이어지는 두 구간의 시설물. */
	static void crossing(Canvas c, int i, int j) {
		int cx = i * PX, cz = j * PZ;
		signals(c, cx, cz, Zones.arms(i, j));
		boolean here = Zones.junction(i, j);
		for (int side = 0; side < 2; side++) {
			if (Zones.ew(i, j)) {
				segment(c, cx, cz, true, side, PX, hash(i, j, 40 + side), here, Zones.junction(i + 1, j), i, j);
			}
			if (Zones.ns(i, j) && Zones.cell(i, j) != Zones.Zone.RIVER) {
				segment(c, cx, cz, false, side, PZ, hash(i, j, 60 + side), here, Zones.junction(i, j + 1), i, j);
			}
		}
	}

	/** 도로 한쪽 보도를 따라가는 좌표. a: 교차로에서의 거리, r: 연석에서 안쪽으로 들어간 거리. */
	private record Walk(Canvas c, int cx, int cz, boolean ew, int side) {
		int x(int a, int r) {
			return ew ? cx + a : cx + (side == 0 ? -HALF - 1 - r : HALF + r);
		}

		int z(int a, int r) {
			return ew ? cz + (side == 0 ? -HALF - 1 - r : HALF + r) : cz + a;
		}

		/** 도로 쪽 방향. */
		Direction road() {
			return ew ? side == 0 ? Direction.SOUTH : Direction.NORTH : side == 0 ? Direction.EAST : Direction.WEST;
		}

		Direction along() {
			return ew ? Direction.EAST : Direction.SOUTH;
		}

		void prop(int a, int y, int r, String n, Direction d) {
			c.prop(x(a, r), y, z(a, r), n, d);
		}
	}

	private static void segment(Canvas c, int cx, int cz, boolean ew, int side, int len, int h, boolean from, boolean to, int i, int j) {
		Walk w = new Walk(c, cx, cz, ew, side);
		if (!c.touches(w.x(0, -6), w.z(0, -6), w.x(len, 6), w.z(len, 6))) {
			return;
		}
		Direction road = w.road(), along = w.along();
		boolean poles = side == 0;
		// 횡단보도 옆 난간
		for (int a : new int[] {14, 15, 16, 17, len - 18, len - 17, len - 16, len - 15}) {
			if (!blocked(w, ew, a, i, j) && (a < len / 2 ? from : to)) {
				w.prop(a, Y, 0, "guard_fence", road);
			}
		}
		if (poles) {
			for (int a : new int[] {13, len / 2, len - 13}) {
				if (blocked(w, ew, a, i, j)) {
					continue;
				}
				pole(w, a, along, a == len / 2);
			}
		}
		for (int a = from ? 20 : 4; a <= len - (to ? 20 : 4); a += 16) {
			if (blocked(w, ew, a, i, j) || poles && Math.abs(a - len / 2) < 2) {
				continue;
			}
			lamp(w, a, road);
		}
		int stop = ew && side == 1 && Math.floorMod(h, 2) == 0 && !blocked(w, ew, 26, i, j) ? 26 : -100;
		for (int a = from ? 24 : 8; a <= len - (to ? 22 : 4); a += 8) {
			if (blocked(w, ew, a, i, j) || Math.abs(a - len / 2) < 2 && poles || Math.abs(a - stop) < 4) {
				continue;
			}
			tree(w, a, hash(h, a, 0));
		}
		if (stop > 0) {
			w.prop(stop, Y, 1, "bus_stop", road);
			w.prop(stop, Y + 2, 1, "bus_stop_roof", road);
			w.prop(stop + (road == Direction.NORTH ? 3 : -3), Y, 1, "bus_ad", road);
		}
		// 주차 차량: 한 구간에 한두 대만, 정류장과 겹치지 않게
		int a = 28 + h % 9;
		if (Math.abs(a - stop) > 9 && !blocked(w, ew, a, i, j)) {
			car(w, a, h);
		}
		if (h % 3 == 0 && !blocked(w, ew, len - 27, i, j)) {
			car(w, len - 25 - h % 5, h / 7);
		}
		if (h % 4 == 1) {
			w.prop(len - 21, Y, 1, "trash_bin", road);
		}
	}

	/** 단지 진입로와 지하철 출입구 자리에는 아무것도 세우지 않는다. */
	private static boolean blocked(Walk w, boolean ew, int a, int i, int j) {
		if (Subway.entrance(w.x(a, 0), w.z(a, 0)) || Ruin.entrance(w.x(a, 0), w.z(a, 0))) {
			return true;
		}
		return ew ? Apartments.gateNear(w.x(a, 0), i, j) : a >= 20 && a <= 43 && (Oldtown.isMarket(i - 1, j) && w.side == 0 || Oldtown.isMarket(i, j) && w.side == 1);
	}

	private static void pole(Walk w, int a, Direction along, boolean trans) {
		w.prop(a, Y, 0, "pole_base", along);
		for (int y = 1; y <= 9; y++) {
			w.prop(a, Y + y, 0, "pole", along);
		}
		if (trans) {
			w.prop(a, Y + 7, 0, "pole_trans", along.getClockWise());
		}
		w.prop(a, Y + 9, 0, "pole_cross", along);
	}

	private static void lamp(Walk w, int a, Direction road) {
		w.prop(a, Y, 0, "lamp_base", road);
		for (int y = 1; y <= 5; y++) {
			w.prop(a, Y + y, 0, "lamp_pole", road);
		}
		w.prop(a, Y + 6, 0, "lamp_head", road);
	}

	private static void tree(Walk w, int a, int h) {
		int x = w.x(a, 0), z = w.z(a, 0);
		// 한 거리는 한 수종으로
		if (hash(w.ew ? w.cz : w.cx, w.ew ? 1 : 2, 95) % 3 == 0 && Zones.at(x, z) != Zones.Zone.DOWNTOWN) {
			Trees.ginkgo(w.c, x, Y, z, h);
		} else {
			Trees.round(w.c, x, Y, z, h);
		}
	}

	static void car(Canvas c, int x, int z, Direction d, String color) {
		c.prop(x, Y, z, "car_" + color + "_front", d);
		c.prop(x - d.getStepX() * 2, Y, z - d.getStepZ() * 2, "car_" + color + "_rear", d);
	}

	private static void car(Walk w, int a, int h) {
		// 우측통행 방향으로 연석에 붙여 세운다
		Direction d = w.road().getCounterClockWise();
		int x = w.x(a, -2), z = w.z(a, -2);
		if (h % 5 == 0) {
			w.c.prop(x, Y, z, "truck_front", d);
			w.c.prop(x - d.getStepX() * 2, Y, z - d.getStepZ() * 2, "truck_rear", d);
		} else {
			car(w.c, x, z, d, new String[] {"white", "silver", "blue"}[h % 3]);
		}
	}

	private static void signals(Canvas c, int cx, int cz, int arms) {
		if (Integer.bitCount(arms) < 3 || !c.touches(cx - 12, cz - 12, cx + 12, cz + 12)) {
			return;
		}
		// 진입 차로마다 건너편 모서리 기둥에서 팔을 뻗는다. 건너편 길이 없으면 막힌 쪽 보도에 세운다
		int a = HALF + 1, b = -HALF - 2;
		boolean n = (arms & 1) != 0, s = (arms & 2) != 0, w = (arms & 4) != 0, e = (arms & 8) != 0;
		if (s) {
			arm(c, cx + a, n ? cz - 13 : cz + b, Direction.SOUTH, "red");
		}
		if (n) {
			arm(c, cx + b, s ? cz + 12 : cz + a, Direction.NORTH, "red");
		}
		if (w) {
			arm(c, e ? cx + 12 : cx + a, cz + a, Direction.WEST, "green");
		}
		if (e) {
			arm(c, w ? cx - 13 : cx + b, cz + b, Direction.EAST, "green");
		}
		if (arms == 15) {
			c.prop(cx + a, Y, cz + 9, "signal_pole", Direction.WEST);
			c.prop(cx + a, Y + 1, cz + 9, "signal_walk", Direction.WEST);
			c.prop(cx + b, Y, cz - 10, "signal_pole", Direction.EAST);
			c.prop(cx + b, Y + 1, cz - 10, "signal_walk", Direction.EAST);
		}
	}

	/** face: 신호등이 바라보는 방향. 팔은 보는 사람 기준 왼쪽(차로 위)으로 뻗는다. */
	private static void arm(Canvas c, int x, int z, Direction face, String color) {
		for (int y = 0; y < 5; y++) {
			c.prop(x, Y + y, z, "signal_pole", face);
		}
		Direction out = face.getClockWise();
		c.prop(x, Y + 5, z, "signal_top", face);
		c.prop(x + out.getStepX() * 3, Y + 5, z + out.getStepZ() * 3, "signal_arm_" + color, face);
	}

	static void alley(Canvas c, int x0, int x1, int z, int h) {
		if (!c.touches(x0, z, x1, z + 2)) {
			return;
		}
		for (int k = 0, x = x0 + 5; x < x1 - 3; x += 9, k++) {
			switch ((h >> k) % 4) {
				case 0 -> c.prop(x, Y, z, "dumpster", Direction.SOUTH);
				case 1 -> c.prop(x, Y, z + 2, "boxes_tall", Direction.NORTH);
				case 2 -> c.prop(x, Y, z, "trash_bin", Direction.SOUTH);
				default -> {
					c.prop(x, Y, z + 2, "boxes", Direction.NORTH);
					c.prop(x + 3, Y, z + 2, "scooter", Direction.EAST);
				}
			}
		}
	}
}
