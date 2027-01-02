package kr.rift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import kr.rift.world.Roads;
import org.junit.jupiter.api.Test;

class RoadsTest {
	@Test
	void everyTurnStaysOnAPavementThatExists() {
		int seen = 0;
		for (int i = -20; i <= 20; i++) {
			for (int j = -20; j <= 9; j++) {
				for (int d = 0; d < 4; d++) {
					if (!Roads.arm(i, j, (d + 2) % 4)) {
						continue;
					}
					for (int side : new int[] {(d + 1) % 4, (d + 3) % 4}) {
						var can = Roads.turns(i, j, d, side);
						assertFalse(can.isEmpty(), i + "," + j + " " + d + " " + side);
						for (Roads.Turn t : can) {
							assertTrue(Roads.arm(i, j, t.d()));
							assertEquals(1, Math.floorMod(t.d() - t.side(), 2));
							// 마지막 점은 다음에 걸을 보도의 모퉁이다
							Roads.Step end = t.path().getLast();
							assertEquals(Roads.x(i) + (Roads.DX[t.d()] + Roads.DX[t.side()]) * Roads.WALK, end.x(), 1e-9);
							assertEquals(Roads.z(j) + (Roads.DZ[t.d()] + Roads.DZ[t.side()]) * Roads.WALK, end.z(), 1e-9);
							seen++;
						}
					}
				}
			}
		}
		assertTrue(seen > 1000);
	}

	@Test
	void crossingStreetsAreNeverGreenTogether() {
		for (long t = 0; t < 1200; t++) {
			for (int i = -3; i <= 3; i++) {
				int ns = Roads.light(i, 0, 0, t), ew = Roads.light(i, 0, 1, t);
				if (Roads.junction(i, 0)) {
					assertTrue(ns == 0 || ew == 0);
					// 건너기 시작한 사람이 다 건널 때까지 옆 차로는 멈춰 있다
					if (Roads.walk(i, 0, 1, t)) {
						for (int k = 0; k < 120; k++) {
							assertEquals(0, Roads.light(i, 0, 0, t + k));
						}
					}
				}
			}
		}
	}
}
