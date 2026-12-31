package kr.rift.combat;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class WireTest {
	/** 벽이 없는 곳에서 놓일 때까지 끌려간다. 걸린 틱 수, 끝내 못 가면 -1. */
	private static int fly(Vec3 at, Wire.Line l, double[] fastest) {
		Vec3 v = Vec3.ZERO;
		for (int i = 1; i <= Wire.TIME; i++) {
			v = Wire.pull(at, v, l, false);
			if (v == null) return i;
			fastest[0] = Math.max(fastest[0], v.length());
			at = at.add(v);
			v = new Vec3(v.x * 0.91, (v.y - 0.08) * 0.98, v.z * 0.91);
		}
		return -1;
	}

	@Test
	void arrivesFromAnywhereInRange() {
		double[] fast = {0};
		for (int d = 6; d <= Wire.RANGE; d += 2) {
			for (int up = -20; up <= 40; up += 5) {
				if (Math.hypot(d, up) > Wire.RANGE) continue;
				Vec3 to = new Vec3(d, up, 0);
				assertTrue(fly(Vec3.ZERO, new Wire.Line(to, to, true), fast) > 0, "옥상 " + d + " " + up);
				assertTrue(fly(Vec3.ZERO, new Wire.Line(to, to, false), fast) > 0, "벽 " + d + " " + up);
			}
		}
		// 내려갈 때는 중력이 조금 보탠다
		assertTrue(fast[0] <= Wire.PULL + 0.1, "빠르기 " + fast[0]);
	}

	@Test
	void climbsWhenPressedAgainstAWall() {
		Wire.Line l = new Wire.Line(new Vec3(5, 8, 0), new Vec3(5.5, 12, 0), true);
		Vec3 v = Wire.pull(new Vec3(4.7, 8, 0), Vec3.ZERO, l, true);
		assertTrue(v.y > 0.5);
		// 난간에 막히면 목표보다 조금 위까지도 오른다
		assertTrue(Wire.pull(new Vec3(4.7, 12.5, 0), Vec3.ZERO, l, true).y > 0.2);
	}

	@Test
	void releaseKeepsMomentumInTheAirAndHopsOntoRoofs() {
		Vec3 v = new Vec3(1, 0.2, 0);
		assertTrue(Wire.release(Vec3.ZERO, v, new Wire.Line(v, v, false)).x > 0.8);
		assertTrue(Wire.release(Vec3.ZERO, v, new Wire.Line(v, v, true)).y > 0);
	}
}
