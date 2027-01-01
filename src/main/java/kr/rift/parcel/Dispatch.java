package kr.rift.parcel;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import kr.rift.world.CityPlan;
import kr.rift.world.Places;

/** 서 있는 곳 둘레에서 주문을 만든다. */
final class Dispatch {
	static final int ORDERS = 4;

	/** 짧은 것부터 먼 것까지 하나씩. */
	static List<Order> orders(double x, double z, java.util.function.IntUnaryOperator pick) {
		int[][] far = {{350, 800}, {600, 1200}, {900, 1700}, {1300, 2300}};
		List<Order> out = new ArrayList<>();
		RandomGenerator r = new RandomGenerator() {
			@Override
			public long nextLong() {
				return (long) pick.applyAsInt(Integer.MAX_VALUE) << 32 ^ pick.applyAsInt(Integer.MAX_VALUE);
			}
		};
		for (int tries = 0; out.size() < ORDERS && tries < 60; tries++) {
			int[] f = far[out.size()];
			Places.Place a = Places.between(x, z, 110, 420, r), b = a == null ? null : Places.between(a.x(), a.z(), f[0], f[1], r);
			Cargo c = Cargo.values()[pick.applyAsInt(Cargo.values().length)];
			if (b == null || a.name().equals(b.name()) || out.stream().anyMatch(o -> o.cargo() == c || o.to().name().equals(b.name()))) {
				continue;
			}
			out.add(new Order(c, stop(a), stop(b)));
		}
		return out;
	}

	private static Order.Stop stop(Places.Place a) {
		double[] at = Places.along(a.x(), a.z(), 1).getFirst();
		// 한 동네에 네거리가 여럿이라 주소처럼 번길로 부른다
		int i = Math.floorDiv(a.x(), CityPlan.PX), j = Math.floorDiv(a.z(), CityPlan.PZ);
		String street = a.name().substring(0, a.name().indexOf(' ')) + " " + (Math.floorMod(i, 11) * 12 + Math.floorMod(j, 12) + 1) + "번길";
		return new Order.Stop(street, at[0], a.y(), at[1]);
	}

	private Dispatch() {
	}
}
