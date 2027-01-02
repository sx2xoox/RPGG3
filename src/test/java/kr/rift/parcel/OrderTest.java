package kr.rift.parcel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import kr.rift.ride.Ride;
import org.junit.jupiter.api.Test;

class OrderTest {
	/** 길을 따라 이만큼 갈 때 드는 시간(초). 네거리마다 속도를 줄였다가 다시 붙이는 사람을 흉내 낸다. */
	private static double drive(int meters, boolean heavy) {
		float v = 0;
		double gone = 0;
		int ticks = 0, corner = 260;
		while (gone < meters) {
			double to = corner - gone % corner;
			boolean slow = v > 0.45 && to < v * v / 2 / 0.06;
			v = Ride.BIKE.push(v, slow ? -1 : 1, false, false);
			if (heavy) {
				v = Math.min(v, Ride.BIKE.top * 0.82F);
			}
			gone += v;
			ticks++;
		}
		return ticks / 20.0;
	}

	@Test
	void ordersAreVariedAndReachable() {
		Random r = new Random(3);
		Set<String> ends = new HashSet<>();
		for (int i = 0; i < 300; i++) {
			double x = (r.nextDouble() - 0.5) * 3600, z = (r.nextDouble() - 0.5) * 3000;
			List<Order> list = Dispatch.orders(x, z, r::nextInt);
			for (Order o : list) {
				ends.add(o.to().name());
				assertTrue(o.meters() > 250 && o.meters() < 2500, o.toString());
				assertTrue(drive(o.meters(), o.cargo().is(Cargo.Trait.HEAVY)) * 1.15 < o.seconds(), "시간이 모자란다 " + o);
			}
			assertEquals(list.size(), list.stream().map(Order::cargo).distinct().count());
			if (Math.abs(x) < 1000 && Math.abs(z) < 700) {
				assertEquals(Dispatch.ORDERS, list.size());
			}
		}
		assertTrue(ends.size() > 50, "도착지 " + ends.size());
	}

	/** 싸우지 않는 일이므로 거리 정리(1분에 약 4만 원)보다 덜 벌어야 한다. */
	@Test
	void payStaysBelowFighting() {
		Random r = new Random(5);
		double won = 0, sec = 0, top = 0;
		for (int i = 0; i < 2000; i++) {
			List<Order> list = Dispatch.orders((r.nextDouble() - 0.5) * 2000, (r.nextDouble() - 0.5) * 1200, r::nextInt);
			for (Order o : list) {
				// 고르기 8초, 받으러 가기 280m, 싣고 내리기 6초. 마력이 새는 짐은 싸우는 시간도 든다
				double t = 14 + drive(280, false) + drive(o.meters(), o.cargo().is(Cargo.Trait.HEAVY)) + (o.cargo().is(Cargo.Trait.MANA) ? 25 : 0);
				won += o.won();
				sec += t;
				top = Math.max(top, o.won() / t * 60);
			}
		}
		System.out.printf("배달 1분에 %.0f원, 가장 좋은 주문 %.0f원%n", won / sec * 60, top);
		assertTrue(won / sec * 60 < 36_000 && won / sec * 60 > 18_000);
		assertTrue(top < 60_000);
	}

	@Test
	void latenessAndDamageCostMoney() {
		Order o = new Order(Cargo.CAKE, new Order.Stop("가", 0, 65, 0), new Order.Stop("나", 800, 65, 200));
		assertEquals(1000, o.meters());
		assertTrue(o.paid(100, 0) == o.won());
		assertTrue(o.paid(50, 0) < o.won() * 0.75 && o.paid(50, 0) > o.won() * 0.65);
		assertTrue(o.paid(100, 1) < o.won() * 0.8 && o.paid(100, 59) >= o.won() * 0.39);
	}
}
