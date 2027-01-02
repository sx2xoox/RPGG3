package kr.rift.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FerryTest {
	/** 한 바퀴 내내 배끼리 부딪히지 않고, 갑자기 튀거나 꺾이지 않는다. */
	@Test
	void boatsNeverMeetAndMoveSmoothly() {
		double near = 1e9, when = 0;
		for (double t = 0; t < Ferry.LAP / Ferry.BOATS + 4; t += 2) {
			Ferry.Boat[] b = new Ferry.Boat[Ferry.BOATS];
			for (int i = 0; i < b.length; i++) {
				b[i] = Ferry.boat(i, t);
				Ferry.Boat next = Ferry.boat(i, t + 1);
				assertTrue(b[i].at().distanceTo(next.at()) < 0.95, "한 틱에 너무 멀리 " + b[i] + next);
				assertTrue(Math.abs(Math.IEEEremainder(next.yaw() - b[i].yaw(), 360)) < 2.4, "한 틱에 너무 꺾임 " + b[i] + next);
			}
			for (int i = 0; i < b.length; i++) {
				for (int k = 0; k < i; k++) {
					double d = b[i].at().distanceTo(b[k].at());
					if (d < near) {
						near = d;
						when = t;
					}
				}
			}
		}
		System.out.println("유람선 한 바퀴 " + Ferry.LAP + "틱, 가장 가까이 " + near + " (" + when + ")");
		assertTrue(near > 24, "가장 가까이 " + near);
	}

	/** 다리 기둥과 둔치에 닿지 않는다. */
	@Test
	void waterwayIsClear() {
		for (double t = 0; t < Ferry.LAP; t += 3) {
			Ferry.Boat b = Ferry.boat(0, t);
			double off = b.at().z - Ferry.middle((int) b.at().x);
			assertTrue(Math.abs(off) < 76, b + " " + off);
			for (int i : Zones.BRIDGES) {
				if (Math.abs(b.at().x - i * CityPlan.PX) < 24) {
					double k = Math.abs(Math.IEEEremainder(off, 30));
					assertTrue(k > 9.5 && Math.abs(off) < 30, "기둥에 가깝다 " + b + " " + off);
				}
			}
		}
	}

	@Test
	void everyPierIsServedBothWays() {
		for (int k = 0; k < Ferry.PIERS.size(); k++) {
			assertEquals(k == 0 || k == Ferry.PIERS.size() - 1 ? 1 : 2, java.util.Collections.frequency(Ferry.STOPS, k));
			assertTrue(!Zones.bridge(Ferry.PIERS.get(k).cell()) && !Zones.bridge(Ferry.PIERS.get(k).cell() + 1), "다리 옆 " + k);
		}
	}
}
