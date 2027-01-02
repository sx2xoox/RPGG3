package kr.rift.ride;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RideTest {
	private static float run(Ride r, float v, float gas, boolean brake, boolean boost, int ticks) {
		for (int i = 0; i < ticks; i++) v = r.push(v, gas, brake, boost);
		return v;
	}

	@Test
	void reachesTopSpeedAndNeverPassesIt() {
		for (Ride r : Ride.values()) {
			float v = run(r, 0, 1, false, false, 600), b = run(r, 0, 1, false, true, 600);
			assertTrue(v > r.top * 0.97F && v < r.top * 1.05F, r + " " + v);
			assertTrue(b > r.top * 1.3F && b < r.top * 1.42F, r + " " + b);
			// 서버는 한 틱에 10블록 넘게 움직이면 되돌린다
			assertTrue(b < 5);
		}
	}

	@Test
	void brakesToAFullStopWithinFourSeconds() {
		for (Ride r : Ride.values()) assertEquals(0, run(r, r.top, 0, true, false, 100), r.toString());
	}

	@Test
	void coastsToAStopAndReversesSlowly() {
		for (Ride r : Ride.values()) {
			assertEquals(0, run(r, r.top, 0, false, false, 600), r.toString());
			assertEquals(-r.top * 0.22F, run(r, 0, -1, false, false, 200), 0.03F);
		}
	}

	@Test
	void cannotTurnOnTheSpotAndSteersMirroredInReverse() {
		for (Ride r : Ride.values()) {
			assertEquals(0, r.turn(0, false));
			assertTrue(r.turn(0.4F, false) > r.turn(r.top, false));
			assertTrue(r.turn(-0.2F, false) < 0);
		}
	}
}
