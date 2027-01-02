package kr.rift.combat;

import static org.junit.jupiter.api.Assertions.*;

import kr.rift.gear.Gun;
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
			assertEquals(Gun.RIFLE.mag + Fighter.RESERVE, shots + f.mag + f.reserve);
		}
		assertEquals(Gun.RIFLE.mag + Fighter.RESERVE, shots);
		assertFalse(f.startReload());
	}

	@Test
	void meleeInterruptsReload() {
		Fighter f = new Fighter();
		f.fire();
		assertTrue(f.startReload());
		assertTrue(f.use(Skill.MELEE));
		run(f, Gun.RIFLE.reload);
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
		assertTrue(Gun.RIFLE.mag * Gun.RIFLE.overload < Fighter.HOT);
		Fighter f = new Fighter();
		boolean hot = false;
		for (int i = 0; i < 2 * Gun.RIFLE.mag * Gun.RIFLE.interval + Gun.RIFLE.reload + 5; i++) {
			f.fire();
			f.tick();
			hot |= f.hot();
		}
		assertTrue(hot);
	}

	private static double sustained(Gun g) {
		return g.power * Fighter.RIFLE * g.mag / (g.mag * g.interval + g.reload) * 20;
	}

	/** 균형: 저격총은 한 적에게 소총과 비슷하고, 유탄은 하나일 때 손해지만 둘이면 이득이다. */
	@Test
	void gunsTradeOff() {
		double rifle = sustained(Gun.RIFLE), rail = sustained(Gun.RAIL), pulse = sustained(Gun.PULSE);
		assertTrue(rail > rifle * 0.95 && rail < rifle * 1.15, rail + " / " + rifle);
		assertTrue(pulse < rifle * 0.95 && pulse * 2 * 0.8 > rifle, pulse + " / " + rifle);
		for (Gun g : Gun.values()) {
			double per = g.power / g.cost;
			assertTrue(per > 0.95 && per < 1.1, g + " 탄약당 피해 " + per);
			assertTrue(g.mag * g.overload < Fighter.HOT, g + " 한 탄창으로 과열된다");
		}
	}

	@Test
	void swappingGunsKeepsAmmoAndReloads() {
		Fighter f = new Fighter();
		run(f, 1);
		var worn = java.util.Map.of(kr.rift.gear.Slot.RIFLE, new kr.rift.gear.Gear(1, kr.rift.gear.Slot.RIFLE, Gun.RAIL, 1, kr.rift.gear.Grade.COMMON, 0.5F, java.util.List.of(), null, 0, false));
		f.equip(new kr.rift.gear.Stats(worn, new kr.rift.grow.Growth()));
		assertEquals(0, f.mag);
		assertFalse(f.fire());
		run(f, Gun.RAIL.reload);
		assertEquals(4, f.mag);
		assertEquals(Fighter.RESERVE - 32, f.reserve);
		assertTrue(f.fire());
		assertFalse(f.fire());
	}

	/** 균형: 위험한 근접이 원거리보다 초당 피해가 높지만 2배는 넘지 않는다. (소총은 장전 시간 포함) */
	@Test
	void meleeOutdamagesRifleWithinReason() {
		double rifle = Gun.RIFLE.mag * Fighter.RIFLE / (double) (Gun.RIFLE.mag * Gun.RIFLE.interval + Gun.RIFLE.reload) * 20;
		double blade = Fighter.BLADE / (double) Fighter.BLADE_INTERVAL * 20;
		assertTrue(blade > rifle && blade < rifle * 2, "소총 " + rifle + " 블레이드 " + blade);
	}

	private static double sustained(kr.rift.gear.Edge e) {
		return e.power * Fighter.BLADE / e.interval * 20;
	}

	/** 균형: 멀리 닿거나 여럿을 묶는 무기는 한 적에게 블레이드보다 조금 약하다. */
	@Test
	void edgesTradeOff() {
		double blade = sustained(kr.rift.gear.Edge.BLADE), hammer = sustained(kr.rift.gear.Edge.HAMMER), halberd = sustained(kr.rift.gear.Edge.HALBERD) * (2 + kr.rift.gear.Edge.THRUST) / 3;
		assertTrue(hammer > blade * 0.88 && hammer < blade * 0.98, hammer + " / " + blade);
		assertTrue(halberd > blade * 0.85 && halberd < blade * 0.98, halberd + " / " + blade);
		assertTrue(kr.rift.gear.Edge.HEAVE * 2 < kr.rift.gear.Edge.HAMMER.interval, "다 내려친 뒤에 다음을 휘두른다");
	}

	@Test
	void heavyEdgesSwingSlower() {
		Fighter f = new Fighter();
		f.equip(new kr.rift.gear.Stats(java.util.Map.of(kr.rift.gear.Slot.BLADE, new kr.rift.gear.Gear(1, kr.rift.gear.Slot.BLADE, kr.rift.gear.Edge.HAMMER, 1, kr.rift.gear.Grade.COMMON, 0.5F, java.util.List.of(), null, 0, false)), new kr.rift.grow.Growth()));
		assertEquals(kr.rift.gear.Edge.HAMMER.power * Fighter.BLADE, f.stats.main(kr.rift.gear.Slot.BLADE), 0.01);
		assertTrue(f.slash());
		run(f, 21);
		assertFalse(f.slash());
		run(f, 1);
		assertTrue(f.slash());
	}
}
