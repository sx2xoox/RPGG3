package kr.rift.world;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AlarmTest {
	@AfterEach
	void reopen() {
		Roads.shut = null;
	}

	@Test
	void downtownHasManyCrossings() {
		int n = 0;
		for (int i = -8; i <= 8; i++) {
			for (int j = -7; j <= 7; j++) {
				n += Alarm.fits(i, j) ? 1 : 0;
			}
		}
		assertTrue(n >= 12, "사거리 " + n + "곳");
		assertArrayEquals(new int[] {0, 0}, Alarm.near(10, -5));
	}

	@Test
	void shutClosesEveryRoadIntoTheCrossing() {
		assertFalse(Roads.blocked(0, 0, 0));
		Roads.shut = new int[] {0, 0};
		for (int d = 0; d < 4; d++) {
			assertTrue(Roads.blocked(0, 0, d));
			assertTrue(Roads.blocked(Roads.DX[d], Roads.DZ[d], (d + 2) % 4));
			assertFalse(Roads.open(0, 0, d));
		}
		assertFalse(Roads.blocked(2, 2, 0));
	}

	/** 보도가 남아 걸어서 지나갈 수 있어야 한다. */
	@Test
	void fissureLeavesAWayAround() {
		int deep = 0;
		for (int u = -19; u <= 19; u++) {
			for (int v = -19; v <= 19; v++) {
				int dug = RiftShape.scar(u, v).dug();
				deep = Math.max(deep, dug);
				if (Math.abs(u) > 6 && Math.abs(v) > 6) {
					assertEquals(0, dug, "보도 모퉁이가 파였다 " + u + "," + v);
				}
			}
		}
		assertTrue(deep >= 4 && deep <= 7, "깊이 " + deep);
	}
}
