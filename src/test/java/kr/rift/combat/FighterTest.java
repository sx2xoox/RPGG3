package kr.rift.combat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FighterTest {
	private static void run(Fighter f, int ticks) {
		for (int i = 0; i < ticks; i++) f.tick();
	}

	@Test
	void fireIntervalIsEnforced() {
		Fighter f = new Fighter();
		int shots = 0;
		for (int i = 0; i < 30; i++) {
			if (f.fire()) shots++;
			f.tick();
		}
		assertEquals(10, shots);
		assertEquals(14, f.mag);
	}

	@Test
	void emptyMagazineReloadsAndNeverCreatesAmmo() {
		Fighter f = new Fighter();
		int shots = 0;
		for (int i = 0; i < 5000; i++) {
			if (f.fire()) shots++;
			f.tick();
			assertTrue(f.mag >= 0 && f.reserve >= 0);
			assertEquals(Fighter.MAG + Fighter.RESERVE, shots + f.mag + f.reserve);
		}
		assertEquals(Fighter.MAG + Fighter.RESERVE, shots);
		assertFalse(f.startReload());
	}

	@Test
	void meleeInterruptsReload() {
		Fighter f = new Fighter();
		f.fire();
		assertTrue(f.startReload());
		assertTrue(f.use(Skill.MELEE));
		run(f, Fighter.RELOAD);
		assertEquals(23, f.mag);
	}

	@Test
	void skillsCostManaAndCoolDown() {
		Fighter f = new Fighter();
		assertTrue(f.use(Skill.WARD));
		assertEquals(60, f.mana, 1e-4);
		assertFalse(f.use(Skill.WARD));
		f.mana = 10;
		assertFalse(f.use(Skill.SHOCK));
		assertEquals(10, f.mana, 1e-4);
		run(f, Skill.WARD.cooldown);
		assertTrue(f.use(Skill.WARD));
	}

	@Test
	void wardReducesDamageOnlyWhileActive() {
		Fighter f = new Fighter();
		f.use(Skill.WARD);
		assertEquals(40, f.incoming(100), 1e-4);
		run(f, Fighter.WARD_TIME);
		assertEquals(100, f.incoming(100), 1e-4);
	}

	@Test
	void parryWorksOnceAndOnlyRightAfterTheWard() {
		Fighter f = new Fighter();
		assertFalse(f.parry());
		f.use(Skill.WARD);
		float spent = f.mana;
		assertTrue(f.parry());
		assertEquals(spent + Skill.WARD.mana / 2F, f.mana, 1e-4);
		assertFalse(f.parry());
		run(f, Skill.WARD.cooldown);
		f.use(Skill.WARD);
		run(f, Fighter.GUARD_TIME);
		assertFalse(f.parry());
	}

	@Test
	void dashDodgesBriefly() {
		Fighter f = new Fighter();
		f.use(Skill.DASH);
		assertEquals(0, f.incoming(100));
		run(f, Fighter.DODGE_TIME);
		assertEquals(100, f.incoming(100));
		assertTrue(Fighter.DODGE_TIME * 4 < Skill.DASH.cooldown);
	}

	@Test
	void killAmmoIsCapped() {
		Fighter f = new Fighter();
		f.addAmmo(50);
		assertEquals(Fighter.RESERVE, f.reserve);
	}

	@Test
	void burstNeedsOverloadAndConsumesIt() {
		Fighter f = new Fighter();
		assertFalse(f.use(Skill.BURST));
		f.overload = 100;
		assertTrue(f.use(Skill.BURST));
		assertEquals(320, f.releaseOverload(), 1e-3);
		assertEquals(0, f.overload);
	}

	@Test
	void overloadDecaysAfterDelayAndIsCapped() {
		Fighter f = new Fighter();
		f.overload = 99;
		f.fire();
		assertEquals(100, f.overload);
		run(f, Fighter.DECAY_DELAY);
		assertEquals(100, f.overload);
		run(f, 10);
		assertEquals(93, f.overload, 1e-3);
	}

	/** 균형: 한 탄창으로 과열 문턱을 못 넘고, 두 탄창을 몰아 쏘면 넘는다. */
	@Test
	void overheatTakesCommitment() {
		assertTrue(Fighter.MAG * Fighter.SHOT_OVERLOAD < Fighter.HOT);
		Fighter f = new Fighter();
		boolean hot = false;
		for (int i = 0; i < 2 * Fighter.MAG * Fighter.FIRE_INTERVAL + Fighter.RELOAD + 5; i++) {
			f.fire();
			f.tick();
			hot |= f.hot();
		}
		assertTrue(hot);
	}

	/** 균형: 위험한 근접이 원거리보다 초당 피해가 높지만 2배는 넘지 않는다. (소총은 장전 시간 포함) */
	@Test
	void meleeOutdamagesRifleWithinReason() {
		double rifle = Fighter.MAG * Fighter.RIFLE / (double) (Fighter.MAG * Fighter.FIRE_INTERVAL + Fighter.RELOAD) * 20;
		double blade = Fighter.BLADE / (double) Fighter.BLADE_INTERVAL * 20;
		assertTrue(blade > rifle && blade < rifle * 2, "소총 " + rifle + " 블레이드 " + blade);
	}
}
