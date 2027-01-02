package kr.rift.mob;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MobRulesTest {
	@Test
	void anglesFollowMinecraftYaw() {
		assertEquals(0, MobRules.angle(0, 0, 5), 1e-3);       // yaw 0 은 +z
		assertEquals(180, MobRules.angle(0, 0, -5), 1e-3);
		assertEquals(90, MobRules.angle(0, 5, 0), 1e-3);
		assertEquals(0, MobRules.angle(450, -5, 0), 1e-3);    // 한 바퀴 넘은 각도
	}

	@Test
	void shieldBlocksFrontOnlyWhileGuarding() {
		assertEquals(0.25F, MobRules.bulwark(10, true));
		assertEquals(1, MobRules.bulwark(10, false));
		assertEquals(1, MobRules.bulwark(90, true));
		assertEquals(2, MobRules.bulwark(170, true));
	}

	@Test
	void coreIsWeakOnlyInSecondPhase() {
		assertEquals(1, MobRules.colossus(0, 1));
		assertTrue(MobRules.colossus(0, 2) > 1);
		assertEquals(1, MobRules.colossus(150, 2));
	}

	@Test
	void ringHitsEachDistanceExactlyOnce() {
		int hits = 0;
		for (double r = 1.5; r < 15; r += 0.8) if (MobRules.ringHits(7.3, r, r + 0.8)) hits++;
		assertEquals(1, hits);
	}

	@Test
	void lineDistance() {
		assertEquals(4, MobRules.lineDistanceSqr(5, 2, 0, 0, 0, 0, 10, 0, 0), 1e-9);
		assertEquals(9, MobRules.lineDistanceSqr(13, 0, 0, 0, 0, 0, 10, 0, 0), 1e-9);
	}

	@Test
	void ruinWeakPoints() {
		assertTrue(MobRules.crawler(10, false) < 1);
		assertTrue(MobRules.crawler(10, true) > 1);
		assertEquals(1, MobRules.crawler(90, true));
		assertTrue(MobRules.dynamo(false) < 1 && MobRules.dynamo(true) > 1);
		assertTrue(MobRules.dozer(10, false) < 0.5F);
		assertEquals(2, MobRules.dozer(170, false));
		assertEquals(2, MobRules.dozer(170, true));
		assertTrue(MobRules.dozer(10, true) > 1);
		assertEquals(1, MobRules.lastTrain(0, false, false));
		assertTrue(MobRules.lastTrain(0, true, false) > MobRules.lastTrain(180, false, false));
		assertTrue(MobRules.lastTrain(180, false, false) > 1);
		assertTrue(MobRules.lastTrain(90, false, true) > 1);
	}

	/** 지배인은 등을 떨어뜨리는 동안 드러난 가슴이 가장 아프다. 등 뒤는 언제나 통한다. */
	@Test
	void archonOnlyYieldsWhileTheSunIsOut() {
		assertTrue(MobRules.archon(0, false, false) < 1);
		assertTrue(MobRules.archon(20, true, false) > 1.5F);
		assertTrue(MobRules.archon(170, true, false) < 1);
		assertTrue(MobRules.archon(170, false, true) > 1);
	}

	@Test
	void managerOpensItsCoreWhileTheLampsFall() {
		assertEquals(1, MobRules.manager(0, false, false));
		assertTrue(MobRules.manager(20, true, false) > MobRules.manager(170, true, false));
		assertTrue(MobRules.manager(170, false, false) > 1);
		assertTrue(MobRules.manager(0, false, true) > 1);
	}

	@Test
	void wreckOpensItsCoreAndSweepsItsChain() {
		assertEquals(1, MobRules.wreck(0, false, false));
		assertTrue(MobRules.wreck(0, true, false) > MobRules.wreck(170, true, false));
		assertTrue(MobRules.wreck(170, false, false) > 1.4F);
		// 왼쪽에서 오른쪽으로, 다시 되돌아올 때도 각마다 꼭 한 번만 지나간다
		for (int side = -1; side <= 1; side += 2) {
			for (float a = -114; a < 115; a += 7) {
				int hits = 0;
				for (int k = 0; k < Wreck.WHIP_SWING; k++) {
					float w = 2 * Wreck.ARC / Wreck.WHIP_SWING;
					hits += MobRules.swept(a, side * (-Wreck.ARC + w * k), side * (-Wreck.ARC + w * (k + 1))) ? 1 : 0;
				}
				assertEquals(1, hits);
			}
		}
		assertTrue(!MobRules.swept(170, -115, 115));
	}
}
