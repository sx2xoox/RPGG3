package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import kr.rift.world.Canvas.Frame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 사람이 들어가 사는 집. 도심에서 가장 가까운 아파트 단지의 동마다 두 층에 한 집씩, 실제 거실 창 안쪽에 방을 꾸민다. */
public final class Flats {
	private static final int Y = GROUND + 1, WIDE = 7, DEEP = 8, ENOUGH = 240;

	/**
	 * 한 집. (x0, z0) 는 창 쪽 벽과 진열대 쪽 벽이 만나는 안쪽 구석, y 는 바닥 위 첫 칸.
	 * 방 안의 자리는 진열대 벽에서 침대 쪽으로 a(0~6), 창에서 안쪽으로 d(0~7), 높이 h(0~2) 로 적는다.
	 */
	public record Flat(int number, int floor, int ho, int x0, int y, int z0, Direction a, double doorX, double doorZ) {
		public String name() {
			return number + "동 " + floor + String.format("%02d", ho) + "호";
		}

		public BlockPos at(int a, int d, int h) {
			return new BlockPos(x0 + this.a.getStepX() * a, y + h, z0 - d);
		}

		public AABB room() {
			BlockPos p = at(0, 0, 0), q = at(WIDE - 1, DEEP - 1, 2);
			return new AABB(Math.min(p.getX(), q.getX()), y, q.getZ(), Math.max(p.getX(), q.getX()) + 1, y + 3, p.getZ() + 1);
		}

		/** 현관 안쪽에 섰을 때의 자리와, 방을 비껴 보는 방향. */
		public Vec3 entry() {
			return Vec3.atBottomCenterOf(at(5, 6, 0));
		}

		public float look() {
			return a == Direction.EAST ? 32 : -32;
		}

		/** 공동 현관 앞 길. */
		public Vec3 street() {
			return new Vec3(doorX, GROUND + 1, doorZ);
		}
	}

	private static List<Flat> all;
	private static List<Zones.Lot> lots;

	/** 사람이 사는 단지들. 도심에서 가까운 차례로, 집이 넉넉해질 때까지. */
	static synchronized List<Zones.Lot> lots() {
		if (lots == null) {
			List<Zones.Lot> near = new ArrayList<>();
			for (int i = Zones.I0; i <= Zones.I1; i++) {
				for (int j = Zones.J0; j <= Zones.J1; j++) {
					Zones.Lot l = Zones.lot(i, j);
					if (l.zone() == Zones.Zone.APT && !near.contains(l)) {
						near.add(l);
					}
				}
			}
			near.sort(Comparator.comparingDouble(l -> Math.hypot((l.x0() + l.x1()) / 2.0, (l.z0() + l.z1()) / 2.0)));
			List<Zones.Lot> out = new ArrayList<>();
			int homes = 0;
			for (Zones.Lot l : near) {
				if (homes < ENOUGH) {
					out.add(l);
					homes += Apartments.towers(l).stream().mapToInt(t -> t.units() * 2 * ((t.floors() - 2) / 2 - 1)).sum();
				}
			}
			lots = List.copyOf(out);
		}
		return lots;
	}

	/** 모든 집. 차례가 곧 집 번호라 저장에 쓰인다. 창밖에 다른 동이 보이는 집이 먼저 온다. */
	public static synchronized List<Flat> all() {
		if (all == null) {
			List<Flat> out = new ArrayList<>();
			for (Zones.Lot l : lots()) {
				List<Apartments.Tower> towers = new ArrayList<>(Apartments.towers(l));
				int last = towers.stream().mapToInt(Apartments.Tower::row).max().orElse(0);
				towers.sort(Comparator.comparing(t -> t.row() == last));
				for (Apartments.Tower t : towers) {
					// 위층부터 채운다
					for (int k = (t.floors() - 2) / 2 * 2; k >= 4; k -= 2) {
						for (int q = 0; q < t.units(); q++) {
							for (int side = 1; side >= 0; side--) {
								out.add(flat(t, q, side, k));
							}
						}
					}
				}
			}
			all = List.copyOf(out);
		}
		return all;
	}

	private static Flat flat(Apartments.Tower t, int q, int side, int k) {
		int o = q * Apartments.UNIT;
		return new Flat(t.number(), k + 1, q * 2 + side + 1, t.x() + o + (side == 0 ? 2 : 19), Y + k * 3 - 1, t.z() - 2, side == 0 ? Direction.EAST : Direction.WEST, t.x() + o + 11, t.z() - 14.5);
	}

	/** 이 자리가 들어 있는 집 번호. 없으면 -1. */
	public static int at(Vec3 p) {
		if (p.y < Y + 10 || lots().stream().noneMatch(l -> p.x > l.x0() && p.x < l.x1() + 1 && p.z > l.z0() && p.z < l.z1() + 1)) {
			return -1;
		}
		for (int i = 0; i < all().size(); i++) {
			if (all().get(i).room().contains(p)) {
				return i;
			}
		}
		return -1;
	}

	// ---------------------------------------------------------------- 짓기

	static void build(Canvas c, Frame f, Apartments.Tower t) {
		for (int q = 0; q < t.units(); q++) {
			// 공동 현관의 인터폰
			f.prop(q * Apartments.UNIT + 9, Y + 1, 12, "home_phone", Direction.NORTH);
			for (int side = 0; side < 2; side++) {
				for (int k = (t.floors() - 2) / 2 * 2; k >= 4; k -= 2) {
					room(c, flat(t, q, side, k));
				}
			}
		}
	}

	private static void set(Canvas c, Flat f, int a, int d, int h, String name) {
		BlockPos p = f.at(a, d, h);
		if (name == null) {
			c.set(p.getX(), p.getY(), p.getZ(), Blocks.AIR.defaultBlockState());
		} else {
			c.set(p.getX(), p.getY(), p.getZ(), name);
		}
	}

	private static void prop(Canvas c, Flat f, int a, int d, int h, String name, Direction facing) {
		BlockPos p = f.at(a, d, h);
		c.prop(p.getX(), p.getY(), p.getZ(), name, facing);
	}

	private static void room(Canvas c, Flat f) {
		BlockPos lo = f.at(-1, 9, 0), hi = f.at(WIDE, -2, 0);
		if (!c.touches(Math.min(lo.getX(), hi.getX()) - 1, lo.getZ() - 1, Math.max(lo.getX(), hi.getX()) + 1, hi.getZ() + 1)) {
			return;
		}
		Direction in = f.a, out = in.getOpposite(), n = Direction.NORTH, s = Direction.SOUTH;
		for (int a = 0; a < WIDE; a++) {
			for (int d = 0; d < DEEP; d++) {
				set(c, f, a, d, -1, a >= 5 && d >= 6 ? "home_tile" : "home_floor");
				for (int h = 0; h < 3; h++) {
					set(c, f, a, d, h, null);
				}
				set(c, f, a, d, 3, "home_ceil");
			}
		}
		String[] wall = {"home_wall_low", "home_wall", "home_wall_top"};
		for (int h = 0; h < 3; h++) {
			for (int d = 0; d <= DEEP; d++) {
				set(c, f, -1, d, h, wall[h]);
				if (d > 0) {
					set(c, f, WIDE, d, h, wall[h]);
				}
			}
			for (int a = 0; a < WIDE; a++) {
				set(c, f, a, DEEP, h, wall[h]);
				if (h == 0 || a < 2 || a == WIDE - 1) {
					set(c, f, a, -1, h, wall[h]);
				}
			}
			// 침대 쪽 구석은 밖에서도 보이는 벽이라 안쪽에만 벽지를 댄다
			if (h > 0) {
				prop(c, f, WIDE - 1, 0, h, h == 1 ? "home_panel" : "home_panel_top", out);
			}
		}
		// 밖이 내다보이는 큰 창
		for (int a = 2; a < WIDE - 1; a++) {
			for (int h = 1; h < 3; h++) {
				set(c, f, a, -1, h, null);
				BlockPos p = f.at(a, -2, h);
				boolean west = in == Direction.EAST ? a == 2 : a == WIDE - 2, east = in == Direction.EAST ? a == WIDE - 2 : a == 2, bar = in == Direction.EAST ? a == 3 : a == 4;
				c.set(p.getX(), p.getY(), p.getZ(), Canvas.pane("home_glass", s, true, west, east || bar, h == 2, h == 1));
				p = f.at(a, -3, h);
				c.set(p.getX(), p.getY(), p.getZ(), Blocks.AIR.defaultBlockState());
			}
		}
		// 진열대 벽: 냉장고, 부엌, 화분, 진열대
		prop(c, f, 0, 0, 0, "home_fridge", in);
		prop(c, f, 0, 0, 2, "home_micro", in);
		prop(c, f, 0, 1, 0, "home_counter", in);
		prop(c, f, 0, 2, 0, "home_sink", in);
		prop(c, f, 0, 1, 2, "home_spice", in);
		prop(c, f, 0, 2, 2, "home_cupboard", in);
		prop(c, f, 1, 2, 0, "home_rug", in);
		prop(c, f, 0, 3, 0, "home_snake", in);
		prop(c, f, 0, 5, 1, "home_rack", in);
		for (int d = 4; d <= 6; d++) {
			prop(c, f, 0, d, 0, "home_rack_side", in);
			if (d != 5) {
				prop(c, f, 0, d, 1, "home_rack_side", in);
			}
		}
		// 창가
		prop(c, f, 1, 0, 0, "home_plant", n);
		prop(c, f, 1, 0, 2, "home_vent", n);
		prop(c, f, 2, 0, 0, "home_radiator", n);
		prop(c, f, in == Direction.EAST ? 3 : 4, 0, 0, "home_desk", n);
		prop(c, f, in == Direction.EAST ? 4 : 3, 0, 0, "home_desk_side", n);
		prop(c, f, 3, 1, 0, "home_chair", in == Direction.EAST ? Direction.EAST : Direction.WEST);
		// 침대는 머리맡이 창 쪽이다
		for (int a = 5; a < 7; a++) {
			for (int d = 0; d < 3; d++) {
				prop(c, f, a, d, 0, "home_bed_side", n);
			}
		}
		prop(c, f, in == Direction.EAST ? 6 : 5, 1, 0, "home_bed", n);
		prop(c, f, 6, 1, 1, "home_shelf", out);
		prop(c, f, 6, 3, 2, "home_aircon", out);
		prop(c, f, 6, 4, 1, "home_poster", out);
		prop(c, f, 3, 4, 0, "home_table", in);
		// 현관
		prop(c, f, 6, 6, 0, "home_door", out);
		prop(c, f, 6, 6, 1, "home_door_top", out);
		prop(c, f, 6, 7, 0, "home_shoes", s);
		prop(c, f, 2, 7, 0, "home_drawer", s);
		prop(c, f, 3, 4, 2, "home_light", n);
		prop(c, f, 1, 2, 2, "home_light_s", n);
	}

	private Flats() {
	}
}
